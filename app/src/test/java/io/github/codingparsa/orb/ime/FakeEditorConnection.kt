package io.github.codingparsa.orb.ime

/** A small in-memory editor that mirrors Android's InputConnection composing behaviour. */
class FakeEditorConnection(initial: String = "", cursor: Int = initial.length) : EditorConnection {
    val buffer = StringBuilder(initial)
    var cursor: Int = cursor.coerceIn(0, buffer.length)
    var composingStart: Int = -1
    var composingEnd: Int = -1

    var commitCalls = 0
    var setComposingCalls = 0
    var finishComposingCalls = 0
    var failSetComposing = false
    var failCommit = false
    var hideTextBeforeCursor = false

    val hasComposing: Boolean get() = composingStart >= 0 && composingStart != composingEnd

    private fun replaceRange(start: Int, end: Int, text: String) {
        buffer.replace(start, end, text)
        cursor = start + text.length
    }

    override fun textBeforeCursor(maxChars: Int): String? {
        if (hideTextBeforeCursor) return null
        if (maxChars <= 0) return ""
        val from = (cursor - maxChars).coerceAtLeast(0)
        return buffer.substring(from, cursor)
    }

    override fun textAfterCursor(maxChars: Int): String? {
        if (maxChars <= 0) return ""
        val to = (cursor + maxChars).coerceAtMost(buffer.length)
        return buffer.substring(cursor, to)
    }

    override fun setComposingText(text: String): Boolean {
        setComposingCalls++
        if (failSetComposing) return false
        if (hasComposing) {
            val start = composingStart
            replaceRange(composingStart, composingEnd, text)
            if (text.isEmpty()) {
                composingStart = -1
                composingEnd = -1
            } else {
                composingStart = start
                composingEnd = start + text.length
            }
        } else {
            val start = cursor
            replaceRange(start, start, text)
            if (text.isEmpty()) {
                composingStart = -1
                composingEnd = -1
            } else {
                composingStart = start
                composingEnd = start + text.length
            }
        }
        return true
    }

    override fun commitText(text: String): Boolean {
        commitCalls++
        if (failCommit) return false
        if (hasComposing) {
            replaceRange(composingStart, composingEnd, text)
        } else {
            replaceRange(cursor, cursor, text)
        }
        composingStart = -1
        composingEnd = -1
        return true
    }

    override fun finishComposingText(): Boolean {
        finishComposingCalls++
        // Like real editors: the composing text becomes ordinary text in place.
        composingStart = -1
        composingEnd = -1
        return true
    }

    /** Simulates the user tapping somewhere else in the field: composing is finalized and the cursor moves. */
    fun moveCursorTo(position: Int) {
        finishComposingText()
        cursor = position.coerceIn(0, buffer.length)
    }

    /** Simulates the app editing text (e.g. clearing the field) and moving the cursor. */
    fun replaceAll(text: String) {
        finishComposingText()
        buffer.setLength(0)
        buffer.append(text)
        cursor = text.length
    }

    fun text(): String = buffer.toString()
}
