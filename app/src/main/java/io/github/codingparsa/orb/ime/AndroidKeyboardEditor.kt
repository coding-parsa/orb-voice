package io.github.codingparsa.orb.ime

import android.content.ClipboardManager
import android.content.Context
import android.text.InputType
import android.view.KeyEvent
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputConnection
import io.github.codingparsa.orb.keyboard.ClipboardAction
import io.github.codingparsa.orb.keyboard.EnterAction
import io.github.codingparsa.orb.keyboard.KeyboardEditor

/** [KeyboardEditor] backed by the focused field's [InputConnection]; every call is guarded. */
class AndroidKeyboardEditor(
    private val connection: InputConnection,
    private val info: EditorInfo?,
    context: Context,
) : KeyboardEditor {
    private val appContext = context.applicationContext

    override fun textBeforeCursor(maxChars: Int): String? =
        try {
            connection.getTextBeforeCursor(maxChars, 0)?.toString()
        } catch (_: Throwable) {
            null
        }

    override fun setComposingText(text: String): Boolean =
        try {
            connection.setComposingText(text, 1)
        } catch (_: Throwable) {
            false
        }

    override fun commitText(text: String): Boolean =
        try {
            connection.commitText(text, 1)
        } catch (_: Throwable) {
            false
        }

    override fun finishComposingText(): Boolean =
        try {
            connection.finishComposingText()
        } catch (_: Throwable) {
            false
        }

    override fun deleteBackward(codeUnits: Int): Boolean {
        if (codeUnits <= 0) return false
        val deleted = try {
            connection.deleteSurroundingText(codeUnits, 0)
        } catch (_: Throwable) {
            false
        }
        if (deleted) return true
        return sendKey(KeyEvent.KEYCODE_DEL)
    }

    override fun performEnter(action: EnterAction): Boolean {
        if (action == EnterAction.NEWLINE) {
            return commitText("\n")
        }
        val imeAction = when (action) {
            EnterAction.SEND -> EditorInfo.IME_ACTION_SEND
            EnterAction.SEARCH -> EditorInfo.IME_ACTION_SEARCH
            EnterAction.GO -> EditorInfo.IME_ACTION_GO
            EnterAction.DONE -> EditorInfo.IME_ACTION_DONE
            EnterAction.NEXT -> EditorInfo.IME_ACTION_NEXT
            EnterAction.NONE, EnterAction.NEWLINE -> EditorInfo.IME_ACTION_NONE
        }
        val ok = try {
            connection.performEditorAction(imeAction)
        } catch (_: Throwable) {
            false
        }
        return if (ok) true else sendKey(KeyEvent.KEYCODE_ENTER)
    }

    override fun moveCursor(delta: Int): Boolean {
        if (delta == 0) return false
        val key = if (delta < 0) KeyEvent.KEYCODE_DPAD_LEFT else KeyEvent.KEYCODE_DPAD_RIGHT
        var ok = true
        repeat(kotlin.math.abs(delta)) {
            if (!sendKey(key)) ok = false
        }
        return ok
    }

    override fun clipboardAction(action: ClipboardAction): Boolean {
        val id = when (action) {
            ClipboardAction.COPY -> android.R.id.copy
            ClipboardAction.CUT -> android.R.id.cut
            ClipboardAction.PASTE -> android.R.id.paste
            ClipboardAction.SELECT_ALL -> android.R.id.selectAll
        }
        val ok = try {
            connection.performContextMenuAction(id)
        } catch (_: Throwable) {
            false
        }
        if (ok) return true
        if (action == ClipboardAction.PASTE) {
            val text = try {
                val cm = appContext.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                cm?.primaryClip?.getItemAt(0)?.coerceToText(appContext)?.toString()
            } catch (_: Throwable) {
                null
            }
            if (text != null) return commitText(text)
        }
        return false
    }

    override fun wantsCapital(): Boolean {
        val info = info ?: return false
        return try {
            val modes = InputType.TYPE_TEXT_FLAG_CAP_CHARACTERS or
                InputType.TYPE_TEXT_FLAG_CAP_WORDS or
                InputType.TYPE_TEXT_FLAG_CAP_SENTENCES
            connection.getCursorCapsMode(modes) != 0
        } catch (_: Throwable) {
            false
        }
    }

    override fun isPasswordField(): Boolean {
        val type = info?.inputType ?: return false
        val variation = type and InputType.TYPE_MASK_VARIATION
        if ((type and InputType.TYPE_MASK_CLASS) != InputType.TYPE_CLASS_TEXT) return variation == InputType.TYPE_TEXT_VARIATION_PASSWORD ||
            variation == InputType.TYPE_TEXT_VARIATION_WEB_PASSWORD ||
            variation == InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD
        return variation == InputType.TYPE_TEXT_VARIATION_PASSWORD ||
            variation == InputType.TYPE_TEXT_VARIATION_WEB_PASSWORD ||
            variation == InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD
    }

    override fun enterAction(): EnterAction {
        val info = info ?: return EnterAction.NEWLINE
        val type = info.inputType
        val multiline = (type and InputType.TYPE_MASK_CLASS) == InputType.TYPE_CLASS_TEXT &&
            (type and InputType.TYPE_TEXT_FLAG_MULTI_LINE) != 0
        val action = info.imeOptions and EditorInfo.IME_MASK_ACTION
        return when (action) {
            EditorInfo.IME_ACTION_SEND -> EnterAction.SEND
            EditorInfo.IME_ACTION_SEARCH -> EnterAction.SEARCH
            EditorInfo.IME_ACTION_GO -> EnterAction.GO
            EditorInfo.IME_ACTION_DONE -> EnterAction.DONE
            EditorInfo.IME_ACTION_NEXT -> EnterAction.NEXT
            else -> if (multiline) EnterAction.NEWLINE else EnterAction.NONE
        }
    }

    private fun sendKey(keyCode: Int): Boolean = try {
        val down = KeyEvent(KeyEvent.ACTION_DOWN, keyCode)
        val up = KeyEvent(KeyEvent.ACTION_UP, keyCode)
        connection.sendKeyEvent(down) && connection.sendKeyEvent(up)
    } catch (_: Throwable) {
        false
    }
}
