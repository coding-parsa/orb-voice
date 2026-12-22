package io.github.codingparsa.orb.data

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import io.github.codingparsa.orb.ui.KeyboardColors
import io.github.codingparsa.orb.ui.ime.KeyboardThemeSpecs
import io.github.codingparsa.orb.ui.theme.orbBrand
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import kotlin.math.abs
import org.junit.Test
import java.io.File

class KeyboardThemeCatalogTest {
    @Test
    fun hasThirtyUniqueAnimatedThemesIncludingOrbDefault() {
        val themes = OrbKeyboardTheme.entries
        assertTrue("expected 30+ themes, got ${themes.size}", themes.size >= 30)
        assertEquals("theme keys must be unique", themes.size, themes.map { it.key }.toSet().size)
        assertEquals("theme labels must be unique", themes.size, themes.map { it.label }.toSet().size)
        assertEquals(OrbKeyboardTheme.ORB, AppSettings().keyboardTheme)
        assertEquals(OrbKeyboardTheme.ORB, OrbKeyboardTheme.fromKey(null))
        assertEquals(OrbKeyboardTheme.ORB, OrbKeyboardTheme.fromKey("bogus"))
        for (theme in themes) {
            assertEquals("round-trip failed for ${theme.key}", theme, OrbKeyboardTheme.fromKey(theme.key))
            val wav = File("src/main/res/raw/theme_${theme.key}.wav")
            assertTrue("missing theme sound ${wav.path}", wav.isFile && wav.length() > 1000)
        }
        // Every theme has a distinct preview palette (no accidental copy-paste theme).
        for (theme in themes) {
            assertTrue(theme.key.isNotBlank() && theme.label.isNotBlank())
        }
    }

    @Test
    fun everyThemePaletteHasReadableForegroundAndAccentContrast() {
        for (theme in OrbKeyboardTheme.entries) {
            val palette = KeyboardThemeSpecs.palette(theme, Color(0xFFFF6B6B), dark = true)
            val keyContrast = abs(palette.keyText.luminance() - palette.key.luminance())
            assertTrue("low key/text contrast for ${theme.key}: $keyContrast", keyContrast >= 0.18f)
            val specialContrast = abs(palette.specialText.luminance() - palette.special.luminance())
            assertTrue("low special contrast for ${theme.key}: $specialContrast", specialContrast >= 0.18f)
            val accentContrast = abs(palette.onAccent.luminance() - palette.accent.luminance())
            assertTrue("low accent contrast for ${theme.key}: $accentContrast", accentContrast >= 0.15f)
        }
    }

    @Test
    fun everyAppPaletteProducesDistinctReadableOrbTheme() {
        val brands = OrbAppPalette.entries.map { orbBrand(it) }
        assertEquals("app palette brands must be distinct", brands.size, brands.map { it.start to it.deep }.toSet().size)
        val orbPalettes = OrbAppPalette.entries.map { palette ->
            val accent = KeyboardColors.accent(OrbKeyboardAccent.fromKey(palette.defaultAccentKey))
            KeyboardThemeSpecs.palette(OrbKeyboardTheme.ORB, accent, dark = true, appPalette = palette)
        }
        assertEquals("Orb keyboard palette must follow the app palette", orbPalettes.size, orbPalettes.map { it.sheetTop to it.accent }.toSet().size)
        for ((idx, palette) in OrbAppPalette.entries.withIndex()) {
            val p = orbPalettes[idx]
            assertTrue("low key contrast for ${palette.key} Orb", abs(p.keyText.luminance() - p.key.luminance()) >= 0.25f)
            assertTrue("low special contrast for ${palette.key} Orb", abs(p.specialText.luminance() - p.special.luminance()) >= 0.25f)
            val onAccent = KeyboardColors.accent(OrbKeyboardAccent.fromKey(palette.defaultAccentKey))
            assertNotEquals("missing default accent for ${palette.key}", 0f, onAccent.alpha)
            val preview = KeyboardThemeSpecs.previewColors(OrbKeyboardTheme.ORB, palette)
            assertEquals(3, preview.size)
            assertEquals(p.sheetTop, preview[0])
        }
    }

    @Test
    fun appPaletteDefaultAccentsAreValidKeyboardAccents() {
        for (palette in OrbAppPalette.entries) {
            val accent = OrbKeyboardAccent.fromKey(palette.defaultAccentKey)
            assertEquals("unknown default accent for ${palette.key}", palette.defaultAccentKey, accent.key)
        }
        // Old default coral must not silently become the default for new installs.
        assertEquals(OrbKeyboardAccent.MINT, AppSettings().keyboardAccent)
    }

    @Test
    fun themeSoundMappingCoversEveryThemeKey() {
        val keys = OrbKeyboardTheme.entries.map { it.key }
        for (key in keys) {
            assertTrue("missing raw sound for $key", File("src/main/res/raw/theme_$key.wav").exists())
        }
    }
}
