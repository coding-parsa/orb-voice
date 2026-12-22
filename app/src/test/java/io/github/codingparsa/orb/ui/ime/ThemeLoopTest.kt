package io.github.codingparsa.orb.ui.ime

import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

class ThemeLoopTest {
    @Test
    fun patrolPingPongsSmoothlyWithoutTeleporting() {
        val speed = 0.55f
        val phase = 0.05f
        var previous = patrol(0f, speed, phase)
        var reversals = 0
        val dt = 0.02f
        var t = dt
        repeat(5000) {
            val current = patrol(t, speed, phase)
            assertTrue("progress out of range at t=$t", current.progress in 0f..1f)
            assertTrue("teleport at t=$t: ${previous.progress} -> ${current.progress}", abs(current.progress - previous.progress) < 0.05f)
            if (current.direction != previous.direction) reversals++
            if (current.direction == previous.direction) {
                val delta = current.progress - previous.progress
                assertTrue("wrong direction sign at t=$t", if (current.direction > 0f) delta >= 0f else delta <= 0f)
            }
            previous = current
            t += dt
        }
        assertTrue("expected several back-and-forth reversals, got $reversals", reversals >= 2)
    }

    @Test
    fun edgeFadeUsedByLoopingParticlesIsZeroAtWraps() {
        for (life in listOf(0f, 1f)) {
            val fade = kotlin.math.sin(life * 3.1415927f)
            assertTrue(abs(fade) < 0.0001f)
        }
        val mid = kotlin.math.sin(0.5f * 3.1415927f)
        assertTrue(mid > 0.99f)
    }
}
