package io.github.codingparsa.orb.keyboard

import org.junit.Assert.assertEquals
import org.junit.Test

class EnterKeyPolicyTest {
    @Test
    fun multilineEditorsAlwaysInsertNewlineEvenWhenAnImeActionIsSet() {
        for (action in 0..7) {
            assertEquals(EnterAction.NEWLINE, EnterKeyPolicy.resolve(multiline = true, maskedImeAction = action))
        }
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
