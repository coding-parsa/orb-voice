package io.github.codingparsa.orb.keyboard

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PersonalLanguageModelTest {
    @Test
    fun learnsWordsWithCountRecencyAndNormalization() {
        val model = PersonalLanguageModel()
        assertTrue(model.recordWord("Colloquial", 100L))
        assertTrue(model.recordWord("colloquial", 200L))
        assertTrue(model.recordWord("کتاب", 300L))
        assertTrue(model.recordWord("كتاب", 400L)) // Arabic kaf normalizes to Persian key
        assertEquals(2, model.wordCount("colloquial"))
        assertEquals(2, model.wordCount("کتاب"))
        assertEquals(2, model.wordSize)
        // Original display text is kept once learned.
        assertTrue(model.snapshot().words.any { it.text == "Colloquial" && it.lastUsed == 200L })
        // Invalid/control/oversized tokens are refused.
        assertFalse(model.recordWord("   ", 1L))
        assertFalse(model.recordWord("has space", 1L))
        assertFalse(model.recordWord("bad\nline", 1L))
        assertFalse(model.recordWord("x".repeat(PersonalLanguageModel.MAX_WORD_LENGTH + 1), 1L))
    }

    @Test
    fun wordBoundKeepsRecentlyUsedWordsByEvictingOldest() {
        val model = PersonalLanguageModel()
        for (i in 0..PersonalLanguageModel.MAX_WORDS) {
            model.recordWord("word$i", i.toLong())
        }
        // Adding MAX+1 words evicts the first (oldest) entry.
        assertEquals(PersonalLanguageModel.MAX_WORDS, model.wordSize)
        assertFalse(model.isKnownWord("word0"))
        assertTrue(model.isKnownWord("word1"))
        assertTrue(model.isKnownWord("word${PersonalLanguageModel.MAX_WORDS}"))
        // Touching an entry moves it to the most recent position so the next overflow evicts word1.
        model.recordWord("word1", 99_000L)
        model.recordWord("newword", 99_001L)
        assertTrue(model.isKnownWord("word1"))
        assertFalse(model.isKnownWord("word2"))
        assertTrue(model.isKnownWord("newword"))
    }

    @Test
    fun recordsBigramsAndUsesContextToRankSuggestions() {
        val model = PersonalLanguageModel()
        model.recordWord("morning", 10L)
        model.recordWord("maybe", 20L)
        model.recordWord("maybe", 30L)
        model.recordWord("maybe", 40L)
        assertTrue(model.recordBigram("Good", "morning", 50L, increment = 5))
        assertTrue(model.hasBigram("good", "MORNING"))
        assertEquals(5, model.bigramCount("good", "morning"))

        // Without context, the more frequent personal word wins.
        assertEquals("maybe", model.suggest("m", previous = null, limit = 2).first())
        // With "good" as previous word, the personal bigram boosts "morning" above "maybe".
        val contextual = model.suggest("m", previous = "good", limit = 2)
        assertEquals(listOf("morning", "maybe"), contextual)
        assertEquals(850, model.candidateScore("morning", "good"))
        assertEquals(300, model.candidateScore("maybe", "good"))
        // A bigram-derived candidate is suggested even if its word was not in the word map.
        assertTrue(model.suggest("morn", previous = "good").contains("morning"))
        assertFalse(model.recordBigram("onlyone", "", 1L))
    }

    @Test
    fun ignoredHintIsSuppressedAfterTwoRejectionsAndAcceptanceClearsIt() {
        val model = PersonalLanguageModel()
        assertEquals(1, model.recordRejectedHint("teh", "the", 1L))
        assertFalse(model.isHintSuppressed("teh", "the"))
        assertEquals(2, model.recordRejectedHint("TEH", "The", 2L))
        assertTrue(model.isHintSuppressed("teh", "the"))
        assertFalse(model.isHintSuppressed("ته", "ته")) // empty/no-op pairs are never suppressed
        assertFalse(model.isHintSuppressed("teh", "ten"))

        val withAccepted = PersonalLanguageModel(
            model.snapshot().copy(rejectedHints = listOf(RejectedHint("teh", "the", 2))),
        )
        assertTrue(withAccepted.isHintSuppressed("teh", "the"))
        assertTrue(withAccepted.recordAcceptedHint("teh", "the"))
        assertFalse(withAccepted.isHintSuppressed("teh", "the"))
        assertEquals(0, withAccepted.rejectedHintCount("teh", "the"))
    }

    @Test
    fun snapshotAndCodecRoundTripAndMalformedDataIsIgnored() {
        val model = PersonalLanguageModel()
        model.recordWord("zxqv", 100L)
        model.recordWord("zxqv", 200L)
        model.recordWord("سلام", 300L)
        model.recordBigram("zxqv", "سلام", 400L)
        model.recordRejectedHint("teh", "the", 500L)

        val encoded = PersonalLanguageCodec.encode(model.snapshot())
        val decoded = PersonalLanguageCodec.decode(encoded)
        val restored = PersonalLanguageModel(decoded)
        assertEquals(2, restored.wordCount("zxqv"))
        assertEquals(1, restored.wordCount("سلام"))
        assertTrue(restored.hasBigram("zxqv", "سلام"))
        assertEquals(1, restored.rejectedHintCount("teh", "the"))
        assertEquals(model.snapshot(), restored.snapshot())

        // Wrong version, garbage lines and bad numbers never crash and yield safe data.
        assertEquals(PersonalLanguageSnapshot(), PersonalLanguageCodec.decode(null))
        assertEquals(PersonalLanguageSnapshot(), PersonalLanguageCodec.decode(""))
        assertEquals(PersonalLanguageSnapshot(), PersonalLanguageCodec.decode("bogus\nW\u001Fa\u001F1\u001F2"))
        val mixed = """
            orb-personal-v1
            W${'\u001F'}good${'\u001F'}2${'\u001F'}10
            W${'\u001F'}bad${'\u001F'}notanint${'\u001F'}10
            W${'\u001F'}${'\u001F'}1${'\u001F'}10
            X${'\u001F'}unknown${'\u001F'}1
            B${'\u001F'}good${'\u001F'}morning${'\u001F'}3
            R${'\u001F'}teh${'\u001F'}the${'\u001F'}2
            truncated-line
        """.trimIndent()
        val parsed = PersonalLanguageModel(PersonalLanguageCodec.decode(mixed))
        assertEquals(2, parsed.wordCount("good"))
        assertEquals(3, parsed.bigramCount("good", "morning"))
        assertEquals(2, parsed.rejectedHintCount("teh", "the"))
    }

    @Test
    fun snapshotLoadEnforcesBoundsAndDuplicateEntriesMerge() {
        val words = (0..PersonalLanguageModel.MAX_WORDS + 5).map { PersonalWord("w$it", 1, it.toLong()) }
        val model = PersonalLanguageModel(PersonalLanguageSnapshot(words = words))
        assertEquals(PersonalLanguageModel.MAX_WORDS, model.wordSize)
        assertFalse(model.isKnownWord("w0"))
        assertTrue(model.isKnownWord("w${PersonalLanguageModel.MAX_WORDS + 5}"))

        val duplicates = PersonalLanguageSnapshot(
            words = listOf(PersonalWord("Word", 2, 10L), PersonalWord("word", 3, 20L)),
            bigrams = listOf(PersonalBigram("A", "b", 2), PersonalBigram("a", "b", 1)),
            rejectedHints = listOf(RejectedHint("Teh", "The", 1), RejectedHint("teh", "the", 1)),
        )
        val merged = PersonalLanguageModel(duplicates)
        assertEquals(5, merged.wordCount("word"))
        assertEquals(5, merged.snapshot().words.first().count)
        assertEquals(3, merged.bigramCount("a", "b"))
        assertEquals(2, merged.rejectedHintCount("teh", "the"))
    }
}
