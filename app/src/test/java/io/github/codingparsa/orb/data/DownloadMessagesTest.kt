package io.github.codingparsa.orb.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DownloadMessagesTest {
    @Test
    fun knownFailureReasonsAreHumanReadable() {
        assertTrue(DownloadMessages.forFailureReason(DownloadMessages.ERROR_INSUFFICIENT_SPACE).contains("storage", ignoreCase = true))
        assertTrue(DownloadMessages.forFailureReason(DownloadMessages.ERROR_UNHANDLED_HTTP_CODE).contains("server"))
        assertTrue(DownloadMessages.forFailureReason(DownloadMessages.ERROR_HTTP_DATA_ERROR).contains("connection"))
        assertTrue(DownloadMessages.forFailureReason(DownloadMessages.ERROR_TOO_MANY_REDIRECTS).contains("redirect"))
        assertTrue(DownloadMessages.forFailureReason(DownloadMessages.ERROR_CANNOT_RESUME).contains("resume"))
        assertTrue(DownloadMessages.forFailureReason(DownloadMessages.ERROR_BLOCKED).contains("blocked"))
        assertTrue(DownloadMessages.forFailureReason(DownloadMessages.ERROR_DEVICE_NOT_FOUND).contains("Storage"))
        assertTrue(DownloadMessages.forFailureReason(DownloadMessages.ERROR_FILE_ERROR).contains("file"))
        assertTrue(DownloadMessages.forFailureReason(DownloadMessages.ERROR_FILE_ALREADY_EXISTS).contains("exists"))
        assertTrue(DownloadMessages.forFailureReason(DownloadMessages.ERROR_UNKNOWN).contains("unknown"))
        val unknown = DownloadMessages.forFailureReason(12345)
        assertTrue(unknown.contains("12345"))
        for (code in 1000..1009) {
            assertTrue(DownloadMessages.forFailureReason(code).isNotBlank())
        }
    }

    @Test
    fun byteSizesUseDecimalUnitsMatchingUpstream() {
        assertEquals("—", DownloadMessages.formatBytes(-1))
        assertEquals("0 B", DownloadMessages.formatBytes(0))
        assertEquals("999 B", DownloadMessages.formatBytes(999))
        assertEquals("1 KB", DownloadMessages.formatBytes(1_000))
        assertEquals("1.9 MB", DownloadMessages.formatBytes(1_936_861))
        assertEquals("33.4 MB", DownloadMessages.formatBytes(33_400_935))
        assertEquals("1.50 GB", DownloadMessages.formatBytes(1_500_000_000))
    }
}
