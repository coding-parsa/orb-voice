package io.github.codingparsa.orb.keyboard

/**
 * Compact, versioned text encoding for [PersonalLanguageSnapshot]. Lines with unknown tags or
 * malformed numbers are ignored so a partially corrupt private pref never crashes the keyboard.
 */
object PersonalLanguageCodec {
    private const val VERSION = "orb-personal-v1"
    private const val TAG_WORD = "W"
    private const val TAG_BIGRAM = "B"
    private const val TAG_REJECTED = "R"
    private const val SEP = PersonalLanguageModel.FIELD_SEPARATOR
    private const val MAX_LINES = 100_000

    fun encode(snapshot: PersonalLanguageSnapshot): String {
        val sb = StringBuilder()
        sb.append(VERSION).append('\n')
        for (word in snapshot.words.take(PersonalLanguageModel.MAX_WORDS)) {
            if (!validField(word.text) || word.count <= 0 || word.lastUsed < 0) continue
            sb.append(TAG_WORD).append(SEP)
                .append(word.text).append(SEP)
                .append(word.count).append(SEP)
                .append(word.lastUsed).append('\n')
        }
        for (bigram in snapshot.bigrams.take(PersonalLanguageModel.MAX_BIGRAMS)) {
            if (!validField(bigram.previous) || !validField(bigram.next) || bigram.count <= 0) continue
            sb.append(TAG_BIGRAM).append(SEP)
                .append(bigram.previous).append(SEP)
                .append(bigram.next).append(SEP)
                .append(bigram.count).append('\n')
        }
        for (hint in snapshot.rejectedHints.take(PersonalLanguageModel.MAX_REJECTED_HINTS)) {
            if (!validField(hint.original) || !validField(hint.suggestion) || hint.count <= 0) continue
            sb.append(TAG_REJECTED).append(SEP)
                .append(hint.original).append(SEP)
                .append(hint.suggestion).append(SEP)
                .append(hint.count).append('\n')
        }
        return sb.toString()
    }

    fun decode(raw: String?): PersonalLanguageSnapshot {
        if (raw.isNullOrBlank()) return PersonalLanguageSnapshot()
        val words = ArrayList<PersonalWord>()
        val bigrams = ArrayList<PersonalBigram>()
        val rejected = ArrayList<RejectedHint>()
        var sawVersion = false
        var lines = 0
        for (line in raw.lineSequence()) {
            if (lines++ > MAX_LINES) break
            if (!sawVersion) {
                if (line == VERSION) sawVersion = true
                continue
            }
            if (line.isBlank()) continue
            val parts = line.split(SEP)
            when (parts.firstOrNull()) {
                TAG_WORD -> {
                    if (parts.size != 4) continue
                    val text = parts[1]
                    val count = parts[2].toIntOrNull()
                    val lastUsed = parts[3].toLongOrNull()
                    if (!validField(text) || count == null || count <= 0 || lastUsed == null) continue
                    words.add(PersonalWord(text, count.coerceAtMost(PersonalLanguageModel.MAX_COUNT), lastUsed))
                    if (words.size > PersonalLanguageModel.MAX_WORDS) words.removeAt(0)
                }
                TAG_BIGRAM -> {
                    if (parts.size != 4) continue
                    val prev = parts[1]
                    val next = parts[2]
                    val count = parts[3].toIntOrNull()
                    if (!validField(prev) || !validField(next) || count == null || count <= 0) continue
                    bigrams.add(PersonalBigram(prev, next, count.coerceAtMost(PersonalLanguageModel.MAX_COUNT)))
                    if (bigrams.size > PersonalLanguageModel.MAX_BIGRAMS) bigrams.removeAt(0)
                }
                TAG_REJECTED -> {
                    if (parts.size != 4) continue
                    val orig = parts[1]
                    val sugg = parts[2]
                    val count = parts[3].toIntOrNull()
                    if (!validField(orig) || !validField(sugg) || count == null || count <= 0) continue
                    rejected.add(RejectedHint(orig, sugg, count.coerceAtMost(10)))
                    if (rejected.size > PersonalLanguageModel.MAX_REJECTED_HINTS) rejected.removeAt(0)
                }
                else -> Unit
            }
        }
        if (!sawVersion) return PersonalLanguageSnapshot()
        return PersonalLanguageSnapshot(words.toList(), bigrams.toList(), rejected.toList())
    }

    private fun validField(s: String): Boolean =
        s.isNotEmpty() && s.length <= PersonalLanguageModel.MAX_WORD_LENGTH &&
            s.none { it == '\n' || it == '\r' || it == SEP }
}
