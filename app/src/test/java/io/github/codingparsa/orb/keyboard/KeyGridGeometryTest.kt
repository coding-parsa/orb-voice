package io.github.codingparsa.orb.keyboard

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class KeyGridGeometryTest {
    private val pxPerDp = 2.75f
    private val widthDp = 1080f / pxPerDp

    private fun KeySpec.w(weight: Float) = copy(weight = weight)

    private fun assertPx(expectedPx: Float, actualDp: Float, label: String, tolerancePx: Float = 0.6f) {
        val actualPx = actualDp * pxPerDp
        assertEquals(label, expectedPx, actualPx, tolerancePx)
    }

    private fun rectsFor(rows: List<KeyGridRow>, metrics: KeyGridMetrics = KeyGridMetrics.Standard): List<KeyGridRect> =
        KeyGridGeometry.layout(rows, widthDp, metrics).rects

    @Test
    fun latinRowsMatchMeasuredGboardGeometry() {
        val k = KeySpec("a", KeyAction.Char("a"))
        val rows = listOf(
            KeyGridRow(List(10) { k }, columns = 10),
            KeyGridRow(List(9) { k }, columns = 10),
            KeyGridRow(
                listOf(k.w(1.5f)) + List(7) { k } + listOf(k.w(1.5f)),
                columns = 10,
            ),
            KeyGridRow(
                listOf(k.w(1.5f), k.w(1f), k.w(1f), k.w(4f), k.w(1f), k.w(1.5f)),
                columns = 10,
            ),
        )
        val grid = KeyGridGeometry.layout(rows, widthDp, KeyGridMetrics.Standard)
        val rects = grid.rects
        assertEquals(10 + 9 + 9 + 6, rects.size)

        // Row 1: 10 keys, 12 px margins/gaps, 94.8 px keys (x=12..1068 px).
        assertPx(12f, rects[0].x, "row1 x0")
        assertPx(94.8f, rects[0].w, "row1 key width", tolerancePx = 0.8f)
        assertPx(12f, rects[1].x - rects[0].x - rects[0].w, "row1 gap")
        assertPx(1068f, rects[9].x + rects[9].w, "row1 right edge", tolerancePx = 1f)

        // Row 2: 9 keys centered with the same key width (starts x=66 px).
        val row2 = rects[10]
        assertPx(66f, row2.x, "row2 centered start", tolerancePx = 1f)
        assertEquals("row2 same key width", rects[0].w, row2.w, 0.01f)
        assertPx(1014.5f, rects[18].x + rects[18].w, "row2 centered end", tolerancePx = 1f)

        // Row 3: Shift 1.5 columns, 7 letters, Backspace 1.5 columns.
        val row3Start = 19
        assertPx(148.2f, rects[row3Start].w, "shift width", tolerancePx = 1f)
        assertPx(148.2f, rects[row3Start + 8].w, "backspace width", tolerancePx = 1f)
        assertPx(1068.2f, rects[row3Start + 8].x + rects[row3Start + 8].w, "row3 right edge", tolerancePx = 1f)

        // Bottom row: weights 1.5 / 1 / 1 / 4 / 1 / 1.5.
        val bottomStart = 28
        assertPx(148.2f, rects[bottomStart].w, "?123 width", tolerancePx = 1f)
        assertPx(94.8f, rects[bottomStart + 1].w, "emoji width", tolerancePx = 0.8f)
        assertPx(415.2f, rects[bottomStart + 3].w, "space width", tolerancePx = 1.2f)
        assertPx(148.2f, rects[bottomStart + 5].w, "enter width", tolerancePx = 1f)

        // Vertical rhythm: key heights 112 px (bottom 115 px), gaps 27 px.
        assertPx(111.7f, rects[0].h, "row1 height", tolerancePx = 1f)
        assertPx(111.7f, rects[10].h, "row2 height", tolerancePx = 1f)
        assertPx(111.7f, rects[19].h, "row3 height", tolerancePx = 1f)
        assertPx(115f, rects[28].h, "bottom height", tolerancePx = 1f)
        assertPx(138.6f, rects[10].y - rects[0].y, "row pitch", tolerancePx = 1f)
        assertPx(27f, rects[10].y - (rects[0].y + rects[0].h), "vertical gap", tolerancePx = 1f)
        assertPx(531f, grid.heightDp, "total grid height", tolerancePx = 1.5f)
    }

    @Test
    fun persianElevenColumnGridMatchesGboardPersianGeometry() {
        val k = KeySpec("ض", KeyAction.Char("ض"))
        val rows = listOf(
            KeyGridRow(List(11) { k }, columns = 11),
            KeyGridRow(List(11) { k }, columns = 11),
            KeyGridRow(List(10) { k } + k.w(1f), columns = 11),
        )
        val rects = rectsFor(rows)
        assertEquals(33, rects.size)
        assertPx(12f, rects[0].x, "fa row1 x0")
        assertPx(85f, rects[0].w, "fa key width", tolerancePx = 0.8f)
        assertPx(1068f, rects[10].x + rects[10].w, "fa row1 right edge", tolerancePx = 1f)
        assertPx(85f, rects[32].w, "fa backspace width (1 column)", tolerancePx = 0.8f)
    }

    @Test
    fun compactAndTallScaleVerticallyOnly() {
        val k = KeySpec("a", KeyAction.Char("a"))
        val rows = listOf(KeyGridRow(List(10) { k }, columns = 10))
        val standard = KeyGridGeometry.layout(rows, widthDp, KeyGridMetrics.Standard)
        val compact = KeyGridGeometry.layout(rows, widthDp, KeyGridMetrics.Compact)
        val tall = KeyGridGeometry.layout(rows, widthDp, KeyGridMetrics.Tall)
        assertTrue(compact.heightDp < standard.heightDp)
        assertTrue(tall.heightDp > standard.heightDp)
        assertEquals(standard.rects[0].x, compact.rects[0].x, 0.001f)
        assertEquals(standard.rects[0].w, compact.rects[0].w, 0.001f)
        assertEquals(standard.rects[0].w, tall.rects[0].w, 0.001f)
    }
}
