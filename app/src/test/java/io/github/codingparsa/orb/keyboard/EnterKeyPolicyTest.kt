package io.github.codingparsa.orb.keyboard

import org.junit.Assert.assertEquals
import org.junit.Test

class EnterKeyPolicyTest {
    @Test
    fun multilineEditorsAlwaysInsertNewlineEvenWhenAnImeActionIsSet() {
        for (action in 0..7) {
            if (action == 2 || action == 3) continue
            assertEquals(EnterAction.NEWLINE, EnterKeyPolicy.resolve(multiline = true, maskedImeAction = action))
        }
    }

    @Test
    fun multilineSearchAndGoFieldsKeepTheirExplicitNavigationAction() {
        // The Google app search bar reports TYPE_TEXT_FLAG_MULTI_LINE together with
        // imeOptions=IME_ACTION_SEARCH (0x10000003), and must still search on Enter.
        assertEquals(EnterAction.SEARCH, EnterKeyPolicy.resolve(multiline = true, maskedImeAction = 3))
        assertEquals(EnterAction.SEARCH, EnterKeyPolicy.resolve(multiline = true, maskedImeAction = 0x10000003 and 0xff))
        assertEquals(EnterAction.GO, EnterKeyPolicy.resolve(multiline = true, maskedImeAction = 2))
    }

    @Test
    fun singleLineEditorsKeepExplicitActionsAndDefaultToNewline() {
        assertEquals(EnterAction.GO, EnterKeyPolicy.resolve(false, 2))
        assertEquals(EnterAction.SEARCH, EnterKeyPolicy.resolve(false, 3))
        assertEquals(EnterAction.SEND, EnterKeyPolicy.resolve(false, 4))
        assertEquals(EnterAction.NEXT, EnterKeyPolicy.resolve(false, 5))
        assertEquals(EnterAction.DONE, EnterKeyPolicy.resolve(false, 6))
        // Unspecified / None / unknown never map to NONE/raw ENTER that closes the keyboard.
        assertEquals(EnterAction.NEWLINE, EnterKeyPolicy.resolve(false, 0))
        assertEquals(EnterAction.NEWLINE, EnterKeyPolicy.resolve(false, 1))
        assertEquals(EnterAction.NEWLINE, EnterKeyPolicy.resolve(false, 99))
    }
}
