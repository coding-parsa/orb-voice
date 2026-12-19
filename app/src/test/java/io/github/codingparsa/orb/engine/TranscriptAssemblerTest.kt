package io.github.codingparsa.orb.engine

import org.json.JSONException
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

class TranscriptAssemblerTest {
    private fun word(text: String, join: Boolean = false): String =
        if (join) """{"text":"$text","start":0.1,"end":0.2,"join":true}"""
        else """{"text":"$text","start":0.1,"end":0.2}"""

    @Test
    fun startsEmpty() {
        val a = TranscriptAssembler()
        assertEquals("", a.committed)
        assertEquals("", a.partialText)
        assertEquals("", a.displayText)
        assertEquals("", a.finalText)
    }

    @Test
    fun partialReplacesPreviousPartialAndCommitAppends() {
        val a = TranscriptAssembler()
        assertTrue(a.apply("""[{"type":"partial","open":[${word("Hel")}],"tail":[${word("lo")}]}]"""))
        assertEquals("Hel lo", a.displayText)
        assertEquals("", a.committed)
        assertEquals("Hel lo", a.partialText)

        assertTrue(a.apply("""[{"type":"partial","open":[${word("Hello")}],"tail":[${word("world")}]}]"""))
        assertEquals("Hello world", a.displayText)
        assertEquals("", a.committed)

        assertTrue(a.apply("""[{"type":"commit","words":[${word("Hello")},${word("world")}]}]"""))
        assertEquals("Hello world", a.committed)
        assertEquals("", a.partialText)
        assertEquals("Hello world", a.displayText)

        // A new partial after a commit is appended after the committed text with a space.
        assertTrue(a.apply("""[{"type":"partial","open":[${word("How")}],"tail":[${word("are")}]}]"""))
        assertEquals("Hello world How are", a.displayText)
        assertEquals("Hello world", a.committed)

        // Commit of the second sentence accumulates, and a third partial follows.
        assertTrue(a.apply("""[{"type":"commit","words":[${word("How")},${word("are")},${word("you?")}]}]"""))
        assertEquals("Hello world How are you?", a.displayText)
        assertTrue(a.apply("""[{"type":"partial","open":[${word("Good")}],"tail":[]}]"""))
        assertEquals("Hello world How are you? Good", a.displayText)
        assertEquals("Hello world How are you? Good", a.finalText)
    }

    @Test
    fun partialWithTailJoinSuppressesSpace() {
        val a = TranscriptAssembler()
        a.apply("""[{"type":"partial","open":[${word("你好")}],"tail":[${word("世界", join = true)}]}]""")
        assertEquals("你好世界", a.displayText)
    }

    @Test
    fun partialOpenAndTailBothJoined() {
        val a = TranscriptAssembler()
        a.apply(
            """[{"type":"partial","open":[${word("ខ្ញុំ", join = false)},${word("សួស្តី", join = true)}],""" +
                """"tail":[${word("។", join = true)},${word("បន្ទាប់", join = true)}]}]"""
        )
        assertEquals("ខ្ញុំសួស្តី។បន្ទាប់", a.displayText)
    }

    @Test
    fun emptyOpenStillUsesTailFirstJoin() {
        val a = TranscriptAssembler()
        a.apply("""[{"type":"commit","words":[${word("Hello")}]}]""")
        a.apply("""[{"type":"partial","open":[],"tail":[${word("world", join = true)}]}]""")
        assertEquals("Helloworld", a.displayText)

        a.apply("""[{"type":"partial","open":[],"tail":[${word("again")}]}]""")
        assertEquals("Hello again", a.displayText)
    }

    @Test
    fun partialFirstWordJoinControlsSpaceAfterCommittedText() {
        val a = TranscriptAssembler()
        a.apply("""[{"type":"commit","words":[${word("A")}]}]""")
        a.apply("""[{"type":"partial","open":[${word("B", join = true)}],"tail":[]}]""")
        assertEquals("AB", a.displayText)
        a.apply("""[{"type":"partial","open":[${word("C")}],"tail":[]}]""")
        assertEquals("A C", a.displayText)
        // Once the partial is committed, the first word's join flag controls the join with "A".
        a.apply("""[{"type":"commit","words":[${word("B", join = true)}]}]""")
        assertEquals("AB", a.committed)
        a.apply("""[{"type":"commit","words":[${word("C")}]}]""")
        assertEquals("AB C", a.committed)
    }

    @Test
    fun commitJoinInsideWordsIsHonored() {
        val a = TranscriptAssembler()
        a.apply(
            """[{"type":"commit","words":[${word("Hello,")},${word("世界")},${word("！", join = true)},${word("Bye")}]}]"""
        )
        assertEquals("Hello, 世界！ Bye", a.committed)
    }

    @Test
    fun firstCommitJoinFlagIsIgnoredWhenNoPreviousText() {
        val a = TranscriptAssembler()
        a.apply("""[{"type":"commit","words":[${word("Hello", join = true)}]}]""")
        assertEquals("Hello", a.committed)
    }

    @Test
    fun replaceReplacesAllCommittedTextAndClearsPartial() {
        val a = TranscriptAssembler()
        a.apply("""[{"type":"commit","words":[${word("hello")},${word("wrld")}]}]""")
        a.apply("""[{"type":"partial","open":[${word("there")}],"tail":[]}]""")
        assertEquals("hello wrld there", a.displayText)

        assertTrue(a.apply("""[{"type":"replace","words":[${word("Hello,")},${word("world.")}]}]"""))
        assertEquals("Hello, world.", a.committed)
        assertEquals("", a.partialText)
        assertEquals("Hello, world.", a.displayText)
    }

