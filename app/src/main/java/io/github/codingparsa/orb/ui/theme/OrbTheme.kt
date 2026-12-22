package io.github.codingparsa.orb.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.codingparsa.orb.R
import io.github.codingparsa.orb.data.OrbAppPalette
import io.github.codingparsa.orb.data.OrbThemeMode

/** Brand gradient colors for one product palette (used by the orb mark, mic button and accents). */
@Immutable
data class OrbBrand(
    val start: Color,
    val mid: Color,
    val end: Color,
    val deep: Color,
    val warmStart: Color,
    val warmEnd: Color,
    val buttonStart: Color = Color(0xFF0F766E),
    val buttonMid: Color = Color(0xFF0E7490),
    val buttonEnd: Color = Color(0xFF4338CA),
) {
    /** Bright gradient for decorative marks, dots and highlights. */
    val accentBrush: Brush get() = Brush.linearGradient(listOf(mid, end, deep))
    val warmBrush: Brush get() = Brush.linearGradient(listOf(warmStart, warmEnd))

    /** Deeper gradient for filled buttons so white labels stay readable on every palette. */
    val buttonBrush: Brush get() = Brush.linearGradient(listOf(buttonStart, buttonMid, buttonEnd))
}

val OrbInk = Color(0xFF07101F)
val OrbPorcelain = Color(0xFFF6FAFF)

val LocalOrbDark = staticCompositionLocalOf { false }
val LocalOrbBrand = staticCompositionLocalOf {
    OrbBrand(
        start = Color(0xFFA7F3D0), mid = Color(0xFF5EEAD4), end = Color(0xFF38BDF8),
        deep = Color(0xFF6366F1), warmStart = Color(0xFFFDE68A), warmEnd = Color(0xFFFCD34D),
        buttonStart = Color(0xFF0F766E), buttonMid = Color(0xFF0E7490), buttonEnd = Color(0xFF4338CA),
    )
}

fun orbBrand(palette: OrbAppPalette): OrbBrand = when (palette) {
    OrbAppPalette.AURORA -> OrbBrand(
        start = Color(0xFFA7F3D0), mid = Color(0xFF5EEAD4), end = Color(0xFF38BDF8),
        deep = Color(0xFF6366F1), warmStart = Color(0xFFFEF3C7), warmEnd = Color(0xFFFCD34D),
        buttonStart = Color(0xFF0F766E), buttonMid = Color(0xFF0E7490), buttonEnd = Color(0xFF4338CA),
    )
    OrbAppPalette.EMBER -> OrbBrand(
        start = Color(0xFFFFE4B5), mid = Color(0xFFFDBA74), end = Color(0xFFF97316),
        deep = Color(0xFFB45309), warmStart = Color(0xFFFDE68A), warmEnd = Color(0xFFFB923C),
        buttonStart = Color(0xFF9A3412), buttonMid = Color(0xFFB45309), buttonEnd = Color(0xFF7C2D12),
    )
    OrbAppPalette.FOREST -> OrbBrand(
        start = Color(0xFFD9F99D), mid = Color(0xFF86EFAC), end = Color(0xFF34D399),
        deep = Color(0xFF0F766E), warmStart = Color(0xFFFDE68A), warmEnd = Color(0xFFFDBA74),
        buttonStart = Color(0xFF166534), buttonMid = Color(0xFF0F766E), buttonEnd = Color(0xFF115E59),
    )
    OrbAppPalette.OCEAN -> OrbBrand(
        start = Color(0xFFBAE6FD), mid = Color(0xFF38BDF8), end = Color(0xFF0EA5E9),
        deep = Color(0xFF1D4ED8), warmStart = Color(0xFFFDE68A), warmEnd = Color(0xFFFDBA74),
        buttonStart = Color(0xFF0369A1), buttonMid = Color(0xFF0E7490), buttonEnd = Color(0xFF1D4ED8),
    )
    OrbAppPalette.GRAPHITE -> OrbBrand(
        start = Color(0xFFF5F5F4), mid = Color(0xFFD6D3D1), end = Color(0xFFA8A29E),
        deep = Color(0xFF78716C), warmStart = Color(0xFFE7C99B), warmEnd = Color(0xFFD6B98C),
        buttonStart = Color(0xFF44403C), buttonMid = Color(0xFF57534E), buttonEnd = Color(0xFF292524),
    )
}

