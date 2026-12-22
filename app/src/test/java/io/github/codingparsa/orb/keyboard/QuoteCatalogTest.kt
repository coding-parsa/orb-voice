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
        assertTrue("expected 8k+ English quotes, got ${en.size}", en.size >= 8000)
        assertTrue("expected 3k+ curated Persian prose quotes, got ${fa.size}", fa.size >= 3000)
        val majorThresholds = mapOf(
            "fr" to 4400, "de" to 6000, "es" to 10500, "pt" to 4500, "it" to 4000,
            "ar" to 4300, "tr" to 4300, "ru" to 4300, "zh" to 3900, "ja" to 4300,
            "ko" to 4000, "hi" to 3900, "ur" to 4000, "he" to 4500, "nl" to 4200,
            "pl" to 4200, "uk" to 4300, "id" to 4000,
        )
        for ((lang, min) in majorThresholds) {
            assertTrue("expected $min+ quotes for $lang, got ${catalog.quotesFor(lang).size}", catalog.quotesFor(lang).size >= min)
        }
        val additional = listOf("af", "am", "as", "az", "ba", "be", "bg", "bn", "bs", "cs", "da", "el", "et", "fi", "gu", "hr", "hu", "hy", "is", "ka", "kk", "km", "kn", "ku", "ky", "lo", "lt", "lv", "mk", "ml", "mn", "mr", "ms", "my", "no", "or", "pa", "ro", "si", "sk", "sl", "sq", "sr", "sv", "ta", "te", "tg", "th", "tk", "tt", "uz", "vi")
        for (lang in additional) {
            assertTrue("expected 300+ quotes for $lang, got ${catalog.quotesFor(lang).size}", catalog.quotesFor(lang).size >= 300)
        }
        for (q in en) {
            assertEquals("en", q.language)
            assertTrue(q.text.isNotBlank() && q.author.isNotBlank())
            assertTrue("English quote too long for the voice bar: ${q.text.length}", q.text.length <= 175)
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
    fun quoteDecksAvoidReligiousFiguresPreachingAndBadPersianTranslations() {
        val catalogData = io.github.codingparsa.orb.data.Catalog.parse(File("src/main/assets/catalog.json").readText(Charsets.UTF_8))
        val bannedAuthors = Regex(
            "(?i)(muhammad|mohammed|prophet|jesus|christ\\b|buddha|buda|bouddha|rumi|roumi|gibran|aquinas|augustine|mother teresa|dalai lama|" +
                "meister eckhart|ghazali|maimonides|patanjali|nagarjuna|bodhidharma|dogen|swami|vivekananda|ramana mahar|krishnamurti|" +
                "blavatsky|steiner|swedenborg|b[öo]hme|calvin|martin luther(?! king)|lao tzu|laozi|laotse|" +
                "محمد|حضرت|پیامبر|امام|شیخ|بودا|بوذا|جبران|مولانا|مولوی|رومی|آکویناس|آگوستین|ترزا|دالای|لائوتسه|" +
                "بودیدارما|بلاواتسکی|اشتاینر|سوئدنبورگ|بومه|سوامی|ویوکاندا|ماهارشی|پاتانجلی|ناگارجونا|غزالی|میمونید|" +
                "佛陀|仏陀|ブッダ|トマス・アクィナス|マザー・テレサ|Будда|Аквинский|Августин|Руми|Джебран)"
        )
        for (code in catalogData.languagesByCode.keys) {
            val canonical = QuoteCatalog.canonicalLanguage(code)
            for (q in catalog.quotesFor(code)) {
                assertFalse("religious author left in ${canonical}: ${q.author} :: ${q.text}", bannedAuthors.containsMatchIn(q.author))
            }
        }
        val englishBanned = Regex(
            "(?i)\\b(god|gods|jesus|christ|buddha|muhammad|prophet|bible|quran|koran|torah|gospel|prayer|pray|" +
                "church|mosque|temple|religion|religious|worship|salvation|resurrection|baptism|heaven|hell|sin|sins|" +
                "divine|holy|angel|satan|devil|theology|spiritual|faith|karma|reincarnation|nirvana|zen)\\b"
        )
        val en = catalog.quotesFor("en")
        assertFalse("religious wording left in English deck", en.any { englishBanned.containsMatchIn(it.text) })
        val fa = catalog.quotesFor("fa")
        val persianBanned = Regex(
            "(?<!\\p{L})(خدا|خداوند|پیامبر|پیغمبر|رسول|قرآن|قران|سوره|حدیث|امام|حضرت|شیخ|کشیش|پاپ|اسقف|راهب|قدیس|" +
                "نماز|دعا|عبادت|مسجد|کلیسا|معبد|بهشت|جهنم|گناه|ایمان|مؤمن|مومن|کافر|مسیح|عیسی|موسی|بودا|هندو|" +
                "یهودی|اسلام|مسلمان|انجیل|تورات|تلمود|صلیب|فرشته|شیطان|ابلیس|مقدس|دین|مذهب|روحانی|عرفان|شریعت|توحید|آخرت|قیامت|معاد)(?!\\p{L})"
        )
        assertFalse("religious wording left in Persian deck", fa.any { persianBanned.containsMatchIn(it.text) })
        // Regression samples of previously nonsensical machine translations that were culled.
        val badPersian = listOf(
            "کشورهای خارجی", "برق اندیشه", "تیمارستان", "چهار پا در تخت", "ساده نبوت",
            "انعکاس عاریه", "صبر د ایمان", "بیشتر به ازدواج", "پاکیزه کردن مرد",
        )
        assertFalse("bad Persian machine translation remains", fa.any { q -> badPersian.any { q.text.contains(it) } })
    }

    @Test
    fun everyKeyboardLanguageResolvesToItsOwnQuoteDeck() {
        val catalogData = io.github.codingparsa.orb.data.Catalog.parse(File("src/main/assets/catalog.json").readText(Charsets.UTF_8))
        val missing = catalogData.languagesByCode.keys.filter { catalog.quotesFor(it).isEmpty() }
        assertEquals("Languages without quote decks: $missing", emptyList<String>(), missing)
        // Every canonical deck file is non-trivial and free of raw escape artifacts.
        for (q in catalog.quotesFor("en")) {
            assertFalse(q.text.contains("\\r\\n") || q.text.contains("\\n"))
        }
    }

    @Test
    fun languageAliasesResolveAndMissingDecksAreEmpty() {
        assertTrue(catalog.quotesFor("ar-EG").all { it.language == "ar" })
        assertTrue(catalog.quotesFor("zh-Hans").all { it.language == "zh" })
        assertTrue(catalog.quotesFor("yue").all { it.language == "zh" })
        assertTrue(catalog.quotesFor("ja-Hira").all { it.language == "ja" })
        assertTrue(catalog.quotesFor("uz-Latn").all { it.language == "uz" })
        assertTrue(catalog.quotesFor("uz-Latn").isNotEmpty())
        assertEquals(emptyList<Quote>(), catalog.quotesFor("xx-Unknown"))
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
