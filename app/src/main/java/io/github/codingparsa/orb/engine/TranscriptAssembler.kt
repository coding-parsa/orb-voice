package io.github.codingparsa.orb.engine

import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject

/**
 * Turns TinyASR's JSON event arrays into append-only committed text plus one replaceable partial.
 *
 * Events (see include/tinyasr.h):
 *  - commit:  {"type":"commit","words":[...]}   final words, appended
 *  - replace: {"type":"replace","words":[...]}  replaces all committed words (only at finish with tinypar)
 *  - partial: {"type":"partial","open":[...],"tail":[...]} replaces the previous partial
 *  - language / eou: noted, no text change
 *
 * A word is {"text": "...", "join": true} where join=true means "written with no space before it".
 * Word text is kept exactly as UTF-16 via org.json, so non-BMP characters survive.
 */
class TranscriptAssembler {
    var committed: String = ""
        private set

    private var partial: String = ""
    private var partialJoinsPrevious: Boolean = false

    val partialText: String get() = partial

    /** Committed text plus the open partial, as it should appear in the editor right now. */
    val displayText: String get() = combine(committed, partial, partialJoinsPrevious)

    /** Text to commit when dictation ends. */
    val finalText: String get() = displayText

    fun reset() {
        committed = ""
        partial = ""
        partialJoinsPrevious = false
    }

    /**
     * Applies a JSON array of events. Returns true if the displayed text changed.
     * @throws JSONException if [json] is not a valid JSON array.
     */
    @Throws(JSONException::class)
    fun apply(json: String): Boolean {
        val beforeCommitted = committed
        val beforePartial = partial
        val beforeJoin = partialJoinsPrevious
        val events = JSONArray(json)
        for (i in 0 until events.length()) {
            val event = events.optJSONObject(i) ?: continue
            when (event.optString("type")) {
                "commit" -> {
                    val words = event.optJSONArray("words") ?: continue
                    val joined = joinWords(words)
                    if (joined.text.isNotEmpty()) {
                        committed = combine(committed, joined.text, joined.joinsPrevious)
                    }
                    clearPartial()
                }
                "replace" -> {
                    val words = event.optJSONArray("words") ?: continue
                    committed = joinWords(words).text
                    clearPartial()
                }
                "partial" -> {
                    val open = joinWords(event.optJSONArray("open"))
                    val tail = joinWords(event.optJSONArray("tail"))
                    partialJoinsPrevious = when {
                        open.text.isNotEmpty() -> open.joinsPrevious
                        tail.text.isNotEmpty() -> tail.joinsPrevious
                        else -> false
                    }
                    partial = when {
                        open.text.isEmpty() -> tail.text
                        tail.text.isEmpty() -> open.text
                        tail.joinsPrevious -> open.text + tail.text
                        else -> open.text + " " + tail.text
                    }
                }
                else -> Unit // "language", "eou" and any future event types do not change text here.
            }
        }
        return committed != beforeCommitted ||
            partial != beforePartial ||
            partialJoinsPrevious != beforeJoin
    }

    private fun clearPartial() {
        partial = ""
        partialJoinsPrevious = false
    }

    private data class Joined(val text: String, val joinsPrevious: Boolean)

    private fun joinWords(words: JSONArray?): Joined {
        if (words == null) return Joined("", false)
        val sb = StringBuilder()
        var first = true
        var joinsPrevious = false
        for (i in 0 until words.length()) {
            val w = words.optJSONObject(i) ?: continue
            val text = w.optString("text")
            if (text.isEmpty() || text.isBlank()) continue
            val join = w.optBoolean("join", false)
            if (first) {
                joinsPrevious = join
                first = false
            } else if (!join) {
                sb.append(' ')
            }
            sb.append(text)
        }
        return Joined(sb.toString(), joinsPrevious)
    }

    companion object {
        /** Joins [addition] after [prefix], inserting one space unless [joins] asks to attach directly. */
        fun combine(prefix: String, addition: String, joins: Boolean): String = when {
            addition.isEmpty() -> prefix
            prefix.isEmpty() -> addition
            joins -> prefix + addition
            else -> "$prefix $addition"
        }
    }
}
