package io.github.codingparsa.orb.keyboard

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class DictionaryEngineTest {
    private val data = KeyboardData { path ->
        File("src/main/assets/$path").takeIf { it.isFile }?.readText(Charsets.UTF_8)
    }
    private val engine = SuggestionEngine(data)

    private fun qwertyCenters(): Map<Char, SwipePoint> {
        val rows = listOf("qwertyuiop", "asdfghjkl", "zxcvbnm")
        val out = HashMap<Char, SwipePoint>()
        for (r in rows.indices) {
            val row = rows[r]
            for (c in row.indices) {
                val x = (c + 1f) / (row.length + 1f)
                val y = (r + 0.5f) / rows.size
                out[row[c]] = SwipePoint(x.toFloat(), y.toFloat())
            }
        }
        return out
    }

    @Test
    fun englishDictionaryIsBundledAndRanked() {
        val dict = data.dictionary("en")
        assertTrue(dict != null && dict.words.size > 1000)
        assertEquals("the", dict!!.words.first())
        assertTrue(dict.contains("hello"))
        assertEquals(null, data.dictionary("does-not-exist"))
        assertEquals(null, data.dictionary(null))
    }

    @Test
    fun englishSuggestionsPreferPrefixMatches() {
        val suggestions = engine.suggestions("hel", "en")
        assertTrue(suggestions.isNotEmpty())
        assertTrue("expected help in $suggestions", suggestions.any { it == "help" })
        assertTrue(suggestions.all { it.startsWith("hel", ignoreCase = true) || it.length >= 3 })
    }

    @Test
    fun englishAutocorrectFixesCommonTyposAndKeepsCorrectWords() {
        assertEquals("the", engine.autocorrect("teh", "en"))
        assertEquals("world", engine.autocorrect("wrold", "en"))
        assertEquals("their", engine.autocorrect("thier", "en"))
        assertEquals("hello", engine.autocorrect("hello", "en"))
        assertEquals("Hello", engine.autocorrect("Hello", "en"))
        assertEquals("THE", engine.autocorrect("TEH", "en"))
        // Two-letter words are never autocorrected.
        assertEquals("te", engine.autocorrect("te", "en"))
    }

    @Test
    fun persianSuggestionsAndAutocorrectWork() {
        val suggestions = engine.suggestions("سل", "fa")
        assertTrue("expected سلام in $suggestions", suggestions.contains("سلام"))
        assertEquals("سلام", engine.autocorrect("سلان", "fa"))
        assertEquals("سلام", engine.autocorrect("سلام", "fa"))
    }

    @Test
    fun missingDictionaryDegradesGracefully() {
        assertEquals(emptyList<String>(), engine.suggestions("hel", "missing"))
        assertEquals("helo", engine.autocorrect("helo", "missing"))
        assertEquals(emptyList<String>(), engine.suggestions("", "en"))
        assertEquals(emptyList<String>(), engine.suggestions("   ", "en"))
        assertFalse(engine.suggestions("hel", "en", limit = 0).isNotEmpty())
    }

    @Test
    fun swipeDecodesAWordFromKeyCenters() {
        val centers = qwertyCenters()
        val word = "world"
        val points = ArrayList<SwipePoint>()
        for (i in word.indices) {
            val p = centers.getValue(word[i])
            points.add(p)
            if (i + 1 < word.length) {
                val n = centers.getValue(word[i + 1])
                points.add(SwipePoint((p.x + n.x) / 2f, (p.y + n.y) / 2f))
            }
        }
        val results = engine.swipe(points, centers, "en")
        assertTrue("expected results, got $results", results.isNotEmpty())
        assertEquals("world", results.first())
    }

    @Test
    fun swipeHandlesInvalidInput() {
        val centers = qwertyCenters()
        assertEquals(emptyList<String>(), engine.swipe(emptyList(), centers, "en"))
        assertEquals(emptyList<String>(), engine.swipe(listOf(SwipePoint(0.5f, 0.5f)), centers, "en"))
        assertEquals(emptyList<String>(), engine.swipe(listOf(SwipePoint(0.1f, 0.1f), SwipePoint(0.2f, 0.2f)), emptyMap(), "en"))
        assertEquals(emptyList<String>(), engine.swipe(listOf(SwipePoint(0.1f, 0.1f), SwipePoint(0.2f, 0.2f)), centers, "missing"))
    }

    @Test
    fun corruptedOrMissingDictionaryDataDegradesGracefully() {
        val broken = KeyboardData { "not valid json {{{" }
        assertEquals(null, broken.dictionary("en"))
        val brokenEngine = SuggestionEngine(broken)
        assertEquals(emptyList<String>(), brokenEngine.suggestions("hel", "en"))
        assertEquals("helo", brokenEngine.autocorrect("helo", "en"))
        assertEquals(emptyList<String>(), brokenEngine.swipe(
            listOf(SwipePoint(0.1f, 0.1f), SwipePoint(0.4f, 0.2f)), qwertyCenters(), "en"
        ))
        assertTrue(broken.chineseCandidates("nihao").isEmpty())
        assertTrue(broken.japaneseCandidates("にほん").isEmpty())
        val missing = KeyboardData { null }
        assertEquals(null, missing.dictionary("en"))
    }

    @Test
    fun chineseAndJapaneseCjkDataLoad() {
        val zh = data.chineseCandidates("nihao")
        assertTrue("expected 你好 candidates for nihao", zh.any { it.simplified == "你好" })
        assertTrue(data.chineseCandidates("").isEmpty())
        val ja = data.japaneseCandidates("にほん")
        assertTrue("expected Japanese candidates for にほん, got $ja", ja.isNotEmpty())
        // Katakana readings normalize to the same lookup.
        assertEquals(ja, data.japaneseCandidates("ニホン"))
    }
}
