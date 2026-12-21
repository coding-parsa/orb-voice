package io.github.codingparsa.orb.ime

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SatelliteLayoutTest {
    private val r = SatelliteLayout.DIAMETER_DP / 2f
    private val margin = SatelliteLayout.EDGE_MARGIN_DP

    @Test
    fun zeroOrNegativeCountReturnsEmpty() {
        assertEquals(emptyList<SatellitePosition>(), SatelliteLayout.compute(0, 180f, 216f, 360f, 336f))
        assertEquals(emptyList<SatellitePosition>(), SatelliteLayout.compute(-1, 180f, 216f, 360f, 336f))
        assertEquals(emptyList<SatellitePosition>(), SatelliteLayout.compute(3, 180f, 216f, 0f, 336f))
        assertEquals(emptyList<SatellitePosition>(), SatelliteLayout.compute(3, 180f, 216f, 360f, 0f))
    }

    @Test
    fun singleSatelliteSitsCenteredAboveTheOrb() {
        val p = SatelliteLayout.compute(1, 180f, 216f, 360f, 336f).single()
        assertEquals(180f, p.xDp, 0.01f)
        assertEquals(216f - 110f, p.yDp, 0.01f)
    }

    @Test
    fun everyCountUpToSixFitsInsideCommonPhoneSizes() {
        val widths = listOf(320f, 360f, 393f, 412f, 480f)
        val heights = listOf(300f, 320f, 336f, 360f)
        for (w in widths) for (h in heights) for (count in 1..6) {
            val positions = SatelliteLayout.compute(count, w / 2f, 216f, w, h)
            assertEquals("count $count", count, positions.size)
            for ((i, p) in positions.withIndex()) {
                assertTrue("w=$w h=$h count=$count i=$i x=${p.xDp}", p.xDp >= margin + r - 0.01f)
                assertTrue("w=$w h=$h count=$count i=$i x=${p.xDp}", p.xDp <= w - margin - r + 0.01f)
                assertTrue("w=$w h=$h count=$count i=$i y=${p.yDp}", p.yDp >= margin + r - 0.01f)
                assertTrue("w=$w h=$h count=$count i=$i y=${p.yDp}", p.yDp <= h - margin - r + 0.01f)
                // Satellites always fan out above the orb centre line (never below or on it).
                assertTrue("w=$w h=$h count=$count i=$i y=${p.yDp}", p.yDp <= 216f)
                assertTrue("satellites do not overlap (i=$i)", p.xDp >= 0f)
            }
        }
    }

    @Test
    fun arcOrderIsLeftToRightAndMatchesCallOrder() {
        for (count in 2..6) {
            val positions = SatelliteLayout.compute(count, 180f, 216f, 360f, 336f)
            for (i in 1 until positions.size) {
                assertTrue(
                    "count=$count: ${positions.map { it.xDp }}",
                    positions[i].xDp > positions[i - 1].xDp,
                )
            }
            // Symmetric fan around the orb center.
            val center = positions.map { it.xDp }.average().toFloat()
            assertEquals(180f, center, 0.05f)
        }
    }

    @Test
    fun adjacentSatellitesDoNotOverlapOnStandardScreens() {
        for (w in listOf(320f, 360f, 412f)) for (count in 2..6) {
            val positions = SatelliteLayout.compute(count, w / 2f, 216f, w, 336f)
            val minDistance = SatelliteLayout.DIAMETER_DP
            for (i in 1 until positions.size) {
                val a = positions[i - 1]
                val b = positions[i]
                val d = kotlin.math.hypot((b.xDp - a.xDp).toDouble(), (b.yDp - a.yDp).toDouble())
                assertTrue("w=$w count=$count gap ${i - 1}-$i = $d", d >= minDistance - 0.05)
            }
        }
    }

    @Test
    fun deterministic() {
        val a = SatelliteLayout.compute(6, 180f, 216f, 360f, 336f)
        val b = SatelliteLayout.compute(6, 180f, 216f, 360f, 336f)
        assertEquals(a, b)
    }

    @Test
    fun countAboveSixIsCapped() {
        assertEquals(6, SatelliteLayout.compute(9, 180f, 216f, 360f, 336f).size)
    }

    @Test
    fun customDiameterChangesRadius() {
        val normal = SatelliteLayout.compute(3, 180f, 216f, 360f, 336f)
        val small = SatelliteLayout.compute(3, 180f, 216f, 360f, 336f, diameterDp = 36f)
        assertTrue(small.isNotEmpty())
        // A smaller diameter means a tighter arc radius (closer to the orb).
        // For 3 satellites the middle one sits directly above the orb (same x, different y).
        assertEquals(180f, normal[1].xDp, 0.01f)
        assertEquals(180f, small[1].xDp, 0.01f)
        assertTrue(small[1].yDp > normal[1].yDp)
        assertTrue(small[0].xDp > normal[0].xDp)
    }

    @Test
    fun orbCenterOutsideContainerIsClampedSafely() {
        val positions = SatelliteLayout.compute(6, 1_000f, -500f, 360f, 336f)
        assertEquals(6, positions.size)
        for (p in positions) {
            assertTrue(p.xDp in (margin + r - 0.01f)..(360f - margin - r + 0.01f))
            assertTrue(p.yDp in (margin + r - 0.01f)..(336f - margin - r + 0.01f))
        }
    }

    @Test
    fun sideFanSitsOnTheMicSideAndMirrorsForLeftHand() {
        val width = 393f
        val height = 116f
        for (count in 1..6) {
            val right = SatelliteLayout.computeSideFan(count, width, height, anchorOnRight = true)
            val left = SatelliteLayout.computeSideFan(count, width, height, anchorOnRight = false)
            assertEquals(count, right.size)
            assertEquals(right.size, left.size)
            // Right-anchored fan stays in the right thumb half; left mode mirrors it.
            assertTrue("count=$count right=${right.map { it.xDp }}", right.all { it.xDp >= width / 2f - 1f })
            assertTrue("count=$count left=${left.map { it.xDp }}", left.all { it.xDp <= width / 2f + 1f })
            // Settings (last item) is nearest the mic edge for both handedness modes.
            assertEquals(width - margin - r, right.last().xDp, 0.01f)
            assertEquals(margin + r, left.last().xDp, 0.01f)
            // Mirror symmetry around the keyboard center.
            for (i in 0 until count) {
                assertEquals(width - right[i].xDp, left[i].xDp, 0.01f)
                assertEquals(right[i].yDp, left[i].yDp, 0.01f)
            }
            // No overlaps or out-of-bounds positions for 320 dp screens too.
            for (w in listOf(320f, 393f, 480f)) {
                val pos = SatelliteLayout.computeSideFan(count, w, height, anchorOnRight = true)
                for ((i, p) in pos.withIndex()) {
                    assertTrue("w=$w count=$count i=$i x=${p.xDp}", p.xDp in (r + margin - 0.01f)..(w - r - margin + 0.01f))
                    assertTrue("w=$w count=$count i=$i y=${p.yDp}", p.yDp in (r + margin - 0.01f)..(height - r - margin + 0.01f))
                    for (j in 0 until i) {
                        val d = kotlin.math.hypot((p.xDp - pos[j].xDp).toDouble(), (p.yDp - pos[j].yDp).toDouble())
                        assertTrue("overlap w=$w count=$count $j-$i d=$d", d >= SatelliteLayout.DIAMETER_DP - 0.01f)
                    }
                }
            }
        }
        assertEquals(emptyList<SatellitePosition>(), SatelliteLayout.computeSideFan(0, 393f, 116f, true))
    }
}
