package io.github.codingparsa.orb.data

import androidx.compose.runtime.Immutable

enum class OrbThemeMode(val key: String, val label: String) {
    SYSTEM("system", "System"),
    LIGHT("light", "Light"),
    DARK("dark", "Dark");

    companion object {
        fun fromKey(key: String?): OrbThemeMode = entries.firstOrNull { it.key == key } ?: SYSTEM
    }
}

enum class OrbAppPalette(val key: String, val label: String) {
    AURORA("aurora", "Aurora"),
    EMBER("ember", "Ember"),
    FOREST("forest", "Forest"),
    OCEAN("ocean", "Ocean"),
    GRAPHITE("graphite", "Graphite");

    /** Accent paired with this palette when the user has not picked a custom accent. */
    val defaultAccentKey: String
        get() = when (this) {
            AURORA -> "mint"
            EMBER -> "coral"
            FOREST -> "green"
            OCEAN -> "blue"
            GRAPHITE -> "teal"
        }

    companion object {
        fun fromKey(key: String?): OrbAppPalette = entries.firstOrNull { it.key == key } ?: AURORA
    }
}

enum class OrbKeyboardTheme(val key: String, val label: String) {
    ORB("orb", "Orb"),
    INK("ink", "Ink"),
    PORCELAIN("porcelain", "Porcelain"),
    MIDNIGHT("midnight", "Midnight Blue"),
    SAND("sand", "Warm Sand"),
    HIGH_CONTRAST("contrast", "High Contrast"),
    MEADOW("meadow", "Nature Meadow"),
    CAMPFIRE("campfire", "Campfire"),
    AQUARIUM("aquarium", "Aquarium"),
    CITY("city", "City Traffic"),
    CAT("cat", "Cozy Cat"),
    RAIN("rain", "Rainy Window"),
    AUTUMN("autumn", "Autumn Leaves"),
    SAKURA("sakura", "Cherry Blossom"),
    OCEAN("ocean", "Deep Ocean"),
    GALAXY("galaxy", "Galaxy"),
    AURORA("aurora", "Northern Lights"),
    FIREFLIES("fireflies", "Firefly Forest"),
    SNOW("snow", "Winter Snow"),
    ZEN("zen", "Zen Koi Pond"),
    BEACH("beach", "Beach Waves"),
    COFFEE("coffee", "Coffee Break"),
    NEON("neon", "Neon Cyberpunk"),
    CANDY("candy", "Candy Clouds"),
    JUNGLE("jungle", "Tropical Jungle"),
    LAVA("lava", "Volcano Lava"),
    CIRCUIT("circuit", "Circuit Pulse"),
    LANTERNS("lanterns", "Floating Lanterns"),
    MANDALA("mandala", "Meditation Mandala"),
    BIRDS("birds", "Dawn Birds");

    companion object {
        fun fromKey(key: String?): OrbKeyboardTheme = entries.firstOrNull { it.key == key } ?: ORB
    }
}

enum class OrbKeyboardAccent(val key: String, val label: String) {
    MINT("mint", "Mint"),
    CORAL("coral", "Coral"),
    MAGENTA("magenta", "Magenta"),
    VIOLET("violet", "Violet"),
    TEAL("teal", "Teal"),
    BLUE("blue", "Blue"),
    GREEN("green", "Green"),
    AMBER("amber", "Amber");

    companion object {
        fun fromKey(key: String?): OrbKeyboardAccent = entries.firstOrNull { it.key == key } ?: MINT
    }
}

enum class KeyboardBackgroundMode(val key: String, val label: String) {
    THEME("theme", "Theme"),
    GRADIENT("gradient", "Gradient"),
    IMAGE("image", "Photo");

    companion object {
        fun fromKey(key: String?): KeyboardBackgroundMode = entries.firstOrNull { it.key == key } ?: THEME
    }
}

