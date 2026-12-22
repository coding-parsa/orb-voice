package io.github.codingparsa.orb.keyboard

/** Backspace hold-to-repeat acceleration: dragging the finger left makes deletion faster. */
object BackspaceRepeat {
    const val LONG_PRESS_DELAY_MS = 380L
    const val FASTEST_INTERVAL_MS = 19L
    const val STEP_DP = 28f

    const val FULL_SPEED_DRAG_DP = STEP_DP * 4f

    /** Interval between deletions for a given drag distance to the left (0 dp = normal speed). */
    fun intervalMs(dragLeftDp: Float): Long {
        val level = (dragLeftDp.coerceAtLeast(0f) / STEP_DP).toInt().coerceIn(0, 4)
        return (75L - level * 14L).coerceAtLeast(FASTEST_INTERVAL_MS)
    }

    /** 0..1 fill for the backspace acceleration bar; full at four steps of drag-left. */
    fun boostProgress(dragLeftDp: Float): Float =
        (dragLeftDp.coerceAtLeast(0f) / FULL_SPEED_DRAG_DP).coerceIn(0f, 1f)
}


/** A rectangular key hit region in dp; used to map touches in the small gaps between keys. */
data class HitBox(val left: Float, val top: Float, val right: Float, val bottom: Float) {
    fun contains(x: Float, y: Float): Boolean = x >= left && x <= right && y >= top && y <= bottom

    fun distanceSquared(x: Float, y: Float): Float {
        val dx = when {
            x < left -> left - x
            x > right -> x - right
            else -> 0f
        }
        val dy = when {
            y < top -> top - y
            y > bottom -> y - bottom
            else -> 0f
        }
        return dx * dx + dy * dy
    }
}

/** Maps any touch inside the keyboard area to the key under it, or the nearest key in gaps/padding. */
fun nearestHitBoxIndex(x: Float, y: Float, boxes: List<HitBox>): Int {
    var best = -1
    var bestDistance = Float.MAX_VALUE
    for (i in boxes.indices) {
        val box = boxes[i]
        if (box.contains(x, y)) return i
        val distance = box.distanceSquared(x, y)
        if (distance < bestDistance) {
            bestDistance = distance
            best = i
        }
    }
    return best
}

/** Thresholds that keep accidental finger jitter from being mistaken for a swipe gesture. */
object TouchGestureRules {
    const val SWIPE_START_DP = 18f
    const val MIN_SWIPE_TRAVEL_DP = 72f

    fun shouldStartSwipe(distanceDp: Float): Boolean = distanceDp > SWIPE_START_DP

    fun isCompleteSwipe(travelDp: Float, pointCount: Int): Boolean =
        travelDp >= MIN_SWIPE_TRAVEL_DP && pointCount >= 2
}
