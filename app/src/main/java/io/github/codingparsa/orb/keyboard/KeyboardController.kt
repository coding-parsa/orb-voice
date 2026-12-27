package io.github.codingparsa.orb.keyboard

import androidx.compose.runtime.Immutable
import io.github.codingparsa.orb.data.AppSettings
import io.github.codingparsa.orb.data.KeyboardVoiceMode
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.text.BreakIterator
import java.util.Locale

enum class KeyboardPanel { KEYS, SYMBOLS, EMOJI }

enum class ShiftMode { OFF, SHIFTED, CAPS_LOCK }

enum class EnterAction { NEWLINE, SEND, SEARCH, GO, DONE, NEXT, NONE }

enum class ClipboardAction { COPY, CUT, PASTE, SELECT_ALL }

/** Platform editor surface consumed by [KeyboardController]; implemented with InputConnection on Android. */
interface KeyboardEditor {
    fun textBeforeCursor(maxChars: Int): String?
    fun setComposingText(text: String): Boolean
    fun commitText(text: String): Boolean
    fun finishComposingText(): Boolean
    fun deleteBackward(codeUnits: Int): Boolean
    fun performEnter(action: EnterAction): Boolean
    fun moveCursor(delta: Int): Boolean
    fun clipboardAction(action: ClipboardAction): Boolean
    fun wantsCapital(): Boolean
    fun isPasswordField(): Boolean
    fun enterAction(): EnterAction
}

@Immutable
data class SpellHint(val original: String, val suggestion: String)

@Immutable
data class KeyboardUiState(
    val languageCode: String = "en",
    val languageLabel: String = "English",
    val layout: KeyboardLayout = KeyboardLayouts.latin,
    val panel: KeyboardPanel = KeyboardPanel.KEYS,
    val symbolsPage: Int = 0,
    val shift: ShiftMode = ShiftMode.OFF,
    val secondaryPage: Boolean = false,
    val suggestions: List<String> = emptyList(),
    val candidates: List<String> = emptyList(),
    val composing: String = "",
    val emojiCategory: String = "smileys",
    val emojiQuery: String = "",
    val emojiResults: List<Emoji> = emptyList(),
    val emojiRecents: List<String> = emptyList(),
    val enterAction: EnterAction = EnterAction.NEWLINE,
    val uppercase: Boolean = false,
    val passwordField: Boolean = false,
    val spellHint: SpellHint? = null,
) {
    val isRtl: Boolean get() = layout.isRtl
}

/**
 * Pure, JVM-testable keyboard brain: key actions, composition (Hangul/Japanese/Chinese), word
 * suggestions/autocorrect/swipe insertion, emoji, clipboard/cursor commands and persisted state.
 * All methods are called on the main thread.
 */