enum class OrbKeyboardFont(val key: String, val label: String) {
    ROUNDED("rounded", "Outfit"),
    SYSTEM("system", "System"),
    MONO("mono", "Monospace");

    companion object {
        fun fromKey(key: String?): OrbKeyboardFont = entries.firstOrNull { it.key == key } ?: ROUNDED
    }
}

enum class OrbKeyboardHeight(val key: String, val label: String) {
    COMPACT("compact", "Compact"),
    STANDARD("standard", "Standard"),
    TALL("tall", "Tall");

    companion object {
        fun fromKey(key: String?): OrbKeyboardHeight = entries.firstOrNull { it.key == key } ?: STANDARD
    }
}

enum class OrbKeyboardVoiceSide(val key: String, val label: String) {
    RIGHT("right", "Right"),
    LEFT("left", "Left");

    companion object {
        fun fromKey(key: String?): OrbKeyboardVoiceSide = entries.firstOrNull { it.key == key } ?: RIGHT
    }
}

/** How the dictation language relates to the touch-keyboard language. */
enum class KeyboardVoiceMode(val key: String, val label: String) {
    /** Default: one language everywhere — switching the keyboard language switches dictation too. */
    SYNC("sync", "Follow keyboard"),

    /** Optional: quick voice-language bubbles next to the bubble, independent from typing language. */
    SEPARATE("separate", "Separate bubbles");

    companion object {
        fun fromKey(key: String?): KeyboardVoiceMode = entries.firstOrNull { it.key == key } ?: SYNC
    }
}

/** Everything the user can tune. Kept immutable so every change is an explicit, testable transition. */
@Immutable
data class AppSettings(
    val pinnedLanguages: List<String> = emptyList(),
    val activeLanguage: String? = null,
    val maxRecordingSeconds: Int = 60,
    val hapticsEnabled: Boolean = true,
    val theme: OrbThemeMode = OrbThemeMode.SYSTEM,
    val appPalette: OrbAppPalette = OrbAppPalette.AURORA,
    // Keyboard appearance and behavior (all configured in the companion app).
    val keyboardTheme: OrbKeyboardTheme = OrbKeyboardTheme.ORB,
    val keyboardAccent: OrbKeyboardAccent = OrbKeyboardAccent.MINT,
    val keyboardBackgroundMode: KeyboardBackgroundMode = KeyboardBackgroundMode.THEME,
    val keyboardBackgroundPreset: String = "aurora",
    val keyboardBackgroundUri: String? = null,
    val keyboardFont: OrbKeyboardFont = OrbKeyboardFont.ROUNDED,
    val keyboardHeight: OrbKeyboardHeight = OrbKeyboardHeight.STANDARD,
    val keyboardVoiceSide: OrbKeyboardVoiceSide = OrbKeyboardVoiceSide.RIGHT,
    val keyboardVoiceMode: KeyboardVoiceMode = KeyboardVoiceMode.SYNC,
    val keyClickSound: Boolean = false,
    val suggestionsEnabled: Boolean = false,
    /** Off by default: silently rewriting correct/colloquial words is too intrusive. */
    val autocorrectEnabled: Boolean = false,
    val swipeEnabled: Boolean = false,
    val doubleSpacePeriod: Boolean = true,
    /** Persian/Arabic/Urdu keyboards show local digits (۰۱۲۳۴۵۶۷۸۹) by default; can switch to English digits. */
    val persianDigits: Boolean = true,
    val quotesEnabled: Boolean = true,
    val keyboardLanguage: String? = null,
    /** App UI language: "system" follows the phone language; otherwise an [AppLocale] key. */
    val appLanguage: String = "system",
)

/** Pure rules for pinned languages and settings; shared by the app UI, keyboard and tests. */
object SettingsRules {
    const val MAX_PINNED = 5
    val ALLOWED_MAX_SECONDS: List<Int> = listOf(30, 60, 120)

