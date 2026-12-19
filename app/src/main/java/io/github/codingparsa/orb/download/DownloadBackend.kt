package io.github.codingparsa.orb.download

import android.app.DownloadManager
import android.content.Context
import android.net.Uri
import android.os.Environment
import java.io.File

enum class DownloadPhase { PENDING, RUNNING, PAUSED, SUCCESSFUL, FAILED, UNKNOWN }

data class DownloadStatus(
    val phase: DownloadPhase,
    val downloadedBytes: Long = 0L,
    val totalBytes: Long = -1L,
    val failureReason: Int = 0,
)

/** Thin seam over Android's DownloadManager so the download orchestration stays readable. */
interface DownloadBackend {
    fun enqueue(url: String, fileName: String, title: String): Long
    fun query(id: Long): DownloadStatus
    fun remove(id: Long)
    fun destinationFile(fileName: String): File?
}

class AndroidDownloadBackend(context: Context) : DownloadBackend {
    private val app = context.applicationContext
    private val dm = app.getSystemService(Context.DOWNLOAD_SERVICE) as? DownloadManager

    override fun enqueue(url: String, fileName: String, title: String): Long {
        val manager = dm ?: throw IllegalStateException("Download service is unavailable")
        val request = DownloadManager.Request(Uri.parse(url))
            .setTitle(title)
            .setDescription("Official TinyASR model for Orb. Stored on this device only.")
            .setAllowedOverMetered(true)
            .setAllowedOverRoaming(true)
            .setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE)
            .setDestinationInExternalFilesDir(app, Environment.DIRECTORY_DOWNLOADS, localName(fileName))
        return manager.enqueue(request)
    }

    override fun query(id: Long): DownloadStatus {
        val manager = dm ?: return DownloadStatus(DownloadPhase.UNKNOWN)
        return try {
            manager.query(DownloadManager.Query().setFilterById(id)).use { cursor ->
                if (cursor == null || !cursor.moveToFirst()) {
                    return DownloadStatus(DownloadPhase.UNKNOWN)
                }
                val statusIndex = cursor.getColumnIndex(DownloadManager.COLUMN_STATUS)
                val downloadedIndex = cursor.getColumnIndex(DownloadManager.COLUMN_BYTES_DOWNLOADED_SO_FAR)
                val totalIndex = cursor.getColumnIndex(DownloadManager.COLUMN_TOTAL_SIZE_BYTES)
                val reasonIndex = cursor.getColumnIndex(DownloadManager.COLUMN_REASON)
                val status = if (statusIndex >= 0) cursor.getInt(statusIndex) else -1
                val downloaded = if (downloadedIndex >= 0) cursor.getLong(downloadedIndex) else 0L
                val total = if (totalIndex >= 0) cursor.getLong(totalIndex) else -1L
                val reason = if (reasonIndex >= 0) cursor.getInt(reasonIndex) else 0
                val phase = when (status) {
                    DownloadManager.STATUS_PENDING -> DownloadPhase.PENDING
                    DownloadManager.STATUS_RUNNING -> DownloadPhase.RUNNING
                    DownloadManager.STATUS_PAUSED -> DownloadPhase.PAUSED
                    DownloadManager.STATUS_SUCCESSFUL -> DownloadPhase.SUCCESSFUL
                    DownloadManager.STATUS_FAILED -> DownloadPhase.FAILED
                    else -> DownloadPhase.UNKNOWN
                }
                DownloadStatus(phase, downloaded.coerceAtLeast(0L), total, reason)
            }
        } catch (_: SecurityException) {
            DownloadStatus(DownloadPhase.UNKNOWN)
        } catch (_: IllegalArgumentException) {
            DownloadStatus(DownloadPhase.UNKNOWN)
        }
    }

    override fun remove(id: Long) {
        try {
            dm?.remove(id)
        } catch (_: Exception) {
            // The DownloadManager record may already be gone; nothing to clean up.
        }
    }

    override fun destinationFile(fileName: String): File? =
        app.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS)?.let { File(it, localName(fileName)) }

    private fun localName(fileName: String): String = "orb-$fileName"
}
