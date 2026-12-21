package io.github.codingparsa.orb.keyboard

/**
 * Picks the Enter key behavior from the editor's flags. Multiline editors always insert a
 * newline (messaging apps such as Telegram report a SEND/unspecified action on multiline
 * fields, which used to close the keyboard instead of adding a line). Single-line fields
 * keep explicit IME actions (Search/Go/Send/Next/Done) and fall back to newline otherwise.
 */
object EnterKeyPolicy {
    private const val IME_ACTION_GO = 2
    private const val IME_ACTION_SEARCH = 3
    private const val IME_ACTION_SEND = 4
    private const val IME_ACTION_NEXT = 5
    private const val IME_ACTION_DONE = 6

    fun resolve(multiline: Boolean, maskedImeAction: Int): EnterAction {
        if (multiline) return EnterAction.NEWLINE
        return when (maskedImeAction) {
            IME_ACTION_GO -> EnterAction.GO
            IME_ACTION_SEARCH -> EnterAction.SEARCH
            IME_ACTION_SEND -> EnterAction.SEND
            IME_ACTION_NEXT -> EnterAction.NEXT
            IME_ACTION_DONE -> EnterAction.DONE
            else -> EnterAction.NEWLINE
        }
    }
}
