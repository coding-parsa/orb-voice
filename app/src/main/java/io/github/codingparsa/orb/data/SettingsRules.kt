package io.github.codingparsa.orb.data

enum class OrbThemeMode(val key: String, val label: String) {
    SYSTEM("system", "System"),
    LIGHT("light", "Light"),
    DARK("dark", "Dark");

    companion object {
        fun fromKey(key: String?): OrbThemeMode = entries.firstOrNull { it.key == key } ?: SYSTEM
    }
}

/** Everything the user can tune. Kept immutable so every change is an explicit, testable transition. */
data class AppSettings(
    val pinnedLanguages: List<String> = emptyList(),
    val activeLanguage: String? = null,
    val maxRecordingSeconds: Int = 60,
    val hapticsEnabled: Boolean = true,
    val theme: OrbThemeMode = OrbThemeMode.SYSTEM,
)

/** Pure rules for pinned languages and settings; shared by the app UI, keyboard and tests. */
object SettingsRules {
    const val MAX_PINNED = 5
    val ALLOWED_MAX_SECONDS: List<Int> = listOf(30, 60, 120)

    fun normalize(s: AppSettings): AppSettings {
        val pinned = s.pinnedLanguages.filter { it.isNotBlank() }.distinct().take(MAX_PINNED)
        val active = s.activeLanguage?.takeIf { it in pinned } ?: pinned.firstOrNull()
        val seconds = if (s.maxRecordingSeconds in ALLOWED_MAX_SECONDS) s.maxRecordingSeconds else 60
        return s.copy(pinnedLanguages = pinned, activeLanguage = active, maxRecordingSeconds = seconds)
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
}

/** Text codecs for SharedPreferences values. */
object SettingsCodec {
    fun encodeList(values: List<String>): String = values.joinToString(",")

    fun decodeList(raw: String?): List<String> =
        raw.orEmpty().split(',').map { it.trim() }.filter { it.isNotEmpty() }
}
