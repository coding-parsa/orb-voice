package io.github.codingparsa.orb.data

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DownloadProgressRulesTest {
    private fun downloading(done: Long, total: Long = 100_000_000L) = InstallState.Downloading(done, total)

    @Test
    fun firstDownloadingStateAlwaysEmits() {
        assertTrue(DownloadProgressRules.shouldEmit(null, downloading(0)))
        assertTrue(DownloadProgressRules.shouldEmit(InstallState.NotInstalled, downloading(0)))
    }

    @Test
    fun identicalProgressDoesNotEmit() {
        assertFalse(DownloadProgressRules.shouldEmit(downloading(1_000_000), downloading(1_000_000)))
    }

    @Test
    fun tinyProgressDeltaDoesNotEmit() {
        // 1% of 100 MB is 1 MB; smaller deltas are coalesced to avoid recomposition storms.
        assertFalse(DownloadProgressRules.shouldEmit(downloading(1_000_000), downloading(1_000_001)))
        assertFalse(DownloadProgressRules.shouldEmit(downloading(1_000_000), downloading(1_500_000)))
    }

    @Test
    fun onePercentOrLargerDeltaEmits() {
        assertTrue(DownloadProgressRules.shouldEmit(downloading(1_000_000), downloading(2_000_000)))
    }

    @Test
    fun smallFilesStillEmitWithMinimumStep() {
        val total = 2_000_000L
        assertFalse(DownloadProgressRules.shouldEmit(downloading(100, total), downloading(200, total)))
        assertTrue(DownloadProgressRules.shouldEmit(downloading(100, total), downloading(300_000, total)))
    }

    @Test
    fun totalSizeCorrectionAlwaysEmits() {
        assertTrue(DownloadProgressRules.shouldEmit(downloading(100, total = 0), downloading(100, total = 50_000_000)))
    }

    @Test
    fun reachingCompletedByteCountAlwaysEmits() {
        assertTrue(DownloadProgressRules.shouldEmit(downloading(99_999_999), downloading(100_000_000)))
    }
}
