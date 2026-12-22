package io.github.codingparsa.orb.ui.theme

import androidx.compose.ui.graphics.luminance
import io.github.codingparsa.orb.data.OrbAppPalette
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class OrbPaletteTest {
    @Test
    fun everyPaletteHasDistinctBrandAndReadableLightDarkSchemes() {
        assertEquals(OrbAppPalette.entries.size, OrbAppPalette.entries.map { orbBrand(it).mid }.toSet().size)
        for (palette in OrbAppPalette.entries) {
            val light = orbColors(palette, dark = false)
            val dark = orbColors(palette, dark = true)
            assertTrue("low light onBackground for ${palette.key}", contrast(light.onBackground, light.background) >= 7f)
            assertTrue("low dark onSurface for ${palette.key}", contrast(dark.onSurface, dark.surface) >= 7f)
            assertTrue("low light primary for ${palette.key}", contrast(light.onPrimary, light.primary) >= 4.5f)
            assertTrue("low dark primary for ${palette.key}", contrast(dark.onPrimary, dark.primary) >= 4.5f)
            assertTrue("low dark surfaceVariant text for ${palette.key}", contrast(dark.onSurfaceVariant, dark.surfaceVariant) >= 4.5f)
        }
        assertNotEquals(orbColors(OrbAppPalette.AURORA, false).primary, orbColors(OrbAppPalette.EMBER, false).primary)
    }

    @Test
    fun buttonGradientsKeepWhiteLabelsReadable() {
        val white = androidx.compose.ui.graphics.Color.White
        for (palette in OrbAppPalette.entries) {
            val brand = orbBrand(palette)
            for (color in listOf(brand.buttonStart, brand.buttonMid, brand.buttonEnd)) {
                assertTrue("low CTA contrast for ${palette.key}: $color", contrast(white, color) >= 4.5f)
            }
        }
    }

    private fun contrast(a: androidx.compose.ui.graphics.Color, b: androidx.compose.ui.graphics.Color): Float {
        val l1 = a.luminance()
        val l2 = b.luminance()
        val hi = maxOf(l1, l2)
        val lo = minOf(l1, l2)
        return (hi + 0.05f) / (lo + 0.05f)
    }
}
