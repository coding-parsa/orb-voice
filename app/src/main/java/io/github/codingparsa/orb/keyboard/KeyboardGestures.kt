package io.github.codingparsa.orb.keyboard

/** Backspace hold-to-repeat acceleration: dragging the finger left makes deletion faster. */
object BackspaceRepeat {
    const val LONG_PRESS_DELAY_MS = 380L
    const val FASTEST_INTERVAL_MS = 19L
    const val STEP_DP = 28f

    /** Interval between deletions for a given drag distance to the left (0 dp = normal speed). */
    fun intervalMs(dragLeftDp: Float): Long {
        val level = (dragLeftDp.coerceAtLeast(0f) / STEP_DP).toInt().coerceIn(0, 4)
        return (75L - level * 14L).coerceAtLeast(FASTEST_INTERVAL_MS)
    }
}
