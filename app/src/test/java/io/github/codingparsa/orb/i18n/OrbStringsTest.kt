package io.github.codingparsa.orb.i18n

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Locale

class OrbStringsTest {
    @Test
    fun allSupportedLocalesAreCompleteAndHumanTranslated() {
        val fa = OrbStrings.forLocale(AppLocale.PERSIAN)
        val ar = OrbStrings.forLocale(AppLocale.ARABIC)
        val tr = OrbStrings.forLocale(AppLocale.TURKISH)
        val es = OrbStrings.forLocale(AppLocale.SPANISH)
        val fr = OrbStrings.forLocale(AppLocale.FRENCH)
        val de = OrbStrings.forLocale(AppLocale.GERMAN)
        val locales = listOf(
            AppLocale.PERSIAN to fa, AppLocale.ARABIC to ar, AppLocale.TURKISH to tr,
            AppLocale.SPANISH to es, AppLocale.FRENCH to fr, AppLocale.GERMAN to de,
        )
        val englishKey = "Hold to speak · %s"
        for ((locale, s) in locales) {
            assertFalse("$locale should translate the speech hint", s[englishKey] == englishKey)
            assertTrue(s[englishKey].isNotBlank())
            assertFalse("$locale should translate Settings", s["Settings"] == "Settings")
        }
        val maps = AppLocale.selectable.filter { it != AppLocale.ENGLISH }.associateWith { translationsFor(it).keys }
        val reference = maps.getValue(AppLocale.PERSIAN)
        for ((locale, keys) in maps) {
            assertEquals("Locale $locale key set differs", reference, keys)
        }
        val persian = fa.f("Hold to speak · %s", "English")
        assertTrue(persian.contains("English"))
        assertTrue(fa["Set up Orb"].contains("راه"))
        assertTrue(fa["Listening…"].contains("گوش"))
        assertTrue(fa["Copied"].contains("کپی"))
    }

    @Test
    fun resolvesDeviceLocaleAndExplicitOverride() {
        assertEquals(AppLocale.PERSIAN, OrbStrings.resolveLocale("system", Locale("fa", "IR")))
        assertEquals(AppLocale.ARABIC, OrbStrings.resolveLocale(null, Locale("ar", "EG")))
        assertEquals(AppLocale.TURKISH, OrbStrings.resolveLocale("system", Locale("tr", "TR")))
        assertEquals(AppLocale.SPANISH, OrbStrings.resolveLocale("system", Locale("es", "ES")))
        assertEquals(AppLocale.FRENCH, OrbStrings.resolveLocale("system", Locale.FRENCH))
        assertEquals(AppLocale.GERMAN, OrbStrings.resolveLocale("system", Locale.GERMAN))
        assertEquals(AppLocale.ENGLISH, OrbStrings.resolveLocale("system", Locale.JAPANESE))
        assertEquals(AppLocale.GERMAN, OrbStrings.resolveLocale("de", Locale("fa", "IR")))
        assertEquals(AppLocale.ENGLISH, OrbStrings.resolveLocale("en", Locale("fa", "IR")))
        assertEquals(AppLocale.PERSIAN, OrbStrings.resolveLocale("fa", Locale.US))
        assertEquals(AppLocale.PERSIAN, OrbStrings.resolveLocale("FA", Locale.US))
        assertTrue(AppLocale.PERSIAN.rtl)
        assertTrue(AppLocale.ARABIC.rtl)
        assertFalse(AppLocale.ENGLISH.rtl)
    }

    @Test
    fun formattingHandlesPlaceholdersAndFallsBackToEnglish() {
        val de = OrbStrings.forLocale(AppLocale.GERMAN)
        assertEquals("3 von 4 bereit", de.f("%d of 4 ready", 3))
        val en = OrbStrings.forLocale(AppLocale.ENGLISH)
        assertEquals("2 of 4 ready", en.f("%d of 4 ready", 2))
        assertEquals("unknown.key", en["unknown.key"])
    }
}
