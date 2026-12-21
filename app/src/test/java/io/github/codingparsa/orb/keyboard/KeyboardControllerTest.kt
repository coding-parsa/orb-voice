package io.github.codingparsa.orb.keyboard

import io.github.codingparsa.orb.data.AppSettings
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class KeyboardControllerTest {
    private val data = KeyboardData { path ->
        File("src/main/assets/$path").takeIf { it.isFile }?.readText(Charsets.UTF_8)
    }
    private val emojiCatalog: EmojiCatalog by lazy {
        EmojiCatalog.parse(File("src/main/assets/keyboard/emoji.json").readText(Charsets.UTF_8))
    }

    private class Harness(
        var settings: AppSettings = AppSettings(),
        activeVoice: String? = "en",
        val editor: FakeKeyboardEditor = FakeKeyboardEditor(),
        available: List<String> = listOf("en", "fa"),
    ) {
        var now: Long = 1_000L
        var savedRecents: List<String> = emptyList()
        var persistedLanguage: String? = null
        var savedUserWords: MutableList<Pair<String, String>> = ArrayList()
        var userWords: Map<String, List<String>> = emptyMap()
    }

    private fun controller(
        h: Harness,
        loadRecents: () -> List<String> = { emptyList() },
    ): KeyboardController {
        val c = KeyboardController(
            data = data,
            emojiCatalog = emojiCatalog,
            readSettings = { h.settings },
            availableLanguages = { listOf("en", "fa") },
            onKeyboardLanguageSelected = { h.persistedLanguage = it },
            loadRecents = loadRecents,
            saveRecents = { h.savedRecents = it },
            loadUserWords = { dictId -> h.userWords[dictId].orEmpty() },
            saveUserWord = { dictId, word -> h.savedUserWords.add(dictId to word) },
            timeMs = { h.now },
        )
        c.sync("en")
        c.onEditorAttached(h.editor)
        return c
    }

    private fun type(c: KeyboardController, text: String) {
        for (ch in text) c.onCharInput(ch.toString())
    }

    @Test
    fun englishTypingUsesComposingAndAutocorrectsOnSpace() {
        val h = Harness(settings = AppSettings(autocorrectEnabled = true))
        val c = controller(h)
        type(c, "teh")
        assertEquals("teh", h.editor.composingValue())
        assertTrue("expected suggestions, got ${c.state.value.suggestions}", c.state.value.suggestions.isNotEmpty())
        c.onSpace()
        assertEquals("the ", h.editor.text.toString())
        assertFalse(h.editor.composingActive)
        assertEquals(emptyList<String>(), c.state.value.suggestions)
    }

    @Test
    fun autocorrectCanBeDisabledAndLeavesTypedWord() {
        val h = Harness(settings = AppSettings(autocorrectEnabled = false))
        val c = controller(h)
        type(c, "teh")
        c.onSpace()
        assertEquals("teh ", h.editor.text.toString())
    }

    @Test
    fun shiftCapitalizesNextLetterAndAutoCapsFromField() {
        val h = Harness()
        h.editor.capital = true
        val c = controller(h)
        assertEquals(ShiftMode.SHIFTED, c.state.value.shift)
        c.onCharInput("h")
        c.onCharInput("i")
        assertEquals("Hi", h.editor.composingValue())
        assertEquals(ShiftMode.OFF, c.state.value.shift)
        c.onSpace()
        assertEquals("Hi ", h.editor.text.toString())

        // Shift + punctuation capitalizes punctuation-independent; shift resets after char.
        c.onCharInput("!")
        assertEquals("Hi !", h.editor.text.toString())
    }

    @Test
    fun doubleTapShiftLocksCapsAndTapReleases() {
        val h = Harness()
        val c = controller(h)
        h.now = 1000L
        c.onShift()
        assertEquals(ShiftMode.SHIFTED, c.state.value.shift)
        h.now = 1200L
        c.onShift()
        assertEquals(ShiftMode.CAPS_LOCK, c.state.value.shift)
        type(c, "ab")
        assertEquals("AB", h.editor.composingValue())
        assertEquals(ShiftMode.CAPS_LOCK, c.state.value.shift)
        c.onShift()
        assertEquals(ShiftMode.OFF, c.state.value.shift)
    }

    @Test
    fun punctuationCommitsCurrentWordWithoutSpace() {
        val h = Harness()
        val c = controller(h)
        type(c, "hello")
        c.onCharInput("!")
        assertEquals("hello!", h.editor.text.toString())
        assertFalse(h.editor.composingActive)
    }

    @Test
    fun backspaceDeletesGraphemesAndComposingCharacters() {
        val h = Harness(editor = FakeKeyboardEditor(initialText = "a😀b"))
        val c = controller(h)
        c.onBackspace()
        assertEquals("a😀", h.editor.text.toString())
        c.onBackspace()
        assertEquals("a", h.editor.text.toString())
        c.onBackspace()
        assertEquals("", h.editor.text.toString())

        type(c, "ab")
        c.onBackspace()
        assertEquals("a", h.editor.composingValue())
        c.onBackspace()
        assertFalse(h.editor.composingActive)
    }

    @Test
    fun doubleSpaceInsertsPeriod() {
        val h = Harness()
        val c = controller(h)
        type(c, "hi")
        h.now = 5000L
        c.onSpace()
        assertEquals("hi ", h.editor.text.toString())
        h.now = 5200L
        c.onSpace()
        assertEquals("hi. ", h.editor.text.toString())
    }

    @Test
    fun enterPerformsEditorActionAndCommitsWord() {
        val h = Harness(editor = FakeKeyboardEditor(enterAction = EnterAction.SEARCH))
        val c = controller(h)
        assertEquals(EnterAction.SEARCH, c.state.value.enterAction)
        type(c, "hello")
        c.onEnter()
        assertEquals("hello", h.editor.text.toString())
        assertEquals(listOf(EnterAction.SEARCH), h.editor.performedEnters)

        h.editor.enterAction = EnterAction.NEWLINE
        val c2 = controller(h)
        assertEquals(EnterAction.NEWLINE, c2.state.value.enterAction)
        type(c2, "line")
        c2.onEnter()
        assertTrue(h.editor.text.toString().endsWith("line\n"))
    }

    @Test
    fun symbolsPanelSwitchesAndPunctuationStaysOutOfWord() {
        val h = Harness()
        val c = controller(h)
        type(c, "hi")
        c.onKey(KeyboardLayouts.latin.bottomRow.first { it.action == KeyAction.Symbols })
        assertEquals(KeyboardPanel.SYMBOLS, c.state.value.panel)
        c.onKey(KeyboardLayouts.symbolsRows.flatten().first { (it.action as? KeyAction.Char)?.text == "!" })
        assertEquals("hi!", h.editor.text.toString())
        c.onKey(KeyboardLayouts.symbolsBottomRow.first { it.action == KeyAction.Letters })
        assertEquals(KeyboardPanel.KEYS, c.state.value.panel)
    }

    @Test
    fun emojiSearchInsertRecentsAndPasswordPrivacy() {
        val h = Harness()
        val c = controller(h)
        c.onKey(KeyboardLayouts.latin.bottomRow.first { it.action == KeyAction.Emoji })
        assertEquals(KeyboardPanel.EMOJI, c.state.value.panel)
        c.onEmojiQueryChanged("خنده")
        assertTrue(c.state.value.emojiResults.any { it.emoji == "😀" })
        c.onEmojiSelected("😀")
        assertEquals("😀", h.editor.text.toString())
        assertEquals(listOf("😀"), h.savedRecents)
        c.onEmojiQueryChanged("")
        c.onEmojiCategorySelected(KeyboardController.CATEGORY_RECENT)
        assertTrue(c.state.value.emojiResults.any { it.emoji == "😀" })
        c.onEmojiQueryChanged("definitely-not-an-emoji")
        assertEquals(emptyList<Emoji>(), c.state.value.emojiResults)

        // Password fields never record emoji recents.
        val ph = Harness(editor = FakeKeyboardEditor(password = true))
        val pc = controller(ph)
        pc.onEmojiSelected("👍")
        assertEquals("👍", ph.editor.text.toString())
        assertEquals(emptyList<String>(), ph.savedRecents)
    }

    @Test
    fun passwordFieldDisablesSuggestionsAndAutocorrect() {
        val h = Harness(editor = FakeKeyboardEditor(password = true))
        val c = controller(h)
        type(c, "teh")
        assertTrue(c.state.value.passwordField)
        assertEquals(emptyList<String>(), c.state.value.suggestions)
        c.onSpace()
        assertEquals("teh ", h.editor.text.toString())
    }

    @Test
    fun clipboardAndCursorDelegateToEditor() {
        val h = Harness(editor = FakeKeyboardEditor(initialText = "abc", clipboard = "!?"))
        val c = controller(h)
        c.onMoveCursor(-1)
        assertEquals(listOf(-1), h.editor.cursorMoves)
        c.onClipboardAction(ClipboardAction.PASTE)
        assertEquals("ab!?c", h.editor.text.toString())
        c.onClipboardAction(ClipboardAction.COPY)
        assertEquals("ab!?c", h.editor.clipboard)
        c.onClipboardAction(ClipboardAction.SELECT_ALL)
        assertEquals(listOf(ClipboardAction.PASTE, ClipboardAction.COPY, ClipboardAction.SELECT_ALL), h.editor.clipboardActions)
    }

    @Test
    fun swipeDecodedInsertsWordWithTrailingSpace() {
        val h = Harness()
        val c = controller(h)
        c.onSwipeDecoded("world")
        assertEquals("world ", h.editor.text.toString())
        c.onSwipeDecoded("")
        assertEquals("world ", h.editor.text.toString())
    }

    @Test
    fun backClosesPanelsShiftThenFallsThrough() {
        val h = Harness()
        val c = controller(h)
        assertFalse(c.onBack())
        c.onShift()
        assertFalse(c.onBack())
        assertEquals(ShiftMode.OFF, c.state.value.shift)
        c.onKey(KeyboardLayouts.latin.bottomRow.first { it.action == KeyAction.Emoji })
        assertTrue(c.onBack())
        assertEquals(KeyboardPanel.KEYS, c.state.value.panel)
        assertFalse(c.onBack())
    }

    @Test
    fun hangulCompositionTypingBackspaceAndCommit() {
        val h = Harness()
        val c = controller(h)
        c.onLanguageSelected("ko")
        assertEquals("hangul", c.state.value.layout.id)
        c.onCharInput("ㄱ")
        c.onCharInput("ㅏ")
        assertEquals("가", c.state.value.composing)
        assertEquals("가", h.editor.composingValue())
        c.onBackspace()
        assertEquals("ㄱ", c.state.value.composing)
        c.onCharInput("ㅏ")
        c.onSpace()
        assertEquals("가 ", h.editor.text.toString())
        assertEquals("", c.state.value.composing)
    }

    @Test
    fun japaneseRomajiCompositionAndCandidateSelection() {
        val h = Harness()
        val c = controller(h)
        c.onLanguageSelected("ja")
        type(c, "nihon")
        assertEquals("にほん", c.state.value.composing)
        assertTrue("expected Japanese candidates, got ${c.state.value.candidates}", c.state.value.candidates.any { it == "日本" })
        c.onCandidateSelected(c.state.value.candidates.indexOf("日本"))
        assertEquals("日本", h.editor.text.toString())
        assertEquals("", c.state.value.composing)
        assertEquals(emptyList<String>(), c.state.value.candidates)
    }

    @Test
    fun chinesePinyinCompositionTracksCandidatesAndCommits() {
        val h = Harness()
        val c = controller(h)
        c.onLanguageSelected("zh-Hans")
        type(c, "nihao")
        assertEquals("nihao", c.state.value.composing)
        assertTrue(c.state.value.candidates.contains("你好"))
        c.onCandidateSelected(c.state.value.candidates.indexOf("你好"))
        assertEquals("你好", h.editor.text.toString())
        assertEquals("", c.state.value.composing)

        // Space with pending pinyin selects the first candidate; backspace edits pinyin.
        type(c, "ni")
        c.onBackspace()
        assertEquals("n", c.state.value.composing)
        c.onCharInput("i")
        c.onSpace()
        assertTrue(h.editor.text.toString().startsWith("你好"))
        assertFalse(h.editor.text.toString().endsWith("ni"))
    }

    @Test
    fun languageCyclingAndExplicitSelectionChangeLayout() {
        val h = Harness()
        val c = controller(h)
        assertEquals("latin", c.state.value.layout.id)
        c.onLanguageCycle()
        assertEquals("arabic", c.state.value.layout.id)
        assertTrue(c.state.value.isRtl)
        assertEquals("fa", h.persistedLanguage)
        c.onLanguageCycle()
        assertEquals("latin", c.state.value.layout.id)
        c.onLanguageSelected("fa")
        assertEquals("arabic", c.state.value.layout.id)
        c.onExplicitLanguage("en")
        assertEquals("latin", c.state.value.layout.id)
    }

    @Test
    fun voiceModeSyncFollowsKeyboardWhileSeparateKeepsTypingLanguage() {
        val h = Harness(settings = AppSettings(keyboardVoiceMode = io.github.codingparsa.orb.data.KeyboardVoiceMode.SYNC))
        val c = controller(h)
        c.sync("fa")
        assertEquals("fa", c.state.value.languageCode)
        assertEquals("arabic", c.state.value.layout.id)
        c.sync("en")
        assertEquals("en", c.state.value.languageCode)
        assertEquals("latin", c.state.value.layout.id)

        // Separate mode allows a manual typing language while voice stays on another language.
        h.settings = h.settings.copy(
            keyboardVoiceMode = io.github.codingparsa.orb.data.KeyboardVoiceMode.SEPARATE,
            keyboardLanguage = "en",
        )
        c.sync("fa")
        assertEquals("en", c.state.value.languageCode)
        assertEquals("latin", c.state.value.layout.id)
    }

    @Test
    fun syncFollowsActiveVoiceLanguageWhenNoManualOverride() {
        val h = Harness()
        val c = controller(h)
        c.sync("fa")
        assertEquals("fa", c.state.value.languageCode)
        assertEquals("arabic", c.state.value.layout.id)
        // In Separate mode a manual keyboard language overrides the active voice language.
        h.settings = h.settings.copy(
            keyboardVoiceMode = io.github.codingparsa.orb.data.KeyboardVoiceMode.SEPARATE,
            keyboardLanguage = "en",
        )
        c.sync("fa")
        assertEquals("en", c.state.value.languageCode)
    }

    @Test
    fun longPressPopupTextInsertsAlternateCharacter() {
        val h = Harness()
        val c = controller(h)
        type(c, "caf")
        c.onCharInput("é")
        assertEquals("café", h.editor.composingValue())
        c.onSpace()
        assertEquals("café ", h.editor.text.toString())
    }

    @Test
    fun commitPendingForDictationCommitsKeyboardWordWithoutSpace() {
        val h = Harness()
        val c = controller(h)
        type(c, "hi")
        assertEquals("hi", h.editor.composingValue())
        c.commitPendingForDictation()
        assertEquals("hi", h.editor.text.toString())
        assertFalse(h.editor.composingActive)
        assertEquals("", c.state.value.composing)
        // No-op when there is nothing pending.
        c.commitPendingForDictation()
        assertEquals("hi", h.editor.text.toString())
    }

    @Test
    fun defaultSettingsNeverRewriteWordsAndOfferNonDestructiveHint() {
        val h = Harness()
        val c = controller(h)
        type(c, "teh")
        c.onSpace()
        assertEquals("teh ", h.editor.text.toString())
        val hint = c.state.value.spellHint
        assertEquals("teh", hint?.original)
        assertEquals("the", hint?.suggestion)
        assertTrue(c.state.value.suggestions.isEmpty())
        c.applySpellFix()
        assertEquals("the ", h.editor.text.toString())
        assertEquals(null, c.state.value.spellHint)

        // Known words never get a hint; a new word clears the hint.
        type(c, "world")
        c.onSpace()
        assertEquals(null, c.state.value.spellHint)
        type(c, "wrold")
        c.onSpace()
        assertEquals("world", c.state.value.spellHint?.suggestion)
        c.onCharInput("a")
        assertEquals(null, c.state.value.spellHint)
    }

    @Test
    fun spellFixRefusesToTouchTextWhenCursorMoved() {
        val h = Harness()
        val c = controller(h)
        type(c, "teh")
        c.onSpace()
        assertTrue(c.state.value.spellHint != null)
        h.editor.cursor = 0
        c.applySpellFix()
        assertEquals("teh ", h.editor.text.toString())
        assertEquals(null, c.state.value.spellHint)
    }

    @Test
    fun learnsColloquialWordsFromVoiceTextAndSuggestionsUseThem() {
        val h = Harness()
        val c = controller(h)
        c.learnFromText("hello zxqvoice good", "en")
        assertTrue(h.savedUserWords.any { it.first == "en" && it.second == "zxqvoice" })
        // Common bundled dictionary words are not stored in the small personal list.
        assertFalse(h.savedUserWords.any { it.second == "hello" })
        type(c, "zxq")
        assertTrue(c.state.value.suggestions.any { it == "zxqvoice" })
        // Password fields never learn speech text.
        val ph = Harness(editor = FakeKeyboardEditor(password = true))
        val pc = controller(ph)
        pc.learnFromText("zxqsecret", "en")
        assertTrue(ph.savedUserWords.isEmpty())
    }

    @Test
    fun userWordsAreSuggestedLearnedAndNotSavedForPasswords() {
        val h = Harness()
        h.userWords = mapOf("en" to listOf("orbtyping"))
        val c = controller(h)
        type(c, "orb")
        assertTrue("expected learned word in ${c.state.value.suggestions}", c.state.value.suggestions.contains("orbtyping"))
        c.onSuggestionSelected("orbtyping")
        assertEquals("orbtyping ", h.editor.text.toString())
        // Already persisted words are not written again.
        assertFalse(h.savedUserWords.contains("en" to "orbtyping"))

        // Typing + accepting a new word learns it via space.
        type(c, "zxqword")
        c.onSpace()
        assertEquals("orbtyping zxqword ", h.editor.text.toString())
        assertTrue(h.savedUserWords.contains("en" to "zxqword"))

        // Password fields never persist learned words.
        val ph = Harness(editor = FakeKeyboardEditor(password = true))
        val pc = controller(ph)
        type(pc, "privword")
        pc.onSpace()
        assertEquals(emptyList<Pair<String, String>>(), ph.savedUserWords)
    }

    @Test
    fun rtlLayoutAndSuggestionStateRemainUsable() {
        val h = Harness()
        val c = controller(h)
        c.onLanguageSelected("fa")
        type(c, "سلام")
        assertTrue(c.state.value.isRtl)
        assertNotNull(c.state.value.layout)
        c.onSpace()
        assertEquals("سلام ", h.editor.text.toString())
    }
}
