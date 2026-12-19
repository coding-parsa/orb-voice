package io.github.codingparsa.orb.engine

import org.json.JSONException
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Assume
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import io.github.codingparsa.orb.ime.FakeEditorConnection
import io.github.codingparsa.orb.ime.FinishOutcome
import io.github.codingparsa.orb.ime.OrbEditor
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.Locale

/**
 * Exercises the real JNI bridge (host build of tinyasr_jni.c + libtinyasr.a) and the real
 * official `en-ru-uk` model + Silero VAD. Skipped when `orb.native.lib` / `orb.test.model.dir`
 * are not provided (`scripts/test-host-engine.sh` provides them); fails instead of skipping
 * when `orb.require.native=true`.
 */
class NativeBridgeHostTest {
    @get:Rule
    val tmp = TemporaryFolder()

    private val libPath = System.getProperty("orb.native.lib").orEmpty()
    private val modelDir = File(System.getProperty("orb.test.model.dir").orEmpty())
    private val requireNative = System.getProperty("orb.require.native") == "true"

    private val asrModel: File get() = File(modelDir, "en-ru-uk.tzf")
    private val vadModel: File get() = File(modelDir, "silero_vad.onnx")

    @Before
    fun setUp() {
        val lib = File(libPath)
        val missing = ArrayList<String>()
        if (libPath.isBlank() || !lib.isFile) missing.add("native library (orb.native.lib=<$libPath>)")
        if (!modelDir.isDirectory) missing.add("model dir (orb.test.model.dir=<${modelDir.path}>)")
        if (!asrModel.isFile) missing.add(asrModel.path)
        if (!vadModel.isFile) missing.add(vadModel.path)
        if (missing.isNotEmpty()) {
            val message = "Native host engine test prerequisites missing: ${missing.joinToString("; ")}"
            if (requireNative) fail(message)
            Assume.assumeTrue(message, false)
        }
        NativeBridge.loadFromPath(lib.absolutePath)
    }

    // ---- Bridge basics without a model ----

    @Test
    fun nativeVersionMatchesPinnedApi() {
        assertEquals(9, NativeBridge.nativeVersion())
        assertNull("a successful call clears the last error", NativeBridge.lastErrorString())
    }

    @Test
    fun invalidAndZeroHandlesAreSafe() {
        assertEquals(0L, NativeBridge.nativeLoad("", vadModel.path))
        assertTrue(NativeBridge.lastErrorString()!!.contains("No recognizer model path"))

        assertEquals(0L, NativeBridge.nativeLoad(asrModel.path, ""))
        assertTrue(NativeBridge.lastErrorString()!!.contains("No VAD model path"))

        assertEquals(0L, NativeBridge.nativeLoad(null, null))
        assertNotNull(NativeBridge.lastErrorString())

        assertTrue(NativeBridge.nativeLangs(0L).isEmpty())
        assertTrue(NativeBridge.nativeLangs(987_654_321L).isEmpty())
        assertTrue(NativeBridge.nativeLangs(-1L).isEmpty())

        assertEquals(0L, NativeBridge.nativeSessionNew(0L, "en", "en", 0))
        assertTrue(NativeBridge.lastErrorString()!!.contains("not loaded"))

        assertNull(NativeBridge.nativeSessionPush(0L, FloatArray(160)))
        assertTrue(NativeBridge.lastErrorString()!!.contains("session is not active"))
        assertNull(NativeBridge.nativeSessionFinish(0L))
        assertTrue(NativeBridge.lastErrorString()!!.contains("session is not active"))
        assertNull(NativeBridge.nativeSessionPush(-3L, FloatArray(16)))
        assertNull(NativeBridge.nativeSessionFinish(4_242L))

        NativeBridge.nativeSessionFree(0L)
        NativeBridge.nativeSessionFree(999_999L)
        NativeBridge.nativeFree(0L)
        NativeBridge.nativeFree(999_999L)
        assertNull("freeing unknown handles is a silent no-op", NativeBridge.lastErrorString())
    }

    @Test
    fun missingFilesReportTheFullUtf8Path() {
        val dir = File(tmp.root, "路径 با إيموجي 😀 café")
        assertTrue(dir.mkdirs() || dir.isDirectory)
        val missingAsr = File(dir, "缺 失 😀.tzf")
        assertEquals(0L, NativeBridge.nativeLoad(missingAsr.path, vadModel.path))
        val err = NativeBridge.lastErrorString()
        assertNotNull(err)
        assertTrue("recognizer error should carry the full path: $err", err!!.contains(missingAsr.path))
        assertTrue("error should name the file kind: $err", err.contains("recognizer model"))

        val missingVad = File(dir, "فاد 😀.onnx")
        assertEquals(0L, NativeBridge.nativeLoad(asrModel.path, missingVad.path))
        val err2 = NativeBridge.lastErrorString()
        assertNotNull(err2)
        assertTrue("VAD error should carry the full path: $err2", err2!!.contains(missingVad.path))
    }

