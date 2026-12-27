package io.github.codingparsa.orb.keyboard

/**
 * Gboard-style column grid: every row uses the same column unit width for the given column
 * count; rows narrower than the grid are centered; keys spanning multiple columns add the
 * internal gaps to their width. Standard metrics match Gboard measured on a 1080x2400
 * phone at 440 dpi (2.75 px/dp).
 */
data class KeyGridMetrics(
    val keyHeightDp: Float,
    val bottomKeyHeightDp: Float,
    val verticalGapDp: Float,
    val horizontalGapDp: Float,
    val sideMarginDp: Float,
) {
    val rowPitchDp: Float get() = keyHeightDp + verticalGapDp

    companion object {
        val Standard = KeyGridMetrics(
            keyHeightDp = 40.6f,
            bottomKeyHeightDp = 41.8f,
            verticalGapDp = 9.8f,
            horizontalGapDp = 4.36f,
            sideMarginDp = 4.36f,
        )
        val Compact = KeyGridMetrics(
            keyHeightDp = 34.0f,
            bottomKeyHeightDp = 35.0f,
            verticalGapDp = 8.5f,
            horizontalGapDp = 4.36f,
            sideMarginDp = 4.36f,
        )
        val Tall = KeyGridMetrics(
            keyHeightDp = 47.5f,
            bottomKeyHeightDp = 49.0f,
            verticalGapDp = 11.5f,
            horizontalGapDp = 4.36f,
            sideMarginDp = 4.36f,
        )
    }
}

/** One visual row: [keys] drawn over [columns] equal-width column slots. */
data class KeyGridRow(val keys: List<KeySpec>, val columns: Int)

data class KeyGridRect(
    val index: Int,
    val key: KeySpec,
    val x: Float,
    val y: Float,
    val w: Float,
    val h: Float,
)

data class KeyGridLayout(
    val rects: List<KeyGridRect>,
    val widthDp: Float,
    val heightDp: Float,
)

object KeyGridGeometry {
    fun layout(
        rows: List<KeyGridRow>,
        widthDp: Float,
        metrics: KeyGridMetrics = KeyGridMetrics.Standard,
    ): KeyGridLayout {
        val active = rows.filter { it.keys.isNotEmpty() }
        val rects = ArrayList<KeyGridRect>()
        val available = (widthDp - 2f * metrics.sideMarginDp).coerceAtLeast(1f)
        var y = 0f
        active.forEachIndexed { rowIndex, row ->
            val isBottom = rowIndex == active.lastIndex
            val keyHeight = if (isBottom) metrics.bottomKeyHeightDp else metrics.keyHeightDp
            val columns = row.columns.coerceAtLeast(1)
            val gap = metrics.horizontalGapDp
            val unit = ((available - gap * (columns - 1)) / columns).coerceAtLeast(0.01f)
            val spans = row.keys.map { it.weight.coerceAtLeast(0.01f) }
            val totalSpan = spans.sum().coerceAtLeast(0.01f)
            val rowWidth = totalSpan * unit + (totalSpan - 1f) * gap
            var x = metrics.sideMarginDp + (available - rowWidth) / 2f
            for ((i, key) in row.keys.withIndex()) {
                val span = spans[i]
                val w = (span * unit + (span - 1f) * gap).coerceAtLeast(0.01f)
                rects.add(KeyGridRect(rects.size, key, x, y, w, keyHeight))
                x += w + gap
            }
            y += keyHeight + if (isBottom) 0f else metrics.verticalGapDp
        }
        return KeyGridLayout(rects, widthDp, y)
    }
}
