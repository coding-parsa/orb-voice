package io.github.codingparsa.orb.keyboard

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class QuoteCatalogTest {
    private val catalog = QuoteCatalog.parse(
        File("src/main/assets/keyboard/quotes.json").readText(Charsets.UTF_8),
    )

    @Test
    fun bundledQuotesArePresentInOriginalScriptsAndLanguages() {
        assertTrue(catalog.totalQuotes() >= 150)
        for (lang in listOf("en", "fa", "ar", "tr", "es", "fr", "de", "ru", "it", "pt", "zh", "ja", "ko", "hi", "ur", "he", "nl", "pl", "uk", "id")) {
            val list = catalog.quotesFor(lang)
            assertTrue("expected quotes for $lang", list.isNotEmpty())
            assertTrue("expected several quotes for $lang", list.size >= 4)
            for (q in list) {
                assertEquals(lang, q.language)
                assertTrue(q.text.isNotBlank())
                assertTrue(q.author.isNotBlank())
                assertTrue(q.id.isNotBlank())
            }
        }
        assertEquals(catalog.totalQuotes(), catalog.languages().sumOf { catalog.quotesFor(it).size })
        // All ids are unique.
        val ids = catalog.languages().flatMap { lang -> catalog.quotesFor(lang).map { it.id } }
        assertEquals(ids.size, ids.toSet().size)
    }

    @Test
    fun languageAliasesResolveToCorrectCuratedDeck() {
        assertTrue(catalog.quotesFor("en").any { it.text.contains("Shakespeare") || it.author.contains("Shakespeare") })
        assertTrue(catalog.quotesFor("fa").any { it.author.contains("حافظ") })
        assertTrue(catalog.quotesFor("fa").any { it.author.contains("فردوسی") })
        assertTrue(catalog.quotesFor("ar-EG").all { it.language == "ar" })
        assertTrue(catalog.quotesFor("ar-Levantine").all { it.language == "ar" })
        assertTrue(catalog.quotesFor("zh-Hans").all { it.language == "zh" })
        assertTrue(catalog.quotesFor("zh-Hant").all { it.language == "zh" })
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
    fun malformedCatalogAndEntriesAreIgnoredSafely() {
        val empty = QuoteCatalog.parse("not json")
        assertEquals(0, empty.totalQuotes())
        val partial = QuoteCatalog.parse(
            """{"languages":{"en":[{"text":"Good","author":"Someone"},{"text":"","author":"X"},{"text":"No author","author":" "}],"xx":[]}}""",
        )
        assertEquals(1, partial.totalQuotes())
        assertEquals("en-1", partial.quotesFor("en").single().id)
        assertTrue(partial.quotesFor("xx").isEmpty())
    }

    @Test
    fun supportMessageAppearsEveryFiftyQuotes() {
        assertFalse(QuoteTransitionRules.isSupportAfter(0))
        assertFalse(QuoteTransitionRules.isSupportAfter(49))
        assertTrue(QuoteTransitionRules.isSupportAfter(50))
        assertFalse(QuoteTransitionRules.isSupportAfter(51))
        assertTrue(QuoteTransitionRules.isSupportAfter(100))
        assertEquals(50, QuoteTransitionRules.SUPPORT_EVERY)
        assertTrue(QuoteTransitionRules.QUOTE_INTERVAL_MS >= 5000L)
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
