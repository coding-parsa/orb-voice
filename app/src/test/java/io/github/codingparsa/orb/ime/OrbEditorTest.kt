package io.github.codingparsa.orb.ime

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class OrbEditorTest {
    private fun editorOn(text: String, cursor: Int = text.length): Pair<OrbEditor, FakeEditorConnection> {
        val conn = FakeEditorConnection(text, cursor)
        return OrbEditor(conn) to conn
    }

    /** Dictates [transcript] through compose + finish and returns the resulting field text. */
    private fun dictate(initial: String, cursor: Int, transcript: String): Pair<String, FinishOutcome> {
        val (editor, conn) = editorOn(initial, cursor)
        editor.update(transcript)
        val outcome = editor.finish(transcript, connectionIsCurrent = true)
        return conn.text() to outcome
    }

    @Test
    fun emptyFieldComposesLiveAndCommitsOnceAtFinish() {
        val (editor, conn) = editorOn("")
        editor.update("hello")
        assertTrue(editor.hasComposingText)
        assertEquals("hello", conn.text())
        assertTrue(conn.hasComposing)
        assertEquals(0, conn.commitCalls)

        editor.update("hello world")
        assertEquals("hello world", conn.text())
        assertEquals(2, conn.setComposingCalls)
        assertEquals(0, conn.commitCalls)

        assertEquals(FinishOutcome.INSERTED, editor.finish("hello world", true))
        assertEquals("hello world", conn.text())
        assertEquals(1, conn.commitCalls)
        assertFalse(conn.hasComposing)
        assertTrue(conn.finishComposingCalls >= 1)
    }

    @Test
    fun redundantUpdatesDoNotTouchTheConnection() {
        val (editor, conn) = editorOn("")
        editor.update("hi")
        val calls = conn.setComposingCalls
        editor.update("hi")
        editor.update("hi")
        assertEquals(calls, conn.setComposingCalls)
    }

    @Test
    fun addsSeparatorSpacesAroundExistingText() {
        // Cursor in the middle of "Hillo": after 'i' (letter) and before 'l' (letter).
        val (editor, conn) = editorOn("Hillo", cursor = 2)
        editor.update("world")
        assertEquals("Hi worldllo", conn.text())
        assertEquals(FinishOutcome.INSERTED, editor.finish("world", true))
        assertEquals("Hi world llo", conn.text())
        assertEquals(-1, conn.composingStart)
    }

    @Test
    fun noLeadingSpaceAtStartOrAfterSpaceOrOpeningBracket() {
        val cases = listOf(
            Triple("", 0, "abc"),          // empty field
            Triple("say ", 4, "say abc"),  // after a space
            Triple("(\n", 2, "(\nabc"),    // after a newline
            Triple("«", 1, "«abc"),        // after opening guillemet
            Triple("（", 1, "（abc"),       // after CJK opening bracket
            Triple("“", 1, "“abc"),        // after opening curly quote
            Triple("¿", 1, "¿abc"),        // after inverted question mark
            Triple("tab\t", 4, "tab\tabc"), // after a tab
        )
        for ((initial, cursor, expected) in cases) {
            val (text, outcome) = dictate(initial, cursor, "abc")
            assertEquals(FinishOutcome.INSERTED, outcome)
            assertEquals("initial=<$initial> cursor=$cursor", expected, text)
        }
    }

    @Test
    fun addsLeadingSpaceAfterWordAndClosingPunctuation() {
        val cases = listOf(
            Triple("hello", 5, "hello abc"),
            Triple("hello.", 6, "hello. abc"),
            Triple("end)", 4, "end) abc"),
            Triple("done!", 5, "done! abc"),
            Triple("“quote”", 7, "“quote” abc"),
            Triple("question?", 9, "question? abc"),
            Triple("part;", 5, "part; abc"),
        )
        for ((initial, cursor, expected) in cases) {
            val (text, outcome) = dictate(initial, cursor, "abc")
            assertEquals(FinishOutcome.INSERTED, outcome)
            assertEquals("initial=<$initial> cursor=$cursor", expected, text)
        }
    }

    @Test
    fun trailingSpaceFollowsOriginalCharacterAfterCursor() {
        // initial, cursor, expected buffer after dictating "abc"
        data class Row(val initial: String, val cursor: Int, val expected: String, val final: String)

        val rows = listOf(
            // Cursor before a letter: no leading space, trailing space added at commit.
            Row("text", 0, "abctext", "abc text"),
            // Cursor before a space: no separators at all.
            Row(" world", 0, "abc world", "abc world"),
            // Cursor after a space and before 'w': trailing space at commit.
            Row(" world", 1, " abcworld", " abc world"),
            // Before sentence punctuation: no leading space, no trailing space.
            Row(".", 0, "abc.", "abc."),
            Row(", next", 0, "abc, next", "abc, next"),
            Row("! yes", 0, "abc! yes", "abc! yes"),
            // Before closing brackets/quotes: no trailing space.
            Row(")", 0, "abc)", "abc)"),
            Row("]", 0, "abc]", "abc]"),
            Row("\"", 0, "abc\"", "abc\""),
            Row("”", 0, "abc”", "abc”"),
            Row("…", 0, "abc…", "abc…"),
            Row("。", 0, "abc。", "abc。"),
            Row("）」", 0, "abc）」", "abc）」"),
            // End of field after a word: leading space, no trailing.
            Row("next", 4, "next abc", "next abc"),
            // Middle of a word: both spaces appear by commit time.
            Row("Hillo", 2, "Hi abcllo", "Hi abc llo"),
            // Empty field: neither.
            Row("", 0, "abc", "abc"),
        )
        for (row in rows) {
            val (editor, conn) = editorOn(row.initial, row.cursor)
            editor.update("abc")
            assertEquals("live <${row.initial}>@${row.cursor}", row.expected, conn.text())
            assertEquals(FinishOutcome.INSERTED, editor.finish("abc", true))
            assertEquals("final <${row.initial}>@${row.cursor}", row.final, conn.text())
        }
    }

    @Test
    fun whitespaceBeforeAndAfterProducesNoExtraSpaces() {
        val (editor, conn) = editorOn("say  now", cursor = 4) // "say " | " now"
        editor.update("hello")
        assertEquals("say hello now", conn.text())
        assertEquals(FinishOutcome.INSERTED, editor.finish("hello", true))
        assertEquals("say hello now", conn.text())
    }

    @Test
    fun updatesClearComposingWhenTranscriptBecomesEmpty() {
        val (editor, conn) = editorOn("hello ", cursor = 6)
        editor.update("world")
        assertEquals("hello world", conn.text())
        assertTrue(conn.hasComposing)

        editor.update("")
        assertEquals("hello ", conn.text())
        assertFalse(conn.hasComposing)
        assertFalse(editor.hasComposingText)

        editor.update("   ")
        assertEquals("hello ", conn.text())

        assertEquals(FinishOutcome.EMPTY, editor.finish("", true))
        assertEquals("hello ", conn.text())
        assertEquals(0, conn.commitCalls)
    }

    @Test
    fun blankTranscriptDoesNotTouchAStaleConnection() {
        val (editor, conn) = editorOn("hello ", cursor = 6)
        editor.update("wor")
        val before = conn.setComposingCalls
        assertEquals(FinishOutcome.EMPTY, editor.finish("", connectionIsCurrent = false))
        assertEquals(before, conn.setComposingCalls)
        assertEquals("hello wor", conn.text())
    }

    @Test
    fun emptyTranscriptNeverCommits() {
        val (editor, conn) = editorOn("abc", 1)
        assertEquals(FinishOutcome.EMPTY, editor.finish("", true))
        assertEquals("abc", conn.text())
        assertEquals(0, conn.commitCalls)
        assertEquals(0, conn.setComposingCalls)

        val (editor2, conn2) = editorOn("abc", 1)
        assertEquals(FinishOutcome.EMPTY, editor2.finish("   \n", true))
        assertEquals("abc", conn2.text())
        assertEquals(0, conn2.commitCalls)
    }

    @Test
    fun connectionLostFallsBackToCopyWithoutWriting() {
        val (editor, conn) = editorOn("hello ", cursor = 6)
        editor.update("world")
        assertEquals(FinishOutcome.COPIED, editor.finish("world", connectionIsCurrent = false))
        assertEquals(0, conn.commitCalls)
        // The old field was not touched by finish.
        assertEquals("hello world", conn.text())
        assertTrue(conn.hasComposing)
    }

    @Test
    fun movingCursorAwayFallsBackToCopy() {
        val (editor, conn) = editorOn("hello world", cursor = 11)
        editor.update("again")
        assertEquals("hello world again", conn.text())
        conn.moveCursorTo(5)
        assertEquals(FinishOutcome.COPIED, editor.finish("again", connectionIsCurrent = true))
        assertEquals(0, conn.commitCalls)
        assertEquals("hello world again", conn.text())
    }

    @Test
    fun movingCursorWithinComposingSpanFallsBackToCopy() {
        val (editor, conn) = editorOn("", 0)
        editor.update("hello world")
        conn.cursor = 4
        assertEquals(FinishOutcome.COPIED, editor.finish("hello world", true))
        assertEquals(0, conn.commitCalls)
        assertEquals("hello world", conn.text())
    }

    @Test
    fun commitFailureClearsComposingAndFallsBackToCopy() {
        val (editor, conn) = editorOn("hello ", cursor = 6)
        editor.update("world")
        assertEquals("hello world", conn.text())
        conn.failCommit = true
        assertEquals(FinishOutcome.COPIED, editor.finish("world", true))
        assertEquals(1, conn.commitCalls)
        assertEquals("hello ", conn.text())
        assertFalse(conn.hasComposing)
    }

    @Test
    fun cursorMovedWithoutComposingEverShownIsDetectedAtFinish() {
        val (editor, conn) = editorOn("abc", 3)
        conn.moveCursorTo(1)
        assertEquals(FinishOutcome.COPIED, editor.finish("hello", true))
        assertEquals(0, conn.commitCalls)
        assertEquals("abc", conn.text())
    }

    @Test
    fun finishWithoutLiveUpdatesCommitsWhenCursorStayed() {
        // No events arrived before finish (e.g. very short dictation with only a final commit event).
        val (editor, conn) = editorOn("Hello", 5)
        assertEquals(FinishOutcome.INSERTED, editor.finish("there.", true))
        assertEquals("Hello there.", conn.text())
        assertEquals(1, conn.commitCalls)
        assertFalse(conn.hasComposing)
    }

    @Test
    fun cursorAtSameCharButDifferentPositionIsDetectedByComposingCheck() {
        // Live composing was shown, then the app replaced the field text and put the cursor at the end again.
        val (editor, conn) = editorOn("hello ", 6)
        editor.update("world")
        conn.replaceAll("something else")
        // cursor is at end; textBeforeCursor(composing.length) is not our composing text.
        assertEquals(FinishOutcome.COPIED, editor.finish("world", true))
        assertEquals(0, conn.commitCalls)
        assertEquals("something else", conn.text())
    }

    @Test
    fun setComposingFailureStillLetsFinishInsert() {
        val (editor, conn) = editorOn("car", 3)
        conn.failSetComposing = true
        editor.update("red")
        assertFalse(editor.hasComposingText)
        assertEquals("car", conn.text())
        conn.failSetComposing = false
        assertEquals(FinishOutcome.INSERTED, editor.finish("red", true))
        assertEquals("car red", conn.text())
    }

    @Test
    fun nullCursorQueriesOnCurrentConnectionStillCommitInsteadOfCopying() {
        val conn = FakeEditorConnection("", 0).apply { hideTextBeforeCursor = true }
        val editor = OrbEditor(conn)
        editor.update("hello")
        assertTrue(conn.hasComposing)
        assertEquals(FinishOutcome.INSERTED, editor.finish("hello", true))
        assertEquals("hello", conn.text())
        assertEquals(1, conn.commitCalls)
        assertFalse(conn.hasComposing)
    }

    @Test
    fun nullCursorQueryAtFinishDoesNotForceCopyAfterVisibleComposing() {
        val conn = FakeEditorConnection("", 0)
        val editor = OrbEditor(conn)
        editor.update("world")
        conn.hideTextBeforeCursor = true
        assertEquals(FinishOutcome.INSERTED, editor.finish("world", true))
        assertEquals("world", conn.text())
        assertEquals(1, conn.commitCalls)
    }

    @Test
    fun caseOnlyTransformationOfComposingTextStillCommits() {
        // Some editors auto-capitalize the composing span; don't treat that as a moved cursor.
        val conn = FakeEditorConnection("", 0)
        val editor = OrbEditor(conn)
        editor.update("hello")
        conn.buffer.replace(0, conn.buffer.length, "Hello")
        conn.cursor = conn.buffer.length
        // Keep the composing span covering the transformed word, like a real editor would.
        conn.composingStart = 0
        conn.composingEnd = 5
        assertEquals(FinishOutcome.INSERTED, editor.finish("hello", true))
        assertEquals("hello", conn.text())
    }

    @Test
    fun abandonClearsComposingWithoutCommitting() {
        val (editor, conn) = editorOn("hello ", 6)
        editor.update("wor")
        assertEquals("hello wor", conn.text())
        editor.abandon()
        assertEquals("hello ", conn.text())
        assertFalse(conn.hasComposing)
        assertEquals(0, conn.commitCalls)
        // Any late call is ignored after abandon.
        editor.update("world")
        assertEquals(FinishOutcome.EMPTY, editor.finish("world", true))
        assertEquals("hello ", conn.text())
    }

    @Test
    fun abandonAfterCursorMovedOnlyFinishesComposing() {
        val (editor, conn) = editorOn("hi", 2)
        editor.update("there")
        conn.moveCursorTo(0)
        editor.abandon()
        // Cannot safely delete text the cursor is not in; composing is ended instead.
        assertFalse(conn.hasComposing)
        assertEquals(0, conn.commitCalls)
    }

    @Test
    fun nonBmpTranscriptIsInsertedIntact() {
        val (text, outcome) = dictate("Hi", 2, "😀 café")
        assertEquals(FinishOutcome.INSERTED, outcome)
        assertEquals("Hi 😀 café", text)
    }

    @Test
    fun nonBmpNeighborGetsSeparatorSpaces() {
        val (textAfter, outcomeAfter) = dictate("😀", 2, "hello")
        assertEquals(FinishOutcome.INSERTED, outcomeAfter)
        assertEquals("😀 hello", textAfter)

        val (textBefore, outcomeBefore) = dictate("😀", 0, "hello")
        assertEquals(FinishOutcome.INSERTED, outcomeBefore)
        assertEquals("hello 😀", textBefore)
    }

    @Test
    fun rapidUpdatesReplaceComposingInPlace() {
        val (editor, conn) = editorOn("say ", 4)
        editor.update("h")
        editor.update("he")
        editor.update("hel")
        editor.update("hello")
        editor.update("hello there")
        assertEquals("say hello there", conn.text())
        assertEquals(5, conn.setComposingCalls)
        assertEquals(FinishOutcome.INSERTED, editor.finish("hello there", true))
        assertEquals("say hello there", conn.text())
    }
}
