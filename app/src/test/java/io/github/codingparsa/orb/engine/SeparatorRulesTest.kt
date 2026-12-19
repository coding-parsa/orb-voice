package io.github.codingparsa.orb.engine

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SeparatorRulesTest {
    @Test
    fun leadingSpaceNeedsExistingNonWhitespaceNonOpeningChar() {
        assertFalse(SeparatorRules.needsLeadingSpace(null))
        assertFalse(SeparatorRules.needsLeadingSpace(' '))
        assertFalse(SeparatorRules.needsLeadingSpace('\n'))
        assertFalse(SeparatorRules.needsLeadingSpace('\t'))
        for (c in "([{<«“„‘‚（［｛【「『《〈〔¡¿".toList()) {
            assertFalse("opening char <$c>", SeparatorRules.needsLeadingSpace(c))
        }
        assertTrue(SeparatorRules.needsLeadingSpace('a'))
        assertTrue(SeparatorRules.needsLeadingSpace('9'))
        assertTrue(SeparatorRules.needsLeadingSpace('.'))
        assertTrue(SeparatorRules.needsLeadingSpace('!'))
        assertTrue(SeparatorRules.needsLeadingSpace(')'))
        assertTrue(SeparatorRules.needsLeadingSpace('”'))
        assertTrue(SeparatorRules.needsLeadingSpace('。'))
        assertTrue("non-BMP surrogate pair starts with a high surrogate", SeparatorRules.needsLeadingSpace("😀".first()))
    }

    @Test
    fun trailingSpaceNeedsExistingNonWhitespaceNonClosingChar() {
        assertFalse(SeparatorRules.needsTrailingSpace(null))
        assertFalse(SeparatorRules.needsTrailingSpace(' '))
        assertFalse(SeparatorRules.needsTrailingSpace('\n'))
        assertFalse(SeparatorRules.needsTrailingSpace('\t'))
        for (c in ".,!?;:)]}>»”’…。，、！？；：）］｝】」』》〉〕\"".toList()) {
            assertFalse("closing char <$c>", SeparatorRules.needsTrailingSpace(c))
        }
        assertTrue(SeparatorRules.needsTrailingSpace('('))
        assertFalse(SeparatorRules.needsTrailingSpace('"'))
        assertTrue(SeparatorRules.needsTrailingSpace('a'))
        assertTrue(SeparatorRules.needsTrailingSpace('5'))
        assertTrue(SeparatorRules.needsTrailingSpace('('))
        assertTrue(SeparatorRules.needsTrailingSpace('“'))
        assertTrue(SeparatorRules.needsTrailingSpace('«'))
        assertTrue(SeparatorRules.needsTrailingSpace("😀".first()))
    }

    @Test
    fun wrapReturnsEmptyForEmptyTranscript() {
        assertEquals("", SeparatorRules.wrap("", 'a', 'b'))
        assertEquals("", SeparatorRules.wrap("", null, null))
        assertEquals("", SeparatorRules.wrap("", ' ', ' '))
    }

    @Test
    fun wrapAddsSpacesOnlyWhenNeeded() {
        assertEquals("hello", SeparatorRules.wrap("hello", null, null))
        assertEquals("hello", SeparatorRules.wrap("hello", ' ', ' '))
        assertEquals(" hello", SeparatorRules.wrap("hello", 'a', null))
        assertEquals("hello ", SeparatorRules.wrap("hello", null, 'b'))
        assertEquals(" hello ", SeparatorRules.wrap("hello", 'a', 'b'))
        assertEquals("hello", SeparatorRules.wrap("hello", '(', ')'))
        assertEquals("hello", SeparatorRules.wrap("hello", '“', '”'))
        assertEquals(" hello ", SeparatorRules.wrap("hello", '”', '“'))
        assertEquals("hello", SeparatorRules.wrap("hello", '\n', '.'))
        assertEquals(" hello", SeparatorRules.wrap("hello", '。', '。'))
    }

    @Test
    fun nonBmpNeighborCharsAtFieldEdges() {
        val emoji = "😀"
        assertEquals("hi", SeparatorRules.wrap("hi", null, null))
        // Reading a Char boundary of an emoji still produces separators as expected.
        assertEquals(" hi", SeparatorRules.wrap("hi", emoji.last(), null))
        assertEquals("hi ", SeparatorRules.wrap("hi", null, emoji.first()))
    }
}
