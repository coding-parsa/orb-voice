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
    fun mainLayoutsUseGboardColumnRules() {
        val latin = KeyboardLayouts.latin
        assertEquals(10, latin.gridColumns)
        assertEquals(listOf(10, 9, 9), latin.primaryRows.map { it.size })
        val lastRow = latin.primaryRows.last()
        assertEquals(1.5f, lastRow.first().weight, 0.001f)
        assertEquals(1.5f, lastRow.last().weight, 0.001f)
        assertEquals(listOf(1.5f, 1f, 1f, 4f, 1f, 1.5f), latin.bottomRow.map { it.weight })

        val arabic = KeyboardLayouts.arabic
        assertEquals(11, arabic.gridColumns)
        assertEquals(listOf(11, 11, 11), arabic.primaryRows.map { it.size })
        assertEquals(
            listOf("ضصثقفغعهخحج", "شسیبلاتنمکگ", "ظطزژرذدپوچ"),
            arabic.primaryRows.map { row ->
                row.mapNotNull { (it.action as? KeyAction.Char)?.text }.joinToString("")
            },
        )
        val faBackspace = arabic.primaryRows.last().last()
        assertEquals(KeyAction.Backspace, faBackspace.action)
        assertEquals(1f, faBackspace.weight, 0.001f)

        for ((id, layout) in KeyboardLayouts.layouts) {
            val maxColumns = layout.gridColumns
            assertTrue("$id gridColumns should be sane, was $maxColumns", maxColumns in 1..13)
            for (row in layout.primaryRows + (layout.secondaryRows ?: emptyList())) {
                val span = row.sumOf { it.weight.toDouble() }.toFloat()
                assertTrue(
                    "$id row span $span exceeds grid columns $maxColumns",
                    span <= maxColumns + 0.001f,
                )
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

    private fun allSymbolChars(page: Int, lang: String, localDigits: Boolean = true): Set<String> =
        KeyboardLayouts.symbolsRows(page, lang, localDigits).flatten().flatMap { key ->
            val base = (key.action as? KeyAction.Char)?.text
            listOfNotNull(base) + key.popups
        }.toSet()

    @Test
    fun symbolsPagesFollowGboardStructure() {
        val page0 = symbolChars(0, "en")
        val page1 = symbolChars(1, "en")
        val bottom = (KeyboardLayouts.symbolsBottomRow(0, "en") + KeyboardLayouts.symbolsBottomRow(1, "en"))
            .mapNotNull { (it.action as? KeyAction.Char)?.text }
        val all = (page0 + page1 + bottom).toSet()
        for (d in '0'..'9') assertTrue("missing digit $d", d.toString() in all)
        val asciiPunctuation = "!\"#\$%&'()*+,-./:;<=>?@[\\]^_`{|}~"
        for (p in asciiPunctuation) assertTrue("missing ASCII symbol $p", p.toString() in all)
        for (p in listOf("~", "|", "•", "√", "π", "÷", "×", "§", "Δ", "€", "£", "¥", "©", "™", "✓")) {
            assertTrue("missing symbol $p", p in all)
        }
        for (p in listOf("؟", "،", "؛", "٪", "«", "»")) {
            assertFalse("English symbols should not contain $p", p in all)
        }
        val row0 = KeyboardLayouts.symbolsRows(0, "en")
        assertEquals(3, row0.size)
        assertEquals(10, row0[0].size)
        assertEquals(
            listOf("@", "#", "$", "_", "&", "-", "+", "(", ")", "/"),
            row0[1].map { (it.action as KeyAction.Char).text },
        )
        assertEquals(KeyAction.SymbolsPage, row0[2].first().action)
        assertEquals("=\\<", row0[2].first().label)
        assertEquals(1.5f, row0[2].first().weight, 0.001f)
        assertEquals(KeyAction.Backspace, row0[2].last().action)
        assertEquals(1.5f, row0[2].last().weight, 0.001f)

        val row1 = KeyboardLayouts.symbolsRows(1, "en")
        assertEquals(listOf("~", "`", "|", "•", "√", "π", "÷", "×", "§", "Δ"), row1[0].map { (it.action as KeyAction.Char).text })
        assertEquals(listOf("£", "¢", "€", "¥", "^", "°", "=", "{", "}", "\\"), row1[1].map { (it.action as KeyAction.Char).text })
        assertEquals(
            listOf("%", "©", "®", "™", "✓", "[", "]"),
            row1[2].drop(1).dropLast(1).map { (it.action as KeyAction.Char).text },
        )
        assertEquals("?123", row1[2].first().label)
        assertEquals(1.5f, row1[2].first().weight, 0.001f)
        assertEquals(KeyAction.Backspace, row1[2].last().action)

        val bottom0 = KeyboardLayouts.symbolsBottomRow(0, "en")
        assertEquals(listOf(1.5f, 1f, 1f, 4f, 1f, 1.5f), bottom0.map { it.weight })
        assertEquals(
            listOf(KeyAction.Letters, KeyAction.Char(","), KeyAction.NumberPad, KeyAction.Space, KeyAction.Char("."), KeyAction.Enter),
            bottom0.map { it.action },
        )
        val bottom1 = KeyboardLayouts.symbolsBottomRow(1, "en")
        assertEquals(
            listOf(KeyAction.Letters, KeyAction.Char("<"), KeyAction.NumberPad, KeyAction.Space, KeyAction.Char(">"), KeyAction.Enter),
            bottom1.map { it.action },
        )
    }

    @Test
    fun numericPageMatchesGboardKeypadStructure() {
        val page = KeyboardLayouts.numericPage("en")
        assertEquals(listOf("+", "-", "*", "/"), page.operators)
        assertEquals(3, page.rows.size)
        assertEquals(listOf("1", "2", "3", "%"), page.rows[0].map { it.label })
        assertEquals(listOf("4", "5", "6", "space"), page.rows[1].map { it.label })
        assertEquals(listOf("7", "8", "9", "⌫"), page.rows[2].map { it.label })
        assertEquals(listOf(KeyAction.Char("1"), KeyAction.Char("2"), KeyAction.Char("3"), KeyAction.Char("%")), page.rows[0].map { it.action })
        assertEquals(KeyAction.Space, page.rows[1].last().action)
        assertEquals(KeyAction.Backspace, page.rows[2].last().action)
        val bottom = page.bottomRow
        assertEquals(
            listOf(KeyAction.Letters, KeyAction.Char(","), KeyAction.NumberPad, KeyAction.Char("0"), KeyAction.Char("="), KeyAction.Char("."), KeyAction.Enter),
            bottom.map { it.action },
        )
        assertEquals(listOf(1.5f, 1f, 4f / 3f, 7f / 3f, 4f / 3f, 1f, 1.5f), bottom.map { it.weight })
        assertEquals("!?#", bottom[2].label)
        assertEquals(
            listOf(KeyAction.Letters, KeyAction.Char(","), KeyAction.NumberPad, KeyAction.Char("0"), KeyAction.Char("="), KeyAction.Char("."), KeyAction.Enter),
            KeyboardLayouts.symbolsBottomRow(2, "en").map { it.action },
        )
    }

    @Test
    fun persianSymbolsUsePersianPunctuationAndDigitsByDefault() {
        val fa0 = symbolChars(0, "fa")
        val fa1 = symbolChars(1, "fa")
        val faComma = KeyboardLayouts.symbolsBottomRow(0, "fa").first { (it.action as? KeyAction.Char)?.text == "،" }
        assertEquals(listOf(","), faComma.popups)
        val allFa = (allSymbolChars(0, "fa") + allSymbolChars(1, "fa") + listOf("،", ".")).toSet()
        for (p in listOf("؟", "،", "؛", "٪", "«", "»")) {
            assertTrue("missing Persian symbol $p", p in allFa)
        }
        val faDirect = (
            fa0 + fa1 +
                KeyboardLayouts.symbolsBottomRow(0, "fa").mapNotNull { (it.action as? KeyAction.Char)?.text } +
                KeyboardLayouts.symbolsBottomRow(1, "fa").mapNotNull { (it.action as? KeyAction.Char)?.text }
            ).toSet()
        for (d in "۰۱۲۳۴۵۶۷۸۹") assertTrue("missing Persian digit $d", d.toString() in fa0)
        for (d in '0'..'9') assertFalse("English digit $d leaked into default Persian symbols", d.toString() in faDirect)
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
        // Persian numeric page keeps localized digits and punctuation.
        val faNumeric = KeyboardLayouts.numericPage("fa")
        assertEquals(listOf("۱", "۲", "۳", "%"), faNumeric.rows[0].map { it.label })
        assertEquals((faNumeric.rows.flatten() + faNumeric.bottomRow).any { (it.action as? KeyAction.Char)?.text == "۰" }, true)
        assertEquals("ابپ", faNumeric.bottomRow.first().label)
    }

    @Test
    fun fallbackForUnknownCodeIsEnglishQwerty() {
        val lang = KeyboardLayouts.languageFor("not-a-language")
        assertEquals("en", lang.code)
        assertEquals("latin", lang.layoutId)
    }
}
