package io.github.codingparsa.orb.keyboard

import androidx.compose.runtime.Immutable
import org.json.JSONObject
import java.util.Locale
import kotlin.math.abs
import kotlin.math.hypot

@Immutable
data class WordDictionary(
    val id: String,
    val words: List<String>,
    val normalized: List<String>,
    val ranks: Map<String, Int>,
) {
    private val normalizedSet: Set<String> by lazy { normalized.toHashSet() }

    fun contains(word: String): Boolean = KeyboardData.normalizeWord(word) in normalizedSet
    fun rankOf(word: String): Int = ranks[KeyboardData.normalizeWord(word)] ?: Int.MAX_VALUE
}

@Immutable
data class CjkCandidate(val simplified: String, val traditional: String)

@Immutable
data class SwipePoint(val x: Float, val y: Float)

/** Loads bundled keyboard assets through a platform-agnostic reader (assets in the app, files in tests). */
class KeyboardData(private val readAsset: (String) -> String?) {
    private val dictionaries = HashMap<String, WordDictionary?>()
    private val chinese: Map<String, List<CjkCandidate>> by lazy { loadChinese() }
    private val japanese: Map<String, List<String>> by lazy { loadJapanese() }

    fun dictionary(id: String?): WordDictionary? {
        if (id.isNullOrBlank()) return null
        return dictionaries.getOrPut(id) { loadDictionary(id) }
    }

    private fun loadDictionary(id: String): WordDictionary? {
        val text = readAsset("keyboard/dicts/$id.json") ?: return null
        return try {
            val root = JSONObject(text)
            val array = root.optJSONArray("w") ?: return null
            val words = ArrayList<String>(array.length())
            val normalized = ArrayList<String>(array.length())
            val ranks = HashMap<String, Int>(array.length() * 2)
            for (i in 0 until array.length()) {
                val w = array.optString(i)
                if (w.isBlank()) continue
                val n = normalizeWord(w)
                if (n.isEmpty()) continue
                words.add(w)
                normalized.add(n)
                if (n !in ranks) ranks[n] = i
            }
            WordDictionary(id, words, normalized, ranks)
        } catch (_: Exception) {
            null
        }
    }

    private fun loadChinese(): Map<String, List<CjkCandidate>> {
        val text = readAsset("keyboard/cjk_zh.json") ?: return emptyMap()
        return try {
            val root = JSONObject(text)
            val dict = root.optJSONObject("d") ?: return emptyMap()
            val out = HashMap<String, List<CjkCandidate>>(dict.length() * 2)
            val keys = dict.keys()
            while (keys.hasNext()) {
                val key = keys.next()
                val arr = dict.optJSONArray(key) ?: continue
                val list = ArrayList<CjkCandidate>(arr.length())
                for (i in 0 until arr.length()) {
                    val pair = arr.optJSONArray(i) ?: continue
                    val simp = pair.optString(0)
                    if (simp.isEmpty()) continue
                    val trad = pair.optString(1).ifEmpty { simp }
                    list.add(CjkCandidate(simp, trad))
                }
                if (list.isNotEmpty()) out[key] = list
            }
            out
        } catch (_: Exception) {
            emptyMap()
        }
    }

    private fun loadJapanese(): Map<String, List<String>> {
        val text = readAsset("keyboard/cjk_ja.json") ?: return emptyMap()
        return try {
            val root = JSONObject(text)
            val dict = root.optJSONObject("d") ?: return emptyMap()
            val out = HashMap<String, List<String>>(dict.length() * 2)
            val keys = dict.keys()
            while (keys.hasNext()) {
                val key = keys.next()
                val arr = dict.optJSONArray(key) ?: continue
                val list = ArrayList<String>(arr.length())
                for (i in 0 until arr.length()) {
                    val s = arr.optString(i)
                    if (s.isNotEmpty()) list.add(s)
                }
                if (list.isNotEmpty()) out[key] = list
            }
            out
        } catch (_: Exception) {
            emptyMap()
        }
    }

    fun chineseCandidates(pinyinKey: String): List<CjkCandidate> = chinese[pinyinKey].orEmpty()

    fun japaneseCandidates(reading: String): List<String> {
        val key = katakanaToHiragana(reading)
        return japanese[key].orEmpty()
    }