    @Test
    fun replaceWithEmptyWordsClearsText() {
        val a = TranscriptAssembler()
        a.apply("""[{"type":"commit","words":[${word("hello")}]}]""")
        assertTrue(a.apply("""[{"type":"replace","words":[]}]"""))
        assertEquals("", a.committed)
        assertEquals("", a.displayText)
    }

    @Test
    fun commitWithEmptyWordsJustClearsPartial() {
        val a = TranscriptAssembler()
        a.apply("""[{"type":"commit","words":[${word("hi")}]}]""")
        a.apply("""[{"type":"partial","open":[${word("there")}],"tail":[]}]""")
        assertTrue(a.apply("""[{"type":"commit","words":[]}]"""))
        assertEquals("hi", a.committed)
        assertEquals("", a.partialText)
        assertEquals("hi", a.displayText)
    }

    @Test
    fun blankAndEmptyWordsAreSkipped() {
        val a = TranscriptAssembler()
        a.apply(
            """[{"type":"commit","words":[${word("")},${word("   ")},${word("Hello")},${word("")},${word("world")}]}]"""
        )
        assertEquals("Hello world", a.committed)

        a.apply("""[{"type":"partial","open":[${word("")},${word("  ")}],"tail":[${word("next")}]}]""")
        assertEquals("Hello world next", a.displayText)
    }

    @Test
    fun nonBmpTextSurvives() {
        val a = TranscriptAssembler()
        a.apply("""[{"type":"commit","words":[${word("Hi 👋")},${word("😀")}]}]""")
        assertEquals("Hi 👋 😀", a.committed)
        a.apply("""[{"type":"partial","open":[${word("𝄞")}],"tail":[${word("ok")}]}]""")
        assertEquals("Hi 👋 😀 𝄞 ok", a.displayText)
    }

    @Test
    fun escapedCharactersInJsonAreDecoded() {
        val a = TranscriptAssembler()
        a.apply("""[{"type":"commit","words":[{"text":"line1\nline2 \"quoted\" \\ slash"}]}]""")
        assertEquals("line1\nline2 \"quoted\" \\ slash", a.committed)
    }

    @Test
    fun languageAndEouEventsAreIgnoredButDoNotResetText() {
        val a = TranscriptAssembler()
        a.apply("""[{"type":"commit","words":[${word("Hello")}]}]""")
        val changed = a.apply(
            """[{"type":"language","lang":"uk"},{"type":"eou","at":3.1,"p":0.93},""" +
                """{"type":"partial","open":[${word("world")}],"tail":[]}]"""
        )
        assertTrue(changed)
        assertEquals("Hello world", a.displayText)

        assertFalse(a.apply("""[{"type":"language","lang":"en"},{"type":"eou","at":3.5,"p":0.2}]"""))
        assertEquals("Hello world", a.displayText)
    }

    @Test
    fun unknownEventTypesAndMissingFieldsDoNotCrash() {
        val a = TranscriptAssembler()
        assertFalse(a.apply("""[{"type":"future","data":1},{}]"""))
        assertFalse(a.apply("[]"))
        assertFalse(a.apply("""[{"type":"partial"}]"""))
        assertEquals("", a.displayText)

        a.apply("""[{"type":"commit"}]""")
        assertEquals("", a.committed)

        a.apply("""[{"type":"partial","open":[{"start":0.1},{"text":"ok"}],"tail":[{},null]} ]""")
        assertEquals("ok", a.displayText)

        // Non-object entries are skipped.
        assertFalse(a.apply("""[null, 5, "x"]"""))
    }

    @Test
    fun malformedJsonThrowsAndLeavesStateUntouched() {
        val a = TranscriptAssembler()
        a.apply("""[{"type":"commit","words":[${word("safe")}]}]""")
        try {
            a.apply("""[{"type":"commit","words":[""")
            fail("expected JSONException")
        } catch (_: JSONException) {
        }
        assertEquals("safe", a.displayText)

        try {
            a.apply("""{"type":"commit"}""")
            fail("expected JSONException for an object instead of an array")
        } catch (_: JSONException) {
        }
        assertEquals("safe", a.displayText)
    }

    @Test
    fun resetClearsCommittedAndPartial() {
        val a = TranscriptAssembler()
        a.apply("""[{"type":"commit","words":[${word("hello")}]}]""")
        a.apply("""[{"type":"partial","open":[${word("there")}],"tail":[]}]""")
        a.reset()
        assertEquals("", a.committed)
        assertEquals("", a.partialText)
        assertEquals("", a.displayText)
    }

    @Test
    fun emptyPartialClearsPartialText() {
        val a = TranscriptAssembler()
        a.apply("""[{"type":"commit","words":[${word("hello")}]}]""")
        a.apply("""[{"type":"partial","open":[${word("world")}],"tail":[]}]""")
        assertTrue(a.apply("""[{"type":"partial","open":[],"tail":[]}]"""))
        assertEquals("hello", a.displayText)
    }

    @Test
    fun severalEventsInOneArrayApplyInOrder() {
        val a = TranscriptAssembler()
        a.apply(
            """[{"type":"partial","open":[${word("Hel")}],"tail":[]},""" +
                """{"type":"commit","words":[${word("Hello")}]},""" +
                """{"type":"partial","open":[${word("the")}],"tail":[${word("re")}]}]"""
        )
        assertEquals("Hello the re", a.displayText)
    }

    @Test
    fun combineEdgeCases() {
        assertEquals("a", TranscriptAssembler.combine("", "a", false))
        assertEquals("a", TranscriptAssembler.combine("", "a", true))
        assertEquals("a", TranscriptAssembler.combine("a", "", false))
        assertEquals("ab", TranscriptAssembler.combine("a", "b", true))
        assertEquals("a b", TranscriptAssembler.combine("a", "b", false))
    }
}
