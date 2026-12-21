package io.github.codingparsa.orb.keyboard

import androidx.compose.runtime.Immutable

@Immutable
data class Quote(
    val id: String,
    val language: String,
    val text: String,
    val author: String,
)

/** Procedural minimal transition styles used between quote slides. */
enum class QuoteEffect {
    LIGHTNING,
    FIRE,
    WIND,
    RAIN,
    SNOW,
    RIPPLE,
    WAVE,
    AURORA,
    STARDUST,
    PETALS,
    PIXELS,
    SMOKE,
    COMET,
    PRISM,
    INK,
    CONFETTI,
    BUBBLES,
    FEATHERS,
    CIRCUIT,
    SAND,
    LEAVES,
    BLOOM,
    ORBITS,
    SHIMMER,
}

object QuoteTransitionRules {
    const val SUPPORT_EVERY = 50
    const val MIN_QUOTE_MS = 15_000L
    const val MAX_QUOTE_MS = 22_000L
    const val MS_PER_CHAR = 40L
    const val SUPPORT_INTERVAL_MS = 15_000L
    const val TRANSITION_MS = 900L

    /** Slow, readable dwell time: 15–22 seconds scaling gently with quote length. */
    fun quoteDurationMs(textLength: Int): Long =
        (MIN_QUOTE_MS + textLength.coerceAtLeast(0) * MS_PER_CHAR).coerceIn(MIN_QUOTE_MS, MAX_QUOTE_MS)

    fun nextEffect(previous: QuoteEffect?, seed: Int): QuoteEffect {
        val all = QuoteEffect.entries
        if (all.size <= 1) return all.first()
        val size = all.size
        var index = ((seed % size) + size) % size
        if (previous != null && all[index] == previous) index = (index + 1) % size
        return all[index]
    }

    fun isSupportAfter(sequenceCount: Int): Boolean =
        sequenceCount > 0 && sequenceCount % SUPPORT_EVERY == 0
}

/** Offline quote catalog loaded lazily from per-language assets/keyboard/quotes/<lang>.txt. */
class QuoteCatalog(private val loadAsset: (String) -> String?) {
    private val cache = HashMap<String, List<Quote>>()

    fun quotesFor(languageCode: String?): List<Quote> {
        val canonical = canonicalLanguage(languageCode) ?: return emptyList()
        return cache.getOrPut(canonical) {
            parseLines(canonical, loadAsset("keyboard/quotes/$canonical.txt"))
        }
    }

    fun isRtl(languageCode: String?): Boolean =
        canonicalLanguage(languageCode) in RTL_LANGUAGES

    companion object {
        private val RTL_LANGUAGES = setOf("fa", "ar", "ur", "he")
        private const val SEP = '\u001F'

        fun canonicalLanguage(languageCode: String?): String? {
            val code = languageCode?.trim()?.lowercase() ?: return null
            if (code.isEmpty()) return null
            return when {
                code == "yue" || code.startsWith("zh") -> "zh"
                code.startsWith("ar") -> "ar"
                code.startsWith("ja") -> "ja"
                else -> code.substringBefore('-').substringBefore('_')
            }
        }

        /** Parses one asset file: each line is `quote text<US>author` (blank/malformed lines skipped). */
        fun parseLines(language: String, text: String?): List<Quote> {
            if (text.isNullOrBlank()) return emptyList()
            val out = ArrayList<Quote>()
            var index = 0
            for (raw in text.lineSequence()) {
                val line = raw.trim()
                if (line.isEmpty()) continue
                val sep = line.indexOf(SEP)
                if (sep <= 0 || sep >= line.length - 1) continue
                val quote = line.substring(0, sep).trim()
                val author = line.substring(sep + 1).trim()
                if (quote.isEmpty() || author.isEmpty()) continue
                index++
                out.add(Quote("$language-$index", language, quote, author))
            }
            return out
        }

        fun empty(): QuoteCatalog = QuoteCatalog { null }
    }
}
