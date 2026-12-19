package io.github.codingparsa.orb.engine

/**
 * JNI surface of liborb_tinyasr_jni.so. Every JSON string crosses the boundary as UTF-8 bytes
 * (never JNI modified UTF-8), so all scripts and non-BMP characters survive intact.
 *
 * Callers: EngineController serializes all native calls for a model/session on its single engine thread.
 */
object NativeBridge {
    @Volatile
    private var loaded = false

    /** Loads the Android JNI library (packaged in the APK as lib/arm64-v8a/liborb_tinyasr_jni.so). */
    @Synchronized
    fun loadFromSystem() {
        if (!loaded) {
            System.loadLibrary("orb_tinyasr_jni")
            loaded = true
        }
    }

    /** Loads an explicit shared library path; used by host tests. */
    @Synchronized
    fun loadFromPath(path: String) {
        if (!loaded) {
            System.load(path)
            loaded = true
        }
    }

    external fun nativeVersion(): Int

    /** Returns a non-zero handle, or 0 on failure with a reason readable through [nativeLastError]. */
    external fun nativeLoad(asrPath: String?, vadPath: String?): Long

    external fun nativeFree(models: Long)

    /** Language codes the loaded model can recognize, in the model's order; empty for an invalid handle. */
    external fun nativeLangs(models: Long): Array<String>

    external fun nativeSessionNew(models: Long, langs: String?, startLang: String?, beam: Int): Long

    /** Feeds mono 16 kHz float samples in [-1, 1]; returns UTF-8 JSON events, or null on failure. */
    external fun nativeSessionPush(session: Long, pcm: FloatArray): ByteArray?

    /** Ends the session; returns the final UTF-8 JSON events, or null on failure. */
    external fun nativeSessionFinish(session: Long): ByteArray?

    external fun nativeSessionFree(session: Long)

    /** Last failure on this calling thread as UTF-8, or null if the last call succeeded. */
    external fun nativeLastError(): ByteArray?

    fun lastErrorString(): String? {
        val bytes = nativeLastError() ?: return null
        if (bytes.isEmpty()) return null
        return String(bytes, Charsets.UTF_8)
    }
}
