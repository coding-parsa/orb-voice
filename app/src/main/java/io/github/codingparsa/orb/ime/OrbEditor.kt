package io.github.codingparsa.orb.ime

import io.github.codingparsa.orb.engine.SeparatorRules
import org.json.JSONException

/** Minimal editor surface so text insertion rules can be tested without Android. */
interface EditorConnection {
    /** Up to [maxChars] characters immediately before the cursor, or null if unknown. */
    fun textBeforeCursor(maxChars: Int): String?

    /** Up to [maxChars] characters immediately after the cursor, or null if unknown. */
    fun textAfterCursor(maxChars: Int): String?

    fun setComposingText(text: String): Boolean

    fun commitText(text: String): Boolean

    fun finishComposingText(): Boolean
}

enum class FinishOutcome {
    /** Nothing was said; no text was inserted. */
    EMPTY,

    /** Text was committed into the field. */
    INSERTED,

    /** The field could not be safely written (closed, moved cursor, commit error); copy to clipboard. */
    COPIED,
}

/**
 * Owns one dictation's interaction with one captured editor connection.
 * All methods are called on the main thread.
 *
 * Text is shown live as composing text (`prefix + transcript`) and committed with a trailing separator
 * only at the end. If the cursor moved away from our composing span or the field is no longer current,
 * nothing is written at the new position.
 */
class OrbEditor(private val connection: EditorConnection) {
    private val beforeChar: Char?
    private val afterChar: Char?
    private val initialBefore: String
    private val initialBeforeKnown: Boolean
    private var composing: String = ""
    private var closed = false

    init {
        val beforeRaw = connection.textBeforeCursor(2)
        initialBeforeKnown = beforeRaw != null
        initialBefore = beforeRaw.orEmpty()
        beforeChar = initialBefore.lastOrNull()
        afterChar = connection.textAfterCursor(2)?.firstOrNull()
    }

    private fun prefix(): String = if (SeparatorRules.needsLeadingSpace(beforeChar)) " " else ""

    private fun suffix(): String = if (SeparatorRules.needsTrailingSpace(afterChar)) " " else ""

    /** Updates the live composing text. Blank transcripts clear the composing text. */
    fun update(transcript: String) {
        if (closed) return
        if (transcript.isBlank()) {
            if (composing.isNotEmpty()) {
                if (connection.textBeforeCursor(composing.length) == composing) {
                    connection.setComposingText("")
                    connection.finishComposingText()
                }
                composing = ""
            }
            return
        }
        val desired = prefix() + transcript
        if (desired == composing) return
        if (connection.setComposingText(desired)) {
            composing = desired
        }
    }

    /** True once a non-empty partial was shown as composing text. */
    val hasComposingText: Boolean get() = composing.isNotEmpty()

    /**
     * Ends the dictation.
     * @param transcript the transcript assembled from all events (raw, without separators).
     * @param connectionIsCurrent whether [connection] is still the service's active input connection.
     */
    fun finish(transcript: String, connectionIsCurrent: Boolean): FinishOutcome {
        if (closed) return FinishOutcome.EMPTY
        closed = true
        if (transcript.isBlank()) {
            if (connectionIsCurrent) {
                clearComposingSafely()
            } else {
                // The field is gone or replaced; do not touch the stale connection.
                composing = ""
            }
            return FinishOutcome.EMPTY
        }
        if (!connectionIsCurrent) return FinishOutcome.COPIED

        if (composing.isNotEmpty()) {
            val before = connection.textBeforeCursor(composing.length)
            // Some apps/fields return null for cursor queries while accepting composing text.
            // Only a visible, different span indicates the user moved/edited the field.
            if (before != null && before != composing && !before.equals(composing, ignoreCase = true)) {
                // The user moved the cursor (or the app replaced the composing span).
                return FinishOutcome.COPIED
            }
        } else if (initialBeforeKnown) {
            // No composing text was ever shown; make sure the cursor is still where dictation started
            // when the field lets us query it.
            val now = connection.textBeforeCursor(1)
            if (now != null && now != initialBefore.takeLast(1)) {
                return FinishOutcome.COPIED
            }
        }

        val finalText = prefix() + transcript + suffix()
        val ok = connection.commitText(finalText)
        if (ok) {
            connection.finishComposingText()
            composing = ""
            return FinishOutcome.INSERTED
        }
        // Commit failed on a live connection: remove our composing text so the field is not left half-edited.
        clearComposingSafely()
        return FinishOutcome.COPIED
    }

    /** Clears composing text after an error or cancellation, without committing anything. */
    fun abandon() {
        if (closed) return
        closed = true
        clearComposingSafely()
    }

    private fun clearComposingSafely() {
        if (composing.isEmpty()) return
        val cursorStillAtEnd = connection.textBeforeCursor(composing.length) == composing
        if (cursorStillAtEnd) {
            connection.setComposingText("")
            connection.finishComposingText()
        } else {
            // The cursor moved away; finish composing so the partial is not left as an active composition.
            connection.finishComposingText()
        }
        composing = ""
    }
}

/** Convenience for turning engine event JSON into UI text in tests and controllers. */
object TranscriptEventParser {
    @Throws(JSONException::class)
    fun apply(assembler: io.github.codingparsa.orb.engine.TranscriptAssembler, eventJson: String): Boolean =
        assembler.apply(eventJson)
}
