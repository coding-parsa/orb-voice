package io.github.codingparsa.orb.ui.ime

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.dp
import io.github.codingparsa.orb.R
import io.github.codingparsa.orb.data.OrbAppPalette
import io.github.codingparsa.orb.data.OrbKeyboardAccent
import io.github.codingparsa.orb.data.OrbKeyboardTheme
import io.github.codingparsa.orb.ui.KeyboardColors

/** Rich palettes and per-theme sound metadata for the animated keyboard themes. */
internal object KeyboardThemeSpecs {
    private fun pal(
        sheetTop: Long,
        sheetBottom: Long,
        key: Long,
        keyText: Long,
        special: Long,
        specialText: Long,
        hint: Long,
        border: Long,
        accent: Long,
        overrideAccent: Color? = null,
    ): KeyboardPalette {
        val acc = overrideAccent ?: Color(accent)
        val onAccent = if (acc.luminance() > 0.55f) Color(0xFF141018) else Color.White
        return KeyboardPalette(
            sheetTop = Color(sheetTop),
            sheetBottom = Color(sheetBottom),
            key = Color(key),
            keyText = Color(keyText),
            special = Color(special),
            specialText = Color(specialText),
            hint = Color(hint),
            border = Color(border),
            accent = acc,
            onAccent = onAccent,
        )
    }

    private fun orbPalette(appPalette: OrbAppPalette, accent: Color): KeyboardPalette = when (appPalette) {
        OrbAppPalette.AURORA -> pal(
            0xFF061620, 0xFF0B2A36, 0xFF12313F, 0xFFEAFBF7, 0xFF0B2532, 0xFFD5F6EF,
            0xFF9AC8C4, 0xFF2C5D68, 0xFF5EEAD4, overrideAccent = accent,
        )
        OrbAppPalette.EMBER -> pal(
            0xFF1B100A, 0xFF2D1A10, 0xFF3A2317, 0xFFFFF3E6, 0xFF291710, 0xFFFBE3CC,
            0xFFD0AE93, 0xFF5D3B27, 0xFFFDBA74, overrideAccent = accent,
        )
        OrbAppPalette.FOREST -> pal(
            0xFF07160F, 0xFF0E2A1C, 0xFF143727, 0xFFECFDF3, 0xFF0B2418, 0xFFD5F5E0,
            0xFF9BC8AB, 0xFF2A5A41, 0xFF86EFAC, overrideAccent = accent,
        )
        OrbAppPalette.OCEAN -> pal(
            0xFF04131F, 0xFF082A3F, 0xFF0E334A, 0xFFE8F8FF, 0xFF072236, 0xFFD0EEFF,
            0xFF94C4DD, 0xFF1D5270, 0xFF38BDF8, overrideAccent = accent,
        )
        OrbAppPalette.GRAPHITE -> pal(
            0xFF0E0D0C, 0xFF1D1A18, 0xFF2A2624, 0xFFF7F4F1, 0xFF1B1816, 0xFFE7E1DC,
            0xFFB8AFA8, 0xFF4A423C, 0xFFE7C99B, overrideAccent = accent,
        )
    }

