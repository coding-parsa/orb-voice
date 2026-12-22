package io.github.codingparsa.orb.data

import android.content.Context
import androidx.core.content.edit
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
        prefs.edit {
            putString(KEY_PINNED, SettingsCodec.encodeList(next.pinnedLanguages))
            putString(KEY_ACTIVE, next.activeLanguage.orEmpty())
            putInt(KEY_MAX_SECONDS, next.maxRecordingSeconds)
            putBoolean(KEY_HAPTICS, next.hapticsEnabled)
            putString(KEY_THEME, next.theme.key)
            putString(KEY_APP_PALETTE, next.appPalette.key)
            putString(KEY_KB_THEME, next.keyboardTheme.key)
            putString(KEY_KB_ACCENT, next.keyboardAccent.key)
            putString(KEY_KB_BG_MODE, next.keyboardBackgroundMode.key)
            putString(KEY_KB_BG_PRESET, next.keyboardBackgroundPreset)
            putString(KEY_KB_BG_URI, next.keyboardBackgroundUri.orEmpty())
            putString(KEY_KB_FONT, next.keyboardFont.key)
            putString(KEY_KB_HEIGHT, next.keyboardHeight.key)
            putString(KEY_KB_VOICE_SIDE, next.keyboardVoiceSide.key)
            putString(KEY_KB_VOICE_MODE, next.keyboardVoiceMode.key)
            putBoolean(KEY_KB_SOUND, next.keyClickSound)
            putBoolean(KEY_KB_SUGGESTIONS, next.suggestionsEnabled)
            putBoolean(KEY_KB_AUTOCORRECT, next.autocorrectEnabled)
            putBoolean(KEY_KB_SWIPE, next.swipeEnabled)
            putBoolean(KEY_KB_DOUBLE_SPACE, next.doubleSpacePeriod)
            putBoolean(KEY_KB_PERSIAN_DIGITS, next.persianDigits)
            putBoolean(KEY_KB_QUOTES, next.quotesEnabled)
            putString(KEY_KB_LANGUAGE, next.keyboardLanguage.orEmpty())
            putString(KEY_APP_LANGUAGE, next.appLanguage)
        }
        return next
    }

    fun pinLanguage(code: String) = update { SettingsRules.pin(it, code) }

    fun unpinLanguage(code: String) = update { SettingsRules.unpin(it, code) }

    fun setActiveLanguage(code: String) = update { SettingsRules.setActive(it, code) }

    fun pruneToAvailable(available: Set<String>) = update { SettingsRules.prune(it, available) }

    fun setMaxRecordingSeconds(seconds: Int) = update { SettingsRules.setMaxRecordingSeconds(it, seconds) }

    fun setHaptics(enabled: Boolean) = update { SettingsRules.setHaptics(it, enabled) }

    fun setTheme(theme: OrbThemeMode) = update { SettingsRules.setTheme(it, theme) }

    fun setAppPalette(palette: OrbAppPalette) = update { SettingsRules.setAppPalette(it, palette) }

    fun setKeyboardTheme(theme: OrbKeyboardTheme) = update { SettingsRules.setKeyboardTheme(it, theme) }

    fun setKeyboardAccent(accent: OrbKeyboardAccent) = update { SettingsRules.setKeyboardAccent(it, accent) }

    fun setKeyboardBackground(
        mode: KeyboardBackgroundMode,
        preset: String = _settings.value.keyboardBackgroundPreset,
        uri: String? = _settings.value.keyboardBackgroundUri,
    ) = update { SettingsRules.setKeyboardBackground(it, mode, preset, uri) }

    fun setKeyboardFont(font: OrbKeyboardFont) = update { SettingsRules.setKeyboardFont(it, font) }

    fun setKeyboardHeight(height: OrbKeyboardHeight) = update { SettingsRules.setKeyboardHeight(it, height) }

    fun setKeyboardVoiceSide(side: OrbKeyboardVoiceSide) = update { SettingsRules.setKeyboardVoiceSide(it, side) }

    fun setKeyboardVoiceMode(mode: KeyboardVoiceMode) = update { SettingsRules.setKeyboardVoiceMode(it, mode) }

    fun setKeyClickSound(enabled: Boolean) = update { SettingsRules.setKeyClickSound(it, enabled) }

    fun setSuggestions(enabled: Boolean) = update { SettingsRules.setSuggestions(it, enabled) }

    fun setAutocorrect(enabled: Boolean) = update { SettingsRules.setAutocorrect(it, enabled) }

    fun setSwipe(enabled: Boolean) = update { SettingsRules.setSwipe(it, enabled) }

    fun setDoubleSpacePeriod(enabled: Boolean) = update { SettingsRules.setDoubleSpacePeriod(it, enabled) }

    fun setPersianDigits(enabled: Boolean) = update { SettingsRules.setPersianDigits(it, enabled) }

    fun setQuotesEnabled(enabled: Boolean) = update { SettingsRules.setQuotesEnabled(it, enabled) }

    fun setKeyboardLanguage(code: String?) = update { SettingsRules.setKeyboardLanguage(it, code) }

    fun setAppLanguage(localeKey: String) = update { SettingsRules.setAppLanguage(it, localeKey) }

    fun resetKeyboardAppearance() = update { SettingsRules.resetKeyboardAppearance(it) }

    private fun load(): AppSettings {
        val pinned = SettingsCodec.decodeList(prefs.getString(KEY_PINNED, null))
        val active = prefs.getString(KEY_ACTIVE, null)?.takeIf { it.isNotBlank() }
        // One-time migrations: old default coral accent -> Aurora mint, and word
        // suggestions off by default (they previously shrank the mic box while typing).
        val accentMigrated = prefs.getBoolean(KEY_ACCENT_MIGRATED, false)
        val storedAccent = prefs.getString(KEY_KB_ACCENT, null)
        val accentKey = if (!accentMigrated && (storedAccent == null || storedAccent == OrbKeyboardAccent.CORAL.key)) {
            OrbKeyboardAccent.MINT.key
        } else {
            storedAccent ?: OrbKeyboardAccent.MINT.key
        }
        val suggestionsMigrated = prefs.getBoolean(KEY_SUGGESTIONS_MIGRATED, false)
        val suggestionsEnabled = if (suggestionsMigrated) prefs.getBoolean(KEY_KB_SUGGESTIONS, false) else false
        if (!accentMigrated || !suggestionsMigrated) {
            prefs.edit {
                if (!accentMigrated) {
                    putBoolean(KEY_ACCENT_MIGRATED, true)
                    putString(KEY_KB_ACCENT, accentKey)
                }
                if (!suggestionsMigrated) {
                    putBoolean(KEY_SUGGESTIONS_MIGRATED, true)
                    putBoolean(KEY_KB_SUGGESTIONS, false)
                }
            }
        }
        return SettingsRules.normalize(
            AppSettings(
                pinnedLanguages = pinned,
                activeLanguage = active,
                maxRecordingSeconds = prefs.getInt(KEY_MAX_SECONDS, 60),
                hapticsEnabled = prefs.getBoolean(KEY_HAPTICS, true),
                theme = OrbThemeMode.fromKey(prefs.getString(KEY_THEME, OrbThemeMode.SYSTEM.key)),
                appPalette = OrbAppPalette.fromKey(prefs.getString(KEY_APP_PALETTE, OrbAppPalette.AURORA.key)),
                keyboardTheme = OrbKeyboardTheme.fromKey(prefs.getString(KEY_KB_THEME, OrbKeyboardTheme.ORB.key)),
                keyboardAccent = OrbKeyboardAccent.fromKey(accentKey),
                keyboardBackgroundMode = KeyboardBackgroundMode.fromKey(prefs.getString(KEY_KB_BG_MODE, KeyboardBackgroundMode.THEME.key)),
                keyboardBackgroundPreset = prefs.getString(KEY_KB_BG_PRESET, null) ?: "aurora",
                keyboardBackgroundUri = prefs.getString(KEY_KB_BG_URI, null)?.takeIf { it.isNotBlank() },
                keyboardFont = OrbKeyboardFont.fromKey(prefs.getString(KEY_KB_FONT, OrbKeyboardFont.ROUNDED.key)),
                keyboardHeight = OrbKeyboardHeight.fromKey(prefs.getString(KEY_KB_HEIGHT, OrbKeyboardHeight.STANDARD.key)),
                keyboardVoiceSide = OrbKeyboardVoiceSide.fromKey(prefs.getString(KEY_KB_VOICE_SIDE, OrbKeyboardVoiceSide.RIGHT.key)),
                keyboardVoiceMode = KeyboardVoiceMode.fromKey(prefs.getString(KEY_KB_VOICE_MODE, KeyboardVoiceMode.SYNC.key)),
                keyClickSound = prefs.getBoolean(KEY_KB_SOUND, false),
                suggestionsEnabled = suggestionsEnabled,
                // v2 key: existing installs default to the safer non-destructive behaviour (off).
                autocorrectEnabled = prefs.getBoolean(KEY_KB_AUTOCORRECT, false),
                swipeEnabled = prefs.getBoolean(KEY_KB_SWIPE, false),
                doubleSpacePeriod = prefs.getBoolean(KEY_KB_DOUBLE_SPACE, true),
                persianDigits = prefs.getBoolean(KEY_KB_PERSIAN_DIGITS, true),
                quotesEnabled = prefs.getBoolean(KEY_KB_QUOTES, true),
                keyboardLanguage = prefs.getString(KEY_KB_LANGUAGE, null)?.takeIf { it.isNotBlank() },
                appLanguage = prefs.getString(KEY_APP_LANGUAGE, null) ?: "system",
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
        const val KEY_APP_PALETTE = "app_palette"
        const val KEY_ACCENT_MIGRATED = "keyboard_accent_v2_migrated"
        const val KEY_SUGGESTIONS_MIGRATED = "keyboard_suggestions_v2_migrated"
        const val KEY_KB_THEME = "keyboard_theme"
        const val KEY_KB_ACCENT = "keyboard_accent"
        const val KEY_KB_BG_MODE = "keyboard_bg_mode"
        const val KEY_KB_BG_PRESET = "keyboard_bg_preset"
        const val KEY_KB_BG_URI = "keyboard_bg_uri"
        const val KEY_KB_FONT = "keyboard_font"
        const val KEY_KB_HEIGHT = "keyboard_height"
        const val KEY_KB_VOICE_SIDE = "keyboard_voice_side"
        const val KEY_KB_VOICE_MODE = "keyboard_voice_mode"
        const val KEY_KB_SOUND = "keyboard_sound"
        const val KEY_KB_SUGGESTIONS = "keyboard_suggestions"
        const val KEY_KB_AUTOCORRECT = "keyboard_autocorrect_v2"
        const val KEY_KB_SWIPE = "keyboard_swipe_v2"
        const val KEY_KB_DOUBLE_SPACE = "keyboard_double_space"
        const val KEY_KB_PERSIAN_DIGITS = "keyboard_persian_digits"
        const val KEY_KB_QUOTES = "keyboard_quotes"
        const val KEY_KB_LANGUAGE = "keyboard_language"
        const val KEY_APP_LANGUAGE = "app_language"
    }
}
