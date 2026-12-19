package io.github.codingparsa.orb.data

import java.io.BufferedOutputStream
import java.io.EOFException
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.IOException
import java.nio.file.AtomicMoveNotSupportedException
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import java.security.MessageDigest
import java.util.zip.GZIPInputStream
import java.util.zip.ZipException

sealed interface InstallResult {
    data class Installed(val file: File, val bytes: Long) : InstallResult
    data class Failed(val reason: String) : InstallResult
}

/**
 * Pure file pipeline shared by model packs and the VAD helper: check size, SHA-256, gunzip with a hard
 * uncompressed cap and optional magic prefix, then atomically move into place. Runs on a background thread.
 */
object ModelInstaller {
    const val MAX_MODEL_UNCOMPRESSED_BYTES: Long = 256L * 1024 * 1024
    const val MAX_HELPER_UNCOMPRESSED_BYTES: Long = 64L * 1024 * 1024

    val TZF_MAGIC: ByteArray = byteArrayOf('T'.code.toByte(), 'Z'.code.toByte(), 'F'.code.toByte())

    fun install(
        gzFile: File,
        expectedGzBytes: Long,
        expectedSha256: String,
        outputFile: File,
        tempDir: File,
        magicPrefix: ByteArray?,
        maxUncompressedBytes: Long,
    ): InstallResult {
        var temp: File? = null
        try {
            if (!gzFile.isFile) return InstallResult.Failed("Downloaded file is missing")
            val actualSize = gzFile.length()
            if (expectedGzBytes <= 0 || actualSize != expectedGzBytes) {
                return InstallResult.Failed(
                    "Download is incomplete ($actualSize of $expectedGzBytes bytes)"
                )
            }
            val actualSha = sha256(gzFile)
                ?: return InstallResult.Failed("Could not read the downloaded file")
            if (!actualSha.equals(expectedSha256, ignoreCase = true)) {
                return InstallResult.Failed("Checksum mismatch — the download is corrupted")
            }
            if (!tempDir.isDirectory && !tempDir.mkdirs()) {
                return InstallResult.Failed("Could not create the model folder")
            }
            val parent = outputFile.parentFile ?: tempDir
            if (!parent.isDirectory && !parent.mkdirs()) {
                return InstallResult.Failed("Could not create the model folder")
            }
            // The temp file lives beside the destination so the final rename stays on one filesystem.
            temp = File.createTempFile(".${outputFile.name}.", ".tmp", parent)

            var total = 0L
            var headerMatched = 0
            var headerOk = magicPrefix == null
            val headerSize = magicPrefix?.size ?: 0

            FileInputStream(gzFile).use { fis ->
                GZIPInputStream(fis, 64 * 1024).use { gz ->
                    FileOutputStream(temp).use { fos ->
                        val out = BufferedOutputStream(fos, 64 * 1024)
                        val buf = ByteArray(64 * 1024)
                        while (true) {
                            val n = gz.read(buf)
                            if (n < 0) break
                            if (n == 0) continue
                            if (total + n > maxUncompressedBytes) {
                                return InstallResult.Failed(
                                    "Unpacked model is larger than the ${maxUncompressedBytes / (1024 * 1024)} MB limit"
                                )
                            }
                            if (!headerOk) {
                                for (i in 0 until n) {
                                    if (headerMatched == headerSize) {
                                        headerOk = true
                                        break
                                    }
                                    if (buf[i] != magicPrefix!![headerMatched]) {
                                        return InstallResult.Failed("Unpacked file is not a TinyASR model")
                                    }
                                    headerMatched++
                                }
                                if (headerMatched == headerSize) headerOk = true
                            }
                            out.write(buf, 0, n)
                            total += n
                        }
                        out.flush()
                        try {
                            fos.fd.sync()
                        } catch (_: IOException) {
                            // Sync is best-effort (e.g. some test filesystems); the rename is still atomic.
                        }
                    }
                }
            }
            if (total <= 0L) return InstallResult.Failed("Unpacked file is empty")
            if (!headerOk) return InstallResult.Failed("Unpacked file is not a TinyASR model")

            try {
                Files.move(
                    temp.toPath(),
                    outputFile.toPath(),
                    StandardCopyOption.ATOMIC_MOVE,
                    StandardCopyOption.REPLACE_EXISTING,
                )
            } catch (_: AtomicMoveNotSupportedException) {
                Files.move(temp.toPath(), outputFile.toPath(), StandardCopyOption.REPLACE_EXISTING)
            }
            temp = null
            return InstallResult.Installed(outputFile, total)
        } catch (_: ZipException) {
            return InstallResult.Failed("Downloaded file is not a valid gzip archive")
        } catch (_: EOFException) {
            return InstallResult.Failed("Downloaded file is truncated or not a valid gzip archive")
        } catch (e: IOException) {
            return InstallResult.Failed("Could not unpack the model (${e.message ?: "I/O error"})")
        } catch (e: SecurityException) {
            return InstallResult.Failed("Could not unpack the model (${e.message ?: "permission denied"})")
        } finally {
            temp?.delete()
        }
    }

    fun sha256(file: File): String? {
        return try {
            val digest = MessageDigest.getInstance("SHA-256")
            FileInputStream(file).use { input ->
                val buf = ByteArray(64 * 1024)
                while (true) {
                    val n = input.read(buf)
                    if (n < 0) break
                    if (n > 0) digest.update(buf, 0, n)
                }
            }
            digest.digest().joinToString("") { "%02x".format(it) }
        } catch (_: IOException) {
            null
        }
    }
}
