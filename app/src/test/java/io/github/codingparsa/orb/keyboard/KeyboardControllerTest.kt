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
        val personalModels: MutableMap<String, PersonalLanguageSnapshot> = HashMap()
        val savedModels: MutableMap<String, PersonalLanguageSnapshot> = HashMap()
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
            loadPersonalLanguage = { dictId -> h.personalModels[dictId] ?: PersonalLanguageSnapshot() },
            onPersonalLanguageChanged = { dictId, model ->
                val snapshot = model.snapshot()
                h.savedModels[dictId] = snapshot
                h.personalModels[dictId] = snapshot
            },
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
    fun englishTypingUsesComposingAndNeverAutoReplacesEvenIfLegacySettingIsTrue() {
        val h = Harness(settings = AppSettings(autocorrectEnabled = true, suggestionsEnabled = true))
        val c = controller(h)
        type(c, "teh")
        assertEquals("teh", h.editor.composingValue())
        assertTrue("expected suggestions, got ${c.state.value.suggestions}", c.state.value.suggestions.isNotEmpty())
        c.onSpace()
        // Even with a legacy autocorrect=true pref, words are never rewritten automatically.
        assertEquals("teh ", h.editor.text.toString())
        assertFalse(h.editor.composingActive)
        assertEquals(emptyList<String>(), c.state.value.suggestions)
        assertEquals("the", c.state.value.spellHint?.suggestion)
    }

    @Test
    fun autocorrectDefaultsOffAndLeavesTypedWordWithoutHint() {
        val h = Harness(settings = AppSettings(autocorrectEnabled = false))
        val c = controller(h)
        type(c, "teh")
        c.onSpace()
        assertEquals("teh ", h.editor.text.toString())
        assertEquals(null, c.state.value.spellHint)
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
    fun detachingEditorResetsStaleEnterAction() {
        val h = Harness(editor = FakeKeyboardEditor(enterAction = EnterAction.SEARCH))
        val c = controller(h)
        assertEquals(EnterAction.SEARCH, c.state.value.enterAction)
        c.onEditorDetached()
        assertEquals(EnterAction.NEWLINE, c.state.value.enterAction)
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
        c.onKey(KeyboardLayouts.symbolsRows(0).flatten().first { (it.action as? KeyAction.Char)?.text == "!" })
        assertEquals("hi!", h.editor.text.toString())
        // Row-3 toggle switches symbols <-> extra symbols; bottom 1234/!?# switches to numeric page.
        assertEquals(0, c.state.value.symbolsPage)
        c.onKey(KeyboardLayouts.symbolsRows(0).flatten().first { it.action == KeyAction.SymbolsPage })
        assertEquals(1, c.state.value.symbolsPage)
        c.onKey(KeyboardLayouts.symbolsRows(1).flatten().first { (it.action as? KeyAction.Char)?.text == "€" })
        assertEquals("hi!€", h.editor.text.toString())
        c.onKey(KeyboardLayouts.symbolsRows(1).flatten().first { it.action == KeyAction.SymbolsPage })
        assertEquals(0, c.state.value.symbolsPage)
        c.onKey(KeyboardLayouts.symbolsBottomRow(0).first { it.action == KeyAction.NumberPad })
        assertEquals(2, c.state.value.symbolsPage)
        c.onKey(KeyboardLayouts.symbolsBottomRow(2).first { it.action == KeyAction.NumberPad })
        assertEquals(0, c.state.value.symbolsPage)
        c.onKey(KeyboardLayouts.symbolsBottomRow(0).first { it.action == KeyAction.Letters })
        assertEquals(KeyboardPanel.KEYS, c.state.value.panel)
    }

    @Test
    fun spaceInSymbolsInsertsSpaceThenReturnsToLettersAndAutoCapitalizes() {
        val h = Harness()
        val c = controller(h)
        type(c, "hi")
        c.onKey(KeyboardLayouts.latin.bottomRow.first { it.action == KeyAction.Symbols })
        assertEquals(KeyboardPanel.SYMBOLS, c.state.value.panel)
        val question = KeyboardLayouts.symbolsRows(0, "en").flatten()
            .first { (it.action as? KeyAction.Char)?.text == "?" }
        c.onKey(question)
        assertEquals("hi?", h.editor.text.toString())
        assertEquals(ShiftMode.SHIFTED, c.state.value.shift)
        c.onSpace()
        assertEquals("hi? ", h.editor.text.toString())
        assertEquals(KeyboardPanel.KEYS, c.state.value.panel)
        assertEquals(0, c.state.value.symbolsPage)
        // Next sentence starts capitalized after the symbol + space flow.
        c.onCharInput("n")
        assertEquals("hi? N", h.editor.text.toString())
        assertEquals(ShiftMode.OFF, c.state.value.shift)
    }

    @Test
    fun enterInSymbolsPerformsActionAndReturnsToLetters() {
        val h = Harness(editor = FakeKeyboardEditor(enterAction = EnterAction.SEARCH))
        val c = controller(h)
        c.onKey(KeyboardLayouts.latin.bottomRow.first { it.action == KeyAction.Symbols })
        c.onKey(KeyboardLayouts.symbolsRows(0).flatten().first { it.action == KeyAction.SymbolsPage })
        assertEquals(1, c.state.value.symbolsPage)
        c.onKey(KeyboardLayouts.symbolsBottomRow(1).first { it.action == KeyAction.Enter })
        assertEquals(listOf(EnterAction.SEARCH), h.editor.performedEnters)
        assertEquals(KeyboardPanel.KEYS, c.state.value.panel)
        assertEquals(0, c.state.value.symbolsPage)
    }

    @Test
    fun doubleSpacePeriodAutoCapitalizesNextSentence() {
        val h = Harness()
        val c = controller(h)
        type(c, "hi")
        h.now = 5000L
        c.onSpace()
        h.now = 5200L
        c.onSpace()
        assertEquals("hi. ", h.editor.text.toString())
        assertEquals(ShiftMode.SHIFTED, c.state.value.shift)
        c.onCharInput("t")
        assertEquals("hi. T", h.editor.text.toString())
        assertEquals(ShiftMode.OFF, c.state.value.shift)
    }

    @Test
    fun persianDigitSymbolsCommitPersianDigits() {
        val h = Harness(settings = AppSettings(keyboardLanguage = "fa", persianDigits = true))
        val c = controller(h)
        c.sync(null)
        c.onKey(KeyboardLayouts.languageFor("fa")?.let { KeyboardLayouts.layoutFor("fa").bottomRow.first { it.action == KeyAction.Symbols } }!!)
        assertEquals(KeyboardPanel.SYMBOLS, c.state.value.panel)
        val seven = KeyboardLayouts.symbolsRows(0, "fa", true).flatten()
            .first { (it.action as? KeyAction.Char)?.text == "۷" }
        c.onKey(seven)
        assertEquals("۷", h.editor.text.toString())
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
    fun defaultSettingsNeverRewriteWordsAndHaveNoHint() {
        val h = Harness()
        val c = controller(h)
        type(c, "teh")
        c.onSpace()
        assertEquals("teh ", h.editor.text.toString())
        assertEquals(null, c.state.value.spellHint)
    }

    @Test
    fun optionalAutocorrectOffersOnlyTappableNonDestructiveHint() {
        val h = Harness(settings = AppSettings(autocorrectEnabled = true))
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
        val h = Harness(settings = AppSettings(autocorrectEnabled = true))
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
        val h = Harness(settings = AppSettings(suggestionsEnabled = true))
        val c = controller(h)
        c.learnFromText("hello zxqvoice good", "en")
        val saved = h.savedModels["en"]
        assertNotNull(saved)
        assertTrue(saved!!.words.any { it.text == "zxqvoice" })
        // Common bundled dictionary words only feed bigram context, not the word list.
        assertFalse(saved.words.any { it.text == "hello" })
        assertTrue(saved.bigrams.any { it.previous == "hello" && it.next == "zxqvoice" })
        assertTrue(saved.bigrams.any { it.previous == "zxqvoice" && it.next == "good" })
        type(c, "zxq")
        assertTrue(c.state.value.suggestions.any { it == "zxqvoice" })

        // 250 unique personal words are kept (far beyond the old 200-word cap).
        val many = (0 until 250).joinToString(" ") {
            "voiceword" + ('a' + (it / 26)) + ('a' + (it % 26))
        }
        c.learnFromText(many, "en")
        val big = h.savedModels["en"]!!
        assertTrue("expected >200 personal words, got ${big.words.size}", big.words.size > 200)
        assertTrue(big.words.size >= 250)

        // Password fields never learn speech text.
        val ph = Harness(editor = FakeKeyboardEditor(password = true))
        val pc = controller(ph)
        pc.learnFromText("zxqsecret", "en")
        assertTrue(ph.savedModels.isEmpty())
    }

    @Test
    fun personalBigramContextRanksSuggestionsAndSuppressesKnownCollocationHint() {
        val h = Harness(settings = AppSettings(autocorrectEnabled = true, suggestionsEnabled = true))
        h.personalModels["en"] = PersonalLanguageSnapshot(
            bigrams = listOf(PersonalBigram("it", "teh", 1)),
        )
        val c = controller(h)
        c.learnFromText("zxfoo zxbar", "en")
        // Typing "zx" without context can list both; after "zxfoo", the observed personal bigram
        // zxfoo -> zxbar should place zxbar first.
        type(c, "zxfoo")
        c.onSpace()
        assertEquals("zxfoo ", h.editor.text.toString())
        type(c, "zx")
        val suggestions = c.state.value.suggestions
        assertTrue("expected suggestions, got $suggestions", suggestions.size >= 2)
        assertEquals("zxbar", suggestions.first())

        // Bigram context suppresses a hint for a word the user has already written after "it".
        h.editor.setText("")
        h.personalModels["en"] = h.savedModels["en"] ?: h.personalModels["en"]!!
        c.onEditorDetached()
        // Use a fresh controller with the same persisted state plus the known collocation.
        h.personalModels["en"] = h.personalModels["en"]!!.let { snap ->
            snap.copy(bigrams = (snap.bigrams + PersonalBigram("it", "teh", 1)).distinctBy { it.previous to it.next })
        }
        val c2 = controller(h)
        type(c2, "it")
        c2.onSpace()
        type(c2, "teh")
        c2.onSpace()
        assertEquals(null, c2.state.value.spellHint)
    }

    @Test
    fun userWordsAreSuggestedLearnedAndNotSavedForPasswords() {
        val h = Harness(settings = AppSettings(suggestionsEnabled = true))
        h.personalModels["en"] = PersonalLanguageSnapshot(words = listOf(PersonalWord("orbtyping", 1, 1L)))
        val c = controller(h)
        type(c, "orb")
        assertTrue("expected learned word in ${c.state.value.suggestions}", c.state.value.suggestions.contains("orbtyping"))
        c.onSuggestionSelected("orbtyping")
        assertEquals("orbtyping ", h.editor.text.toString())
        // Selecting an existing word records its frequency/bigram, not a duplicate entry.
        assertEquals(2, h.savedModels["en"]!!.words.single().count)
        assertEquals(1, h.savedModels["en"]!!.words.size)

        // Typing + accepting a new word learns it via space.
        type(c, "zxqword")
        c.onSpace()
        assertEquals("orbtyping zxqword ", h.editor.text.toString())
        assertTrue(h.savedModels["en"]!!.words.any { it.text == "zxqword" })
        assertTrue(h.savedModels["en"]!!.bigrams.any { it.previous == "orbtyping" && it.next == "zxqword" })

        // Password fields never persist learned words.
        val ph = Harness(editor = FakeKeyboardEditor(password = true))
        val pc = controller(ph)
        type(pc, "privword")
        pc.onSpace()
        assertTrue(ph.savedModels.isEmpty())
    }

    @Test
    fun pendingSpellHintDoesNotLearnTypoUntilIgnoredTwiceOrAccepted() {
        val h = Harness(settings = AppSettings(autocorrectEnabled = true))
        val c = controller(h)
        type(c, "teh")
        c.onSpace()
        assertEquals("teh", c.state.value.spellHint?.original)
        // The first hint is shown but the typo is not persisted as a personal word yet.
        assertTrue(h.savedModels.isEmpty() || h.savedModels["en"]!!.words.none { it.text == "teh" })

        // Ignoring once clears the hint and records one rejection.
        c.onCharInput("x")
        assertEquals(null, c.state.value.spellHint)
        assertTrue(h.savedModels["en"]!!.words.none { it.text == "teh" })
        c.onBackspace()

        type(c, "teh")
        c.onSpace()
        assertEquals("teh", c.state.value.spellHint?.original)
        // Ignoring the same hint a second time suppresses it and learns the word as intentional.
        c.onCharInput("y")
        val afterIgnore = h.savedModels["en"]!!
        assertTrue(afterIgnore.words.any { it.text == "teh" })
        assertTrue(afterIgnore.rejectedHints.any { it.original == "teh" && it.suggestion == "the" && it.count >= 2 })
        c.onBackspace()

        type(c, "teh")
        c.onSpace()
        assertEquals(null, c.state.value.spellHint)

        // Accepting a hint on a fresh word clears any rejection and updates context to the fix.
        val h2 = Harness(settings = AppSettings(autocorrectEnabled = true))
        val c2 = controller(h2)
        type(c2, "teh")
        c2.onSpace()
        c2.applySpellFix()
        assertEquals("the ", h2.editor.text.toString())
        assertEquals(null, c2.state.value.spellHint)
        type(c2, "wrold")
        c2.onSpace()
        assertEquals("world", c2.state.value.spellHint?.suggestion)
    }

    @Test
    fun contextResetsOnEditorAttachLanguageSwitchAndEnter() {
        val h = Harness(settings = AppSettings(suggestionsEnabled = true))
        h.personalModels["en"] = PersonalLanguageSnapshot(
            words = listOf(PersonalWord("zxbar", 1, 1L), PersonalWord("zxfoo", 3, 1L)),
            bigrams = listOf(PersonalBigram("zxfoo", "zxbar", 5)),
        )
        val c = controller(h)
        type(c, "zxfoo")
        c.onSpace()
        type(c, "zx")
        assertEquals("zxbar", c.state.value.suggestions.first())
        c.onEnter()
        h.editor.setText("")
        type(c, "zx")
        assertEquals("zxfoo", c.state.value.suggestions.first())
    }

    @Test
    fun wordSuggestionsAreEmptyByDefaultWhileTyping() {
        val h = Harness()
        val c = controller(h)
        type(c, "teh")
        assertTrue("suggestions must stay off by default, got ${c.state.value.suggestions}", c.state.value.suggestions.isEmpty())
        // Enabling the setting immediately lets suggestions flow again.
        h.settings = AppSettings(suggestionsEnabled = true)
        c.onSpace()
        type(c, "teh")
        assertTrue("expected suggestions after enabling", c.state.value.suggestions.isNotEmpty())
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