    @Test
    fun directoryAndEmptyFilesAreRejectedWithReasons() {
        val dir = tmp.newFolder("not-a-file")
        assertEquals(0L, NativeBridge.nativeLoad(dir.path, vadModel.path))
        val dirErr = NativeBridge.lastErrorString()!!
        assertTrue(dirErr, dirErr.contains("not a regular file"))
        assertTrue(dirErr, dirErr.contains(dir.path))

        val empty = tmp.newFile("empty.tzf")
        assertEquals(0L, NativeBridge.nativeLoad(empty.path, vadModel.path))
        val emptyErr = NativeBridge.lastErrorString()!!
        assertTrue(emptyErr, emptyErr.contains("empty"))
        assertTrue(emptyErr, emptyErr.contains(empty.path))

        // Garbage that is not a TinyASR model must be rejected by libtinyasr with a real reason.
        val garbage = File(tmp.root, "garbage.tzf").also { it.writeBytes(ByteArray(4096) { 0x5A }) }
        assertEquals(0L, NativeBridge.nativeLoad(garbage.path, vadModel.path))
        val badModel = NativeBridge.lastErrorString()
        assertNotNull(badModel)
        assertTrue("unexpected reason: $badModel", badModel!!.length > 10)

        // A garbage VAD file must also be rejected.
        val badVad = File(tmp.root, "garbage.onnx").also { it.writeBytes(ByteArray(4096) { 0x33 }) }
        assertEquals(0L, NativeBridge.nativeLoad(asrModel.path, badVad.path))
        assertNotNull(NativeBridge.lastErrorString())
    }

    // ---- Real model ----

    private fun loadRealModel(): Long {
        val handle = NativeBridge.nativeLoad(asrModel.path, vadModel.path)
        assertTrue("model load failed: ${NativeBridge.lastErrorString()}", handle != 0L)
        return handle
    }

    @Test
    fun loadsRealModelListsLanguagesAndFreesSafely() {
        val models = loadRealModel()
        try {
            val langs = NativeBridge.nativeLangs(models).toSet()
            assertTrue("langs=$langs", langs.containsAll(setOf("en", "ru", "uk")))
            assertEquals("3 languages in en-ru-uk", 3, langs.size)

            // Negative beam is rejected before touching the model.
            assertEquals(0L, NativeBridge.nativeSessionNew(models, "en", "en", -1))
            assertTrue(NativeBridge.lastErrorString()!!.contains("Beam"))

            // Unknown language codes are rejected with a message naming them.
            assertEquals(0L, NativeBridge.nativeSessionNew(models, "xx,zz", "xx", 0))
            val badLang = NativeBridge.lastErrorString()!!
            assertTrue(badLang, badLang.contains("xx"))

            // Null language arguments use the model defaults.
            val defaultSession = NativeBridge.nativeSessionNew(models, null, null, 0)
            assertTrue("default session failed: ${NativeBridge.lastErrorString()}", defaultSession != 0L)
            NativeBridge.nativeSessionFree(defaultSession)
            // Double free is harmless.
            NativeBridge.nativeSessionFree(defaultSession)
        } finally {
            NativeBridge.nativeFree(models)
            // Double free and later use of freed handles are harmless.
            NativeBridge.nativeFree(models)
        }
        assertTrue(NativeBridge.nativeLangs(models).isEmpty())
        assertEquals(0L, NativeBridge.nativeSessionNew(models, "en", "en", 0))
        assertTrue(NativeBridge.lastErrorString()!!.contains("not loaded"))
    }

    @Test
    fun freeingModelAlsoFreesItsOrphanedSessions() {
        val models = loadRealModel()
        val session = NativeBridge.nativeSessionNew(models, "en", "en", 0)
        assertTrue("session failed: ${NativeBridge.lastErrorString()}", session != 0L)
        NativeBridge.nativeFree(models)
        assertNull(NativeBridge.nativeSessionPush(session, FloatArray(160)))
        assertTrue(NativeBridge.lastErrorString()!!.contains("session is not active"))
        assertNull(NativeBridge.nativeSessionFinish(session))
        NativeBridge.nativeSessionFree(session)
    }

