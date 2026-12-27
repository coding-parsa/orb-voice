package io.github.codingparsa.orb.keyboard

import io.github.codingparsa.orb.i18n.AppLocale
import io.github.codingparsa.orb.i18n.OrbStrings
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

class EnterKeyVisualsTest {
    @Test
    fun everyActionGetsItsOwnGlyphAndAccessibleLabel() {
        assertEquals(EnterKeyVisual(EnterKeyGlyph.RETURN, "Enter"), EnterKeyVisuals.forAction(EnterAction.NEWLINE))
        assertEquals(EnterKeyVisual(EnterKeyGlyph.RETURN, "Enter"), EnterKeyVisuals.forAction(EnterAction.NONE))
        assertEquals(EnterKeyVisual(EnterKeyGlyph.SEARCH, "Search"), EnterKeyVisuals.forAction(EnterAction.SEARCH))
        assertEquals(EnterKeyVisual(EnterKeyGlyph.SEND, "Send"), EnterKeyVisuals.forAction(EnterAction.SEND))
        assertEquals(EnterKeyVisual(EnterKeyGlyph.GO, "Go"), EnterKeyVisuals.forAction(EnterAction.GO))
        assertEquals(EnterKeyVisual(EnterKeyGlyph.DONE, "Done"), EnterKeyVisuals.forAction(EnterAction.DONE))
        assertEquals(EnterKeyVisual(EnterKeyGlyph.NEXT, "Next"), EnterKeyVisuals.forAction(EnterAction.NEXT))
    }

    @Test
    fun actionLabelsAreTranslatedInEverySupportedLocale() {
        val labels = listOf("Enter", "Search", "Send", "Go", "Done", "Next")
        for (locale in AppLocale.selectable) {
            val strings = OrbStrings.forLocale(locale)
            for (label in labels) {
                if (locale != AppLocale.ENGLISH) {
                    assertNotEquals("$locale should translate Enter key label '$label'", label, strings[label])
                }
            }
        }
    }
}
