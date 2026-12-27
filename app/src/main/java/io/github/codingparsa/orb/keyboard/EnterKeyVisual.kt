package io.github.codingparsa.orb.keyboard

/** Glyph drawn on the Enter key for the focused editor's current IME action. */
enum class EnterKeyGlyph { RETURN, SEARCH, SEND, GO, DONE, NEXT }

/** Action-aware face of the Enter key: [glyph] plus the [labelKey] used for accessibility. */
data class EnterKeyVisual(val glyph: EnterKeyGlyph, val labelKey: String)

object EnterKeyVisuals {
    fun forAction(action: EnterAction): EnterKeyVisual = when (action) {
        EnterAction.SEARCH -> EnterKeyVisual(EnterKeyGlyph.SEARCH, "Search")
        EnterAction.SEND -> EnterKeyVisual(EnterKeyGlyph.SEND, "Send")
        EnterAction.GO -> EnterKeyVisual(EnterKeyGlyph.GO, "Go")
        EnterAction.DONE -> EnterKeyVisual(EnterKeyGlyph.DONE, "Done")
        EnterAction.NEXT -> EnterKeyVisual(EnterKeyGlyph.NEXT, "Next")
        EnterAction.NEWLINE, EnterAction.NONE -> EnterKeyVisual(EnterKeyGlyph.RETURN, "Enter")
    }
}
