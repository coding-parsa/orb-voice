package io.github.codingparsa.orb.ime

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DictationStateMachineTest {
    @Test
    fun startsIdle() {
        val m = DictationStateMachine()
        assertEquals(DictationPhase.Idle, m.phase)
        assertNull(m.tokenOf(m.phase))
        assertFalse(m.isCurrent(0))
        assertFalse(m.isRecording(1))
    }

    @Test
    fun blockedStartStaysIdle() {
        val m = DictationStateMachine()
        assertEquals(TapOutcome.Blocked, m.onOrbTap(canStart = false))
        assertEquals(DictationPhase.Idle, m.phase)
    }

    @Test
    fun fullHappyPath() {
        val m = DictationStateMachine()
        val started = m.onOrbTap(canStart = true) as TapOutcome.Started
        val token = started.token
        assertTrue(m.isLoading(token))
        assertEquals(DictationPhase.Loading(token), m.phase)

        assertTrue(m.onRecordingStarted(token))
        assertEquals(DictationPhase.Recording(token), m.phase)
        assertTrue(m.isRecording(token))

        assertEquals(TapOutcome.Stop(token), m.onOrbTap(canStart = true))
        assertEquals(DictationPhase.Finishing(token), m.phase)
        assertTrue(m.isFinishing(token))

        assertTrue(m.onFinished(token))
        assertEquals(DictationPhase.Idle, m.phase)
    }

    @Test
    fun tapWhileLoadingIsIgnored() {
        val m = DictationStateMachine()
        val token = (m.onOrbTap(true) as TapOutcome.Started).token
        assertEquals(TapOutcome.Ignored, m.onOrbTap(true))
        assertEquals(DictationPhase.Loading(token), m.phase)
        assertFalse(m.onStopRequested(token))
        assertEquals(DictationPhase.Loading(token), m.phase)
    }

    @Test
    fun tapWhileFinishingIsIgnored() {
        val m = DictationStateMachine()
        val token = (m.onOrbTap(true) as TapOutcome.Started).token
        m.onRecordingStarted(token)
        m.onOrbTap(true)
        assertEquals(TapOutcome.Ignored, m.onOrbTap(true))
        assertEquals(DictationPhase.Finishing(token), m.phase)
        // Even though onOrbTap was ignored, the engine still finishes.
        assertTrue(m.onFinished(token))
        assertEquals(DictationPhase.Idle, m.phase)
    }

    @Test
    fun explicitStopFromRecordingAndDuplicateStop() {
        val m = DictationStateMachine()
        val token = (m.onOrbTap(true) as TapOutcome.Started).token
        assertFalse("cannot stop before recording starts", m.onStopRequested(token))
        assertTrue(m.onRecordingStarted(token))
        assertTrue(m.onStopRequested(token))
        assertEquals(DictationPhase.Finishing(token), m.phase)
        assertFalse(m.onStopRequested(token))
    }

    @Test
    fun staleCallbacksAreIgnoredAfterCompletion() {
        val m = DictationStateMachine()
        val first = (m.onOrbTap(true) as TapOutcome.Started).token
        m.onRecordingStarted(first)
        m.onOrbTap(true)
        m.onFinished(first)
        val second = (m.onOrbTap(true) as TapOutcome.Started).token
        assertTrue(second != first)

        assertFalse(m.onRecordingStarted(first))
        assertFalse(m.onStopRequested(first))
        assertFalse(m.onFinished(first))
        assertFalse(m.onFailed(first, "late"))
        assertEquals(DictationPhase.Loading(second), m.phase)

        assertFalse(m.onRecordingStarted(second + 99))
        assertTrue(m.onRecordingStarted(second))
        assertEquals(DictationPhase.Recording(second), m.phase)
    }

    @Test
    fun tokenCallbacksMustMatchCurrentPhase() {
        val m = DictationStateMachine()
        val token = (m.onOrbTap(true) as TapOutcome.Started).token
        assertFalse(m.onFinished(token + 5))
        assertFalse(m.onStopRequested(token))
        assertFalse(m.onFailed(token + 5, "x"))
        assertEquals(DictationPhase.Loading(token), m.phase)
    }

    @Test
    fun engineFinishingFromLoadingOrRecordingReturnsToIdle() {
        val m = DictationStateMachine()
        val t1 = (m.onOrbTap(true) as TapOutcome.Started).token
        assertTrue(m.onFinished(t1))
        assertEquals(DictationPhase.Idle, m.phase)

        val t2 = (m.onOrbTap(true) as TapOutcome.Started).token
        m.onRecordingStarted(t2)
        assertEquals(TapOutcome.Stop(t2), m.onOrbTap(true))
        assertTrue(m.onFinished(t2))
        assertEquals(DictationPhase.Idle, m.phase)
    }

    @Test
    fun failureEntersErrorAndRetryStartsAFreshToken() {
        val m = DictationStateMachine()
        val token = (m.onOrbTap(true) as TapOutcome.Started).token
        assertTrue(m.onFailed(token, "mic busy"))
        assertEquals(DictationPhase.Error(token, "mic busy"), m.phase)

        // Late events for the failed token cannot finish it or overwrite the error message...
        assertFalse(m.onFinished(token))
        assertFalse(m.onRecordingStarted(token))
        assertTrue(m.onFailed(token, "second"))
        assertEquals(DictationPhase.Error(token, "second"), m.phase)

        // ...but a new tap retries with a fresh token.
        val retry = m.onOrbTap(canStart = true) as TapOutcome.Started
        assertTrue(retry.token != token)
        assertEquals(DictationPhase.Loading(retry.token), m.phase)
    }

    @Test
    fun errorRetryBlockedWhenCannotStart() {
        val m = DictationStateMachine()
        val token = (m.onOrbTap(true) as TapOutcome.Started).token
        m.onFailed(token, "load failed")
        assertEquals(TapOutcome.Blocked, m.onOrbTap(canStart = false))
        assertEquals(DictationPhase.Error(token, "load failed"), m.phase)
        m.dismissError()
        assertEquals(DictationPhase.Idle, m.phase)
    }

    @Test
    fun failCurrentReturnsTokenOnlyWhenActive() {
        val m = DictationStateMachine()
        assertNull(m.failCurrent("nothing"))
        val token = (m.onOrbTap(true) as TapOutcome.Started).token
        assertEquals(token, m.failCurrent("permission revoked"))
        assertEquals(DictationPhase.Error(token, "permission revoked"), m.phase)
        // Already in error: failCurrent reports the current token again (updating the message).
        assertEquals(token, m.failCurrent("still bad"))
        assertEquals(DictationPhase.Error(token, "still bad"), m.phase)
    }

    @Test
    fun dismissErrorOnlyAffectsErrorPhase() {
        val m = DictationStateMachine()
        val token = (m.onOrbTap(true) as TapOutcome.Started).token
        m.dismissError()
        assertEquals(DictationPhase.Loading(token), m.phase)
        m.onFailed(token, "bad")
        m.dismissError()
        assertEquals(DictationPhase.Idle, m.phase)
    }

    @Test
    fun resetDropsAnything() {
        val m = DictationStateMachine()
        val token = (m.onOrbTap(true) as TapOutcome.Started).token
        m.onRecordingStarted(token)
        m.reset()
        assertEquals(DictationPhase.Idle, m.phase)
        assertFalse(m.onFinished(token))
    }

    @Test
    fun doubleTapDuringRecordingStopsOnlyOnce() {
        val m = DictationStateMachine()
        val token = (m.onOrbTap(true) as TapOutcome.Started).token
        m.onRecordingStarted(token)
        assertEquals(TapOutcome.Stop(token), m.onOrbTap(true))
        assertEquals(TapOutcome.Ignored, m.onOrbTap(true))
        assertEquals(DictationPhase.Finishing(token), m.phase)
    }

    @Test
    fun autoStopThreshold() {
        val token = 3L
        assertFalse(DictationStateMachine.shouldAutoStop(1_000, 1_000, 60))
        assertFalse(DictationStateMachine.shouldAutoStop(1_000, 60_999, 60))
        assertTrue(DictationStateMachine.shouldAutoStop(1_000, 61_000, 60))
        assertTrue(DictationStateMachine.shouldAutoStop(1_000, 200_000, 60))
        assertTrue(DictationStateMachine.shouldAutoStop(0, 30_000, 30))
        assertFalse(DictationStateMachine.shouldAutoStop(0, 1_000, 0))
        assertFalse(DictationStateMachine.shouldAutoStop(0, 1_000, -5))
    }
}