class KeyboardController(
    private val data: KeyboardData,
    private val emojiCatalog: EmojiCatalog,
    private val readSettings: () -> AppSettings,
    private val availableLanguages: () -> List<String>,
    private val onKeyboardLanguageSelected: (String?) -> Unit = {},
    private val languageLabelFor: (String) -> String = { it },
    private val loadRecents: () -> List<String> = { emptyList() },
    private val saveRecents: (List<String>) -> Unit = {},
    private val loadPersonalLanguage: (String) -> PersonalLanguageSnapshot = { PersonalLanguageSnapshot() },
    private val onPersonalLanguageChanged: (String, PersonalLanguageModel) -> Unit = { _, _ -> },
    private val timeMs: () -> Long = { System.currentTimeMillis() },
) {
    private val suggestionEngine = SuggestionEngine(data)

    private var editor: KeyboardEditor? = null
    private var editorAttached = false

    private var languageCode: String = "en"
    private var layout: KeyboardLayout = KeyboardLayouts.latin
    private var manualLanguage: String? = readSettings().keyboardLanguage
    private var lastSettingsManual: String? = manualLanguage

    private var panel: KeyboardPanel = KeyboardPanel.KEYS
    private var symbolsPage: Int = 0
    private var shift: ShiftMode = ShiftMode.OFF
    private var secondaryPage: Boolean = false
    private var lastShiftTapAt: Long = 0L

    private var currentWord: String = ""
    private var suggestions: List<String> = emptyList()

    // Composition buffers.
    private var pinyinRaw: String = ""
    private var pinyinCandidates: List<String> = emptyList()
    private var rawRomaji: String = ""
    private var japaneseCandidates: List<String> = emptyList()
    private var hangulBuffer: String = ""

    private var lastSpaceAt: Long = 0L
    private var enterAction: EnterAction = EnterAction.NEWLINE
    private var pendingSpellFix: SpellHint? = null
    private var pendingSpellFixPrevious: String? = null
    private var previousWord: String? = null

    private var emojiCategory: String = "smileys"
    private var emojiQuery: String = ""
    private var emojiResults: List<Emoji> = emptyList()
    private var emojiRecents: List<String> = loadRecents().take(MAX_RECENTS)

    private val cachedPersonalModels: MutableMap<String, PersonalLanguageModel> = HashMap()

    private val _state = MutableStateFlow(buildState())
    val state: StateFlow<KeyboardUiState> = _state.asStateFlow()

    init {
        applyLanguage(manualLanguage ?: "en", persist = false)
        emojiResults = emojiCatalog.byCategory(emojiCategory)
        publish()
    }

    // ---- Lifecycle ----

    fun onEditorAttached(editor: KeyboardEditor?) {
        this.editor = editor
        editorAttached = editor != null
        previousWord = null
        resetTransientState(keepPanel = false)
        shift = ShiftMode.OFF
        if (editor != null) {
            enterAction = editor.enterAction()
            if (layout.hasCase && editor.wantsCapital() && !editor.isPasswordField()) {
                shift = ShiftMode.SHIFTED
            }
        }
        publish()
    }

    fun onEditorDetached() {
        editor = null
        editorAttached = false
        previousWord = null
        enterAction = EnterAction.NEWLINE
        resetTransientState(keepPanel = false)
        shift = ShiftMode.OFF
        publish()
    }

    /** Reads settings and the active voice language, updating layout/options. */
    fun sync(activeVoiceLanguage: String?) {
        val settings = readSettings()
        if (settings.keyboardLanguage != lastSettingsManual) {
            lastSettingsManual = settings.keyboardLanguage
            manualLanguage = settings.keyboardLanguage
        }
        val desired = if (settings.keyboardVoiceMode == KeyboardVoiceMode.SYNC && !activeVoiceLanguage.isNullOrBlank()) {
            activeVoiceLanguage
        } else {
            manualLanguage ?: activeVoiceLanguage ?: "en"
        }
        if (desired != languageCode) {
            applyLanguage(desired, persist = false)
            previousWord = null
            resetTransientState(keepPanel = false)
        }
        if (!settings.suggestionsEnabled) suggestions = emptyList()
        publish()
    }

    // ---- Key actions ----

    fun onKey(key: KeySpec) {
        when (val action = key.action) {
            is KeyAction.Char -> onCharInput(action.text)
            KeyAction.Backspace -> onBackspace()
            KeyAction.Shift -> onShift()
            KeyAction.Symbols -> {
                panel = KeyboardPanel.SYMBOLS
                symbolsPage = 0
                publish()
            }
            KeyAction.SymbolsPage -> {
                if (panel == KeyboardPanel.SYMBOLS) {
                    symbolsPage = if (symbolsPage == 0) 1 else 0
                    publish()
                }
            }
            KeyAction.NumberPad -> {
                if (panel == KeyboardPanel.SYMBOLS) {
                    symbolsPage = if (symbolsPage == 2) 0 else 2
                    publish()
                }
            }
            KeyAction.Letters -> {
                panel = KeyboardPanel.KEYS
                publish()
            }
            KeyAction.Emoji -> {
                panel = if (panel == KeyboardPanel.EMOJI) KeyboardPanel.KEYS else KeyboardPanel.EMOJI
                if (panel == KeyboardPanel.EMOJI) ensureEmojiResults()
                publish()
            }
            KeyAction.Space -> onSpace()
            KeyAction.Enter -> onEnter()
            KeyAction.LanguageSwitch -> onLanguageCycle()
        }
    }

    fun onCharInput(baseText: String) {
        val ed = editor ?: return
        if (baseText.isEmpty()) return
        clearSpellHint(recordRejection = true)
        val text = applyCase(baseText)
        when (layout.composition) {
            CompositionMode.HANGUL -> inputHangul(ed, baseText)
            CompositionMode.JAPANESE -> inputJapanese(ed, baseText)
            CompositionMode.CHINESE -> inputChinese(ed, baseText)
            CompositionMode.NONE -> inputDefault(ed, text)
        }
    }

    private fun inputDefault(ed: KeyboardEditor, text: String) {
        val wordChar = isWordChar(text, continuation = currentWord.isNotEmpty())
        if (wordChar) {
            currentWord += text
            ed.setComposingText(currentWord)
            refreshSuggestions()
            consumeShiftAfterCharacter()
            publish()
            return
        }
        // Non-word character (punctuation, digit, symbol) commits the word first.
        if (currentWord.isNotEmpty()) {
            val committed = finishCurrentWord(ed, append = text)
            if (committed.isNotEmpty()) {
                learnCommittedWord(committed)
                previousWord = committed
            }
        } else {
            ed.commitText(text)
        }
        if (isSentenceEnd(text)) {
            previousWord = null
            if (layout.hasCase && shift != ShiftMode.CAPS_LOCK) shift = ShiftMode.SHIFTED
        } else if (shift == ShiftMode.SHIFTED) {
            shift = ShiftMode.OFF
        }
        publish()
    }

    private fun inputHangul(ed: KeyboardEditor, text: String) {
        if (text.length == 1 && text[0] in HANGUL_JAMO) {
            hangulBuffer += text[0]
            ed.setComposingText(HangulComposer.compose(hangulBuffer))
            publish()
            return
        }
        commitHangul(ed)
        ed.commitText(text)
        publish()
    }

    private fun inputJapanese(ed: KeyboardEditor, text: String) {
        if (text.length == 1 && text[0].isLetter() && text[0].code < 128) {
            val lower = text.lowercase(Locale.ROOT)
            rawRomaji += lower
            val katakana = languageCode == "ja-Kana"
            val converted = RomajiKana.convert(rawRomaji, katakana)
            val display = converted.kana + converted.pending
            if (display.isEmpty()) {
                ed.setComposingText("")
            } else {
                ed.setComposingText(display)
            }
            updateJapaneseCandidates(converted, katakana)
            publish()
            return
        }
        commitJapanese(ed)
        ed.commitText(text)
        publish()
    }

    private fun inputChinese(ed: KeyboardEditor, text: String) {
        if (text.length == 1 && (text[0] in 'a'..'z' || text[0] in 'A'..'Z')) {
            pinyinRaw += text.lowercase(Locale.ROOT)
            ed.setComposingText(pinyinRaw)
            updateChineseCandidates()
            publish()
            return
        }
        commitChinese(ed)
        val localized = localizeCjkPunctuation(text)
        ed.commitText(localized)
        publish()
    }

    fun onBackspace() {
        val ed = editor ?: return
        clearSpellHint(recordRejection = true)
        when (layout.composition) {
            CompositionMode.HANGUL -> {
                if (hangulBuffer.isNotEmpty()) {
                    hangulBuffer = HangulComposer.removeLast(hangulBuffer)
                    if (hangulBuffer.isEmpty()) clearComposing(ed) else ed.setComposingText(HangulComposer.compose(hangulBuffer))
                    publish()
                    return
                }
            }
            CompositionMode.JAPANESE -> {
                if (rawRomaji.isNotEmpty()) {
                    rawRomaji = rawRomaji.dropLast(1)
                    if (rawRomaji.isEmpty()) {
                        clearComposing(ed)
                        japaneseCandidates = emptyList()
                    } else {
                        val katakana = languageCode == "ja-Kana"
                        val converted = RomajiKana.convert(rawRomaji, katakana)
                        val display = converted.kana + converted.pending
                        ed.setComposingText(display)
                        updateJapaneseCandidates(converted, katakana)
                    }
                    publish()
                    return
                }
            }
            CompositionMode.CHINESE -> {
                if (pinyinRaw.isNotEmpty()) {
                    pinyinRaw = pinyinRaw.dropLast(1)
                    if (pinyinRaw.isEmpty()) {
                        clearComposing(ed)
                        pinyinCandidates = emptyList()
                    } else {
                        ed.setComposingText(pinyinRaw)
                        updateChineseCandidates()
                    }
                    publish()
                    return
                }
            }
            CompositionMode.NONE -> {
                if (currentWord.isNotEmpty()) {
                    currentWord = dropLastGrapheme(currentWord)
                    if (currentWord.isEmpty()) {
                        ed.setComposingText("")
                        ed.finishComposingText()
                    } else {
                        ed.setComposingText(currentWord)
                    }
                    refreshSuggestions()
                    publish()
                    return
                }
            }
        }
        val before = ed.textBeforeCursor(16)
        val count = if (before.isNullOrEmpty()) 1 else backwardGraphemeLength(before)
        ed.deleteBackward(count)
        previousWord = null
        if (shift == ShiftMode.SHIFTED) shift = ShiftMode.OFF
        suggestions = emptyList()
        publish()
    }

    fun onSpace() {
        val ed = editor ?: return
        val fromSymbols = panel == KeyboardPanel.SYMBOLS
        if (fromSymbols) {
            panel = KeyboardPanel.KEYS
            symbolsPage = 0
        }
        if (currentWord.isEmpty()) {
            clearSpellHint(recordRejection = true)
        } else {
            pendingSpellFix = null
            pendingSpellFixPrevious = null
        }
        when (layout.composition) {
            CompositionMode.HANGUL -> {
                commitHangul(ed)
                ed.commitText(" ")
                lastSpaceAt = timeMs()
                publish()
                return
            }
            CompositionMode.JAPANESE -> {
                if (rawRomaji.isNotEmpty()) {
                    commitJapanese(ed)
                    publish()
                    return
                }
            }
            CompositionMode.CHINESE -> {
                if (pinyinRaw.isNotEmpty()) {
                    commitChinese(ed)
                    publish()
                    return
                }
            }
            CompositionMode.NONE -> {
                if (currentWord.isNotEmpty()) {
                    val word = currentWord
                    val dictId = layoutLanguage().dictionaryId
                    val committed = finishCurrentWord(ed, append = " ")
                    lastSpaceAt = timeMs()
                    val hint = if (readSettings().autocorrectEnabled && ed.isPasswordField().not()) {
                        computeSpellHint(word, dictId)
                    } else null
                    val priorContext = previousWord
                    if (hint == null) {
                        learnCommittedWord(committed)
                    }
                    previousWord = committed
                    pendingSpellFix = hint
                    pendingSpellFixPrevious = if (hint != null) priorContext else null
                    publish()
                    return
                }
            }
        }
        val settings = readSettings()
        val now = timeMs()
        val before2 = ed.textBeforeCursor(2)
        val doubleSpace = settings.doubleSpacePeriod &&
            now - lastSpaceAt <= DOUBLE_SPACE_MS &&
            before2 != null && before2.length == 2 &&
            before2[1] == ' ' && before2[0] != ' ' && before2[0] !in ".!?؟।"
        if (doubleSpace) {
            ed.deleteBackward(1)
            ed.commitText(". ")
            previousWord = null
            if (layout.hasCase && shift != ShiftMode.CAPS_LOCK) shift = ShiftMode.SHIFTED
        } else {
            ed.commitText(" ")
        }
        lastSpaceAt = now
        publish()
    }

    fun onEnter() {
        val ed = editor ?: return
        clearSpellHint(recordRejection = true)
        when (layout.composition) {
            CompositionMode.HANGUL -> commitHangul(ed)
            CompositionMode.JAPANESE -> commitJapanese(ed)
            CompositionMode.CHINESE -> commitChinese(ed)
            CompositionMode.NONE -> {
                if (currentWord.isNotEmpty()) {
                    val committed = finishCurrentWord(ed, append = "")
                    learnCommittedWord(committed)
                    previousWord = committed
                }
            }
        }
        ed.performEnter(enterAction)
        previousWord = null
        val fromSymbols = panel == KeyboardPanel.SYMBOLS
        resetTransientState(keepPanel = true)
        if (fromSymbols) {
            panel = KeyboardPanel.KEYS
            symbolsPage = 0
        }
        if (layout.hasCase && shift != ShiftMode.CAPS_LOCK) shift = ShiftMode.OFF
        publish()
    }

    fun onShift() {
        if (layout.hasSecondaryPage && !layout.hasCase) {
            secondaryPage = !secondaryPage
            publish()
            return
        }
        if (!layout.hasCase) return
        val now = timeMs()
        shift = when (shift) {
            ShiftMode.OFF -> ShiftMode.SHIFTED
            ShiftMode.SHIFTED -> if (now - lastShiftTapAt <= DOUBLE_TAP_MS) ShiftMode.CAPS_LOCK else ShiftMode.OFF
            ShiftMode.CAPS_LOCK -> ShiftMode.OFF
        }
        lastShiftTapAt = now
        publish()
    }

    fun onLanguageCycle() {
        val available = availableLanguages().filter { it in KeyboardLayouts.languages }.distinct()
        if (available.isEmpty()) return
        val currentIdx = available.indexOf(languageCode).let { if (it < 0) available.indexOfFirst { code -> KeyboardLayouts.languageFor(code).layoutId == layout.id } else it }
        val next = available[(currentIdx + 1).mod(available.size)]
        manualLanguage = next
        applyLanguage(next, persist = true)
        resetTransientState(keepPanel = false)
        publish()
    }

    fun onLanguageSelected(code: String) {
        if (code !in KeyboardLayouts.languages) return
        manualLanguage = code
        applyLanguage(code, persist = true)
        resetTransientState(keepPanel = false)
        publish()
    }

    fun onExplicitLanguage(code: String?) {
        manualLanguage = code?.takeIf { it in KeyboardLayouts.languages }
        onKeyboardLanguageSelected(manualLanguage)
        applyLanguage(manualLanguage ?: "en", persist = false)
        resetTransientState(keepPanel = false)
        publish()
    }

    // ---- Suggestions / candidates / swipe ----

    /** Non-destructive spell hint: replaces the last committed word only when the user taps it. */
    fun applySpellFix() {
        val ed = editor ?: return
        val fix = pendingSpellFix ?: return
        val priorContext = pendingSpellFixPrevious
        pendingSpellFix = null
        pendingSpellFixPrevious = null
        val before = ed.textBeforeCursor(fix.original.length + 1)
        if (before == fix.original + " ") {
            ed.deleteBackward(fix.original.length + 1)
            ed.commitText(fix.suggestion + " ")
            val dictId = layoutLanguage().dictionaryId
            if (dictId != null && ed.isPasswordField().not()) {
                val model = personalModel(dictId)
                var changed = model.recordAcceptedHint(fix.original, fix.suggestion)
                val clean = fix.suggestion.trim()
                if (isLearnableWord(clean)) {
                    if (!priorContext.isNullOrBlank() && model.recordBigram(priorContext, clean, timeMs())) changed = true
                    if (data.dictionary(dictId)?.contains(clean) != true && model.recordWord(clean, timeMs())) changed = true
                }
                if (changed) onPersonalLanguageChanged(dictId, model)
                previousWord = clean
            }
        }
        suggestions = emptyList()
        publish()
    }

    /** Learns words and adjacent bigrams from user speech transcripts; bundled words only feed context. */
    fun learnFromText(text: String, languageCode: String? = null) {
        val ed = editor
        if (ed?.isPasswordField() == true || text.isBlank()) return
        val dictId = if (!languageCode.isNullOrBlank()) {
            KeyboardLayouts.languageFor(languageCode).dictionaryId
        } else {
            layoutLanguage().dictionaryId
        }
        if (dictId.isNullOrBlank()) return
        val baseDictionary = data.dictionary(dictId)
        val model = personalModel(dictId)
        var changed = false
        var previousToken: String? = null
        for (token in splitWordTokens(text)) {
            val clean = token.trim()
            if (!isWordToken(clean)) {
                previousToken = null
                continue
            }
            if (isLearnableWord(clean) && baseDictionary?.contains(clean) != true && model.recordWord(clean, timeMs())) {
                changed = true
            }
            if (previousToken != null && model.recordBigram(previousToken, clean, timeMs())) {
                changed = true
            }
            previousToken = clean
        }
        if (changed) {
            onPersonalLanguageChanged(dictId, model)
            refreshSuggestions()
            publish()
        }
    }

    fun onSuggestionSelected(word: String) {
        val ed = editor ?: return
        if (word.isEmpty()) return
        clearSpellHint(recordRejection = true)
        currentWord = ""
        suggestions = emptyList()
        ed.commitText(word + " ")
        lastSpaceAt = timeMs()
        learnCommittedWord(word)
        previousWord = word
        publish()
    }

    fun onCandidateSelected(index: Int) {
        val ed = editor ?: return
        when (layout.composition) {
            CompositionMode.JAPANESE -> {
                val candidate = japaneseCandidates.getOrNull(index) ?: return
                rawRomaji = ""
                japaneseCandidates = emptyList()
                ed.commitText(candidate)
                publish()
            }
            CompositionMode.CHINESE -> {
                val candidate = pinyinCandidates.getOrNull(index) ?: return
                pinyinRaw = ""
                pinyinCandidates = emptyList()
                ed.commitText(candidate)
                publish()
            }
            else -> Unit
        }
    }

    /** Called by the UI after decoding a swipe gesture; inserts the word and a trailing space. */
    fun onSwipeDecoded(word: String?) {
        val ed = editor ?: return
        if (word.isNullOrBlank()) return
        clearSpellHint(recordRejection = true)
        if (currentWord.isNotEmpty()) finishCurrentWord(ed, append = "")
        ed.commitText(word + " ")
        lastSpaceAt = timeMs()
        learnCommittedWord(word)
        previousWord = word
        publish()
    }

    fun decodeSwipe(points: List<SwipePoint>, letterCenters: Map<Char, SwipePoint>): List<String> {
        if (layout.composition != CompositionMode.NONE) return emptyList()
        val settings = readSettings()
        if (!settings.swipeEnabled) return emptyList()
        return suggestionEngine.swipe(points, letterCenters, layoutLanguage().dictionaryId, limit = 3)
    }

    // ---- Emoji ----

    fun onEmojiQueryChanged(query: String) {
        emojiQuery = query
        ensureEmojiResults()
        publish()
    }

    fun onEmojiCategorySelected(categoryId: String) {
        emojiCategory = categoryId
        emojiQuery = ""
        ensureEmojiResults()
        publish()
    }

    fun onEmojiSelected(emoji: String) {
        val ed = editor ?: return
        clearSpellHint(recordRejection = true)
        // Commit any pending text first so an emoji never corrupts an active composing span.
        when (layout.composition) {
            CompositionMode.HANGUL -> commitHangul(ed)
            CompositionMode.JAPANESE -> commitJapanese(ed)
            CompositionMode.CHINESE -> commitChinese(ed)
            CompositionMode.NONE -> if (currentWord.isNotEmpty()) finishCurrentWord(ed, append = "")
        }
        ed.commitText(emoji)
        if (ed.isPasswordField()) {
            publish()
            return
        }
        val updated = (listOf(emoji) + emojiRecents.filter { it != emoji }).take(MAX_RECENTS)
        if (updated != emojiRecents) {
            emojiRecents = updated
            saveRecents(updated)
        }
        publish()
    }

    private fun ensureEmojiResults() {
        emojiResults = when {
            emojiQuery.isNotBlank() -> emojiCatalog.search(emojiQuery, 120)
            emojiCategory == CATEGORY_RECENT -> emojiRecents.mapNotNull { value -> emojiCatalog.emojis.firstOrNull { it.emoji == value } }
            else -> emojiCatalog.byCategory(emojiCategory)
        }
    }

    // ---- Clipboard / cursor / back ----

    fun onClipboardAction(action: ClipboardAction) {
        val ed = editor ?: return
        ed.clipboardAction(action)
        // After paste/cut/select, any composing word is stale; clear UI word tracking.
        if (action == ClipboardAction.PASTE || action == ClipboardAction.CUT) {
            previousWord = null
            resetTransientState(keepPanel = true)
            publish()
        }
    }

    fun onMoveCursor(delta: Int) {
        editor?.moveCursor(delta)
    }

    /** Returns true when Back was consumed by closing a panel. */
    fun onBack(): Boolean {
        return when {
            panel != KeyboardPanel.KEYS -> {
                panel = KeyboardPanel.KEYS
                publish()
                true
            }
            else -> {
                resetTransientState(keepPanel = true)
                shift = ShiftMode.OFF
                publish()
                false
            }
        }
    }

    // ---- Internals ----

    /** Commits any in-progress word/composition so voice dictation never shares a composing span. */
    fun commitPendingForDictation() {
        val ed = editor ?: return
        when (layout.composition) {
            CompositionMode.HANGUL -> commitHangul(ed)
            CompositionMode.JAPANESE -> commitJapanese(ed)
            CompositionMode.CHINESE -> commitChinese(ed)
            CompositionMode.NONE -> if (currentWord.isNotEmpty()) finishCurrentWord(ed, append = "")
        }
        suggestions = emptyList()
        publish()
    }

    private fun applyLanguage(code: String, persist: Boolean) {
        val lang = KeyboardLayouts.languageFor(code)
        languageCode = lang.code
        layout = KeyboardLayouts.layoutFor(lang.code)
        previousWord = null
        if (persist) onKeyboardLanguageSelected(lang.code)
    }

    private fun layoutLanguage(): KeyboardLanguage = KeyboardLayouts.languageFor(languageCode)

    private fun resetTransientState(keepPanel: Boolean) {
        currentWord = ""
        suggestions = emptyList()
        pendingSpellFix = null
        pendingSpellFixPrevious = null
        pinyinRaw = ""
        pinyinCandidates = emptyList()
        rawRomaji = ""
        japaneseCandidates = emptyList()
        hangulBuffer = ""
        secondaryPage = false
        symbolsPage = 0
        lastSpaceAt = 0L
        if (!keepPanel) {
            panel = KeyboardPanel.KEYS
            emojiQuery = ""
        }
        if (layout.hasCase && shift == ShiftMode.SHIFTED) shift = ShiftMode.OFF
    }

    private fun finishCurrentWord(ed: KeyboardEditor, append: String): String {
        // Never auto-replace what the user typed. Suspicious words only get a non-destructive
        // "Maybe:" hint that the user must tap explicitly.
        val out = currentWord
        if (out.isNotEmpty()) {
            ed.commitText(out + append)
        } else if (append.isNotEmpty()) {
            ed.commitText(append)
        }
        currentWord = ""
        suggestions = emptyList()
        return out
    }

    private fun computeSpellHint(word: String, dictId: String?): SpellHint? {
        if (word.length < 3 || dictId == null) return null
        val dict = data.dictionary(dictId) ?: return null
        val clean = word.trim()
        if (clean.isEmpty() || dict.contains(clean)) return null
        val model = personalModel(dictId)
        if (model.isKnownWord(clean)) return null
        val prev = previousWord
        if (!prev.isNullOrBlank() && model.hasBigram(prev, clean)) return null
        val suggestion = suggestionEngine.autocorrect(word, dictId)
        if (suggestion.equals(word, ignoreCase = true)) return null
        if (!dict.contains(suggestion)) return null
        if (model.isHintSuppressed(clean, suggestion)) return null
        return SpellHint(word, suggestion)
    }

    private fun commitHangul(ed: KeyboardEditor) {
        if (hangulBuffer.isEmpty()) return
        val composed = HangulComposer.compose(hangulBuffer)
        hangulBuffer = ""
        ed.commitText(composed)
    }

    private fun updateJapaneseCandidates(converted: RomajiKana.Partial, katakana: Boolean) {
        if (converted.pending.isNotEmpty()) {
            japaneseCandidates = emptyList()
            return
        }
        val kana = converted.kana
        if (kana.isEmpty()) {
            japaneseCandidates = emptyList()
            return
        }
        val reading = KeyboardData.katakanaToHiragana(kana)
        val dictCandidates = data.japaneseCandidates(reading).map { c ->
            if (katakana && c.all { it.code in 0x3041..0x3096 }) RomajiKana.toKatakana(c) else c
        }
        val fallback = if (languageCode == "ja-Kana" || languageCode == "ja-Hira") kana else kana
        japaneseCandidates = if (languageCode == "ja-Hira" || languageCode == "ja-Kana") {
            (listOf(fallback) + dictCandidates).distinct().take(9)
        } else {
            (dictCandidates + fallback).distinct().take(9)
        }
    }

    private fun commitJapanese(ed: KeyboardEditor) {
        if (rawRomaji.isEmpty() && japaneseCandidates.isEmpty()) return
        val chosen = japaneseCandidates.firstOrNull()
        val katakana = languageCode == "ja-Kana"
        val converted = RomajiKana.convert(rawRomaji, katakana)
        val fallback = (converted.kana + converted.pending).takeIf { it.isNotEmpty() }
        rawRomaji = ""
        japaneseCandidates = emptyList()
        val text = chosen ?: fallback
        if (text != null) ed.commitText(text)
    }

    private fun updateChineseCandidates() {
        val key = Pinyin.key(pinyinRaw)
        if (key.isEmpty()) {
            pinyinCandidates = emptyList()
            return
        }
        val preferTraditional = languageCode == "zh-Hant" || languageCode == "yue"
        pinyinCandidates = data.chineseCandidates(key).map { if (preferTraditional) it.traditional else it.simplified }.distinct()
    }

    private fun commitChinese(ed: KeyboardEditor) {
        if (pinyinRaw.isEmpty() && pinyinCandidates.isEmpty()) return
        val chosen = pinyinCandidates.firstOrNull() ?: pinyinRaw
        pinyinRaw = ""
        pinyinCandidates = emptyList()
        if (chosen.isNotEmpty()) ed.commitText(chosen)
    }

    private fun clearComposing(ed: KeyboardEditor) {
        ed.setComposingText("")
        ed.finishComposingText()
    }

    private fun refreshSuggestions() {
        val settings = readSettings()
        val ed = editor
        if (!settings.suggestionsEnabled || ed?.isPasswordField() == true || currentWord.isEmpty() || layout.composition != CompositionMode.NONE) {
            suggestions = emptyList()
            return
        }
        val dictId = layoutLanguage().dictionaryId
        val model = dictId?.let { personalModel(it) }
        val prev = previousWord
        val merged = LinkedHashMap<String, String>()
        val currentNorm = KeyboardData.normalizeWord(currentWord)
        if (model != null) {
            for (w in model.suggest(currentWord, prev, limit = 5)) {
                val norm = KeyboardData.normalizeWord(w)
                if (norm.isNotEmpty() && norm != currentNorm) merged.putIfAbsent(norm, w)
            }
        }
        for (w in suggestionEngine.suggestions(currentWord, dictId, limit = 6)) {
            val norm = KeyboardData.normalizeWord(w)
            if (norm.isNotEmpty() && norm != currentNorm) merged.putIfAbsent(norm, w)
        }
        // Stable descending sort: personal frequency + bigram context, base dictionary order for ties.
        val ranked = merged.values.sortedWith(compareByDescending<String> { model?.candidateScore(it, prev) ?: 0 })
        suggestions = ranked.take(3)
    }

    private fun personalModel(dictId: String): PersonalLanguageModel =
        cachedPersonalModels.getOrPut(dictId) { PersonalLanguageModel(loadPersonalLanguage(dictId)) }

    private fun clearSpellHint(recordRejection: Boolean) {
        val fix = pendingSpellFix ?: return
        val priorContext = pendingSpellFixPrevious
        pendingSpellFix = null
        pendingSpellFixPrevious = null
        if (!recordRejection) return
        val ed = editor
        if (ed?.isPasswordField() == true) return
        val dictId = layoutLanguage().dictionaryId ?: return
        val model = personalModel(dictId)
        val count = model.recordRejectedHint(fix.original, fix.suggestion, timeMs())
        var changed = count > 0
        if (count >= PersonalLanguageModel.HINT_REJECTION_LIMIT) {
            val clean = fix.original.trim()
            if (isLearnableWord(clean)) {
                if (!priorContext.isNullOrBlank() && model.recordBigram(priorContext, clean, timeMs())) changed = true
                if (data.dictionary(dictId)?.contains(clean) != true && model.recordWord(clean, timeMs())) changed = true
            }
        }
        if (changed) onPersonalLanguageChanged(dictId, model)
    }

    private fun learnCommittedWord(word: String) {
        val settings = readSettings()
        val dictId = layoutLanguage().dictionaryId ?: return
        val ed = editor
        if (!settings.suggestionsEnabled || ed?.isPasswordField() == true) return
        val clean = word.trim()
        if (!isWordToken(clean)) return
        val model = personalModel(dictId)
        var changed = false
        val prev = previousWord
        if (!prev.isNullOrBlank() && model.recordBigram(prev, clean, timeMs())) changed = true
        if (isLearnableWord(clean) && data.dictionary(dictId)?.contains(clean) != true && model.recordWord(clean, timeMs())) {
            changed = true
        }
        if (changed) onPersonalLanguageChanged(dictId, model)
    }

    private fun isWordToken(clean: String): Boolean =
        clean.isNotEmpty() && clean.all { isWordChar(it.toString(), continuation = true) }

    private fun isLearnableWord(clean: String): Boolean =
        clean.length >= MIN_LEARN_WORD_LENGTH && isWordToken(clean)

    private fun splitWordTokens(text: String): List<String> {
        val out = ArrayList<String>()
        val sb = StringBuilder()
        fun flush() {
            if (sb.isNotEmpty()) {
                out.add(sb.toString())
                sb.setLength(0)
            }
        }
        for (ch in text) {
            val type = Character.getType(ch)
            val wordChar = Character.isLetter(ch) ||
                type == Character.NON_SPACING_MARK.toInt() ||
                type == Character.COMBINING_SPACING_MARK.toInt() ||
                ch == '\'' || ch == '’' || ch == '\u200C'
            if (wordChar) sb.append(ch) else flush()
        }
        flush()
        return out
    }

    private fun consumeShiftAfterCharacter() {
        if (shift == ShiftMode.SHIFTED) shift = ShiftMode.OFF
    }

    private fun applyCase(text: String): String {
        val upper = layout.hasCase && !secondaryPage && (shift == ShiftMode.SHIFTED || shift == ShiftMode.CAPS_LOCK)
        if (!upper) return text
        // Turkish/Azerbaijani dotted/dotless i.
        if (languageCode == "tr" || languageCode == "az") {
            val locale = Locale.forLanguageTag("tr")
            return text.uppercase(locale)
        }
        return text.uppercase(Locale.ROOT)
    }

    private fun localizeCjkPunctuation(text: String): String = when (layout.composition) {
        CompositionMode.CHINESE -> when (text) {
            "." -> "。"; "," -> "，"; "?" -> "？"; "!" -> "！"; ":" -> "："; ";" -> "；"
            else -> text
        }
        CompositionMode.JAPANESE -> when (text) {
            "." -> "。"; "," -> "、"; "?" -> "？"; "!" -> "！"
            else -> text
        }
        else -> text
    }

    private fun isWordChar(text: String, continuation: Boolean): Boolean {
        if (text.length != 1) return text.all { isWordChar(it.toString(), continuation) }
        val ch = text[0]
        if (Character.isLetter(ch) || Character.getType(ch).let { it == Character.NON_SPACING_MARK.toInt() || it == Character.COMBINING_SPACING_MARK.toInt() }) return true
        if (ch == '\u200C' || ch == '\u200D') return true
        if (continuation && (ch == '\'' || ch == '’' || ch == '-')) return true
        return false
    }

    private fun isSentenceEnd(text: String): Boolean = text in setOf(".", "!", "?", "؟", "।", "।")

    private fun buildState(): KeyboardUiState = KeyboardUiState(
        languageCode = languageCode,
        languageLabel = languageLabelFor(languageCode),
        layout = layout,
        panel = panel,
        symbolsPage = symbolsPage,
        shift = shift,
        secondaryPage = secondaryPage,
        suggestions = suggestions,
        candidates = when (layout.composition) {
            CompositionMode.JAPANESE -> japaneseCandidates
            CompositionMode.CHINESE -> pinyinCandidates
            else -> emptyList()
        },
        composing = when (layout.composition) {
            CompositionMode.HANGUL -> HangulComposer.compose(hangulBuffer)
            CompositionMode.JAPANESE -> RomajiKana.convert(rawRomaji, languageCode == "ja-Kana").let { it.kana + it.pending }
            CompositionMode.CHINESE -> pinyinRaw
            CompositionMode.NONE -> currentWord
        },
        emojiCategory = emojiCategory,
        emojiQuery = emojiQuery,
        emojiResults = emojiResults,
        emojiRecents = emojiRecents,
        enterAction = enterAction,
        uppercase = layout.hasCase && !secondaryPage && (shift == ShiftMode.SHIFTED || shift == ShiftMode.CAPS_LOCK),
        passwordField = editor?.isPasswordField() == true,
        spellHint = pendingSpellFix,
    )

    private fun publish() {
        _state.value = buildState()
    }

    companion object {
        const val CATEGORY_RECENT = "recent"
        private const val MAX_RECENTS = 30
        private const val MIN_LEARN_WORD_LENGTH = 2
        private const val DOUBLE_TAP_MS = 400L
        private const val DOUBLE_SPACE_MS = 700L
        private val HANGUL_JAMO: Set<Char> = (
            "ㄱㄲㄴㄷㄸㄹㅁㅂㅃㅅㅆㅇㅈㅉㅊㅋㅌㅍㅎ" +
                "ㅏㅐㅑㅒㅓㅔㅕㅖㅗㅘㅙㅚㅛㅜㅝㅞㅟㅠㅡㅢㅣ" +
                "ㄳㄵㄶㄺㄻㄼㄽㄾㄿㅀㅄ"
            ).toSet()

        /** Number of UTF-16 code units in the last grapheme cluster of [text]. */
        fun backwardGraphemeLength(text: String): Int {
            if (text.isEmpty()) return 1
            return try {
                val it = BreakIterator.getCharacterInstance()
                it.setText(text)
                val end = it.last()
                val start = it.previous()
                if (end > start) (end - start).coerceAtLeast(1) else 1
            } catch (_: Throwable) {
                val last = text.last()
                if (Character.isLowSurrogate(last) && text.length >= 2 && Character.isHighSurrogate(text[text.length - 2])) 2 else 1
            }
        }

        fun dropLastGrapheme(text: String): String {
            if (text.isEmpty()) return ""
            val n = backwardGraphemeLength(text)
            return text.substring(0, (text.length - n).coerceAtLeast(0))
        }
    }
}
