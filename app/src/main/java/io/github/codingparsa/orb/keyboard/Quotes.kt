package io.github.codingparsa.orb.keyboard

import androidx.compose.runtime.Immutable
import org.json.JSONObject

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
    const val QUOTE_INTERVAL_MS = 8000L
    const val SUPPORT_INTERVAL_MS = 10000L
    const val TRANSITION_MS = 900L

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

/** Offline, original-language quote catalog loaded from assets/keyboard/quotes.json. */
class QuoteCatalog private constructor(private val byLanguage: Map<String, List<Quote>>) {
    fun languages(): Set<String> = byLanguage.keys

    fun quotesFor(languageCode: String?): List<Quote> {
        val canonical = canonicalLanguage(languageCode) ?: return emptyList()
        return byLanguage[canonical] ?: emptyList()
    }

    fun isRtl(languageCode: String?): Boolean =
        canonicalLanguage(languageCode) in RTL_LANGUAGES

    fun totalQuotes(): Int = byLanguage.values.sumOf { it.size }

    companion object {
        private val RTL_LANGUAGES = setOf("fa", "ar", "ur", "he")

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

        fun parse(json: String): QuoteCatalog {
            return try {
                val root = JSONObject(json)
                val languages = root.optJSONObject("languages") ?: return QuoteCatalog(emptyMap())
                val out = LinkedHashMap<String, List<Quote>>()
                val keys = languages.keys()
                while (keys.hasNext()) {
                    val lang = keys.next().trim().lowercase()
                    val arr = languages.optJSONArray(lang) ?: continue
                    val list = ArrayList<Quote>(arr.length())
                    for (i in 0 until arr.length()) {
                        val obj = arr.optJSONObject(i) ?: continue
                        val text = obj.optString("text").trim()
                        val author = obj.optString("author").trim()
                        if (text.isEmpty() || author.isEmpty()) continue
                        list.add(Quote("$lang-${i + 1}", lang, text, author))
                    }
                    if (list.isNotEmpty()) out[lang] = list
                }
                QuoteCatalog(out)
            } catch (_: Exception) {
                QuoteCatalog(emptyMap())
            }
        }
    }
}