private val OrbLightColors = lightColorScheme(
    primary = Color(0xFF0F766E),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFCCFBF1),
    onPrimaryContainer = Color(0xFF0F3D3A),
    secondary = Color(0xFF2563EB),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFDBEAFE),
    onSecondaryContainer = Color(0xFF122B54),
    tertiary = Color(0xFFB45309),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFFEF3C7),
    onTertiaryContainer = Color(0xFF4A2A00),
    background = Color(0xFFF6FAFF),
    onBackground = Color(0xFF0D1B2A),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF0D1B2A),
    surfaceVariant = Color(0xFFE4EDF8),
    onSurfaceVariant = Color(0xFF4D607A),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF9FCFF),
    surfaceContainer = Color(0xFFF1F7FE),
    surfaceContainerHigh = Color(0xFFE8F1FB),
    surfaceContainerHighest = Color(0xFFDEE9F6),
    outline = Color(0xFFB7C7DB),
    outlineVariant = Color(0xFFD8E4F2),
    error = Color(0xFFB3261E),
    onError = Color.White,
    errorContainer = Color(0xFFFFDAD6),
    onErrorContainer = Color(0xFF410002),
    scrim = Color(0xFF000000),
)

private val OrbDarkColors = darkColorScheme(
    primary = Color(0xFF5EEAD4),
    onPrimary = Color(0xFF053B36),
    primaryContainer = Color(0xFF115E59),
    onPrimaryContainer = Color(0xFFCCFBF1),
    secondary = Color(0xFF7DD3FC),
    onSecondary = Color(0xFF082F49),
    secondaryContainer = Color(0xFF164E63),
    onSecondaryContainer = Color(0xFFDBEAFE),
    tertiary = Color(0xFFFCD34D),
    onTertiary = Color(0xFF422B00),
    tertiaryContainer = Color(0xFF5C4000),
    onTertiaryContainer = Color(0xFFFEF3C7),
    background = Color(0xFF070F1C),
    onBackground = Color(0xFFEAF4FF),
    surface = Color(0xFF0D1A2C),
    onSurface = Color(0xFFEAF4FF),
    surfaceVariant = Color(0xFF1A2A40),
    onSurfaceVariant = Color(0xFFB5C8DF),
    surfaceContainerLowest = Color(0xFF040A14),
    surfaceContainerLow = Color(0xFF0A1525),
    surfaceContainer = Color(0xFF112036),
    surfaceContainerHigh = Color(0xFF172B44),
    surfaceContainerHighest = Color(0xFF1E3653),
    outline = Color(0xFF3C5473),
    outlineVariant = Color(0xFF243A55),
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005),
    errorContainer = Color(0xFF93000A),
    onErrorContainer = Color(0xFFFFDAD6),
    scrim = Color(0xFF000000),
)

private val EmberLight = lightColorScheme(
    primary = Color(0xFFC2410C), onPrimary = Color.White,
    primaryContainer = Color(0xFFFFEDD5), onPrimaryContainer = Color(0xFF431407),
    secondary = Color(0xFF9A3412), onSecondary = Color.White,
    secondaryContainer = Color(0xFFFEE2D0), onSecondaryContainer = Color(0xFF431407),
    tertiary = Color(0xFFA16207), onTertiary = Color.White,
    tertiaryContainer = Color(0xFFFEF3C7), onTertiaryContainer = Color(0xFF422B00),
    background = Color(0xFFFFF9F4), onBackground = Color(0xFF2B1A12),
    surface = Color(0xFFFFFFFF), onSurface = Color(0xFF2B1A12),
    surfaceVariant = Color(0xFFF5EAE1), onSurfaceVariant = Color(0xFF6B5143),
    surfaceContainerLowest = Color(0xFFFFFFFF), surfaceContainerLow = Color(0xFFFFFBF7),
    surfaceContainer = Color(0xFFFFF4EC), surfaceContainerHigh = Color(0xFFF8ECE3),
    surfaceContainerHighest = Color(0xFFF1E2D7),
    outline = Color(0xFFD8C4B4), outlineVariant = Color(0xFFEEDFD3),
    error = Color(0xFFB3261E), onError = Color.White,
    errorContainer = Color(0xFFFFDAD6), onErrorContainer = Color(0xFF410002), scrim = Color.Black,
)