    companion object {
        /** Case-, whitespace- and Arabic-variant-insensitive form used for dictionary matching. */
        fun normalizeWord(word: String): String {
            val lowered = word.trim().lowercase(Locale.ROOT)
            val sb = StringBuilder(lowered.length)
            for (ch in lowered) {
                when (ch) {
                    'ي' -> sb.append('ی')
                    'ك' -> sb.append('ک')
                    'ى' -> sb.append('ی')
                    'ة' -> sb.append('ه')
                    else -> if (!ch.isWhitespace()) sb.append(ch)
                }
            }
            return sb.toString()
        }

        fun katakanaToHiragana(s: String): String = buildString {
            for (ch in s) {
                val cp = ch.code
                append(if (cp in 0x30A1..0x30F6) (cp - 0x60).toChar() else ch)
            }
        }
    }
}

/** Offline suggestions, autocorrect and swipe decoding shared by all languages. */
class SuggestionEngine(private val data: KeyboardData) {

    fun suggestions(prefix: String, dictId: String?, limit: Int = 3): List<String> {
        if (prefix.isBlank() || limit <= 0) return emptyList()
        val dict = data.dictionary(dictId) ?: return emptyList()
        val q = KeyboardData.normalizeWord(prefix)
        if (q.isEmpty()) return emptyList()
        val out = LinkedHashSet<String>()
        // Prefix matches are ranked by dictionary frequency order.
        for (i in dict.normalized.indices) {
            val n = dict.normalized[i]
            if (n.startsWith(q) && n != q) {
                out.add(dict.words[i])
                if (out.size >= limit) return out.toList()
            }
        }
        // Typo corrections (edit distance 1) for the remaining slots.
        val maxDist = if (q.length >= 7) 2 else 1
        for (i in dict.normalized.indices) {
            val n = dict.normalized[i]
            if (n == q || n in out) continue
            if (abs(n.length - q.length) > maxDist) continue
            if (editDistanceAtMost(q, n, maxDist)) {
                out.add(dict.words[i])
                if (out.size >= limit) break
            }
        }
        return out.toList()
    }

    /**
     * Returns the corrected word when the typed word is not in the dictionary and a close,
     * reasonably common candidate exists; otherwise returns the original word unchanged.
     */
    fun autocorrect(word: String, dictId: String?): String {
        val dict = data.dictionary(dictId) ?: return word
        val q = KeyboardData.normalizeWord(word)
        if (q.length <= 2 || dict.contains(word)) return word
        val maxDist = if (q.length >= 7) 2 else 1
        var best: String? = null
        var bestScore = Int.MAX_VALUE
        val first = q.first()
        val prefix2 = q.take(2)
        for (i in dict.normalized.indices) {
            val n = dict.normalized[i]
            if (n == q) return word
            if (abs(n.length - q.length) > maxDist) continue
            val rank = dict.ranks[n] ?: i
            if (!editDistanceAtMost(q, n, maxDist)) continue
            // Prefer candidates that keep the typed beginning; a close common word with a different
            // first letter (e.g. الان vs سلام for سلان) is usually a worse correction.
            var score = rank
            if (n.firstOrNull() != first) score += 1000
            if (!n.startsWith(prefix2)) score += 200
            if (score < bestScore) {
                bestScore = score
                best = dict.words[i]
            }
        }
        val correction = best ?: return word
        return matchCase(word, correction)
    }

    fun editDistanceAtMost(a: String, b: String, max: Int): Boolean = distanceAtMost(a, b, max)

