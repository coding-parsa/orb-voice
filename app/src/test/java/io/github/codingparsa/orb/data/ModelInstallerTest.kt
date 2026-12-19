package io.github.codingparsa.orb.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.util.zip.GZIPOutputStream

class ModelInstallerTest {
    @get:Rule
    val tmp = TemporaryFolder()

    private fun gzip(bytes: ByteArray): ByteArray {
        val out = ByteArrayOutputStream()
        GZIPOutputStream(out).use { it.write(bytes) }
        return out.toByteArray()
    }

    private fun writeGz(name: String, gzBytes: ByteArray): File =
        File(tmp.root, name).also { FileOutputStream(it).use { out -> out.write(gzBytes) } }

    private fun install(
        gzFile: File,
        rawGzBytes: ByteArray,
        outputName: String = "en.tzf",
        magic: ByteArray? = ModelInstaller.TZF_MAGIC,
        maxBytes: Long = ModelInstaller.MAX_MODEL_UNCOMPRESSED_BYTES,
        expectedSha: String = ModelInstaller.sha256(gzFile)!!,
    ): InstallResult = ModelInstaller.install(
        gzFile = gzFile,
        expectedGzBytes = rawGzBytes.size.toLong(),
        expectedSha256 = expectedSha,
        outputFile = File(tmp.root, outputName),
        tempDir = File(tmp.root, "tmp"),
        magicPrefix = magic,
        maxUncompressedBytes = maxBytes,
    )

    private fun leftoverTempFiles(): List<String> =
        File(tmp.root, "tmp").listFiles()?.map { it.name }.orEmpty().filter { it.endsWith(".tmp") }

    private fun payload(): ByteArray = ModelInstaller.TZF_MAGIC + ByteArray(4096) { (it % 251).toByte() }

    @Test
    fun validModelInstallsAtomically() {
        val payload = payload()
        val raw = gzip(payload)
        val gzFile = writeGz("en.tzf.gz", raw)
        val result = install(gzFile, raw)
        assertTrue("expected Installed, got $result", result is InstallResult.Installed)
        result as InstallResult.Installed
        assertEquals(File(tmp.root, "en.tzf"), result.file)
        assertEquals(payload.size.toLong(), result.bytes)
        assertTrue(payload.contentEquals(result.file.readBytes()))
        assertTrue("downloaded gz is left for the caller to clean up", gzFile.isFile)
        assertEquals(emptyList<String>(), leftoverTempFiles())
    }

    @Test
    fun helperWithoutMagicInstalls() {
        val payload = "not a tzf file at all".toByteArray()
        val raw = gzip(payload)
        val gzFile = writeGz("vad.gz", raw)
        val result = install(gzFile, raw, outputName = "silero_vad.onnx", magic = null)
        assertTrue(result is InstallResult.Installed)
        assertTrue(payload.contentEquals(File(tmp.root, "silero_vad.onnx").readBytes()))
        assertEquals(emptyList<String>(), leftoverTempFiles())
    }

    @Test
    fun overwritesPreviousOutput() {
        val out = File(tmp.root, "en.tzf")
        out.writeText("old broken model")
        val payload = payload()
        val raw = gzip(payload)
        val result = install(writeGz("en.tzf.gz", raw), raw)
        assertTrue(result is InstallResult.Installed)
        assertTrue(payload.contentEquals(out.readBytes()))
        assertEquals(emptyList<String>(), leftoverTempFiles())
    }

    @Test
    fun sizeMismatchFails() {
        val raw = gzip(payload())
        val gzFile = writeGz("en.tzf.gz", raw)
        val result = ModelInstaller.install(
            gzFile = gzFile,
            expectedGzBytes = raw.size + 1L,
            expectedSha256 = ModelInstaller.sha256(gzFile)!!,
            outputFile = File(tmp.root, "en.tzf"),
            tempDir = File(tmp.root, "tmp"),
            magicPrefix = ModelInstaller.TZF_MAGIC,
            maxUncompressedBytes = ModelInstaller.MAX_MODEL_UNCOMPRESSED_BYTES,
        )
        result as InstallResult.Failed
        assertTrue(result.reason, result.reason.contains("incomplete"))
        assertFalse(File(tmp.root, "en.tzf").exists())
        assertEquals(emptyList<String>(), leftoverTempFiles())
    }

    @Test
    fun missingFileFails() {
        val result = ModelInstaller.install(
            gzFile = File(tmp.root, "missing.gz"),
            expectedGzBytes = 100,
            expectedSha256 = "0".repeat(64),
            outputFile = File(tmp.root, "en.tzf"),
            tempDir = File(tmp.root, "tmp"),
            magicPrefix = ModelInstaller.TZF_MAGIC,
            maxUncompressedBytes = ModelInstaller.MAX_MODEL_UNCOMPRESSED_BYTES,
        )
        result as InstallResult.Failed
        assertTrue(result.reason.contains("missing"))
        assertFalse(File(tmp.root, "en.tzf").exists())
    }

    @Test
    fun checksumMismatchFailsAndKeepsOldOutput() {
        val out = File(tmp.root, "en.tzf").also { it.writeText("old") }
        val raw = gzip(payload())
        val gzFile = writeGz("en.tzf.gz", raw)
        val result = install(gzFile, raw, expectedSha = "0".repeat(64))
        result as InstallResult.Failed
        assertTrue(result.reason, result.reason.contains("Checksum"))
        assertEquals("old", out.readText())
        assertEquals(emptyList<String>(), leftoverTempFiles())
    }

