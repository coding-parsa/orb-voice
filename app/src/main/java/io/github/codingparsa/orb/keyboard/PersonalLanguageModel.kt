package io.github.codingparsa.orb.keyboard

/** One privately learned word with frequency and recency metadata. */
data class PersonalWord(val text: String, val count: Int, val lastUsed: Long)

/** A word pair observed next to each other in typed text or a voice transcript. */
data class PersonalBigram(val previous: String, val next: String, val count: Int)

/** A spell hint the user explicitly ignored; repeated ignores suppress it. */
data class RejectedHint(val original: String, val suggestion: String, val count: Int)

/** Serializable view of one language's personal language model. */
data class PersonalLanguageSnapshot(
    val words: List<PersonalWord> = emptyList(),
    val bigrams: List<PersonalBigram> = emptyList(),
    val rejectedHints: List<RejectedHint> = emptyList(),
)

/**
 * Bounded, private language memory per keyboard dictionary. It stores word frequencies, word
 * bigrams from the user's own writing/dictation, and ignored spell hints. All operations are
 * in-memory and intentionally simple so typing never waits on a model or disk.
 */
class PersonalLanguageModel(snapshot: PersonalLanguageSnapshot = PersonalLanguageSnapshot()) {
    private val words = LinkedHashMap<String, PersonalWord>()
    private val bigrams = LinkedHashMap<String, PersonalBigram>()
    private val rejectedHints = LinkedHashMap<String, RejectedHint>()

    init {
        load(snapshot)
    }

    /** Records one word occurrence (display text first wins; casing changes share one entry). */
    fun recordWord(word: String, now: Long, increment: Int = 1): Boolean {
        val clean = cleanToken(word) ?: return false
        val norm = KeyboardData.normalizeWord(clean)
        if (norm.isEmpty()) return false
        val add = increment.coerceAtLeast(1)
        val old = words.remove(norm)
        val next = if (old == null) {
            PersonalWord(clean, add.coerceAtMost(MAX_COUNT), now)
        } else {
            PersonalWord(
                old.text.ifEmpty { clean },
                (old.count.toLong() + add).coerceAtMost(MAX_COUNT.toLong()).toInt(),
                now,
            )
        }
        words[norm] = next
        trimOldest(words, MAX_WORDS)
        return true
    }

    /** Records adjacency of two tokens; both must be valid word tokens. */
    fun recordBigram(previous: String, next: String, now: Long = 0L, increment: Int = 1): Boolean {
        val prev = cleanToken(previous) ?: return false
        val following = cleanToken(next) ?: return false
        val p = KeyboardData.normalizeWord(prev)
        val n = KeyboardData.normalizeWord(following)
        if (p.isEmpty() || n.isEmpty()) return false
        val key = bigramKey(p, n)
        val add = increment.coerceAtLeast(1)
        val old = bigrams.remove(key)
        val count = ((old?.count ?: 0).toLong() + add).coerceAtMost(MAX_COUNT.toLong()).toInt()
        bigrams[key] = PersonalBigram(p, n, count)
        trimOldest(bigrams, MAX_BIGRAMS)
        return true
    }

    /** Remembers that a hint was ignored; returns the new rejection count for the pair. */
    fun recordRejectedHint(original: String, suggestion: String, now: Long = 0L): Int {
        val orig = cleanToken(original) ?: return 0
        val sugg = cleanToken(suggestion) ?: return 0
        val o = KeyboardData.normalizeWord(orig)
        val s = KeyboardData.normalizeWord(sugg)
        if (o.isEmpty() || s.isEmpty() || o == s) return 0
        val key = hintKey(o, s)
        val old = rejectedHints.remove(key)
        val nextCount = ((old?.count ?: 0) + 1).coerceAtMost(MAX_HINT_REJECTIONS.toInt() + 1)
        rejectedHints[key] = RejectedHint(o, s, nextCount)
        trimOldest(rejectedHints, MAX_REJECTED_HINTS)
        return nextCount
    }

