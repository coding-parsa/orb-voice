package io.github.codingparsa.orb.keyboard

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class KeyboardGesturesTest {
    @Test
    fun backspaceAcceleratesWhenDraggedLeft() {
        val normal = BackspaceRepeat.intervalMs(0f)
        val slight = BackspaceRepeat.intervalMs(28f)
        val faster = BackspaceRepeat.intervalMs(84f)
        val fastest = BackspaceRepeat.intervalMs(500f)
        assertEquals(75L, normal)
        assertEquals(61L, slight)
        assertEquals(33L, faster)
        assertEquals(BackspaceRepeat.FASTEST_INTERVAL_MS, fastest)
        assertEquals(19L, fastest)
        // Dragging right / negative distance never slows below normal.
        assertEquals(normal, BackspaceRepeat.intervalMs(-100f))
        assertTrue(faster < slight && slight < normal)
    }
}
