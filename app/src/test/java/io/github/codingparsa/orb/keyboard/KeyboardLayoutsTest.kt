package io.github.codingparsa.orb.keyboard

import io.github.codingparsa.orb.data.Catalog
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class KeyboardLayoutsTest {
    private fun catalogCodes(): Set<String> {
        val catalog = Catalog.parse(File("src/main/assets/catalog.json").readText(Charsets.UTF_8))
        return catalog.languagesByCode.keys
    }

    private fun allChars(layout: KeyboardLayout): Set<Char> {
        val chars = HashSet<Char>()
        fun addRows(rows: List<List<KeySpec>>) {
            for (row in rows) for (key in row) {
                val action = key.action
                if (action is KeyAction.Char) chars.addAll(action.text.toList())
                key.popups.forEach { chords -> chars.addAll(chords.toList()) }
            }
        }
        addRows(layout.primaryRows)
        layout.secondaryRows?.let { addRows(it) }
        return chars
    }

    @Test
    fun everyCatalogLanguageMapsToAnExistingLayout() {
        val codes = catalogCodes()
        val missing = codes.filter { it !in KeyboardLayouts.languages }
        assertEquals("Missing keyboard languages: $missing", emptyList<String>(), missing)
        for (code in codes) {
            val lang = KeyboardLayouts.languageFor(code)
            assertNotNull("No language for $code", lang)
            val layout = KeyboardLayouts.layouts[lang.layoutId]
            assertNotNull("No layout ${lang.layoutId} for $code", layout)
            assertEquals(code, lang.code)
        }
    }

    @Test
    fun everyCatalogLanguageHasAnOfflineDictionary() {
        val missing = ArrayList<String>()
        for (code in catalogCodes()) {
            val dictId = KeyboardLayouts.languageFor(code).dictionaryId
            if (dictId.isNullOrBlank()) {
                missing.add("$code:no-dict")
            } else if (!File("src/main/assets/keyboard/dicts/$dictId.json").isFile) {
                missing.add("$code:$dictId-missing")
            }
        }
        assertEquals("Missing dictionaries for catalog languages: $missing", emptyList<String>(), missing)
    }

    @Test
    fun everyLayoutHasUsableRowsAndModifiers() {
        for ((id, layout) in KeyboardLayouts.layouts) {
            assertTrue("$id has no rows", layout.primaryRows.isNotEmpty())
            val flat = layout.primaryRows.flatten()
            assertTrue("$id has no character keys", flat.any { it.isCharacter })
            assertTrue("$id is missing backspace", flat.any { it.action == KeyAction.Backspace })
            if (layout.hasShift) {
                assertTrue("$id is missing shift", flat.any { it.action == KeyAction.Shift })
            } else {
                assertFalse("$id should not show shift", flat.any { it.action == KeyAction.Shift })
            }
            val bottom = layout.bottomRow.map { it.action }
            assertTrue("$id bottom missing space", KeyAction.Space in bottom)
            assertTrue("$id bottom missing enter", KeyAction.Enter in bottom)
            assertTrue("$id bottom missing emoji", KeyAction.Emoji in bottom)
            assertTrue("$id bottom missing symbols", KeyAction.Symbols in bottom)
            assertTrue("$id bottom missing language", KeyAction.LanguageSwitch in bottom)
        }
    }

    @Test
    fun casesAndSecondaryPagesAreConsistent() {
        for ((id, layout) in KeyboardLayouts.layouts) {
            if (layout.script.hasCase) {
                assertEquals("$id latinate script should use uppercase mapping, not a secondary page", null, layout.secondaryRows)
            }
            if (layout.secondaryRows != null) {
                assertEquals("$id secondary page should keep the same row count", layout.primaryRows.size, layout.secondaryRows.size)
                assertTrue("$id secondary page has no characters", layout.secondaryRows.flatten().any { it.isCharacter })
            }
        }
    }

    @Test
    fun latinPopupsCoverCatalogLatinLanguages() {
        val chars = allChars(KeyboardLayouts.latin)
        for (ch in "abcdefghijklmnopqrstuvwxyz") assertTrue("missing $ch", ch in chars)
        for (ch in "éèêëñçüößğışøæœəłčřžąćęńśźż") assertTrue("missing Latin variant $ch", ch in chars)
        for (ch in "ắằẳẵặấầẩẫậếềểễệốồổỗộớờởỡợứừửữựđ") assertTrue("missing Vietnamese $ch", ch in chars)
    }

    @Test
    fun cyrillicPopupsCoverCatalogCyrillicLanguages() {
        val chars = allChars(KeyboardLayouts.cyrillic)
        for (ch in "абвгдеёжзийклмнопрстуфхцчшщъыьэюя") assertTrue("missing Russian $ch", ch in chars)
        for (ch in "іїєґўәғқңөұүһҗҙҫҷӣӯљњћђџјѓѕќҡ") assertTrue("missing Cyrillic variant $ch", ch in chars)
    }

    @Test
    fun arabicLayoutCoversPersianArabicAndUrduLetters() {
        val chars = allChars(KeyboardLayouts.arabic)
        for (ch in "پچژگکگیآأإؤئةٹڈڑںھےۆ") assertTrue("missing Arabic-script letter $ch", ch in chars)
        assertTrue(arabicOrPersianIsRtl())
    }

    private fun arabicOrPersianIsRtl(): Boolean =
        KeyboardLayouts.arabic.isRtl && KeyboardLayouts.hebrew.isRtl &&
            KeyboardLayouts.languageFor("fa").isRtl && KeyboardLayouts.languageFor("he").isRtl

    @Test
    fun ethiopicAndHangulHaveVariantPopups() {
        val eth = allChars(KeyboardLayouts.ethiopic)
        for (ch in "ሀሁሂሃሄህሆለሉሊ") assertTrue("missing Ethiopic $ch", ch in eth)
        val hangul = allChars(KeyboardLayouts.hangul)
        for (ch in "ㅃㅉㄸㄲㅆ") assertTrue("missing Hangul double $ch", ch in hangul)
        assertEquals(CompositionMode.HANGUL, KeyboardLayouts.languageFor("ko").composition)
    }

    @Test
    fun cjkLanguagesUseCompositionLayouts() {
        assertEquals(CompositionMode.CHINESE, KeyboardLayouts.languageFor("zh-Hans").composition)
        assertEquals(CompositionMode.CHINESE, KeyboardLayouts.languageFor("zh-Hant").composition)
        assertEquals(CompositionMode.JAPANESE, KeyboardLayouts.languageFor("ja").composition)
        assertEquals("chinese", KeyboardLayouts.languageFor("yue").layoutId)
        assertEquals("japanese", KeyboardLayouts.languageFor("ja-Kana").layoutId)
    }

    private fun symbolChars(page: Int, lang: String, localDigits: Boolean = true): List<String> =
        KeyboardLayouts.symbolsRows(page, lang, localDigits)
            .flatten()
            .mapNotNull { (it.action as? KeyAction.Char)?.text }

    @Test
    fun symbolsLayerHasDigitsAndPunctuationAcrossTwoPages() {
        val page0 = symbolChars(0, "en")
        val page1 = symbolChars(1, "en")
        val bottom = KeyboardLayouts.symbolsBottomRow(0, "en")
            .mapNotNull { (it.action as? KeyAction.Char)?.text }
        val all = (page0 + page1 + bottom).toSet()
        for (d in '0'..'9') assertTrue("missing digit $d", d.toString() in all)
        // Every standard ASCII punctuation symbol is reachable on one of the two English symbol pages.
        val asciiPunctuation = "!\"#\$%&'()*+,-./:;<=>?@[\\]^_`{|}~"
        for (p in asciiPunctuation) assertTrue("missing ASCII symbol $p", p.toString() in all)
        for (p in listOf("€", "£", "¥", "©", "™", "✓", "×", "÷", "±")) {
            assertTrue("missing symbol $p", p in all)
        }
        // Language-specific punctuation must not leak into the English symbol layer.
        for (p in listOf("؟", "،", "؛", "٪", "«", "»")) {
            assertFalse("English symbols should not contain $p", p in all)
        }
        assertTrue(KeyboardLayouts.symbolsRows(0, "en").flatten().any { it.action == KeyAction.Backspace })
        assertTrue(KeyboardLayouts.symbolsRows(1, "en").flatten().any { it.action == KeyAction.Backspace })
        assertTrue(KeyboardLayouts.symbolsBottomRow(0, "en").any { it.action == KeyAction.SymbolsPage && it.label == "#+=" })
        assertTrue(KeyboardLayouts.symbolsBottomRow(1, "en").any { it.action == KeyAction.SymbolsPage && it.label == "123" })
    }

    @Test
    fun persianSymbolsUsePersianPunctuationAndDigitsByDefault() {
        val fa0 = symbolChars(0, "fa")
        val fa1 = symbolChars(1, "fa")
        val faComma = KeyboardLayouts.symbolsBottomRow(0, "fa").first { (it.action as? KeyAction.Char)?.text == "،" }
        assertEquals(listOf(","), faComma.popups)
        val allFa = (fa0 + fa1 + listOf("،", ".")).toSet()
        for (p in listOf("؟", "،", "؛", "٪", "«", "»")) {
            assertTrue("missing Persian symbol $p", p in allFa)
        }
        for (d in "۰۱۲۳۴۵۶۷۸۹") assertTrue("missing Persian digit $d", d.toString() in fa0)
        for (d in '0'..'9') assertFalse("English digit $d leaked into default Persian symbols", d.toString() in allFa)
        // Long-press on a Persian digit offers the English digit, and vice versa.
        val five = KeyboardLayouts.symbolsRows(0, "fa").first().first { (it.action as? KeyAction.Char)?.text == "۵" }
        assertEquals(listOf("5"), five.popups)
        val englishFive = KeyboardLayouts.symbolsRows(0, "fa", localDigits = false).first()
            .first { (it.action as? KeyAction.Char)?.text == "5" }
        assertEquals(listOf("۵"), englishFive.popups)
        // Turning the setting off gives English digits while keeping Persian punctuation.
        val faLatin = symbolChars(0, "fa", localDigits = false)
        for (d in '0'..'9') assertTrue("missing English digit $d when local digits off", d.toString() in faLatin)
        for (d in "۰۱۲۳۴۵۶۷۸۹") assertFalse(d.toString() in faLatin)
        assertTrue("؟" in faLatin)
        // Arabic uses Arabic-Indic digits by default, Urdu uses Persian-style digits.
        for (d in "٠١٢٣٤٥٦٧٨٩") assertTrue("missing Arabic-Indic digit $d", d.toString() in symbolChars(0, "ar-EG"))
        for (d in "۰۱۲۳۴۵۶۷۸۹") assertTrue("missing Urdu digit $d", d.toString() in symbolChars(0, "ur"))
        // Spanish keeps inverted punctuation; English does not.
        val es = symbolChars(0, "es")
        assertTrue("¿" in es && "¡" in es)
        assertFalse("¿" in symbolChars(0, "en"))
    }

    @Test
    fun fallbackForUnknownCodeIsEnglishQwerty() {
        val lang = KeyboardLayouts.languageFor("not-a-language")
        assertEquals("en", lang.code)
        assertEquals("latin", lang.layoutId)
    }
}