    fun palette(
        theme: OrbKeyboardTheme,
        accent: Color,
        dark: Boolean,
        appPalette: OrbAppPalette = OrbAppPalette.AURORA,
    ): KeyboardPalette {
        val p = when (theme) {
        OrbKeyboardTheme.ORB -> orbPalette(appPalette, accent)
        OrbKeyboardTheme.INK -> pal(
            0xFFF8F2E6, 0xFFEFE4CF, 0xFFFFFCF5, 0xFF2B2520, 0xFFE8DCC6, 0xFF4C4137,
            0xFF786A5B, 0xFFD7C5A7, 0xFFA8322A, overrideAccent = accent,
        )
        OrbKeyboardTheme.PORCELAIN -> pal(
            0xFFF5FAFF, 0xFFE7F1FB, 0xFFFFFFFF, 0xFF223247, 0xFFDCE9F7, 0xFF476078,
            0xFF6F879E, 0xFFC6DAEE, 0xFF4F86C6, overrideAccent = accent,
        )
        OrbKeyboardTheme.MIDNIGHT -> pal(
            0xFF090F24, 0xFF151F42, 0xFF1B2750, 0xFFEAF1FF, 0xFF121A3A, 0xFFDCE7FF,
            0xFFA9BCE4, 0xFF314575, 0xFFFFD98A,
        )
        OrbKeyboardTheme.SAND -> pal(
            0xFF2B1B2F, 0xFF6E372C, 0xFF3A2438, 0xFFFFF1E0, 0xFF2A1B2D, 0xFFF7DCC4,
            0xFFD3B09B, 0xFF67465C, 0xFFFFB347,
        )
        OrbKeyboardTheme.HIGH_CONTRAST -> pal(
            0xFF000000, 0xFF000000, 0xFF141414, 0xFFFFFFFF, 0xFF2A2A2A, 0xFFFFFFFF,
            0xFFFFFFFF, 0xFF8A8A8A, 0xFFFFD400, overrideAccent = accent,
        )
        OrbKeyboardTheme.MEADOW -> pal(
            0xFFBFE8FF, 0xFFBFE49A, 0xFFFFFFFF, 0xFF17351F, 0xFFCDEBC0, 0xFF244B2E,
            0xFF4D7056, 0xFF9BCB85, 0xFF2E8B57,
        )
        OrbKeyboardTheme.CAMPFIRE -> pal(
            0xFF140E12, 0xFF3A1C12, 0xFF2A1A18, 0xFFFFF1DE, 0xFF201312, 0xFFF7D5BA,
            0xFFC9A58D, 0xFF5A2E1F, 0xFFFF7A2F,
        )
        OrbKeyboardTheme.AQUARIUM -> pal(
            0xFF072A3A, 0xFF0D4F5C, 0xFF0E3A4A, 0xFFE8FBFF, 0xFF0A2E3C, 0xFFD0F5F7,
            0xFF9FD4DC, 0xFF1E6373, 0xFF4DE1D0,
        )
        OrbKeyboardTheme.CITY -> pal(
            0xFF1A1233, 0xFF4A2545, 0xFF241B3F, 0xFFF6F0FF, 0xFF1B1430, 0xFFE8DFFF,
            0xFFC3B4DD, 0xFF4D3A6B, 0xFFFFB347,
        )
        OrbKeyboardTheme.CAT -> pal(
            0xFF3A1F33, 0xFF8A4A45, 0xFF4A2B3F, 0xFFFFF4EE, 0xFF321A2D, 0xFFFBE0D6,
            0xFFD9B4B5, 0xFF704558, 0xFFFFB08A,
        )
        OrbKeyboardTheme.RAIN -> pal(
            0xFF17222E, 0xFF2C3E4F, 0xFF22313F, 0xFFE8F2FA, 0xFF1B2834, 0xFFD8E7F4,
            0xFFA9C2D6, 0xFF3C5062, 0xFF7CC4FF,
        )
        OrbKeyboardTheme.AUTUMN -> pal(
            0xFF3A1E16, 0xFF7A3E1D, 0xFF47271C, 0xFFFFF0DC, 0xFF331A13, 0xFFF9DFC2,
            0xFFD8B296, 0xFF6E4128, 0xFFFFA447,
        )
        OrbKeyboardTheme.SAKURA -> pal(
            0xFFFFF0F5, 0xFFFFD7E6, 0xFFFFFFFF, 0xFF4A2435, 0xFFFFE0EC, 0xFF6B3A4D,
            0xFF9C6D7D, 0xFFF2B8CE, 0xFFE85D8A,
        )
        OrbKeyboardTheme.OCEAN -> pal(
            0xFF04203A, 0xFF0A3556, 0xFF0B2E4C, 0xFFE6F6FF, 0xFF07253F, 0xFFD2EEFF,
            0xFF9DC9DF, 0xFF1B5275, 0xFF58D6FF,
        )
        OrbKeyboardTheme.GALAXY -> pal(
            0xFF0E0B2A, 0xFF2A1652, 0xFF1D1640, 0xFFF3EEFF, 0xFF140F32, 0xFFE7DDFF,
            0xFFBAA9E0, 0xFF443176, 0xFFC792FF,
        )
        OrbKeyboardTheme.AURORA -> pal(
            0xFF071A23, 0xFF102F3A, 0xFF122E3A, 0xFFECFFF9, 0xFF0A2028, 0xFFD4F8F0,
            0xFF9FD2CC, 0xFF245A65, 0xFF6BFFB8,
        )
        OrbKeyboardTheme.FIREFLIES -> pal(
            0xFF071D15, 0xFF103322, 0xFF123024, 0xFFF0FFE6, 0xFF0A2118, 0xFFDDF2D0,
            0xFFA5C7A5, 0xFF28543A, 0xFFD7FF6B,
        )
        OrbKeyboardTheme.SNOW -> pal(
            0xFFEAF6FF, 0xFFC8E2F3, 0xFFFFFFFF, 0xFF1E3345, 0xFFDCECF7, 0xFF3C566B,
            0xFF6B879C, 0xFFB4D1E5, 0xFF4C9ED9,
        )
        OrbKeyboardTheme.ZEN -> pal(
            0xFFF4EBD7, 0xFFD9CBA8, 0xFFFFFDF4, 0xFF3A3326, 0xFFEDE2C9, 0xFF5A503E,
            0xFF81745D, 0xFFCDBE9D, 0xFFC85A2A,
        )
        OrbKeyboardTheme.BEACH -> pal(
            0xFFD8F4FF, 0xFF8ED8E8, 0xFFFFFFFF, 0xFF17384A, 0xFFC5ECF4, 0xFF2E5567,
            0xFF5F8799, 0xFF9BD4DF, 0xFFFF9F43,
        )
        OrbKeyboardTheme.COFFEE -> pal(
            0xFF2B1B14, 0xFF4A2E20, 0xFF3A251B, 0xFFFFF1E2, 0xFF24160F, 0xFFF8E1C8,
            0xFFC6A88C, 0xFF61412F, 0xFFE7A55C,
        )
        OrbKeyboardTheme.NEON -> pal(
            0xFF080512, 0xFF1A0A2E, 0xFF1A1030, 0xFFF7F1FF, 0xFF120A24, 0xFFE8DAFF,
            0xFFB49AD9, 0xFF5A2B8A, 0xFFFF3FD8,
        )
        OrbKeyboardTheme.CANDY -> pal(
            0xFFF3E7FF, 0xFFFFD9EA, 0xFFFFFFFF, 0xFF4A2B5A, 0xFFF6E3FF, 0xFF623D77,
            0xFF9674A8, 0xFFE3BEF5, 0xFFFF6FAE,
        )
        OrbKeyboardTheme.JUNGLE -> pal(
            0xFF07231A, 0xFF10452D, 0xFF123A29, 0xFFF0FFF4, 0xFF0A2B20, 0xFFD8F5E0,
            0xFF9BC7A5, 0xFF2C6A4C, 0xFF6EE7A8,
        )
        OrbKeyboardTheme.LAVA -> pal(
            0xFF150707, 0xFF3A0F0A, 0xFF2A1110, 0xFFFFF0E8, 0xFF1C0A09, 0xFFF7D5C7,
            0xFFC79D90, 0xFF6B2418, 0xFFFF5A2A,
        )
        OrbKeyboardTheme.CIRCUIT -> pal(
            0xFF06131F, 0xFF0B2133, 0xFF0E2638, 0xFFE6FAFF, 0xFF081A28, 0xFFCDEFF7,
            0xFF8CB9C9, 0xFF1D4A63, 0xFF38F2FF,
        )
        OrbKeyboardTheme.LANTERNS -> pal(
            0xFF1E1A3F, 0xFF5A315A, 0xFF2D2552, 0xFFFFF6E8, 0xFF201A43, 0xFFF3E2CE,
            0xFFC8B4CA, 0xFF5C467A, 0xFFFFB65C,
        )
        OrbKeyboardTheme.MANDALA -> pal(
            0xFF1A142B, 0xFF2A2444, 0xFF261F3E, 0xFFF8F0FF, 0xFF1C1630, 0xFFE9E0F7,
            0xFFB9ADD2, 0xFF4B3D6E, 0xFFFFD166,
        )
        OrbKeyboardTheme.BIRDS -> pal(
            0xFF2A2A55, 0xFFF2A65A, 0xFF3B315C, 0xFFFFF6E8, 0xFF2B2448, 0xFFFBE8D2,
            0xFFD2B6B0, 0xFF6B5B8C, 0xFFFFD166,
        )
    }
        val onAccent = if (accent.luminance() > 0.55f) Color(0xFF141018) else Color.White
        return p.copy(accent = accent, onAccent = onAccent)
    }

