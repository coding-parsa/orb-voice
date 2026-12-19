package io.github.codingparsa.orb.engine

/** Rules for spacing a dictated transcript around whatever is already in the text field. */
object SeparatorRules {
    /**
     * Punctuation and brackets after which dictation should start without a space:
     * opening brackets/quotes. Includes ASCII, typographic and CJK forms.
     */
    private val OPENING = "([{<«“„‘‚（［｛【「『《〈〔¡¿".toSet()

    /**
     * Punctuation/brackets after which no trailing space should be added:
     * sentence/clause punctuation and closing brackets/quotes. Includes ASCII, typographic and CJK forms.
     */
    private val CLOSING = ".,!?;:)]}>»”’…。，、！？；：）］｝】」』》〉〕\"".toSet()

    fun needsLeadingSpace(before: Char?): Boolean =
        before != null && !before.isWhitespace() && before !in OPENING

    fun needsTrailingSpace(after: Char?): Boolean =
        after != null && !after.isWhitespace() && after !in CLOSING

    /**
     * Wraps [transcript] with the leading/trailing separator spaces needed against the characters
     * that were adjacent to the original cursor. An empty transcript always returns "".
     */
    fun wrap(transcript: String, before: Char?, after: Char?): String {
        if (transcript.isEmpty()) return ""
        val sb = StringBuilder(transcript.length + 2)
        if (needsLeadingSpace(before)) sb.append(' ')
        sb.append(transcript)
        if (needsTrailingSpace(after)) sb.append(' ')
        return sb.toString()
    }
}