    @Test
    @Throws(Exception::class)
    fun transcribesReferenceRecordingThroughAssembler() {
        val models = loadRealModel()
        var session = 0L
        try {
            session = NativeBridge.nativeSessionNew(models, "en", "en", 0)
            assertTrue("session failed: ${NativeBridge.lastErrorString()}", session != 0L)

            val wavBytes = javaClass.getResourceAsStream("/hello_en.wav")?.use { it.readBytes() }
                ?: error("missing test resource /hello_en.wav")
            val pcm = readWavPcm16Mono(wavBytes)
            assertEquals(16_000, wavSampleRate(wavBytes))
            assertTrue("unexpectedly short recording: ${pcm.size} samples", pcm.size > 16_000 * 3)

            val assembler = TranscriptAssembler()
            var pushes = 0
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

            // Feed exactly as EngineController does: 1600-sample (100 ms) chunks.
            val chunk = 1_600
            var offset = 0
            while (offset < pcm.size) {
                val n = minOf(chunk, pcm.size - offset)
                val buf = FloatArray(n) { pcm[offset + it] }
                feed(NativeBridge.nativeSessionPush(session, buf))
                pushes++
                offset += n
            }
            feed(NativeBridge.nativeSessionFinish(session))
            NativeBridge.nativeSessionFree(session)
            session = 0L

            val finalText = assembler.finalText
            println("NativeBridgeHostTest recognized: $finalText")
            assertTrue("pushes=$pushes", pushes > 30)
            assertTrue("live partial text should have been displayed (partialEvents=$partialEvents)", partialEvents > 0)

            val lower = finalText.lowercase(Locale.ROOT)
            assertTrue(finalText, lower.contains("this is a test of the voice keyboard"))
            assertTrue(finalText, lower.contains("how are you doing today"))
            assertTrue(finalText, lower.contains("pizzas"))
            assertFalse("no doubled spaces: $finalText", finalText.contains("  "))
            assertFalse("no leading/trailing space: <$finalText>", finalText != finalText.trim())
            assertTrue("final text should not be empty", finalText.isNotBlank())

            // The same text flows through OrbEditor into an empty field unchanged.
            val fake = FakeEditorConnection("")
            val editor = OrbEditor(fake)
            editor.update(assembler.displayText)
            assertEquals(FinishOutcome.INSERTED, editor.finish(finalText, true))
            assertEquals(finalText, fake.text())
        } finally {
            if (session != 0L) NativeBridge.nativeSessionFree(session)
            NativeBridge.nativeFree(models)
        }
    }

    @Test
    fun repeatedSessionsAndPushesAreIsolated() {
        val models = loadRealModel()
        try {
            val s1 = NativeBridge.nativeSessionNew(models, "en", "en", 0)
            val s2 = NativeBridge.nativeSessionNew(models, "ru", "ru", 0)
            assertTrue(s1 != 0L && s2 != 0L && s1 != s2)
            // Silence to both sessions must produce valid (possibly empty) arrays without cross-talk.
            repeat(5) {
                val out1 = NativeBridge.nativeSessionPush(s1, FloatArray(1_600))
                val out2 = NativeBridge.nativeSessionPush(s2, FloatArray(1_600))
                assertNotNull(out1)
                assertNotNull(out2)
                assertTrue(String(out1!!).trim().startsWith("["))
                assertTrue(String(out2!!).trim().startsWith("["))
            }
            // Empty buffer push is allowed and returns JSON.
            val empty = NativeBridge.nativeSessionPush(s1, FloatArray(0))
            assertNotNull("empty push failed: ${NativeBridge.lastErrorString()}", empty)
            assertTrue(String(empty!!).trim().startsWith("["))
            assertNotNull(NativeBridge.nativeSessionFinish(s1))
            NativeBridge.nativeSessionFree(s1)
            // s2 remains usable after s1 is freed.
            assertNotNull(NativeBridge.nativeSessionFinish(s2))
            NativeBridge.nativeSessionFree(s2)
        } finally {
            NativeBridge.nativeFree(models)
        }
    }

    @Test
    fun manySessionsAndModelSlotsAreBoundedWithoutLeaking() {
        // 32 session slots: fill, fail the 33rd cleanly, then free everything and repeat.
        val models = loadRealModel()
        try {
            val sessions = LongArray(32)
            try {
                for (i in 0 until 32) {
                    sessions[i] = NativeBridge.nativeSessionNew(models, "en", "en", 0)
                    assertTrue("session $i failed: ${NativeBridge.lastErrorString()}", sessions[i] != 0L)
                }
                assertEquals(0L, NativeBridge.nativeSessionNew(models, "en", "en", 0))
                assertTrue(NativeBridge.lastErrorString()!!.contains("Too many recognizer sessions"))
            } finally {
                for (s in sessions) if (s != 0L) NativeBridge.nativeSessionFree(s)
            }
            val again = NativeBridge.nativeSessionNew(models, "en", "en", 0)
            assertTrue("slots should be reusable after freeing", again != 0L)
            NativeBridge.nativeSessionFree(again)
        } finally {
            NativeBridge.nativeFree(models)
        }
    }

    // ---- WAV helpers ----

    private fun chunkId(text: String): Int {
        // Little-endian ByteBuffer.getInt of the four ASCII bytes.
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
