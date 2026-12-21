package io.github.codingparsa.orb.ime

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

data class SatellitePosition(val xDp: Float, val yDp: Float)

/**
 * Positions the circled language buttons plus the settings circle on an arc above the orb.
 * Pure geometry in dp so it can be verified for narrow phones and every satellite count.
 */
object SatelliteLayout {
    const val MAX_SATELLITES = 6 // up to 5 pinned languages + 1 settings circle
    const val DIAMETER_DP = 46f
    const val GAP_DP = 10f
    const val EDGE_MARGIN_DP = 6f

    /**
     * Returns positions ordered left to right: pinned languages in their pin order, settings last.
     * All circle centers stay at least [DIAMETER_DP] / 2 + [EDGE_MARGIN_DP] inside the container.
     */

    /**
     * Side-anchored fan used by the keyboard voice bar: satellites sit in one compact block on
     * the same side as the voice bubble (right for right-handed default, mirrored for left-handed
     * mode), with the last item (settings) closest to the bubble. Up to 3 items use one row; 4-6
     * items use two staggered rows so the whole cluster stays in the thumb-side half of narrow
     * 320 dp screens without overlap.
     */
    fun computeSideFan(
        count: Int,
        widthDp: Float,
        heightDp: Float,
        anchorOnRight: Boolean,
        diameterDp: Float = DIAMETER_DP,
        gapDp: Float = GAP_DP,
        edgeMarginDp: Float = EDGE_MARGIN_DP,
    ): List<SatellitePosition> {
        if (count <= 0 || widthDp <= 0f || heightDp <= 0f) return emptyList()
        val n = count.coerceAtMost(MAX_SATELLITES)
        val r = diameterDp / 2f
        val margin = edgeMarginDp
        val safeWidth = widthDp.coerceAtLeast(margin * 2f + diameterDp)
        val safeHeight = heightDp.coerceAtLeast(margin * 2f + diameterDp)
        val usable = (safeWidth - 2f * margin).coerceAtLeast(diameterDp)
        val baseStep = diameterDp + gapDp
        val step = if (n == 1) 0f else {
            val availableStep = (usable - diameterDp) / 2f
            minOf(baseStep, availableStep).coerceAtLeast(diameterDp * 0.98f)
        }
        val rows = if (n <= 3) 1 else 2
        val rowGap = minOf(gapDp, (safeHeight - 2f * margin - rows * diameterDp).coerceAtLeast(0f) / (rows - 1).coerceAtLeast(1))
        val bottomY = (safeHeight - margin - r).coerceAtLeast(margin + r)
        val topY = (bottomY - (rows - 1) * (diameterDp + rowGap)).coerceAtLeast(margin + r)
        val nearestEdgeX = if (anchorOnRight) safeWidth - margin - r else margin + r
        val result = ArrayList<SatellitePosition>(n)
        for (i in 0 until n) {
            val fromEnd = n - 1 - i // settings (last) is always closest to the bubble
            val rowFromBottom = if (rows == 1) 0 else minOf(fromEnd / 3, 1)
            val colFromEdge = fromEnd % 3
            val rawX = if (anchorOnRight) nearestEdgeX - colFromEdge * step else nearestEdgeX + colFromEdge * step
            val x = rawX.coerceIn(margin + r, safeWidth - margin - r)
            val y = if (rowFromBottom == 0) bottomY else topY
            result.add(SatellitePosition(x, y))
        }
        return result
    }

    fun compute(
        count: Int,
        orbCenterX: Float,
        orbCenterY: Float,
        widthDp: Float,
        heightDp: Float,
        diameterDp: Float = DIAMETER_DP,
    ): List<SatellitePosition> {
        if (count <= 0 || widthDp <= 0f || heightDp <= 0f) return emptyList()
        val n = count.coerceAtMost(MAX_SATELLITES)
        val r = diameterDp / 2f
        val margin = EDGE_MARGIN_DP
        val safeCenterX = orbCenterX.coerceIn(margin + r, (widthDp - margin - r).coerceAtLeast(margin + r))
        val safeCenterY = orbCenterY.coerceIn(margin + r, (heightDp - margin - r).coerceAtLeast(margin + r))

        if (n == 1) {
            val radius = min(110f, safeCenterY - margin - r).coerceAtLeast(r * 1.5f)
            return listOf(SatellitePosition(safeCenterX, (safeCenterY - radius).coerceAtLeast(margin + r)))
        }

        // Angular step between neighbours (degrees). Fewer circles get a slightly wider fan.
        val stepDeg = when (n) {
            2 -> 44f
            3 -> 36f
            4 -> 32f
            5 -> 29f
            else -> 26f
        }
        val halfSpan = stepDeg * (n - 1) / 2f
        val chord = diameterDp + GAP_DP
        // Radius where adjacent circles keep `chord` distance along the arc.
        val minRadius = chord / (2f * sin(Math.toRadians((stepDeg / 2f).toDouble())).toFloat())
        val halfSpanRad = Math.toRadians(halfSpan.toDouble()).toFloat()
        val maxRadiusX = if (halfSpan > 0f) {
            val available = min(safeCenterX - margin - r, widthDp - margin - r - safeCenterX)
            available / sin(halfSpanRad)
        } else Float.MAX_VALUE
        // The topmost circle is at -90°, so the radius must leave room above the orb.
        val maxRadiusY = (safeCenterY - margin - r) * cos(halfSpanRad) // (approximate bound for extremes)
        val centerTopRoom = safeCenterY - margin - r
        val radius = listOf(minRadius, maxRadiusX, centerTopRoom).minOrNull() ?: minRadius
        val finalRadius = radius.coerceAtLeast(r * 1.5f)

        val result = ArrayList<SatellitePosition>(n)
        for (i in 0 until n) {
            val offsetDeg = (i - (n - 1) / 2f) * stepDeg
            val angle = Math.toRadians((-90f + offsetDeg).toDouble())
            val rawX = safeCenterX + finalRadius * cos(angle).toFloat()
            val rawY = safeCenterY + finalRadius * sin(angle).toFloat()
            val x = rawX.coerceIn(margin + r, widthDp - margin - r)
            val y = rawY.coerceIn(margin + r, heightDp - margin - r)
            result.add(SatellitePosition(x, y))
        }
        return result
    }
}
