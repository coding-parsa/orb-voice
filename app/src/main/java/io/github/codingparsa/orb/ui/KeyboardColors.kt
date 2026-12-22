package io.github.codingparsa.orb.ui

import androidx.compose.ui.graphics.Color
import io.github.codingparsa.orb.data.OrbKeyboardAccent

/** Accent and gradient presets shared by the keyboard surface and the in-app customizer. */
object KeyboardColors {
    data class GradientPreset(val id: String, val label: String)

    val gradientPresets: List<GradientPreset> = listOf(
        GradientPreset("aurora", "Aurora"),
        GradientPreset("sunset", "Sunset"),
        GradientPreset("ocean", "Ocean"),
        GradientPreset("mint", "Mint"),
        GradientPreset("peach", "Peach"),
        GradientPreset("midnight", "Midnight"),
        GradientPreset("lavender", "Lavender"),
    )

    fun accent(accent: OrbKeyboardAccent): Color = when (accent) {
        OrbKeyboardAccent.MINT -> Color(0xFF5EEAD4)
        OrbKeyboardAccent.CORAL -> Color(0xFFFF6B6B)
        OrbKeyboardAccent.MAGENTA -> Color(0xFFFF4D8D)
        OrbKeyboardAccent.VIOLET -> Color(0xFF7C5CFF)
        OrbKeyboardAccent.TEAL -> Color(0xFF14B8A6)
        OrbKeyboardAccent.BLUE -> Color(0xFF3B82F6)
        OrbKeyboardAccent.GREEN -> Color(0xFF22C55E)
        OrbKeyboardAccent.AMBER -> Color(0xFFF59E0B)
    }

    fun gradientPreset(id: String): List<Color> = when (id) {
        "sunset" -> listOf(Color(0xFFFF7E5F), Color(0xFFFEB47B), Color(0xFF6A3093))
        "ocean" -> listOf(Color(0xFF0F2027), Color(0xFF203A43), Color(0xFF2C5364))
        "mint" -> listOf(Color(0xFF0B486B), Color(0xFF3B8686), Color(0xFF79BD9A))
        "peach" -> listOf(Color(0xFFFFB88C), Color(0xFFFF7E9D), Color(0xFF9B6BFF))
        "midnight" -> listOf(Color(0xFF141E30), Color(0xFF243B55), Color(0xFF4B6CB7))
        "lavender" -> listOf(Color(0xFF8E2DE2), Color(0xFF4A00E0), Color(0xFF2B1055))
        else -> listOf(Color(0xFF1A2980), Color(0xFF26D0CE), Color(0xFF7C5CFF))
    }
}
