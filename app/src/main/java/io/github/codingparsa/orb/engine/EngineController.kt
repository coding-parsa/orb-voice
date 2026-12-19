package io.github.codingparsa.orb.engine

import android.content.Context
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import android.os.Handler
import android.os.HandlerThread
import android.os.Looper
import android.os.Process
import kotlin.math.log10
import kotlin.math.sqrt

/** Callbacks from the single engine thread, always delivered on the main thread. */
interface EngineCallbacks {
    fun onCaptureStarted(token: Long)
    fun onEvents(token: Long, json: String)
    fun onLevel(token: Long, level: Float)
    fun onFinished(token: Long)
    fun onError(token: Long, message: String, modelLoadFailure: Boolean, packId: String?)
}

/**
 * Owns the one dedicated TinyASR engine thread, the single resident model pack, the active audio
 * session and AudioRecord capture.
 *
 * - One model pack stays in memory; starting dictation with another pack frees the old one first.
 * - All native calls run on this single thread because the TinyASR C API is not thread-safe per object.
 * - State-changing calls (start/stop/cancel/release) are made on the main thread; callbacks return there.
 */
class EngineController private constructor() {
    private val thread = HandlerThread("orb-tinyasr", Process.THREAD_PRIORITY_URGENT_AUDIO).apply { start() }
    private val engineHandler = Handler(thread.looper)
    private val mainHandler = Handler(Looper.getMainLooper())

    // Engine-thread-owned state.
    private var models: Long = 0L
    private var loadedPackId: String? = null
    private var session: Long = 0L

    // Shared flags read across threads.
    @Volatile
    private var stopRequested: Boolean = false

    @Volatile
    private var currentRunToken: Long = 0L

    @Volatile
    private var cancelledToken: Long = 0L

    /**
     * Starts (or switches to) [packId], opens a session in [languageCode], starts microphone capture
     * and streams audio until stopped. [packId] must be an installed pack and the files must exist.
     */
    fun startCapture(
        token: Long,
        packId: String,
        asrPath: String,
        vadPath: String,
        languageCode: String,
        callbacks: EngineCallbacks,
    ) {
        engineHandler.post { runStart(token, packId, asrPath, vadPath, languageCode, callbacks) }
    }

    /** Asks capture for [token] to stop; the engine finishes the session and delivers final events. */
    fun stopCapture(token: Long) {
        if (currentRunToken == token) stopRequested = true
    }

    /** Abandons [token] (keyboard hidden/destroyed, stale). No callbacks are delivered for it afterwards. */
    fun cancel(token: Long) {
        cancelledToken = token
        if (currentRunToken == token) stopRequested = true
    }

    /** Frees the resident model if it is [packId]. Runs after any capture in progress finishes. */
    fun releasePack(packId: String) {
        engineHandler.post {
            if (loadedPackId == packId) freeModels()
        }
    }

    fun releaseAll() {
        engineHandler.post { freeModels() }
    }

    // ---- engine thread ----

    private sealed interface LoopOutcome {
        data object Finished : LoopOutcome
        data object Cancelled : LoopOutcome
        data class Error(val message: String) : LoopOutcome
    }

    private fun runStart(
        token: Long,
        packId: String,
        asrPath: String,
        vadPath: String,
        languageCode: String,
        callbacks: EngineCallbacks,
    ) {
        if (cancelledToken == token) return
        var localSession = 0L
        var record: AudioRecord? = null
        var errorMessage: String? = null
        var modelLoadFailure = false
        try {
            NativeBridge.loadFromSystem()

            if (models != 0L && loadedPackId != packId) {
                freeModels()
            }
            if (models == 0L) {
                val loaded = NativeBridge.nativeLoad(asrPath, vadPath)
                if (loaded == 0L) {
                    errorMessage = "Could not load the voice model: ${NativeBridge.lastErrorString() ?: "unknown error"}"
                    modelLoadFailure = true
                    return
                }
                if (cancelledToken == token) {
                    NativeBridge.nativeFree(loaded)
                    return
                }
                models = loaded
                loadedPackId = packId
            }

            localSession = NativeBridge.nativeSessionNew(models, languageCode, languageCode, 0)
            if (localSession == 0L) {
                errorMessage = "Could not start the recognizer: ${NativeBridge.lastErrorString() ?: "unknown error"}"
                return
            }
            if (cancelledToken == token) return

            record = openAndStartAudioRecord()
            if (cancelledToken == token) return

            session = localSession
            currentRunToken = token
            stopRequested = false
            postMain(token) { callbacks.onCaptureStarted(token) }

            when (val outcome = captureLoop(token, record, localSession, callbacks)) {
                LoopOutcome.Finished -> postMain(token) { callbacks.onFinished(token) }
                LoopOutcome.Cancelled -> Unit
                is LoopOutcome.Error -> errorMessage = outcome.message
            }
        } catch (e: SecurityException) {
            errorMessage = "Microphone permission is missing"
        } catch (e: UnsatisfiedLinkError) {
            errorMessage = "The voice engine library failed to load (${e.message ?: "missing native library"})"
        } catch (e: Throwable) {
            errorMessage = e.message?.takeIf { it.isNotBlank() } ?: e.javaClass.simpleName
        } finally {
            if (record != null) {
                try {
                    if (record.recordingState == AudioRecord.RECORDSTATE_RECORDING) record.stop()
                } catch (_: Throwable) {
                }
                try {
                    record.release()
                } catch (_: Throwable) {
                }
            }
            if (localSession != 0L) {
                try {
                    NativeBridge.nativeSessionFree(localSession)
                } catch (_: Throwable) {
                }
            }
            session = 0L
            if (currentRunToken == token) currentRunToken = 0L
            stopRequested = false
            val message = errorMessage
            if (message != null && cancelledToken != token) {
                val packForError = if (modelLoadFailure) packId else null
                postMain(token) { callbacks.onError(token, message, modelLoadFailure, packForError) }
            }
        }
    }