private val EmberDark = darkColorScheme(
    primary = Color(0xFFFDBA74), onPrimary = Color(0xFF4A1D00),
    primaryContainer = Color(0xFF7C2D12), onPrimaryContainer = Color(0xFFFFEDD5),
    secondary = Color(0xFFFCA5A5), onSecondary = Color(0xFF5C0A0A),
    secondaryContainer = Color(0xFF7F1D1D), onSecondaryContainer = Color(0xFFFEE2E2),
    tertiary = Color(0xFFFDE68A), onTertiary = Color(0xFF3F2D00),
    tertiaryContainer = Color(0xFF574100), onTertiaryContainer = Color(0xFFFEF3C7),
    background = Color(0xFF160E0B), onBackground = Color(0xFFFFF2E8),
    surface = Color(0xFF1F1511), onSurface = Color(0xFFFFF2E8),
    surfaceVariant = Color(0xFF30211B), onSurfaceVariant = Color(0xFFD8BFB0),
    surfaceContainerLowest = Color(0xFF110A08), surfaceContainerLow = Color(0xFF1A110E),
    surfaceContainer = Color(0xFF221713), surfaceContainerHigh = Color(0xFF2D1F19),
    surfaceContainerHighest = Color(0xFF3A2922),
    outline = Color(0xFF6B4E40), outlineVariant = Color(0xFF4A342B),
    error = Color(0xFFFFB4AB), onError = Color(0xFF690005),
    errorContainer = Color(0xFF93000A), onErrorContainer = Color(0xFFFFDAD6), scrim = Color.Black,
)

private val ForestLight = lightColorScheme(
    primary = Color(0xFF166534), onPrimary = Color.White,
    primaryContainer = Color(0xFFDCFCE7), onPrimaryContainer = Color(0xFF052E16),
    secondary = Color(0xFF0F766E), onSecondary = Color.White,
    secondaryContainer = Color(0xFFCCFBF1), onSecondaryContainer = Color(0xFF0F3D3A),
    tertiary = Color(0xFFA16207), onTertiary = Color.White,
    tertiaryContainer = Color(0xFFFEF3C7), onTertiaryContainer = Color(0xFF422B00),
    background = Color(0xFFF5FAF6), onBackground = Color(0xFF10231A),
    surface = Color(0xFFFFFFFF), onSurface = Color(0xFF10231A),
    surfaceVariant = Color(0xFFE3EFE6), onSurfaceVariant = Color(0xFF4B6355),
    surfaceContainerLowest = Color(0xFFFFFFFF), surfaceContainerLow = Color(0xFFF9FDFA),
    surfaceContainer = Color(0xFFF0F8F2), surfaceContainerHigh = Color(0xFFE8F3EB),
    surfaceContainerHighest = Color(0xFFDEEBE2),
    outline = Color(0xFFB8CEBF), outlineVariant = Color(0xFFD6E5DB),
    error = Color(0xFFB3261E), onError = Color.White,
    errorContainer = Color(0xFFFFDAD6), onErrorContainer = Color(0xFF410002), scrim = Color.Black,
)

private val ForestDark = darkColorScheme(
    primary = Color(0xFF86EFAC), onPrimary = Color(0xFF052E16),
    primaryContainer = Color(0xFF14532D), onPrimaryContainer = Color(0xFFDCFCE7),
    secondary = Color(0xFF5EEAD4), onSecondary = Color(0xFF063B36),
    secondaryContainer = Color(0xFF115E59), onSecondaryContainer = Color(0xFFCCFBF1),
    tertiary = Color(0xFFFDE68A), onTertiary = Color(0xFF3F2D00),
    tertiaryContainer = Color(0xFF574100), onTertiaryContainer = Color(0xFFFEF3C7),
    background = Color(0xFF07140E), onBackground = Color(0xFFECFDF3),
    surface = Color(0xFF0E2118), onSurface = Color(0xFFECFDF3),
    surfaceVariant = Color(0xFF1B3528), onSurfaceVariant = Color(0xFFB4D1BF),
    surfaceContainerLowest = Color(0xFF040D08), surfaceContainerLow = Color(0xFF0A1A12),
    surfaceContainer = Color(0xFF10261B), surfaceContainerHigh = Color(0xFF173325),
    surfaceContainerHighest = Color(0xFF1F4231),
    outline = Color(0xFF3D6350), outlineVariant = Color(0xFF284737),
    error = Color(0xFFFFB4AB), onError = Color(0xFF690005),
    errorContainer = Color(0xFF93000A), onErrorContainer = Color(0xFFFFDAD6), scrim = Color.Black,
)

