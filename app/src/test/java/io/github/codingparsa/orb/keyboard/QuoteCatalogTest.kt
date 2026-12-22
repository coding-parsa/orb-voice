package io.github.codingparsa.orb.keyboard

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class QuoteCatalogTest {
    private val catalog = QuoteCatalog { path ->
        File("src/main/assets/$path").takeIf { it.isFile }?.readText(Charsets.UTF_8)
    }

    @Test
    fun bundledDecksAreLargeOriginalScriptsAndAvoidPoetryDeck() {
        val en = catalog.quotesFor("en")
        val fa = catalog.quotesFor("fa")
        assertTrue("expected large English deck, got ${en.size}", en.size >= 4000)
        assertTrue("expected hundreds of Persian prose quotes, got ${fa.size}", fa.size >= 400)
        for (lang in listOf("ar", "tr", "es", "fr", "de", "ru", "it", "pt", "zh", "ja", "ko", "hi", "ur", "he", "nl", "pl", "uk", "id")) {
            assertTrue("expected quotes for $lang", catalog.quotesFor(lang).size >= 4)
        }
        for (q in en) {
            assertEquals("en", q.language)
            assertTrue(q.text.isNotBlank() && q.author.isNotBlank())
            assertTrue("English quote too long for the voice bar: ${q.text.length}", q.text.length <= 170)
        }
        assertTrue(en.any { it.author == "Friedrich Nietzsche" })
        assertTrue(en.any { it.author == "Arthur Schopenhauer" })
        assertTrue(en.any { it.author == "William James" })
        assertTrue(fa.any { it.author.contains("نیچه") })
        assertTrue(fa.any { it.author.contains("شوپنهاور") })
        // Own denied clichéd poetry deck: no Hafez/Saadi/Rumi lines in Persian.
        assertFalse(fa.any { it.author in setOf("حافظ", "سعدی", "مولانا", "فردوسی", "خیام") })
        assertFalse(fa.any { it.text.contains("الا یا ایها الساقی") })
        // Keep the Persian deck clean of corrupt hybrid Latin fragments that break BiDi.
        assertFalse(fa.any { q ->
            q.text.any { it in 'A'..'Z' || it in 'a'..'z' } || q.author.any { it in 'A'..'Z' || it in 'a'..'z' }
        })
        assertFalse(fa.any { it.text.contains("\\r\\n") || it.text.contains("\\n") })
        val ids = en.take(100).map { it.id } + fa.take(100).map { it.id }
        assertEquals(ids.size, ids.toSet().size)
    }

    @Test
    fun languageAliasesResolveAndMissingDecksAreEmpty() {
        assertTrue(catalog.quotesFor("ar-EG").all { it.language == "ar" })
        assertTrue(catalog.quotesFor("zh-Hans").all { it.language == "zh" })
        assertTrue(catalog.quotesFor("yue").all { it.language == "zh" })
        assertTrue(catalog.quotesFor("ja-Hira").all { it.language == "ja" })
        assertEquals(emptyList<Quote>(), catalog.quotesFor("uz-Latn"))
        assertEquals(emptyList<Quote>(), catalog.quotesFor(null))
        assertTrue(catalog.isRtl("fa"))
        assertTrue(catalog.isRtl("ar-EG"))
        assertTrue(catalog.isRtl("ur"))
        assertTrue(catalog.isRtl("he"))
        assertFalse(catalog.isRtl("en"))
    }

    @Test
    fun malformedLinesAndMissingFilesAreIgnoredSafely() {
        val missing = QuoteCatalog { null }
        assertEquals(0, missing.quotesFor("en").size)
        val parsed = QuoteCatalog.parseLines(
            "en",
            "Good quote\u001FAuthor One\n\nNo separator line\n\u001FMissing text\nText missing author\u001F\nSecond quote\u001FAuthor Two",
        )
        assertEquals(listOf("Good quote" to "Author One", "Second quote" to "Author Two"), parsed.map { it.text to it.author })
        assertEquals(listOf("en-1", "en-2"), parsed.map { it.id })
    }

    @Test
    fun supportMessageAppearsEveryFiftyQuotes() {
        assertFalse(QuoteTransitionRules.isSupportAfter(0))
        assertFalse(QuoteTransitionRules.isSupportAfter(49))
        assertTrue(QuoteTransitionRules.isSupportAfter(50))
        assertFalse(QuoteTransitionRules.isSupportAfter(51))
        assertTrue(QuoteTransitionRules.isSupportAfter(100))
        assertEquals(50, QuoteTransitionRules.SUPPORT_EVERY)
        assertEquals(15_000L, QuoteTransitionRules.quoteDurationMs(0))
        assertEquals(17_400L, QuoteTransitionRules.quoteDurationMs(60))
        assertEquals(20_600L, QuoteTransitionRules.quoteDurationMs(140))
        assertEquals(QuoteTransitionRules.MAX_QUOTE_MS, QuoteTransitionRules.quoteDurationMs(500))
        assertTrue(QuoteTransitionRules.quoteDurationMs(80) > QuoteTransitionRules.quoteDurationMs(20))
        assertTrue(QuoteTransitionRules.SUPPORT_INTERVAL_MS >= 10_000L)
        assertTrue(QuoteTransitionRules.TRANSITION_MS in 400L..1500L)
    }

    @Test
    fun transitionEffectsAreManyAndNeverRepeatConsecutively() {
        assertTrue(QuoteEffect.entries.size >= 24)
        var previous: QuoteEffect? = null
        val seen = HashSet<QuoteEffect>()
        for (seed in 0 until 500) {
            val next = QuoteTransitionRules.nextEffect(previous, seed * 31 + 7)
            assertFalse(next == previous)
            seen.add(next)
            previous = next
        }
        assertEquals(QuoteEffect.entries.toSet(), seen)
    }
}
