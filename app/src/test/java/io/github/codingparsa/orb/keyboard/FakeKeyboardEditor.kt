package io.github.codingparsa.orb.keyboard

/** In-memory text field used to test [KeyboardController] without Android. */
class FakeKeyboardEditor(
    initialText: String = "",
    var capital: Boolean = false,
    var password: Boolean = false,
    var enterAction: EnterAction = EnterAction.NEWLINE,
    var clipboard: String? = null,
) : KeyboardEditor {
    val text: StringBuilder = StringBuilder(initialText)
    var cursor: Int = initialText.length
    private var composingStart: Int = -1
    private var composingText: String = ""
    val clipboardActions = ArrayList<ClipboardAction>()
    val cursorMoves = ArrayList<Int>()
    val performedEnters = ArrayList<EnterAction>()
    var lastComposing: String = ""
        private set
    var composingActive: Boolean = false
        private set

    fun composingValue(): String = if (composingActive) composingText else ""

    fun setText(value: String) {
        text.clear()
        text.append(value)
        cursor = value.length
        finishComposingText()
    }

    override fun textBeforeCursor(maxChars: Int): String? {
        val from = (cursor - maxChars).coerceAtLeast(0)
        return text.substring(from, cursor.coerceAtMost(text.length))
    }

    override fun setComposingText(text: String): Boolean {
        lastComposing = text
        if (composingActive && composingStart >= 0) {
            textReplace(composingStart, composingStart + composingText.length, text)
            cursor = composingStart + text.length
        } else {
            composingStart = cursor
            this.text.insert(cursor, text)
            cursor += text.length
        }
        composingText = text
        composingActive = text.isNotEmpty() || composingActive
        if (text.isEmpty()) {
            // Keep an empty composition span so a following commitText replaces nothing cleanly.
            composingText = ""
            composingActive = true
        }
        return true
    }

    override fun commitText(text: String): Boolean {
        if (composingActive && composingStart >= 0) {
            textReplace(composingStart, composingStart + composingText.length, text)
            cursor = composingStart + text.length
            composingStart = -1
            composingText = ""
            composingActive = false
        } else {
            this.text.insert(cursor, text)
            cursor += text.length
        }
        return true
    }

    override fun finishComposingText(): Boolean {
        composingStart = -1
        composingText = ""
        composingActive = false
        return true
    }

    override fun deleteBackward(codeUnits: Int): Boolean {
        if (codeUnits <= 0) return false
        if (composingActive && composingStart >= 0 && composingText.isNotEmpty()) {
            val from = (cursor - codeUnits).coerceAtLeast(composingStart)
            text.delete(from, cursor)
            composingText = text.substring(composingStart, cursor)
            if (composingText.isEmpty()) {
                composingStart = -1
                composingActive = false
            }
        } else {
            val from = (cursor - codeUnits).coerceAtLeast(0)
            text.delete(from, cursor)
            cursor = from
        }
        return true
    }

    override fun performEnter(action: EnterAction): Boolean {
        performedEnters.add(action)
        if (action == EnterAction.NEWLINE) {
            commitText("\n")
        }
        return true
    }

    override fun moveCursor(delta: Int): Boolean {
        cursorMoves.add(delta)
        finishComposingText()
        cursor = (cursor + delta).coerceIn(0, text.length)
        return true
    }

    override fun clipboardAction(action: ClipboardAction): Boolean {
        clipboardActions.add(action)
        when (action) {
            ClipboardAction.COPY -> clipboard = text.toString()
            ClipboardAction.CUT -> {
                clipboard = text.toString()
                text.clear()
                cursor = 0
            }
            ClipboardAction.PASTE -> clipboard?.let { commitText(it) }
            ClipboardAction.SELECT_ALL -> Unit
        }
        return true
    }

    override fun wantsCapital(): Boolean = capital
    override fun isPasswordField(): Boolean = password
    override fun enterAction(): EnterAction = enterAction

    private fun textReplace(start: Int, end: Int, replacement: String) {
        val safeStart = start.coerceIn(0, text.length)
        val safeEnd = end.coerceIn(safeStart, text.length)
        text.replace(safeStart, safeEnd, replacement)
    }
}
