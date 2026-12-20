package io.github.codingparsa.orb.engine

import android.os.Build
import android.system.Os
import android.system.OsConstants
import android.util.Log
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.Locale
import org.json.JSONException
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

/**
 * On-device/emulator smoke test for the packaged JNI library and official en-ru-uk model.
 *
 * CI seeds the target app's private files before running:
 *   files/models/en-ru-uk.tzf, files/vad/silero_vad.onnx, files/hello_en.wav
 * (via `adb exec-out run-as <package> sh -c 'cat > ...'`). Optional instrumentation args
 * `expectedAbi` and `expectedPageSize` assert the installed ABI/page size.
 */
@RunWith(AndroidJUnit4::class)
class NativeBridgeDeviceTest {
    private val tag = "OrbDeviceTest"

    @Test
    fun transcribesReferenceRecordingThroughPackagedJni() {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val context = instrumentation.targetContext
        val args = InstrumentationRegistry.getArguments()
        val pageSize = Os.sysconf(OsConstants._SC_PAGESIZE)
        val abi = if (android.os.Process.is64Bit()) "arm64-v8a" else "armeabi-v7a"
        Log.i(
            tag,
            "supportedAbis=${Build.SUPPORTED_ABIS.joinToString()} processAbi=$abi " +
                "nativeLibraryDir=${context.applicationInfo.nativeLibraryDir} pageSize=$pageSize sdk=${Build.VERSION.SDK_INT}",
        )

        args.getString("expectedAbi")?.let {
            assertEquals("installed/process ABI does not match", it, abi)
            if (it == "arm64-v8a") assertTrue("expected a 64-bit process", android.os.Process.is64Bit())
            if (it == "armeabi-v7a") assertFalse("expected a 32-bit process", android.os.Process.is64Bit())
        }
        args.getString("expectedPageSize")?.toLongOrNull()?.let { assertEquals(it, pageSize) }

        val asr = File(context.filesDir, "models/en-ru-uk.tzf")
        val vad = File(context.filesDir, "vad/silero_vad.onnx")
        val wav = File(context.filesDir, "hello_en.wav")
        for (required in listOf(asr, vad, wav)) {
            assertTrue(
                "Missing seeded device test file ${required.absolutePath}; seeding instructions are in the CI workflow",
                required.isFile,
            )
        }

        NativeBridge.loadFromSystem()
        assertEquals(9, NativeBridge.nativeVersion())

        val models = NativeBridge.nativeLoad(asr.absolutePath, vad.absolutePath)
        assertTrue("nativeLoad failed: ${NativeBridge.lastErrorString()}", models != 0L)
        var session = 0L
        try {
            val langs = NativeBridge.nativeLangs(models).toSet()
            assertTrue("langs=$langs", langs.containsAll(setOf("en", "ru", "uk")))
            assertEquals(3, langs.size)

            session = NativeBridge.nativeSessionNew(models, "en", "en", 0)
            assertTrue("session failed: ${NativeBridge.lastErrorString()}", session != 0L)

            val pcm = readWavPcm16Mono(wav.readBytes())
            assertEquals(16_000, wavSampleRate(wav.readBytes()))
            assertTrue("unexpectedly short recording: ${pcm.size} samples", pcm.size > 16_000 * 3)

            val assembler = TranscriptAssembler()
            var partialEvents = 0
            var lastDisplay = ""

            fun feed(bytes: ByteArray?) {
                assertNotNull("native call failed: ${NativeBridge.lastErrorString()}", bytes)
                val json = String(bytes!!, Charsets.UTF_8)
                val changed = try {
                    assembler.apply(json)
                } catch (e: JSONException) {
                    throw AssertionError("Bridge emitted malformed JSON: $json", e)
                }
                if (changed && assembler.displayText != lastDisplay) {
                    lastDisplay = assembler.displayText
                    if (assembler.partialText.isNotEmpty()) partialEvents++
                }
            }

            val chunk = 1_600
            var offset = 0
            while (offset < pcm.size) {
                val n = minOf(chunk, pcm.size - offset)
                feed(NativeBridge.nativeSessionPush(session, FloatArray(n) { pcm[offset + it] }))
                offset += n
            }
            feed(NativeBridge.nativeSessionFinish(session))
            NativeBridge.nativeSessionFree(session)
            session = 0L

            val finalText = assembler.finalText
            Log.i(tag, "recognized: $finalText")
            assertTrue("live partial text should have been displayed (partialEvents=$partialEvents)", partialEvents > 0)
            val lower = finalText.lowercase(Locale.ROOT)
            assertTrue(finalText, lower.contains("this is a test of the voice keyboard"))
            assertTrue(finalText, lower.contains("how are you doing today"))
            assertTrue(finalText, lower.contains("pizzas"))
            assertFalse("no doubled spaces: $finalText", finalText.contains("  "))
            assertTrue("no leading/trailing space: <$finalText>", finalText == finalText.trim())
            assertTrue("final text should not be empty", finalText.isNotBlank())
        } finally {
            if (session != 0L) NativeBridge.nativeSessionFree(session)
            NativeBridge.nativeFree(models)
        }
    }

    private fun chunkId(text: String): Int {
        var value = 0
        for (i in 0 until 4) value = value or ((text[i].code and 0xFF) shl (8 * i))
        return value
    }

    private fun wavSampleRate(bytes: ByteArray): Int {
        val b = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN)
        var pos = 12
        while (pos + 8 <= bytes.size) {
            val id = b.getInt(pos)
            val size = b.getInt(pos + 4)
            if (id == chunkId("fmt ")) return b.getInt(pos + 12)
            pos += 8 + size + (size and 1)
        }
        error("no fmt chunk")
    }

    private fun readWavPcm16Mono(wav: ByteArray): FloatArray {
        val b = ByteBuffer.wrap(wav).order(ByteOrder.LITTLE_ENDIAN)
        var pos = 12
        while (pos + 8 <= wav.size) {
            val id = b.getInt(pos)
            val size = b.getInt(pos + 4)
            if (id == chunkId("data")) {
                val clamped = minOf(size, wav.size - pos - 8)
                val pcm = FloatArray(clamped / 2)
                for (i in pcm.indices) pcm[i] = b.getShort(pos + 8 + 2 * i) / 32768f
                return pcm
            }
            pos += 8 + size + (size and 1)
        }
        error("no data chunk in WAV")
    }
}