    fun normalize(s: AppSettings): AppSettings {
        val pinned = s.pinnedLanguages.filter { it.isNotBlank() }.distinct().take(MAX_PINNED)
        val active = s.activeLanguage?.takeIf { it in pinned } ?: pinned.firstOrNull()
        val seconds = if (s.maxRecordingSeconds in ALLOWED_MAX_SECONDS) s.maxRecordingSeconds else 60
        return s.copy(
            pinnedLanguages = pinned,
            activeLanguage = active,
            maxRecordingSeconds = seconds,
            keyboardBackgroundPreset = s.keyboardBackgroundPreset.trim().ifBlank { "aurora" },
            keyboardBackgroundUri = s.keyboardBackgroundUri?.trim()?.takeIf { it.isNotEmpty() },
            keyboardLanguage = s.keyboardLanguage?.trim()?.takeIf { it.isNotEmpty() },
            appLanguage = s.appLanguage.trim().lowercase().ifBlank { "system" },
        )
    }

    /**
     * Auto-pins the first available language when a model pack was installed but nothing is
     * pinned yet, so a fresh download from Models works immediately with the voice bubble.
     */
    fun ensureActive(s: AppSettings, availableCodesInOrder: List<String>): AppSettings {
        val n = normalize(s)
        if (n.pinnedLanguages.isNotEmpty()) return n
        val first = availableCodesInOrder.firstOrNull { it.isNotBlank() } ?: return n
        return pin(n, first)
    }

    fun canPin(s: AppSettings, code: String): Boolean =
        code.isNotBlank() && (code in s.pinnedLanguages || s.pinnedLanguages.size < MAX_PINNED)

    /** Pins [code] at the end if there is room and makes it active if no language was active. */
    fun pin(s: AppSettings, code: String): AppSettings {
        val n = normalize(s)
        if (code.isBlank()) return n
        if (code in n.pinnedLanguages) {
            return if (n.activeLanguage == null) n.copy(activeLanguage = code) else n
        }
        if (n.pinnedLanguages.size >= MAX_PINNED) return n
        val pinned = n.pinnedLanguages + code
        return n.copy(pinnedLanguages = pinned, activeLanguage = n.activeLanguage ?: code)
    }

    fun unpin(s: AppSettings, code: String): AppSettings {
        val n = normalize(s)
        if (code !in n.pinnedLanguages) return n
        val pinned = n.pinnedLanguages.filter { it != code }
        val active = if (n.activeLanguage == code) pinned.firstOrNull() else n.activeLanguage
        return normalize(n.copy(pinnedLanguages = pinned, activeLanguage = active))
    }

    fun setActive(s: AppSettings, code: String): AppSettings {
        val n = normalize(s)
        if (code !in n.pinnedLanguages) return n
        return n.copy(activeLanguage = code)
    }

    /** Drops any language not present in [available] (e.g. after removing an installed pack). */
    fun prune(s: AppSettings, available: Set<String>): AppSettings {
        val n = normalize(s)
        val pinned = n.pinnedLanguages.filter { it in available }.distinct().take(MAX_PINNED)
        val active = n.activeLanguage?.takeIf { it in pinned } ?: pinned.firstOrNull()
        return n.copy(pinnedLanguages = pinned, activeLanguage = active)
    }

    fun setMaxRecordingSeconds(s: AppSettings, seconds: Int): AppSettings =
        if (seconds in ALLOWED_MAX_SECONDS) s.copy(maxRecordingSeconds = seconds) else normalize(s)

    fun setHaptics(s: AppSettings, enabled: Boolean): AppSettings = s.copy(hapticsEnabled = enabled)

    fun setTheme(s: AppSettings, theme: OrbThemeMode): AppSettings = s.copy(theme = theme)

    fun setAppPalette(s: AppSettings, palette: OrbAppPalette): AppSettings = s.copy(appPalette = palette)