    @Test
    fun checksumIsCaseInsensitive() {
        val raw = gzip(payload())
        val gzFile = writeGz("en.tzf.gz", raw)
        val upper = ModelInstaller.sha256(gzFile)!!.uppercase()
        assertTrue(install(gzFile, raw, expectedSha = upper) is InstallResult.Installed)
    }

    @Test
    fun nonGzipBytesFail() {
        val raw = "this is definitely not gzip data".toByteArray()
        val gzFile = writeGz("en.tzf.gz", raw)
        val result = install(gzFile, raw)
        result as InstallResult.Failed
        assertTrue(result.reason, result.reason.contains("gzip"))
        assertFalse(File(tmp.root, "en.tzf").exists())
        assertEquals(emptyList<String>(), leftoverTempFiles())
    }

    @Test
    fun truncatedGzipWithMatchingSizeAndShaFails() {
        val full = gzip(payload())
        val truncated = full.copyOf(full.size - 10)
        val gzFile = writeGz("en.tzf.gz", truncated)
        val result = install(gzFile, truncated)
        result as InstallResult.Failed
        assertTrue(result.reason, result.reason.contains("gzip") || result.reason.contains("unpack"))
        assertFalse(File(tmp.root, "en.tzf").exists())
        assertEquals(emptyList<String>(), leftoverTempFiles())
    }

    @Test
    fun corruptGzipBodyWithMatchingSizeAndShaFails() {
        val full = gzip(payload())
        val corrupt = full.copyOf()
        corrupt[full.size / 2] = (corrupt[full.size / 2].toInt() xor 0xFF).toByte()
        val gzFile = writeGz("en.tzf.gz", corrupt)
        val result = install(gzFile, corrupt)
        assertTrue("expected failure, got $result", result is InstallResult.Failed)
        assertFalse(File(tmp.root, "en.tzf").exists())
        assertEquals(emptyList<String>(), leftoverTempFiles())
    }

    @Test
    fun oversizedUncompressedStreamFails() {
        val raw = gzip(payload()) // ~4 KB payload
        val gzFile = writeGz("en.tzf.gz", raw)
        val result = install(gzFile, raw, maxBytes = 1024)
        result as InstallResult.Failed
        assertTrue(result.reason, result.reason.contains("larger than"))
        assertFalse(File(tmp.root, "en.tzf").exists())
        assertEquals(emptyList<String>(), leftoverTempFiles())
    }

    @Test
    fun exactlyAtCapIsAccepted() {
        val data = ModelInstaller.TZF_MAGIC + ByteArray(1021) { 7 }
        val raw = gzip(data)
        val gzFile = writeGz("en.tzf.gz", raw)
        val result = install(gzFile, raw, maxBytes = 1024)
        assertTrue("expected Installed, got $result", result is InstallResult.Installed)
        assertEquals(1024L, (result as InstallResult.Installed).bytes)
    }

    @Test
    fun wrongMagicFails() {
        val raw = gzip("Hello, this is not a TinyASR model".toByteArray())
        val gzFile = writeGz("en.tzf.gz", raw)
        val result = install(gzFile, raw)
        result as InstallResult.Failed
        assertTrue(result.reason, result.reason.contains("not a TinyASR model"))
        assertFalse(File(tmp.root, "en.tzf").exists())
        assertEquals(emptyList<String>(), leftoverTempFiles())
    }

    @Test
    fun shortFileCannotMatchMagic() {
        val raw = gzip(byteArrayOf('T'.code.toByte(), 'Z'.code.toByte()))
        val gzFile = writeGz("en.tzf.gz", raw)
        val result = install(gzFile, raw)
        result as InstallResult.Failed
        assertTrue(result.reason, result.reason.contains("not a TinyASR model"))
        assertFalse(File(tmp.root, "en.tzf").exists())
    }

    @Test
    fun emptyPayloadFails() {
        val raw = gzip(ByteArray(0))
        val gzFile = writeGz("en.tzf.gz", raw)
        val result = install(gzFile, raw)
        result as InstallResult.Failed
        assertTrue(result.reason, result.reason.contains("empty"))
        assertFalse(File(tmp.root, "en.tzf").exists())
        assertEquals(emptyList<String>(), leftoverTempFiles())
    }

    @Test
    fun magicSplitAcrossManySmallGzipChunks() {
        // A multi-member gzip stream produces many tiny reads; the magic check must span reads.
        val out = ByteArrayOutputStream()
        val magic = ModelInstaller.TZF_MAGIC
        for (b in magic) {
            GZIPOutputStream(out).use { it.write(byteArrayOf(b)) }
        }
        GZIPOutputStream(out).use { it.write("payload-after-magic".toByteArray()) }
        val raw = out.toByteArray()
        val gzFile = writeGz("en.tzf.gz", raw)
        val result = install(gzFile, raw)
        assertTrue("expected Installed, got $result", result is InstallResult.Installed)
        val installed = File(tmp.root, "en.tzf").readBytes()
        assertTrue(installed.size > magic.size)
        assertTrue(magic.contentEquals(installed.copyOf(magic.size)))
    }

    @Test
    fun sha256KnownVector() {
        val f = File(tmp.root, "abc.txt").also { it.writeText("abc") }
        assertEquals("ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad", ModelInstaller.sha256(f))
        assertEquals(null, ModelInstaller.sha256(File(tmp.root, "nope")))
    }
}