    /**
     * Decodes a swipe gesture against the active dictionary.
     * [letterCenters] maps a lowercase key character to its normalized center (0..1 both axes).
     */
    fun swipe(
        points: List<SwipePoint>,
        letterCenters: Map<Char, SwipePoint>,
        dictId: String?,
        limit: Int = 4,
    ): List<String> {
        if (points.size < 2 || letterCenters.isEmpty()) return emptyList()
        val dict = data.dictionary(dictId) ?: return emptyList()
        val gesture = resample(simplify(points), SAMPLES)
        if (gesture.size < 2) return emptyList()
        val start = gesture.first()
        val end = gesture.last()
        val scored = ArrayList<Pair<Double, String>>()
        val total = dict.words.size.coerceAtLeast(1)
        for (i in dict.words.indices) {
            val word = dict.normalized[i]
            if (word.length < 2 || word.length > 24) continue
            var ok = true
            for (ch in word) {
                if (ch !in letterCenters) { ok = false; break }
            }
            if (!ok) continue
            // Collapse immediate repeated letters for geometry but keep them in the output word.
            val wordPoints = ArrayList<SwipePoint>(word.length)
            var last: Char? = null
            for (ch in word) {
                if (ch == last && ch in "aeiouy") continue
                wordPoints.add(letterCenters.getValue(ch))
                last = ch
            }
            if (wordPoints.isEmpty()) continue
            val sampled = resample(wordPoints, SAMPLES)
            var sum = 0.0
            for (k in sampled.indices) {
                sum += hypot(
                    (gesture[k].x - sampled[k].x).toDouble(),
                    (gesture[k].y - sampled[k].y).toDouble(),
                )
            }
            val shape = sum / sampled.size
            val startD = hypot((start.x - sampled.first().x).toDouble(), (start.y - sampled.first().y).toDouble())
            val endD = hypot((end.x - sampled.last().x).toDouble(), (end.y - sampled.last().y).toDouble())
            val freqBonus = 0.05 * (1.0 - i.toDouble() / total)
            val score = shape + 0.55 * startD + 0.55 * endD - freqBonus
            scored.add(score to dict.words[i])
        }
        return scored.sortedBy { it.first }.take(limit).map { it.second }
    }

    private fun simplify(points: List<SwipePoint>): List<SwipePoint> {
        val out = ArrayList<SwipePoint>()
        for (p in points) {
            if (out.isEmpty()) {
                out.add(p)
            } else {
                val last = out.last()
                if (hypot((p.x - last.x).toDouble(), (p.y - last.y).toDouble()) > 0.006) out.add(p)
            }
        }
        return out
    }

    private fun resample(points: List<SwipePoint>, count: Int): List<SwipePoint> {
        if (points.isEmpty()) return emptyList()
        if (points.size == 1) return List(count) { points[0] }
        val cumulative = DoubleArray(points.size)
        for (i in 1 until points.size) {
            cumulative[i] = cumulative[i - 1] + hypot(
                (points[i].x - points[i - 1].x).toDouble(),
                (points[i].y - points[i - 1].y).toDouble(),
            )
        }
        val total = cumulative.last()
        if (total <= 1e-9) return List(count) { points[0] }
        val out = ArrayList<SwipePoint>(count)
        var seg = 1
        for (i in 0 until count) {
            val target = total * i / (count - 1).coerceAtLeast(1)
            while (seg < points.size - 1 && cumulative[seg] < target) seg++
            val prevC = cumulative[seg - 1]
            val segLen = cumulative[seg] - prevC
            val t = if (segLen <= 1e-9) 0.0 else ((target - prevC) / segLen).coerceIn(0.0, 1.0)
            val a = points[seg - 1]
            val b = points[seg]
            out.add(SwipePoint((a.x + (b.x - a.x) * t).toFloat(), (a.y + (b.y - a.y) * t).toFloat()))
        }
        return out
    }

    private fun matchCase(original: String, corrected: String): String {
        if (original.isEmpty()) return corrected
        if (original.all { !it.isLetter() || it.isUpperCase() } && original.any { it.isLetter() }) {
            return corrected.uppercase(Locale.ROOT)
        }
        if (original.first().isUpperCase()) {
            return corrected.replaceFirstChar { it.uppercase(Locale.ROOT) }
        }
        return corrected
    }

    private companion object {
        const val SAMPLES = 16

        /** Bounded Levenshtein check (Damerau transposition counts as one edit). */
        fun distanceAtMost(a: String, b: String, max: Int): Boolean {
            if (abs(a.length - b.length) > max) return false
            if (a == b) return true
            if (max <= 0) return false
            val n = a.length
            val m = b.length
            var prev2 = IntArray(m + 1)
            var prev = IntArray(m + 1) { it }
            for (i in 1..n) {
                val cur = IntArray(m + 1)
                cur[0] = i
                var rowMin = cur[0]
                for (j in 1..m) {
                    val cost = if (a[i - 1] == b[j - 1]) 0 else 1
                    var v = minOf(prev[j] + 1, cur[j - 1] + 1, prev[j - 1] + cost)
                    if (i > 1 && j > 1 && a[i - 1] == b[j - 2] && a[i - 2] == b[j - 1]) {
                        v = minOf(v, prev2[j - 2] + 1)
                    }
                    cur[j] = v
                    if (v < rowMin) rowMin = v
                }
                if (rowMin > max) return false
                prev2 = prev
                prev = cur
            }
            return prev[m] <= max
        }
    }
}