    fun rejectedHintCount(original: String, suggestion: String): Int {
        val o = KeyboardData.normalizeWord(original)
        val s = KeyboardData.normalizeWord(suggestion)
        if (o.isEmpty() || s.isEmpty()) return 0
        return rejectedHints[hintKey(o, s)]?.count ?: 0
    }

    fun isHintSuppressed(original: String, suggestion: String): Boolean =
        rejectedHintCount(original, suggestion) >= HINT_REJECTION_LIMIT

    fun recordAcceptedHint(original: String, suggestion: String): Boolean {
        val o = KeyboardData.normalizeWord(original)
        val s = KeyboardData.normalizeWord(suggestion)
        if (o.isEmpty() || s.isEmpty()) return false
        return rejectedHints.remove(hintKey(o, s)) != null
    }

    fun isKnownWord(word: String): Boolean = words.containsKey(KeyboardData.normalizeWord(word))

    fun wordCount(word: String): Int = words[KeyboardData.normalizeWord(word)]?.count ?: 0

    fun hasBigram(previous: String, next: String): Boolean {
        val p = KeyboardData.normalizeWord(previous)
        val n = KeyboardData.normalizeWord(next)
        if (p.isEmpty() || n.isEmpty()) return false
        return bigrams.containsKey(bigramKey(p, n))
    }

    fun bigramCount(previous: String, next: String): Int {
        val p = KeyboardData.normalizeWord(previous)
        val n = KeyboardData.normalizeWord(next)
        if (p.isEmpty() || n.isEmpty()) return 0
        return bigrams[bigramKey(p, n)]?.count ?: 0
    }

    /** Ranking score for one candidate word given the previous committed word (0 if unknown). */
    fun candidateScore(word: String, previous: String? = null): Int {
        val n = KeyboardData.normalizeWord(word)
        if (n.isEmpty()) return 0
        val wordScore = (words[n]?.count ?: 0) * WORD_WEIGHT
        val contextScore = if (previous.isNullOrBlank()) 0 else bigramCount(previous, word) * BIGRAM_WEIGHT
        return wordScore + contextScore
    }

    /**
     * Personal suggestions for [prefix], including personal words and next words from the
     * personal bigram following [previous]. Ordered by frequency + context score + recency.
     */
    fun suggest(prefix: String, previous: String? = null, limit: Int = 5): List<String> {
        val q = KeyboardData.normalizeWord(prefix)
        if (q.isEmpty() || limit <= 0) return emptyList()
        val prevNorm = previous?.let { KeyboardData.normalizeWord(it) }.orEmpty()
        val found = LinkedHashMap<String, RankedCandidate>()
        for ((norm, word) in words) {
            if (norm == q || !norm.startsWith(q)) continue
            val context = if (prevNorm.isEmpty()) 0 else bigramCount(prevNorm, norm)
            found[norm] = RankedCandidate(word.text, word.count, context, word.lastUsed)
        }
        if (prevNorm.isNotEmpty()) {
            for (bigram in bigrams.values) {
                if (bigram.previous != prevNorm) continue
                val norm = bigram.next
                if (norm == q || !norm.startsWith(q)) continue
                val existing = found[norm]
                if (existing != null) {
                    found[norm] = existing.copy(bigramCount = maxOf(existing.bigramCount, bigram.count))
                } else {
                    val known = words[norm]
                    found[norm] = RankedCandidate(known?.text ?: norm, known?.count ?: 0, bigram.count, known?.lastUsed ?: 0L)
                }
            }
        }
        return found.values
            .sortedWith(
                compareByDescending<RankedCandidate> { it.wordCount * WORD_WEIGHT + it.bigramCount * BIGRAM_WEIGHT }
                    .thenByDescending { it.lastUsed }
                    .thenByDescending { it.wordCount }
                    .thenBy { it.text },
            )
            .take(limit)
            .map { it.text }
            .distinct()
    }

    fun snapshot(): PersonalLanguageSnapshot = PersonalLanguageSnapshot(
        words = words.values.toList(),
        bigrams = bigrams.values.toList(),
        rejectedHints = rejectedHints.values.toList(),
    )