    private fun captureLoop(
        token: Long,
        record: AudioRecord,
        sessionHandle: Long,
        callbacks: EngineCallbacks,
    ): LoopOutcome {
        val shorts = ShortArray(CHUNK_SAMPLES)
        val floats = FloatArray(CHUNK_SAMPLES)
        var lastLevelAt = 0L
        while (!stopRequested && cancelledToken != token) {
            val n = record.read(shorts, 0, CHUNK_SAMPLES, AudioRecord.READ_BLOCKING)
            if (n < 0) return LoopOutcome.Error("Microphone read failed ($n)")
            if (n == 0) continue

            var sum = 0.0
            for (i in 0 until n) {
                val sample = shorts[i] / 32768f
                floats[i] = sample.coerceIn(-1f, 1f)
                sum += sample * sample
            }
            val now = android.os.SystemClock.elapsedRealtime()
            if (now - lastLevelAt >= 50L) {
                lastLevelAt = now
                val rms = sqrt(sum / n)
                val db = 20.0 * log10(rms + 1e-7)
                val level = ((db + 50.0) / 40.0).coerceIn(0.0, 1.0).toFloat()
                postMain(token) { callbacks.onLevel(token, level) }
            }

            val pushed = try {
                NativeBridge.nativeSessionPush(sessionHandle, floats.copyOf(n))
            } catch (e: Throwable) {
                return LoopOutcome.Error("Recognizer failed: ${e.message ?: e.javaClass.simpleName}")
            } ?: return LoopOutcome.Error("Recognizer error: ${NativeBridge.lastErrorString() ?: "audio was rejected"}")

            val json = String(pushed, Charsets.UTF_8)
            if (json.length > 2) {
                postMain(token) { callbacks.onEvents(token, json) }
            }
        }
        if (cancelledToken == token) return LoopOutcome.Cancelled

        val finished = try {
            NativeBridge.nativeSessionFinish(sessionHandle)
        } catch (e: Throwable) {
            return LoopOutcome.Error("Recognizer failed to finish: ${e.message ?: e.javaClass.simpleName}")
        } ?: return LoopOutcome.Error("Recognizer error: ${NativeBridge.lastErrorString() ?: "finishing failed"}")
        val finalJson = String(finished, Charsets.UTF_8)
        if (finalJson.length > 2) {
            postMain(token) { callbacks.onEvents(token, finalJson) }
        }
        return LoopOutcome.Finished
    }

    private fun openAndStartAudioRecord(): AudioRecord {
        val minBuffer = AudioRecord.getMinBufferSize(
            SAMPLE_RATE,
            AudioFormat.CHANNEL_IN_MONO,
            AudioFormat.ENCODING_PCM_16BIT,
        )
        if (minBuffer <= 0) throw IllegalStateException("This device does not support 16 kHz mono audio capture")
        val bufferBytes = maxOf(minBuffer * 2, 64 * 1024)
        val format = AudioFormat.Builder()
            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
            .setSampleRate(SAMPLE_RATE)
            .setChannelMask(AudioFormat.CHANNEL_IN_MONO)
            .build()
        var last: Throwable? = null
        val sources = intArrayOf(
            MediaRecorder.AudioSource.VOICE_RECOGNITION,
            MediaRecorder.AudioSource.MIC,
        )
        for (source in sources) {
            var candidate: AudioRecord? = null
            try {
                candidate = AudioRecord.Builder()
                    .setAudioSource(source)
                    .setAudioFormat(format)
                    .setBufferSizeInBytes(bufferBytes)
                    .build()
                if (candidate.state != AudioRecord.STATE_INITIALIZED) {
                    candidate.release()
                    last = IllegalStateException("Microphone could not be initialized")
                    continue
                }
                candidate.startRecording()
                if (candidate.recordingState == AudioRecord.RECORDSTATE_RECORDING) return candidate
                candidate.release()
                last = IllegalStateException("Microphone is busy")
            } catch (e: SecurityException) {
                try {
                    candidate?.release()
                } catch (_: Throwable) {
                }
                throw e
            } catch (e: RuntimeException) {
                try {
                    candidate?.release()
                } catch (_: Throwable) {
                }
                last = e
            }
        }
        throw IllegalStateException(last?.message ?: "Microphone unavailable")
    }

    private fun freeModels() {
        if (models != 0L) {
            try {
                NativeBridge.nativeFree(models)
            } catch (_: Throwable) {
            }
            models = 0L
            loadedPackId = null
        }
        session = 0L
    }

    private fun postMain(token: Long, block: () -> Unit) {
        mainHandler.post {
            if (cancelledToken != token) block()
        }
    }

    companion object {
        private const val SAMPLE_RATE = 16_000
        private const val CHUNK_SAMPLES = 1_600 // 100 ms at 16 kHz, as TinyASR expects streaming audio

        @Volatile
        private var instance: EngineController? = null

        fun get(@Suppress("UNUSED_PARAMETER") context: Context): EngineController =
            instance ?: synchronized(this) {
                instance ?: EngineController().also { instance = it }
            }
    }
}
