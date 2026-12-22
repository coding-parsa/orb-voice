package io.github.codingparsa.orb.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class PackPinRulesTest {
    private val catalog: Catalog = Catalog.parse(
        File("src/main/assets/catalog.json").readText(Charsets.UTF_8),
    )

    @Test
    fun singleLanguagePacksSkipPickerAndMultiLanguagePacksUseIt() {
        val fa = catalog.packsById.getValue("fa")
        assertEquals(1, fa.languages.size)
        assertFalse(PackPinRules.needsLanguagePicker(fa))
        assertEquals(listOf("fa"), PackPinRules.selectableCodes(fa, emptyList()))
        assertEquals(setOf("fa"), PackPinRules.initialSelection(fa, emptyList()))

        val multi = catalog.packsById.getValue("en-fa")
        assertTrue(multi.languages.size > 1)
        assertTrue(PackPinRules.needsLanguagePicker(multi))
    }

    @Test
    fun downloadPickerOnlyOpensWhenNeeded() {
        val fa = catalog.packsById.getValue("fa")
        val multi = catalog.packsById.getValue("en-fa")
        val five = listOf("en", "es", "fr", "de", "it")
        // Single-language pack with free slots pins itself directly.
        assertFalse(PackPinRules.needsPickerForDownload(fa, listOf("en")))
        // Multi-language packs always ask which languages to add.
        assertTrue(PackPinRules.needsPickerForDownload(multi, listOf("en")))
        // Full pin slots: single pack asks so the user sees the limit instead of silently not pinning.
        assertTrue(PackPinRules.needsPickerForDownload(fa, five))
        // Already pinned language needs no picker even when slots are full.
        assertFalse(PackPinRules.needsPickerForDownload(fa, five + "fa"))
    }

    @Test
    fun initialSelectionRespectsExistingPinsAndSlotLimit() {
        val enFa = catalog.packsById.getValue("en-fa")
        // en is already pinned -> only fa is selected by default.
        assertEquals(setOf("fa"), PackPinRules.initialSelection(enFa, listOf("en"), maxPinned = 5))
        // Five pins used -> nothing selectable, but the user can still download without pinning.
        assertEquals(emptySet<String>(), PackPinRules.initialSelection(enFa, listOf("a", "b", "c", "d", "e"), maxPinned = 5))
        assertFalse(PackPinRules.canToggle("fa", emptySet(), listOf("a", "b", "c", "d", "e"), maxPinned = 5))
        assertEquals(0, PackPinRules.remainingSlots(7, maxPinned = 5))
        // Too many candidates for the remaining slots -> preselect just the primary language.
        val ar = catalog.packsById.getValue("ar")
        val initial = PackPinRules.initialSelection(ar, listOf("en"), maxPinned = 5)
        assertEquals(setOf(ar.languages.first().code), initial)
        assertTrue(PackPinRules.canToggle(ar.languages[1].code, initial, listOf("en"), maxPinned = 5))
        // Already-selected rows can be deselected; a fresh row cannot be added once all slots are used.
        assertTrue(PackPinRules.canToggle(ar.languages.first().code, initial, listOf("en"), maxPinned = 5))
        val full = setOf("a", "b", "c", "d")
        assertFalse(PackPinRules.canToggle("e", full, listOf("en"), maxPinned = 5))
    }

    @Test
    fun everyCatalogPackSelectionStaysWithinLimitsAndPackLanguages() {
        for (pack in catalog.packs) {
            val already = listOf("en").filter { it !in pack.languages.map { l -> l.code } }
            val initial = PackPinRules.initialSelection(pack, already, maxPinned = 5)
            val codes = pack.languages.map { it.code }.toSet()
            assertTrue("unknown code selected for ${pack.id}", initial.all { it in codes })
            assertTrue("too many selected for ${pack.id}", initial.size <= PackPinRules.remainingSlots(already.size, 5))
            var selected = initial.toMutableSet()
            for (code in PackPinRules.selectableCodes(pack, already)) {
                if (PackPinRules.canToggle(code, selected, already, maxPinned = 5)) selected.add(code)
                assertTrue("selection exceeded limit for ${pack.id}", selected.size <= PackPinRules.remainingSlots(already.size, 5))
            }
            val expected = (codes - already.toSet()).take(PackPinRules.remainingSlots(already.size, 5)).toSet()
            assertEquals(expected.size, selected.size)
            assertTrue(selected.all { it in expected })
        }
    }

    @Test
    fun autoPinInstalledPrimariesRepairsDownloadedButUnpinnedLanguages() {
        val en = catalog.packsById.getValue("en-ru-uk")
        val fa = catalog.packsById.getValue("fa")
        val current = AppSettings(pinnedLanguages = listOf("en"), activeLanguage = "en")
        val repaired = PackPinRules.autoPinInstalledPrimaries(listOf(en, fa), current)
        assertEquals(listOf("en", "fa"), repaired.pinnedLanguages)
        assertEquals("en", repaired.activeLanguage)

        // If nothing was pinned, every installed primary is added (en-ru-uk -> en, fa -> fa).
        val none = PackPinRules.autoPinInstalledPrimaries(listOf(en, fa), AppSettings())
        assertEquals(listOf("en", "fa"), none.pinnedLanguages)
        assertEquals("en", none.activeLanguage)

        // Limit respected and already-represented packs skipped.
        val limited = PackPinRules.autoPinInstalledPrimaries(
            listOf(en, fa),
            AppSettings(pinnedLanguages = listOf("ru"), activeLanguage = "ru"),
            maxPinned = 1,
        )
        assertEquals(listOf("ru"), limited.pinnedLanguages)
    }
}
