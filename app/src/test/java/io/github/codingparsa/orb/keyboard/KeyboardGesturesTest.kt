package io.github.codingparsa.orb.keyboard

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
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

    @Test
    fun touchesInGapsAndEdgesMapToNearestKey() {
        val boxes = listOf(
            HitBox(0f, 0f, 50f, 50f),
            HitBox(54f, 0f, 104f, 50f),
            HitBox(0f, 54f, 50f, 104f),
        )
        assertEquals(0, nearestHitBoxIndex(10f, 10f, boxes))
        assertEquals(1, nearestHitBoxIndex(53f, 25f, boxes))
        assertEquals(1, nearestHitBoxIndex(53f, 1f, boxes))
        assertEquals(2, nearestHitBoxIndex(20f, 53f, boxes))
        assertEquals(2, nearestHitBoxIndex(-2f, 120f, boxes))
        assertEquals(-1, nearestHitBoxIndex(1f, 1f, emptyList()))
    }

    @Test
    fun fingerJitterDoesNotBecomeASwipe() {
        assertFalse(TouchGestureRules.shouldStartSwipe(4f))
        assertFalse(TouchGestureRules.shouldStartSwipe(12f))
        assertFalse(TouchGestureRules.shouldStartSwipe(18f))
        assertTrue(TouchGestureRules.shouldStartSwipe(19f))

        // Crossing the start slop is not enough; a short jitter must fall back to a tap.
        assertFalse(TouchGestureRules.isCompleteSwipe(40f, 4))
        assertFalse(TouchGestureRules.isCompleteSwipe(71f, 8))
        assertFalse(TouchGestureRules.isCompleteSwipe(100f, 1))
        assertTrue(TouchGestureRules.isCompleteSwipe(72f, 2))
        assertTrue(TouchGestureRules.isCompleteSwipe(150f, 8))
    }
}