private val OceanLight = lightColorScheme(
    primary = Color(0xFF0369A1), onPrimary = Color.White,
    primaryContainer = Color(0xFFE0F2FE), onPrimaryContainer = Color(0xFF082F49),
    secondary = Color(0xFF0E7490), onSecondary = Color.White,
    secondaryContainer = Color(0xFFCFFAFE), onSecondaryContainer = Color(0xFF0C4A6E),
    tertiary = Color(0xFFA16207), onTertiary = Color.White,
    tertiaryContainer = Color(0xFFFEF3C7), onTertiaryContainer = Color(0xFF422B00),
    background = Color(0xFFF4FAFF), onBackground = Color(0xFF0B2234),
    surface = Color(0xFFFFFFFF), onSurface = Color(0xFF0B2234),
    surfaceVariant = Color(0xFFE0EEF8), onSurfaceVariant = Color(0xFF48677D),
    surfaceContainerLowest = Color(0xFFFFFFFF), surfaceContainerLow = Color(0xFFF8FCFF),
    surfaceContainer = Color(0xFFEFF7FD), surfaceContainerHigh = Color(0xFFE5F1FA),
    surfaceContainerHighest = Color(0xFFDAEAF6),
    outline = Color(0xFFB3CEE0), outlineVariant = Color(0xFFD2E4F0),
    error = Color(0xFFB3261E), onError = Color.White,
    errorContainer = Color(0xFFFFDAD6), onErrorContainer = Color(0xFF410002), scrim = Color.Black,
)

private val OceanDark = darkColorScheme(
    primary = Color(0xFF7DD3FC), onPrimary = Color(0xFF082F49),
    primaryContainer = Color(0xFF0C4A6E), onPrimaryContainer = Color(0xFFE0F2FE),
    secondary = Color(0xFF67E8F9), onSecondary = Color(0xFF064E5B),
    secondaryContainer = Color(0xFF155E75), onSecondaryContainer = Color(0xFFCFFAFE),
    tertiary = Color(0xFFFDE68A), onTertiary = Color(0xFF422B00),
    tertiaryContainer = Color(0xFF5C4000), onTertiaryContainer = Color(0xFFFEF3C7),
    background = Color(0xFF05111C), onBackground = Color(0xFFE6F7FF),
    surface = Color(0xFF0A1C2D), onSurface = Color(0xFFE6F7FF),
    surfaceVariant = Color(0xFF152F44), onSurfaceVariant = Color(0xFFAECBE0),
    surfaceContainerLowest = Color(0xFF030B13), surfaceContainerLow = Color(0xFF071825),
    surfaceContainer = Color(0xFF0D2334), surfaceContainerHigh = Color(0xFF143045),
    surfaceContainerHighest = Color(0xFF1C3F59),
    outline = Color(0xFF355C78), outlineVariant = Color(0xFF203E55),
    error = Color(0xFFFFB4AB), onError = Color(0xFF690005),
    errorContainer = Color(0xFF93000A), onErrorContainer = Color(0xFFFFDAD6), scrim = Color.Black,
)

private val GraphiteLight = lightColorScheme(
    primary = Color(0xFF44403C), onPrimary = Color.White,
    primaryContainer = Color(0xFFE7E5E4), onPrimaryContainer = Color(0xFF1C1917),
    secondary = Color(0xFF57534E), onSecondary = Color.White,
    secondaryContainer = Color(0xFFF5F5F4), onSecondaryContainer = Color(0xFF292524),
    tertiary = Color(0xFFA16207), onTertiary = Color.White,
    tertiaryContainer = Color(0xFFFEF3C7), onTertiaryContainer = Color(0xFF422B00),
    background = Color(0xFFFAFAF9), onBackground = Color(0xFF1C1917),
    surface = Color(0xFFFFFFFF), onSurface = Color(0xFF1C1917),
    surfaceVariant = Color(0xFFECEBE9), onSurfaceVariant = Color(0xFF5A5551),
    surfaceContainerLowest = Color(0xFFFFFFFF), surfaceContainerLow = Color(0xFFFCFCFB),
    surfaceContainer = Color(0xFFF5F4F3), surfaceContainerHigh = Color(0xFFEEEDEC),
    surfaceContainerHighest = Color(0xFFE5E3E1),
    outline = Color(0xFFC7C2BD), outlineVariant = Color(0xFFE2DEDA),
    error = Color(0xFFB3261E), onError = Color.White,
    errorContainer = Color(0xFFFFDAD6), onErrorContainer = Color(0xFF410002), scrim = Color.Black,
)

