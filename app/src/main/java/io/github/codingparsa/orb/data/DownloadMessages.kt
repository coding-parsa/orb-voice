package io.github.codingparsa.orb.data

import java.io.File

/**
 * Reason strings for DownloadManager failures. The numeric constants mirror android.app.DownloadManager
 * so the mapping can be tested on the JVM without Android stubs.
 */
object DownloadMessages {
    const val ERROR_UNKNOWN = 1000
    const val ERROR_FILE_ERROR = 1001
    const val ERROR_UNHANDLED_HTTP_CODE = 1002
    const val ERROR_HTTP_DATA_ERROR = 1003
    const val ERROR_TOO_MANY_REDIRECTS = 1004
    const val ERROR_INSUFFICIENT_SPACE = 1005
    const val ERROR_DEVICE_NOT_FOUND = 1006
    const val ERROR_CANNOT_RESUME = 1007
    const val ERROR_FILE_ALREADY_EXISTS = 1008
    const val ERROR_BLOCKED = 1009

    fun forFailureReason(reason: Int): String = when (reason) {
        ERROR_UNKNOWN -> "Download failed for an unknown reason"
        ERROR_FILE_ERROR -> "Could not write the downloaded file"
        ERROR_UNHANDLED_HTTP_CODE -> "The model server returned an unexpected response"
        ERROR_HTTP_DATA_ERROR -> "The connection dropped while downloading"
        ERROR_TOO_MANY_REDIRECTS -> "The model server redirected too many times"
        ERROR_INSUFFICIENT_SPACE -> "Not enough free storage for this model"
        ERROR_DEVICE_NOT_FOUND -> "Storage is unavailable"
        ERROR_CANNOT_RESUME -> "The download could not be resumed"
        ERROR_FILE_ALREADY_EXISTS -> "The download file already exists"
        ERROR_BLOCKED -> "The download was blocked (check that downloads are allowed)"
        else -> "Download failed (code $reason)"
    }

    /** Decimal human-readable size (1 MB = 1,000,000 bytes so it matches upstream's listed sizes). */
    fun formatBytes(bytes: Long): String {
        if (bytes < 0) return "—"
        val kb = 1_000.0
        val mb = kb * 1_000.0
        val gb = mb * 1_000.0
        return when {
            bytes >= gb -> String.format(java.util.Locale.US, "%.2f GB", bytes / gb)
            bytes >= mb -> String.format(java.util.Locale.US, "%.1f MB", bytes / mb)
            bytes >= kb -> String.format(java.util.Locale.US, "%.0f KB", bytes / kb)
            else -> "$bytes B"
        }
    }
}

/** Small helper used by ModelManager to keep file cleanup failures from escaping. */
internal fun File.deleteQuietly() {
    try {
        delete()
    } catch (_: SecurityException) {
    }
}
