package io.github.codingparsa.orb.keyboard

/**
 * BiDi helpers for keyboard copy shown inside the always-LTR keyboard window.
 * Wrapping Latin brand/name runs in LRI…PDI keeps e.g. "Orb" intact inside RTL text.
 */
object BidiText {
    private const val LRI = '\u2066'
    private const val PDI = '\u2069'

    private fun isLatinCore(ch: Char): Boolean =
        ch in 'A'..'Z' || ch in 'a'..'z' || ch in '0'..'9'

    private fun isLatinJoiner(ch: Char): Boolean = ch == '\'' || ch == '\u2019' || ch == '-' || ch == '_'

    /** Wraps each Latin/digit phrase in Unicode isolates; already-isolated runs are left untouched. */
    fun isolateLatinRuns(text: String): String {
        if (text.isEmpty()) return text
        val out = StringBuilder(text.length + 8)
        var i = 0
        while (i < text.length) {
            if (!isLatinCore(text[i])) {
                out.append(text[i])
                i++
                continue
            }
            val runStart = i
            var runEnd = i
            while (runEnd < text.length) {
                var j = runEnd
                when {
                    isLatinCore(text[j]) -> j++
                    isLatinJoiner(text[j]) && j + 1 < text.length && isLatinCore(text[j + 1]) -> j += 2
                    else -> {
                        // Keep spaces between Latin words in one LTR isolate so word order is preserved.
                        var k = j
                        while (k < text.length && text[k] == ' ') k++
                        if (k > j && k < text.length && isLatinCore(text[k])) {
                            j = k
                        } else {
                            break
                        }
                    }
                }
                // consume the rest of the Latin word
                while (j < text.length && isLatinCore(text[j])) j++
                runEnd = j
            }
            // trim trailing spaces if any slipped in
            while (runEnd > runStart && text[runEnd - 1] == ' ') runEnd--
            val alreadyIsolated = runStart > 0 && text[runStart - 1] == LRI &&
                runEnd < text.length && text[runEnd] == PDI
            if (alreadyIsolated) {
                out.append(text, runStart, runEnd)
            } else {
                out.append(LRI).append(text, runStart, runEnd).append(PDI)
            }
            i = runEnd
        }
        return out.toString()
    }

    fun forRtl(text: String, rtl: Boolean): String = if (rtl) isolateLatinRuns(text) else text

    /** True when the text itself contains Hebrew/Arabic-script characters. */
    fun containsRtl(text: String): Boolean = text.any { ch ->
        ch in '\u0590'..'\u08FF' || ch in '\uFB1D'..'\uFDFF' || ch in '\uFE70'..'\uFEFF'
    }
}