    fun setKeyboardTheme(s: AppSettings, theme: OrbKeyboardTheme): AppSettings = s.copy(keyboardTheme = theme)

    fun setKeyboardAccent(s: AppSettings, accent: OrbKeyboardAccent): AppSettings = s.copy(keyboardAccent = accent)

    fun setKeyboardBackground(
        s: AppSettings,
        mode: KeyboardBackgroundMode,
        preset: String = s.keyboardBackgroundPreset,
        uri: String? = s.keyboardBackgroundUri,
    ): AppSettings = normalize(
        s.copy(keyboardBackgroundMode = mode, keyboardBackgroundPreset = preset, keyboardBackgroundUri = uri)
    )

    fun setKeyboardFont(s: AppSettings, font: OrbKeyboardFont): AppSettings = s.copy(keyboardFont = font)

    fun setKeyboardHeight(s: AppSettings, height: OrbKeyboardHeight): AppSettings = s.copy(keyboardHeight = height)

    fun setKeyboardVoiceSide(s: AppSettings, side: OrbKeyboardVoiceSide): AppSettings = s.copy(keyboardVoiceSide = side)

    fun setKeyboardVoiceMode(s: AppSettings, mode: KeyboardVoiceMode): AppSettings =
        if (mode == KeyboardVoiceMode.SYNC) s.copy(keyboardVoiceMode = mode, keyboardLanguage = null)
        else s.copy(keyboardVoiceMode = mode)

    fun setKeyClickSound(s: AppSettings, enabled: Boolean): AppSettings = s.copy(keyClickSound = enabled)

    fun setSuggestions(s: AppSettings, enabled: Boolean): AppSettings = s.copy(suggestionsEnabled = enabled)

    fun setAutocorrect(s: AppSettings, enabled: Boolean): AppSettings = s.copy(autocorrectEnabled = enabled)

    fun setSwipe(s: AppSettings, enabled: Boolean): AppSettings = s.copy(swipeEnabled = enabled)

    fun setDoubleSpacePeriod(s: AppSettings, enabled: Boolean): AppSettings = s.copy(doubleSpacePeriod = enabled)

    fun setPersianDigits(s: AppSettings, enabled: Boolean): AppSettings = s.copy(persianDigits = enabled)

    fun setQuotesEnabled(s: AppSettings, enabled: Boolean): AppSettings = s.copy(quotesEnabled = enabled)

    fun setKeyboardLanguage(s: AppSettings, code: String?): AppSettings =
        s.copy(keyboardLanguage = code?.trim()?.takeIf { it.isNotEmpty() })

    fun setAppLanguage(s: AppSettings, localeKey: String): AppSettings =
        normalize(s.copy(appLanguage = localeKey))

    fun resetKeyboardAppearance(s: AppSettings): AppSettings = s.copy(
        keyboardTheme = OrbKeyboardTheme.ORB,
        keyboardAccent = OrbKeyboardAccent.fromKey(s.appPalette.defaultAccentKey),
        keyboardBackgroundMode = KeyboardBackgroundMode.THEME,
        keyboardBackgroundPreset = "aurora",
        keyboardBackgroundUri = null,
        keyboardFont = OrbKeyboardFont.ROUNDED,
        keyboardHeight = OrbKeyboardHeight.STANDARD,
        keyboardVoiceSide = OrbKeyboardVoiceSide.RIGHT,
        keyboardVoiceMode = KeyboardVoiceMode.SYNC,
        keyClickSound = false,
        suggestionsEnabled = false,
        autocorrectEnabled = false,
        swipeEnabled = false,
        doubleSpacePeriod = true,
        persianDigits = true,
    )
}

/** Text codecs for SharedPreferences values. */
object SettingsCodec {
    fun encodeList(values: List<String>): String = values.joinToString(",")

    fun decodeList(raw: String?): List<String> =
        raw.orEmpty().split(',').map { it.trim() }.filter { it.isNotEmpty() }
}
