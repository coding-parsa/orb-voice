package io.github.codingparsa.orb.keyboard

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BidiTextTest {
    @Test
    fun latinBrandWordIsIsolatedInsidePersianSupportText() {
        val fa = "Orb رایگان و خصوصیه. اگه به کارت میاد، یه قهوه مهمونم کن ☕"
        val isolated = BidiText.isolateLatinRuns(fa)
        assertEquals("\u2066Orb\u2069 رایگان و خصوصیه. اگه به کارت میاد، یه قهوه مهمونم کن ☕", isolated)
        // Idempotent: already isolated runs are not wrapped again.
        assertEquals(isolated, BidiText.isolateLatinRuns(isolated))
        // CTA with Orb in the middle keeps neighboring Persian words in place.
        assertEquals(
            "برای حمایت از \u2066Orb\u2069 بزن",
            BidiText.isolateLatinRuns("برای حمایت از Orb بزن"),
        )
    }

    @Test
    fun nonRtlTextIsLeftUntouchedAndEmptyIsSafe() {
        val en = "Orb is free and private. If it helps you, buy me a coffee ☕"
        assertEquals(en, BidiText.forRtl(en, false))
        assertEquals("\u2066Orb is free and private\u2069. \u2066If it helps you\u2069, \u2066buy me a coffee\u2069 ☕", BidiText.forRtl(en, true))
        assertEquals("", BidiText.isolateLatinRuns(""))
        assertEquals("سلام، دنیا!", BidiText.isolateLatinRuns("سلام، دنیا!"))
        assertEquals("سلام \u2066Orb 2\u2069", BidiText.isolateLatinRuns("سلام Orb 2"))
    }

    @Test
    fun detectsRtlContentForTranscripts() {
        assertTrue(BidiText.containsRtl("سلام دنیا"))
        assertTrue(BidiText.containsRtl("مرحبا"))
        assertFalse(BidiText.containsRtl("Hello world"))
        assertFalse(BidiText.containsRtl("123 !?"))
    }
}
