package io.github.codingparsa.orb.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SettingsRulesTest {
    @Test
    fun normalizeDedupesKeepsOrderAndCapsAtFive() {
        val s = AppSettings(pinnedLanguages = listOf("en", "ru", "en", "", "uk", "de", "fr", "es", "it"))
        val n = SettingsRules.normalize(s)
        assertEquals(listOf("en", "ru", "uk", "de", "fr"), n.pinnedLanguages)
        assertEquals("en", n.activeLanguage)
    }

    @Test
    fun normalizeFixesInvalidActiveAndDuration() {
        val s = AppSettings(
            pinnedLanguages = listOf("en", "ru"),
            activeLanguage = "de",
            maxRecordingSeconds = 45,
        )
        val n = SettingsRules.normalize(s)
        assertEquals("en", n.activeLanguage)
        assertEquals(60, n.maxRecordingSeconds)

        val empty = SettingsRules.normalize(AppSettings(activeLanguage = "en", maxRecordingSeconds = -5))
        assertEquals(emptyList<String>(), empty.pinnedLanguages)
        assertNull(empty.activeLanguage)
        assertEquals(60, empty.maxRecordingSeconds)
    }

    @Test
    fun pinAppendsAndSetsFirstActive() {
        var s = AppSettings()
        s = SettingsRules.pin(s, "en")
        assertEquals(listOf("en"), s.pinnedLanguages)
        assertEquals("en", s.activeLanguage)

        s = SettingsRules.pin(s, "ru")
        assertEquals(listOf("en", "ru"), s.pinnedLanguages)
        assertEquals("en", s.activeLanguage)

        // Pinning an existing language does not duplicate or reorder it.
        s = SettingsRules.pin(s, "en")
        assertEquals(listOf("en", "ru"), s.pinnedLanguages)

        // Blank codes are ignored.
        assertEquals(s, SettingsRules.pin(s, " "))
    }

    @Test
    fun pinRespectsMaximumOfFive() {
        var s = AppSettings()
        for (code in listOf("en", "ru", "uk", "de", "fr")) {
            assertTrue(SettingsRules.canPin(s, code))
            s = SettingsRules.pin(s, code)
        }
        assertEquals(5, s.pinnedLanguages.size)
        assertFalse(SettingsRules.canPin(s, "es"))
        val after = SettingsRules.pin(s, "es")
        assertEquals(listOf("en", "ru", "uk", "de", "fr"), after.pinnedLanguages)
        assertEquals("en", after.activeLanguage)

        // An already-pinned language stays allowed at the limit.
        assertTrue(SettingsRules.canPin(s, "fr"))
        assertEquals(s, SettingsRules.pin(s, "fr"))
    }

    @Test
    fun unpinFallsBackToFirstRemainingLanguage() {
        var s = AppSettings(pinnedLanguages = listOf("en", "ru", "uk"), activeLanguage = "ru")
        s = SettingsRules.unpin(s, "ru")
        assertEquals(listOf("en", "uk"), s.pinnedLanguages)
        assertEquals("en", s.activeLanguage)

        // Unpinning the last language leaves no active language.
        s = SettingsRules.unpin(s, "en")
        s = SettingsRules.unpin(s, "uk")
        assertEquals(emptyList<String>(), s.pinnedLanguages)
        assertNull(s.activeLanguage)

        // Unpinning something not pinned is a no-op.
        assertEquals(s, SettingsRules.unpin(s, "de"))
    }

    @Test
    fun unpinNonActiveKeepsActive() {
        val s = AppSettings(pinnedLanguages = listOf("en", "ru", "uk"), activeLanguage = "uk")
        val n = SettingsRules.unpin(s, "ru")
        assertEquals(listOf("en", "uk"), n.pinnedLanguages)
        assertEquals("uk", n.activeLanguage)
    }

    @Test
    fun setActiveRequiresPinnedLanguage() {
        val s = AppSettings(pinnedLanguages = listOf("en", "ru"), activeLanguage = "en")
        assertEquals("ru", SettingsRules.setActive(s, "ru").activeLanguage)
        assertEquals("en", SettingsRules.setActive(s, "uk").activeLanguage)
    }

    @Test
    fun pruneRemovesUnavailableLanguagesAndSelectsFallback() {
        val s = AppSettings(pinnedLanguages = listOf("en", "ru", "uk"), activeLanguage = "ru")
        val n = SettingsRules.prune(s, setOf("en", "uk"))
        assertEquals(listOf("en", "uk"), n.pinnedLanguages)
        assertEquals("en", n.activeLanguage)

        val keepActive = SettingsRules.prune(s, setOf("ru", "uk"))
        assertEquals(listOf("ru", "uk"), keepActive.pinnedLanguages)
        assertEquals("ru", keepActive.activeLanguage)

        val none = SettingsRules.prune(s, emptySet())
        assertEquals(emptyList<String>(), none.pinnedLanguages)
        assertNull(none.activeLanguage)

        val all = SettingsRules.prune(s, setOf("en", "ru", "uk", "de"))
        assertEquals(s, all)
    }

    @Test
    fun recordingLimitOnlyAllowsOfferedValues() {
        val s = AppSettings()
        assertEquals(30, SettingsRules.setMaxRecordingSeconds(s, 30).maxRecordingSeconds)
        assertEquals(60, SettingsRules.setMaxRecordingSeconds(s, 60).maxRecordingSeconds)
        assertEquals(120, SettingsRules.setMaxRecordingSeconds(s, 120).maxRecordingSeconds)
        // Invalid value is rejected, not stored.
        val unchanged = SettingsRules.setMaxRecordingSeconds(s.copy(maxRecordingSeconds = 120), 45)
        assertEquals(120, unchanged.maxRecordingSeconds)
        // An invalid stored value normalizes back to the 60 s default.
        assertEquals(60, SettingsRules.normalize(AppSettings(maxRecordingSeconds = 45)).maxRecordingSeconds)
        assertEquals(listOf(30, 60, 120), SettingsRules.ALLOWED_MAX_SECONDS)
    }

    @Test
    fun themeAndHapticsToggles() {
        val s = AppSettings()
        assertTrue(s.hapticsEnabled)
        assertEquals(OrbThemeMode.SYSTEM, s.theme)
        assertFalse(SettingsRules.setHaptics(s, false).hapticsEnabled)
        assertEquals(OrbThemeMode.DARK, SettingsRules.setTheme(s, OrbThemeMode.DARK).theme)
        assertEquals(OrbThemeMode.LIGHT, SettingsRules.setTheme(s, OrbThemeMode.LIGHT).theme)
        assertEquals(OrbThemeMode.SYSTEM, OrbThemeMode.fromKey("bogus"))
        assertEquals(OrbThemeMode.SYSTEM, OrbThemeMode.fromKey(null))
        assertEquals(OrbThemeMode.DARK, OrbThemeMode.fromKey("dark"))
    }

    @Test
    fun appPalettesDefaultToAuroraAndRoundTrip() {
        assertEquals(OrbAppPalette.AURORA, AppSettings().appPalette)
        assertEquals(OrbAppPalette.AURORA, OrbAppPalette.fromKey(null))
        assertEquals(OrbAppPalette.AURORA, OrbAppPalette.fromKey("bogus"))
        for (p in OrbAppPalette.entries) {
            assertEquals(p, OrbAppPalette.fromKey(p.key))
            assertEquals(p, SettingsRules.setAppPalette(AppSettings(), p).appPalette)
        }
        assertEquals(5, OrbAppPalette.entries.size)
    }

    @Test
    fun wordSuggestionsAreOffByDefaultAndCanBeEnabledExplicitly() {
        val defaults = AppSettings()
        assertFalse("word suggestions must default off", defaults.suggestionsEnabled)
        assertTrue(SettingsRules.setSuggestions(defaults, true).suggestionsEnabled)
        assertFalse(SettingsRules.setSuggestions(SettingsRules.setSuggestions(defaults, true), false).suggestionsEnabled)
        // Reset returns to the new default (off) even if they were enabled.
        val reset = SettingsRules.resetKeyboardAppearance(SettingsRules.setSuggestions(defaults, true))
        assertFalse(reset.suggestionsEnabled)
    }

    @Test
    fun keyboardDefaultsAndNormalization() {
        val d = AppSettings()
        assertEquals(OrbKeyboardTheme.ORB, d.keyboardTheme)
        assertEquals(OrbKeyboardAccent.MINT, d.keyboardAccent)
        assertEquals(KeyboardBackgroundMode.THEME, d.keyboardBackgroundMode)
        assertEquals("aurora", d.keyboardBackgroundPreset)
        assertNull(d.keyboardBackgroundUri)
        assertEquals(OrbKeyboardFont.ROUNDED, d.keyboardFont)
        assertEquals(OrbKeyboardHeight.STANDARD, d.keyboardHeight)
        assertEquals(OrbKeyboardVoiceSide.RIGHT, d.keyboardVoiceSide)
        assertEquals(KeyboardVoiceMode.SYNC, d.keyboardVoiceMode)
        assertFalse(d.keyClickSound)
        assertFalse(d.suggestionsEnabled)
        assertFalse(d.autocorrectEnabled)
        assertFalse(d.swipeEnabled)
        assertTrue(d.doubleSpacePeriod)
        assertTrue(d.quotesEnabled)
        assertNull(d.keyboardLanguage)

        val n = SettingsRules.normalize(d.copy(keyboardBackgroundPreset = "  ", keyboardBackgroundUri = " ", keyboardLanguage = ""))
        assertEquals("aurora", n.keyboardBackgroundPreset)
        assertNull(n.keyboardBackgroundUri)
        assertNull(n.keyboardLanguage)

        // Unknown persisted keys fall back to defaults.
        assertEquals(OrbKeyboardTheme.ORB, OrbKeyboardTheme.fromKey("bogus"))
        assertEquals(OrbKeyboardAccent.MINT, OrbKeyboardAccent.fromKey(null))
        assertEquals(KeyboardBackgroundMode.THEME, KeyboardBackgroundMode.fromKey("x"))
        assertEquals(OrbKeyboardFont.ROUNDED, OrbKeyboardFont.fromKey("x"))
        assertEquals(OrbKeyboardHeight.STANDARD, OrbKeyboardHeight.fromKey("x"))
        assertEquals(OrbKeyboardVoiceSide.RIGHT, OrbKeyboardVoiceSide.fromKey(null))
        assertEquals(OrbKeyboardVoiceSide.LEFT, OrbKeyboardVoiceSide.fromKey("left"))
        assertEquals(KeyboardVoiceMode.SYNC, KeyboardVoiceMode.fromKey("x"))
        assertEquals(KeyboardVoiceMode.SEPARATE, KeyboardVoiceMode.fromKey("separate"))
    }

    @Test
    fun ensureActivePinsFirstAvailableLanguageOnlyWhenNothingPinned() {
        val empty = AppSettings()
        val pinned = SettingsRules.ensureActive(empty, listOf("fa", "ar"))
        assertEquals(listOf("fa"), pinned.pinnedLanguages)
        assertEquals("fa", pinned.activeLanguage)

        val already = AppSettings(pinnedLanguages = listOf("en"), activeLanguage = "en")
        assertEquals(already, SettingsRules.ensureActive(already, listOf("fa")))

        val none = SettingsRules.ensureActive(empty, emptyList())
        assertNull(none.activeLanguage)
        assertTrue(none.pinnedLanguages.isEmpty())
    }

    @Test
    fun keyboardCustomizationSettersAndReset() {
        var s = AppSettings()
        s = SettingsRules.setKeyboardTheme(s, OrbKeyboardTheme.MIDNIGHT)
        s = SettingsRules.setKeyboardAccent(s, OrbKeyboardAccent.TEAL)
        s = SettingsRules.setKeyboardBackground(s, KeyboardBackgroundMode.IMAGE, uri = "content://photo/1")
        s = SettingsRules.setKeyboardFont(s, OrbKeyboardFont.MONO)
        s = SettingsRules.setKeyboardHeight(s, OrbKeyboardHeight.TALL)
        s = SettingsRules.setKeyboardVoiceSide(s, OrbKeyboardVoiceSide.LEFT)
        s = SettingsRules.setKeyboardVoiceMode(s, KeyboardVoiceMode.SEPARATE)
        s = SettingsRules.setKeyClickSound(s, true)
        s = SettingsRules.setSuggestions(s, false)
        s = SettingsRules.setAutocorrect(s, true)
        s = SettingsRules.setSwipe(s, true)
        s = SettingsRules.setDoubleSpacePeriod(s, false)
        s = SettingsRules.setPersianDigits(s, false)
        s = SettingsRules.setQuotesEnabled(s, false)
        s = SettingsRules.setKeyboardLanguage(s, "fa")

        assertEquals(OrbKeyboardTheme.MIDNIGHT, s.keyboardTheme)
        assertEquals(OrbKeyboardAccent.TEAL, s.keyboardAccent)
        assertEquals(KeyboardBackgroundMode.IMAGE, s.keyboardBackgroundMode)
        assertEquals("content://photo/1", s.keyboardBackgroundUri)
        assertEquals(OrbKeyboardFont.MONO, s.keyboardFont)
        assertEquals(OrbKeyboardHeight.TALL, s.keyboardHeight)
        assertEquals(OrbKeyboardVoiceSide.LEFT, s.keyboardVoiceSide)
        assertEquals(KeyboardVoiceMode.SEPARATE, s.keyboardVoiceMode)
        assertTrue(s.keyClickSound)
        assertFalse(s.suggestionsEnabled)
        assertTrue(s.autocorrectEnabled)
        assertTrue(s.swipeEnabled)
        assertFalse(s.doubleSpacePeriod)
        assertFalse(s.persianDigits)
        assertFalse(s.quotesEnabled)
        assertEquals("fa", s.keyboardLanguage)

        // Switching to gradient keeps the previous URI for when the user switches back.
        s = SettingsRules.setKeyboardBackground(s, KeyboardBackgroundMode.GRADIENT, preset = "sunset")
        assertEquals("sunset", s.keyboardBackgroundPreset)
        assertEquals("content://photo/1", s.keyboardBackgroundUri)

        val reset = SettingsRules.resetKeyboardAppearance(s)
        assertEquals(OrbKeyboardTheme.ORB, reset.keyboardTheme)
        assertEquals(OrbKeyboardAccent.MINT, reset.keyboardAccent)
        assertEquals(KeyboardBackgroundMode.THEME, reset.keyboardBackgroundMode)
        assertNull(reset.keyboardBackgroundUri)
        assertEquals(OrbKeyboardFont.ROUNDED, reset.keyboardFont)
        assertEquals(OrbKeyboardHeight.STANDARD, reset.keyboardHeight)
        assertEquals(OrbKeyboardVoiceSide.RIGHT, reset.keyboardVoiceSide)
        assertEquals(KeyboardVoiceMode.SYNC, reset.keyboardVoiceMode)
        assertFalse(reset.keyClickSound)
        assertFalse(reset.suggestionsEnabled)
        assertFalse(reset.autocorrectEnabled)
        assertFalse(reset.swipeEnabled)
        assertTrue(reset.doubleSpacePeriod)
        assertTrue(reset.persianDigits)
        assertFalse(reset.quotesEnabled)
        // Reset appearance leaves language pins and manual language untouched.
        assertEquals("fa", reset.keyboardLanguage)
        assertEquals(s.pinnedLanguages, reset.pinnedLanguages)
    }

    @Test
    fun persianDigitsDefaultsOn() {
        assertTrue(AppSettings().persianDigits)
        assertFalse(SettingsRules.setPersianDigits(AppSettings(), false).persianDigits)
        assertTrue(SettingsRules.setPersianDigits(AppSettings(persianDigits = false), true).persianDigits)
    }

    @Test
    fun appLanguageDefaultsToSystemAndNormalizes() {
        assertEquals("system", AppSettings().appLanguage)
        assertEquals("fa", SettingsRules.setAppLanguage(AppSettings(), " FA ").appLanguage)
        assertEquals("system", SettingsRules.normalize(AppSettings(appLanguage = " ")).appLanguage)
        assertEquals("de", SettingsRules.normalize(AppSettings(appLanguage = "DE")).appLanguage)
    }

    @Test
    fun listCodecRoundTrips() {
        assertEquals(emptyList<String>(), SettingsCodec.decodeList(null))
        assertEquals(emptyList<String>(), SettingsCodec.decodeList(""))
        assertEquals(listOf("en", "ru"), SettingsCodec.decodeList(SettingsCodec.encodeList(listOf("en", "ru"))))
        assertEquals(listOf("en", "ru"), SettingsCodec.decodeList(" en , ru ,, "))
    }
}
