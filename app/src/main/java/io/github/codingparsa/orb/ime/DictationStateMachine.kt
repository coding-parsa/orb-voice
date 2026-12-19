package io.github.codingparsa.orb.ime

sealed interface DictationPhase {
    data object Idle : DictationPhase
    data class Loading(val token: Long) : DictationPhase
    data class Recording(val token: Long) : DictationPhase
    data class Finishing(val token: Long) : DictationPhase
    data class Error(val token: Long, val message: String) : DictationPhase
}

sealed interface TapOutcome {
    /** Tapped while loading or finishing; nothing to do. */
    data object Ignored : TapOutcome

    /** Dictation cannot start with the current setup (no model/permission); caller shows guidance. */
    data object Blocked : TapOutcome

    /** A new dictation token was allocated; start loading/capturing for it. */
    data class Started(val token: Long) : TapOutcome

    /** Stop capture/finalize the recording with this token. */
    data class Stop(val token: Long) : TapOutcome
}

/**
 * Pure dictation lifecycle with stale-callback protection. Every started dictation gets a monotonically
 * increasing token; callbacks for any other token are ignored.
 */
class DictationStateMachine {
    var phase: DictationPhase = DictationPhase.Idle
        private set

    private var nextToken: Long = 1L

    fun tokenOf(phase: DictationPhase): Long? = when (phase) {
        DictationPhase.Idle -> null
        is DictationPhase.Loading -> phase.token
        is DictationPhase.Recording -> phase.token
        is DictationPhase.Finishing -> phase.token
        is DictationPhase.Error -> phase.token
    }

    /** True if [token] belongs to the current non-idle phase. */
    fun isCurrent(token: Long): Boolean = token != 0L && tokenOf(phase) == token

    /** True only while the recording is actively capturing audio for [token]. */
    fun isRecording(token: Long): Boolean {
        val p = phase
        return p is DictationPhase.Recording && p.token == token
    }

    /** True while waiting for audio capture to begin for [token]. */
    fun isLoading(token: Long): Boolean {
        val p = phase
        return p is DictationPhase.Loading && p.token == token
    }

    /** True while the engine is finishing/finalizing [token]. */
    fun isFinishing(token: Long): Boolean {
        val p = phase
        return p is DictationPhase.Finishing && p.token == token
    }

    fun onOrbTap(canStart: Boolean): TapOutcome = when (val p = phase) {
        is DictationPhase.Loading, is DictationPhase.Finishing -> TapOutcome.Ignored
        is DictationPhase.Recording -> {
            phase = DictationPhase.Finishing(p.token)
            TapOutcome.Stop(p.token)
        }
        DictationPhase.Idle, is DictationPhase.Error -> {
            if (!canStart) {
                TapOutcome.Blocked
            } else {
                val token = nextToken++
                phase = DictationPhase.Loading(token)
                TapOutcome.Started(token)
            }
        }
    }

    /** The engine reported that capture started for [token] (Loading -> Recording). */
    fun onRecordingStarted(token: Long): Boolean {
        val p = phase
        if (p is DictationPhase.Loading && p.token == token) {
            phase = DictationPhase.Recording(token)
            return true
        }
        return false
    }

    /** Explicit stop request (tap during Recording or the auto-stop timer). */
    fun onStopRequested(token: Long): Boolean {
        val p = phase
        if (p is DictationPhase.Recording && p.token == token) {
            phase = DictationPhase.Finishing(token)
            return true
        }
        return false
    }

    /** Engine finished and all final events were delivered. */
    fun onFinished(token: Long): Boolean {
        val p = phase
        if (p is DictationPhase.Loading && p.token == token ||
            p is DictationPhase.Recording && p.token == token ||
            p is DictationPhase.Finishing && p.token == token
        ) {
            phase = DictationPhase.Idle
            return true
        }
        return false
    }

    /** Engine failed; only the current token may enter the Error phase. */
    fun onFailed(token: Long, message: String): Boolean {
        if (!isCurrent(token)) return false
        phase = DictationPhase.Error(token, message)
        return true
    }

    /** Fails whatever is current (e.g. permission revoked or editor error) and returns its token. */
    fun failCurrent(message: String): Long? {
        val token = tokenOf(phase) ?: return null
        phase = DictationPhase.Error(token, message)
        return token
    }

    fun dismissError() {
        if (phase is DictationPhase.Error) phase = DictationPhase.Idle
    }

    /** Drops any phase without callbacks (service destroyed). */
    fun reset() {
        phase = DictationPhase.Idle
    }

    companion object {
        fun shouldAutoStop(recordingStartedAtMs: Long, nowMs: Long, maxSeconds: Int): Boolean =
            maxSeconds > 0 && nowMs - recordingStartedAtMs >= maxSeconds * 1000L
    }
}
