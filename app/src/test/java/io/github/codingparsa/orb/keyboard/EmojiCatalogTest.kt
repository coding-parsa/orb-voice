package io.github.codingparsa.orb.keyboard

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class EmojiCatalogTest {
    private val catalog: EmojiCatalog by lazy {
        EmojiCatalog.parse(File("src/main/assets/keyboard/emoji.json").readText(Charsets.UTF_8))
    }

    @Test
    fun bundledEmojiDataLoadsAndCoversAllCategories() {
        assertTrue(catalog.emojis.size > 1500)
        assertEquals(listOf("smileys", "people", "animals", "food", "travel", "activities", "objects", "symbols", "flags"), catalog.categories.map { it.id })
        for (category in catalog.categories) {
            assertTrue("empty category ${category.id}", catalog.byCategory(category.id).isNotEmpty())
            assertTrue(category.name.isNotBlank())
            assertTrue(category.nameFa.isNotBlank())
        }
        assertTrue(catalog.emojis.any { it.emoji == "😀" })
        assertTrue(catalog.emojis.any { it.emoji == "👍" })
        assertTrue(catalog.emojis.any { it.emoji == "🇮🇷" })
    }

    @Test
    fun skinToneVariantsAreAttachedToSupportedBaseEmojis() {
        val thumbs = catalog.emojis.first { it.emoji == "👍" }
        assertEquals(5, thumbs.tones.size)
        assertTrue(thumbs.tones.contains("👍🏽"))
        assertFalse("skin-tone variants should be folded into the base entry", catalog.emojis.any { it.emoji == "👍🏽" })
    }

    @Test
    fun searchesEnglishAndPersianKeywords() {
        val smile = catalog.search("smile")
        assertTrue(smile.any { it.emoji == "😀" })
        val happy = catalog.search("grin")
        assertTrue(happy.any { it.emoji == "😀" })
        val persian = catalog.search("خنده")
        assertTrue("Persian keyword search should find smiling faces", persian.any { it.emoji == "😀" })
        val multi = catalog.search("thumbs up")
        assertTrue(multi.any { it.emoji == "👍" })
    }

    @Test
    fun searchIsCaseInsensitiveEmptySafeAndBounded() {
        assertEquals(emptyList<Emoji>(), catalog.search(""))
        assertEquals(emptyList<Emoji>(), catalog.search("   "))
        assertEquals(emptyList<Emoji>(), catalog.search("definitely-no-such-emoji-keyword-xyz"))
        val many = catalog.search("face", limit = 5)
        assertEquals(5, many.size)
        val upper = catalog.search("SMILE")
        assertTrue(upper.any { it.emoji == "😀" })
    }

    @Test
    fun versionFilterHidesEmojisNewerThanDeviceFont() {
        val raw = File("src/main/assets/keyboard/emoji.json").readText(Charsets.UTF_8)
        val old = EmojiCatalog.parse(raw, maxVersion = 13.1)
        assertTrue(old.emojis.isNotEmpty())
        assertTrue(old.emojis.all { it.emojiVersion <= 13.1 })
        assertTrue(old.emojis.size < catalog.emojis.size)
        assertTrue(old.emojis.any { it.emoji == "😀" })
        assertFalse("Unicode 15+ emoji must be filtered for older devices", old.emojis.any { it.emoji == "🫠" })
    }

    @Test
    fun persianCategoryNamesExist() {
        val smileys = catalog.categories.first { it.id == "smileys" }
        assertTrue(smileys.nameFa.contains("چهره"))
    }
}
