package io.github.codingparsa.orb.data

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** SharedPreferences-backed settings with immutable snapshots exposed as a StateFlow. */
class SettingsStore(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val _settings = MutableStateFlow(load())
    val settings: StateFlow<AppSettings> = _settings.asStateFlow()

    @Synchronized
    fun update(transform: (AppSettings) -> AppSettings): AppSettings {
        val next = SettingsRules.normalize(transform(_settings.value))
        _settings.value = next
        prefs.edit()
            .putString(KEY_PINNED, SettingsCodec.encodeList(next.pinnedLanguages))
            .putString(KEY_ACTIVE, next.activeLanguage.orEmpty())
            .putInt(KEY_MAX_SECONDS, next.maxRecordingSeconds)
            .putBoolean(KEY_HAPTICS, next.hapticsEnabled)
            .putString(KEY_THEME, next.theme.key)
            .apply()
        return next
    }

    fun pinLanguage(code: String) = update { SettingsRules.pin(it, code) }

    fun unpinLanguage(code: String) = update { SettingsRules.unpin(it, code) }

    fun setActiveLanguage(code: String) = update { SettingsRules.setActive(it, code) }

    fun pruneToAvailable(available: Set<String>) = update { SettingsRules.prune(it, available) }

    fun setMaxRecordingSeconds(seconds: Int) = update { SettingsRules.setMaxRecordingSeconds(it, seconds) }

    fun setHaptics(enabled: Boolean) = update { SettingsRules.setHaptics(it, enabled) }

    fun setTheme(theme: OrbThemeMode) = update { SettingsRules.setTheme(it, theme) }

    private fun load(): AppSettings {
        val pinned = SettingsCodec.decodeList(prefs.getString(KEY_PINNED, null))
        val active = prefs.getString(KEY_ACTIVE, null)?.takeIf { it.isNotBlank() }
        return SettingsRules.normalize(
            AppSettings(
                pinnedLanguages = pinned,
                activeLanguage = active,
                maxRecordingSeconds = prefs.getInt(KEY_MAX_SECONDS, 60),
                hapticsEnabled = prefs.getBoolean(KEY_HAPTICS, true),
                theme = OrbThemeMode.fromKey(prefs.getString(KEY_THEME, OrbThemeMode.SYSTEM.key)),
            )
        )
    }

    private companion object {
        const val PREFS_NAME = "orb_settings"
        const val KEY_PINNED = "pinned_languages"
        const val KEY_ACTIVE = "active_language"
        const val KEY_MAX_SECONDS = "max_recording_seconds"
        const val KEY_HAPTICS = "haptics_enabled"
        const val KEY_THEME = "theme"
    }
}
