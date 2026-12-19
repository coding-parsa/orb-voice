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
    fun listCodecRoundTrips() {
        assertEquals(emptyList<String>(), SettingsCodec.decodeList(null))
        assertEquals(emptyList<String>(), SettingsCodec.decodeList(""))
        assertEquals(listOf("en", "ru"), SettingsCodec.decodeList(SettingsCodec.encodeList(listOf("en", "ru"))))
        assertEquals(listOf("en", "ru"), SettingsCodec.decodeList(" en , ru ,, "))
    }
}
