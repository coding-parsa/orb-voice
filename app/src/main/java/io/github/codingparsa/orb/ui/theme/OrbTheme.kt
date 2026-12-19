package io.github.codingparsa.orb.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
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
import io.github.codingparsa.orb.data.OrbThemeMode

// The Orb palette: warm coral and magenta with a violet edge, on deep ink or warm porcelain.
val OrbPeach = Color(0xFFFFC08A)
val OrbCoral = Color(0xFFFF8A5B)
val OrbMagenta = Color(0xFFFF4D8D)
val OrbViolet = Color(0xFF7C5CFF)
val OrbInk = Color(0xFF120E1B)
val OrbPorcelain = Color(0xFFFFF8F4)

val OrbAccentBrush: Brush = Brush.linearGradient(listOf(OrbCoral, OrbMagenta, OrbViolet))
val OrbWarmBrush: Brush = Brush.linearGradient(listOf(OrbPeach, OrbCoral, OrbMagenta))

val LocalOrbDark = staticCompositionLocalOf { false }

val OrbLightColors = lightColorScheme(
    primary = Color(0xFFD6336C),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFFFDDE8),
    onPrimaryContainer = Color(0xFF5C0A2C),
    secondary = Color(0xFF7B4BD6),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFEDE2FF),
    onSecondaryContainer = Color(0xFF2B0F4D),
    tertiary = Color(0xFFD9622F),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFFFE0D1),
    onTertiaryContainer = Color(0xFF4A1500),
    background = Color(0xFFFFF8F4),
    onBackground = Color(0xFF231A24),
    surface = Color(0xFFFFFCFA),
    onSurface = Color(0xFF231A24),
    surfaceVariant = Color(0xFFF4E9E2),
    onSurfaceVariant = Color(0xFF6C5D6B),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFFFF7F2),
    surfaceContainer = Color(0xFFFBF1EB),
    surfaceContainerHigh = Color(0xFFF6EAE3),
    surfaceContainerHighest = Color(0xFFF0E3DC),
    outline = Color(0xFFD8C7C0),
    outlineVariant = Color(0xFFEFE1DA),
    error = Color(0xFFB3261E),
    onError = Color.White,
    errorContainer = Color(0xFFFFDAD6),
    onErrorContainer = Color(0xFF410002),
    scrim = Color(0xFF000000),
)

val OrbDarkColors = darkColorScheme(
    primary = Color(0xFFFF8FB4),
    onPrimary = Color(0xFF610A32),
    primaryContainer = Color(0xFF7E1B4B),
    onPrimaryContainer = Color(0xFFFFD9E5),
    secondary = Color(0xFFC6B0FF),
    onSecondary = Color(0xFF32165E),
    secondaryContainer = Color(0xFF3E2670),
    onSecondaryContainer = Color(0xFFEDE2FF),
    tertiary = Color(0xFFFFB48F),
    onTertiary = Color(0xFF561F00),
    tertiaryContainer = Color(0xFF7A3000),
    onTertiaryContainer = Color(0xFFFFDBCA),
    background = Color(0xFF120E1B),
    onBackground = Color(0xFFF4EEF7),
    surface = Color(0xFF1A1426),
    onSurface = Color(0xFFF4EEF7),
    surfaceVariant = Color(0xFF292135),
    onSurfaceVariant = Color(0xFFCCBFDA),
    surfaceContainerLowest = Color(0xFF0D0915),
    surfaceContainerLow = Color(0xFF161120),
    surfaceContainer = Color(0xFF1C1629),
    surfaceContainerHigh = Color(0xFF241C33),
    surfaceContainerHighest = Color(0xFF2C233D),
    outline = Color(0xFF4D4360),
    outlineVariant = Color(0xFF322942),
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005),
    errorContainer = Color(0xFF93000A),
    onErrorContainer = Color(0xFFFFDAD6),
    scrim = Color(0xFF000000),
)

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
fun OrbTheme(mode: OrbThemeMode, content: @Composable () -> Unit) {
    val dark = when (mode) {
        OrbThemeMode.SYSTEM -> isSystemInDarkTheme()
        OrbThemeMode.LIGHT -> false
        OrbThemeMode.DARK -> true
    }
    CompositionLocalProvider(LocalOrbDark provides dark) {
        MaterialTheme(
            colorScheme = if (dark) OrbDarkColors else OrbLightColors,
            typography = OrbTypography,
            shapes = OrbShapes,
            content = content,
        )
    }
}