    fun previewColors(theme: OrbKeyboardTheme, appPalette: OrbAppPalette = OrbAppPalette.AURORA): List<Color> {
        val defaultAccent = OrbKeyboardAccent.fromKey(appPalette.defaultAccentKey)
        val p = palette(theme, KeyboardColors.accent(defaultAccent), false, appPalette)
        return listOf(p.sheetTop, p.sheetBottom, p.accent)
    }

    fun soundRes(theme: OrbKeyboardTheme): Int = when (theme) {
        OrbKeyboardTheme.ORB -> R.raw.theme_orb
        OrbKeyboardTheme.INK -> R.raw.theme_ink
        OrbKeyboardTheme.PORCELAIN -> R.raw.theme_porcelain
        OrbKeyboardTheme.MIDNIGHT -> R.raw.theme_midnight
        OrbKeyboardTheme.SAND -> R.raw.theme_sand
        OrbKeyboardTheme.HIGH_CONTRAST -> R.raw.theme_contrast
        OrbKeyboardTheme.MEADOW -> R.raw.theme_meadow
        OrbKeyboardTheme.CAMPFIRE -> R.raw.theme_campfire
        OrbKeyboardTheme.AQUARIUM -> R.raw.theme_aquarium
        OrbKeyboardTheme.CITY -> R.raw.theme_city
        OrbKeyboardTheme.CAT -> R.raw.theme_cat
        OrbKeyboardTheme.RAIN -> R.raw.theme_rain
        OrbKeyboardTheme.AUTUMN -> R.raw.theme_autumn
        OrbKeyboardTheme.SAKURA -> R.raw.theme_sakura
        OrbKeyboardTheme.OCEAN -> R.raw.theme_ocean
        OrbKeyboardTheme.GALAXY -> R.raw.theme_galaxy
        OrbKeyboardTheme.AURORA -> R.raw.theme_aurora
        OrbKeyboardTheme.FIREFLIES -> R.raw.theme_fireflies
        OrbKeyboardTheme.SNOW -> R.raw.theme_snow
        OrbKeyboardTheme.ZEN -> R.raw.theme_zen
        OrbKeyboardTheme.BEACH -> R.raw.theme_beach
        OrbKeyboardTheme.COFFEE -> R.raw.theme_coffee
        OrbKeyboardTheme.NEON -> R.raw.theme_neon
        OrbKeyboardTheme.CANDY -> R.raw.theme_candy
        OrbKeyboardTheme.JUNGLE -> R.raw.theme_jungle
        OrbKeyboardTheme.LAVA -> R.raw.theme_lava
        OrbKeyboardTheme.CIRCUIT -> R.raw.theme_circuit
        OrbKeyboardTheme.LANTERNS -> R.raw.theme_lanterns
        OrbKeyboardTheme.MANDALA -> R.raw.theme_mandala
        OrbKeyboardTheme.BIRDS -> R.raw.theme_birds
    }
}

/** Small live preview of a keyboard theme, used in Settings. */
@Composable
internal fun KeyboardThemePreview(
    theme: OrbKeyboardTheme,
    accent: OrbKeyboardAccent,
    modifier: Modifier = Modifier,
    appPalette: OrbAppPalette = OrbAppPalette.AURORA,
) {
    val palette = KeyboardThemeSpecs.palette(theme, KeyboardColors.accent(accent), false, appPalette)
    val shape = RoundedCornerShape(18.dp)
    val timeState = rememberThemeTime()
    Box(
        modifier = modifier
            .clip(shape)
            .background(Brush.verticalGradient(listOf(palette.sheetTop, palette.sheetBottom)))
            .border(1.dp, palette.border, shape),
        contentAlignment = Alignment.Center,
    ) {
        MicBoxThemeScene(
            theme = theme,
            palette = palette,
            time = { timeState.value },
            appPalette = appPalette,
            modifier = Modifier.fillMaxSize(),
        )
    }
}
