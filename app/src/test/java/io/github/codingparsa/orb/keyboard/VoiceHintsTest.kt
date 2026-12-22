package io.github.codingparsa.orb.keyboard

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class VoiceHintsTest {
    private val hints = VoiceHintCatalog { path ->
        File("src/main/assets/$path").takeIf { it.isFile }?.readText(Charsets.UTF_8)
    }

    @Test
    fun helperTextIsTranslatedForEveryCuratedLanguageAndUsesNativeScript() {
        val english = hints.hintFor("en")
        assertNotNull(english)
        assertTrue(english!!.hold.contains("%s"))
        assertTrue(english.tap.contains("Tap"))
        val persian = hints.hintFor("fa")
        assertNotNull(persian)
        assertTrue(persian!!.hold.contains("حرف بزنی"))
        assertTrue(persian.tap.contains("یه بار بزن") && persian.tap.contains("تموم"))
        val german = hints.hintFor("de")
        assertTrue(german!!.hold.contains("sprechen"))
        // Aliases share the base language hint.
        assertEquals(hints.hintFor("fa"), hints.hintFor("fa-IR"))
        assertEquals(hints.hintFor("ar"), hints.hintFor("ar-EG"))
        assertEquals(hints.hintFor("zh"), hints.hintFor("zh-Hans"))
        assertEquals(hints.hintFor("ja"), hints.hintFor("ja-Hira"))
        for (lang in listOf("en", "fa", "ar", "tr", "es", "fr", "de", "ru", "it", "pt", "zh", "ja", "ko", "hi", "ur", "he", "nl", "pl", "uk", "id")) {
            val h = hints.hintFor(lang)
            assertNotNull("missing helper hint for $lang", h)
            assertTrue(h!!.hold.isNotBlank() && h.tap.isNotBlank())
            assertTrue("missing support copy for $lang", h.support.isNotBlank())
            assertTrue("missing support CTA for $lang", h.supportCta.isNotBlank())
            assertTrue("support copy must reflect keyboard language for $lang", h.support != hints.hintFor("en")!!.support || lang == "en")
            val statuses = listOf(h.listening, h.speakNow, h.finishing, h.composing, h.loadingEngine, h.loadingModel, h.problem, h.retry, h.touchReady, h.addModel)
            assertTrue("missing status copy for $lang", statuses.all { it.isNotBlank() })
            val enStatuses = hints.hintFor("en")!!.let { listOf(it.listening, it.speakNow, it.finishing, it.composing, it.loadingEngine, it.loadingModel, it.problem, it.retry, it.touchReady, it.addModel) }
            assertTrue("status copy must reflect keyboard language for $lang", statuses != enStatuses || lang == "en")
        }
        val fa = hints.hintFor("fa")!!
        assertTrue(fa.listening.contains("گوش"))
        assertTrue(fa.speakNow.contains("حرف بزن") && fa.speakNow.contains("رها"))
        assertTrue(fa.problem.contains("دیکته"))
        assertTrue(fa.retry.contains("همین‌جا"))
        assertNull(hints.hintFor("uz-Latn"))
        assertNull(hints.hintFor(null))
    }

    @Test
    fun helperHintIsAllowedOnlyDuringFirstTwoDaysAfterFirstUse() {
        val first = 1_700_000_000_000L
        assertFalse(HelperHintRules.isWithinFirstWindow(0L, first))
        assertTrue(HelperHintRules.isWithinFirstWindow(first, first))
        assertTrue(HelperHintRules.isWithinFirstWindow(first, first + 24L * 60 * 60 * 1000))
        assertTrue(HelperHintRules.isWithinFirstWindow(first, first + HelperHintRules.WINDOW_MS))
        assertFalse(HelperHintRules.isWithinFirstWindow(first, first + HelperHintRules.WINDOW_MS + 1L))
        assertFalse(HelperHintRules.isWithinFirstWindow(first, first - 1L))
        assertEquals(2L * 24L * 60L * 60L * 1000L, HelperHintRules.WINDOW_MS)
    }
}