    val wordSize: Int get() = words.size
    val bigramSize: Int get() = bigrams.size
    val rejectedHintSize: Int get() = rejectedHints.size

    private fun load(snapshot: PersonalLanguageSnapshot) {
        for (word in snapshot.words) {
            val clean = cleanToken(word.text) ?: continue
            val norm = KeyboardData.normalizeWord(clean)
            if (norm.isEmpty()) continue
            val prev = words.remove(norm)
            val count = ((prev?.count ?: 0).toLong() + word.count.coerceAtLeast(1).toLong())
                .coerceAtMost(MAX_COUNT.toLong()).toInt()
            val lastUsed = maxOf(prev?.lastUsed ?: 0L, word.lastUsed.coerceAtLeast(0L))
            words[norm] = PersonalWord(prev?.text?.ifEmpty { clean } ?: clean, count, lastUsed)
            trimOldest(words, MAX_WORDS)
        }
        for (bigram in snapshot.bigrams) {
            val prev = cleanToken(bigram.previous) ?: continue
            val next = cleanToken(bigram.next) ?: continue
            val p = KeyboardData.normalizeWord(prev)
            val n = KeyboardData.normalizeWord(next)
            if (p.isEmpty() || n.isEmpty()) continue
            val key = bigramKey(p, n)
            val old = bigrams.remove(key)
            val count = ((old?.count ?: 0).toLong() + bigram.count.coerceAtLeast(1).toLong())
                .coerceAtMost(MAX_COUNT.toLong()).toInt()
            bigrams[key] = PersonalBigram(p, n, count)
            trimOldest(bigrams, MAX_BIGRAMS)
        }
        for (hint in snapshot.rejectedHints) {
            val orig = cleanToken(hint.original) ?: continue
            val sugg = cleanToken(hint.suggestion) ?: continue
            val o = KeyboardData.normalizeWord(orig)
            val s = KeyboardData.normalizeWord(sugg)
            if (o.isEmpty() || s.isEmpty() || o == s) continue
            val key = hintKey(o, s)
            val old = rejectedHints.remove(key)
            val count = ((old?.count ?: 0).toLong() + hint.count.coerceAtLeast(1).toLong())
                .coerceAtMost((MAX_HINT_REJECTIONS + 1).toLong()).toInt()
            rejectedHints[key] = RejectedHint(o, s, count)
            trimOldest(rejectedHints, MAX_REJECTED_HINTS)
        }
    }

    private data class RankedCandidate(
        val text: String,
        val wordCount: Int,
        val bigramCount: Int,
        val lastUsed: Long,
    )

    companion object {
        const val MAX_WORDS = 10_000
        const val MAX_BIGRAMS = 20_000
        const val MAX_REJECTED_HINTS = 2_000
        const val HINT_REJECTION_LIMIT = 2
        const val MAX_WORD_LENGTH = 64
        const val MAX_COUNT = 1_000_000
        const val WORD_WEIGHT = 100
        const val BIGRAM_WEIGHT = 150
        const val FIELD_SEPARATOR = '\u001F'
        private const val MAX_HINT_REJECTIONS = 5

        private fun bigramKey(previousNorm: String, nextNorm: String): String =
            previousNorm + FIELD_SEPARATOR + nextNorm

        private fun hintKey(originalNorm: String, suggestionNorm: String): String =
            originalNorm + FIELD_SEPARATOR + suggestionNorm

        private fun cleanToken(raw: String): String? {
            val clean = raw.trim()
            if (clean.isEmpty() || clean.length > MAX_WORD_LENGTH) return null
            if (clean.any { it.isWhitespace() || it.isISOControl() || it == FIELD_SEPARATOR }) return null
            return clean
        }

        private fun <T> trimOldest(map: LinkedHashMap<*, T>, limit: Int) {
            while (map.size > limit) {
                val it = map.entries.iterator()
                if (!it.hasNext()) break
                it.next()
                it.remove()
            }
        }
    }
}