private val GraphiteDark = darkColorScheme(
    primary = Color(0xFFE7E5E4), onPrimary = Color(0xFF292524),
    primaryContainer = Color(0xFF44403C), onPrimaryContainer = Color(0xFFF5F5F4),
    secondary = Color(0xFFD6D3D1), onSecondary = Color(0xFF292524),
    secondaryContainer = Color(0xFF57534E), onSecondaryContainer = Color(0xFFF5F5F4),
    tertiary = Color(0xFFE7C99B), onTertiary = Color(0xFF3F2D00),
    tertiaryContainer = Color(0xFF574100), onTertiaryContainer = Color(0xFFFEF3C7),
    background = Color(0xFF0C0B0B), onBackground = Color(0xFFF5F4F2),
    surface = Color(0xFF171514), onSurface = Color(0xFFF5F4F2),
    surfaceVariant = Color(0xFF282523), onSurfaceVariant = Color(0xFFC7C1BC),
    surfaceContainerLowest = Color(0xFF070606), surfaceContainerLow = Color(0xFF12100F),
    surfaceContainer = Color(0xFF1B1917), surfaceContainerHigh = Color(0xFF252220),
    surfaceContainerHighest = Color(0xFF312E2B),
    outline = Color(0xFF514C48), outlineVariant = Color(0xFF36322F),
    error = Color(0xFFFFB4AB), onError = Color(0xFF690005),
    errorContainer = Color(0xFF93000A), onErrorContainer = Color(0xFFFFDAD6), scrim = Color.Black,
)

fun orbColors(palette: OrbAppPalette, dark: Boolean): ColorScheme = when (palette) {
    OrbAppPalette.AURORA -> if (dark) OrbDarkColors else OrbLightColors
    OrbAppPalette.EMBER -> if (dark) EmberDark else EmberLight
    OrbAppPalette.FOREST -> if (dark) ForestDark else ForestLight
    OrbAppPalette.OCEAN -> if (dark) OceanDark else OceanLight
    OrbAppPalette.GRAPHITE -> if (dark) GraphiteDark else GraphiteLight
}

val OrbFontFamily = FontFamily(
    Font(R.font.outfit_regular, FontWeight.Normal),
    Font(R.font.outfit_medium, FontWeight.Medium),
    Font(R.font.outfit_semibold, FontWeight.SemiBold),
    Font(R.font.outfit_bold, FontWeight.Bold),
)

private fun ts(
    weight: FontWeight,
    size: Int,
    line: Int,
    spacing: Double = 0.0,
) = TextStyle(
    fontFamily = OrbFontFamily,
    fontWeight = weight,
    fontSize = size.sp,
    lineHeight = line.sp,
    letterSpacing = spacing.sp,
)

val OrbTypography = Typography(
    displayLarge = ts(FontWeight.Bold, 52, 58, -1.2),
    displayMedium = ts(FontWeight.Bold, 42, 48, -0.9),
    displaySmall = ts(FontWeight.Bold, 34, 40, -0.6),
    headlineLarge = ts(FontWeight.Bold, 30, 36, -0.4),
    headlineMedium = ts(FontWeight.Bold, 26, 32, -0.3),
    headlineSmall = ts(FontWeight.SemiBold, 22, 28, -0.2),
    titleLarge = ts(FontWeight.SemiBold, 20, 26),
    titleMedium = ts(FontWeight.SemiBold, 16, 22),
    titleSmall = ts(FontWeight.SemiBold, 14, 20),
    bodyLarge = ts(FontWeight.Normal, 16, 24),
    bodyMedium = ts(FontWeight.Normal, 14, 21),
    bodySmall = ts(FontWeight.Normal, 12, 17),
    labelLarge = ts(FontWeight.SemiBold, 15, 20),
    labelMedium = ts(FontWeight.Medium, 13, 18),
    labelSmall = ts(FontWeight.Medium, 11, 15, 0.4),
)

val OrbShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(26.dp),
    extraLarge = RoundedCornerShape(32.dp),
)

@Composable
fun OrbTheme(
    mode: OrbThemeMode,
    palette: OrbAppPalette = OrbAppPalette.AURORA,
    content: @Composable () -> Unit,
) {
    val dark = when (mode) {
        OrbThemeMode.SYSTEM -> isSystemInDarkTheme()
        OrbThemeMode.LIGHT -> false
        OrbThemeMode.DARK -> true
    }
    CompositionLocalProvider(
        LocalOrbDark provides dark,
        LocalOrbBrand provides orbBrand(palette),
    ) {
        MaterialTheme(
            colorScheme = orbColors(palette, dark),
            typography = OrbTypography,
            shapes = OrbShapes,
            content = content,
        )
    }
}
