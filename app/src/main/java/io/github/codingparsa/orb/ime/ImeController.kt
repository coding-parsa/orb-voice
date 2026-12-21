package io.github.codingparsa.orb.ime

import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.SystemClock
import android.util.Log
import android.view.inputmethod.InputConnection
import androidx.core.content.ContextCompat
import io.github.codingparsa.orb.AppGraph
import io.github.codingparsa.orb.MainActivity
import io.github.codingparsa.orb.data.InstallState
import io.github.codingparsa.orb.data.SettingsRules
import io.github.codingparsa.orb.engine.EngineCallbacks
import io.github.codingparsa.orb.engine.TranscriptAssembler
import java.io.File
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import org.json.JSONException

/** A pinned language as the keyboard shows it. */
data class LanguageOption(val code: String, val short: String, val name: String)

enum class ErrorKind { ENGINE, MODEL, PERMISSION }

enum class CardAction { RETRY, OPEN_MODELS, GRANT_MIC }

sealed interface ImeCard {
    data object None : ImeCard
    data object NoModel : ImeCard
    data object MicrophonePermission : ImeCard
    data class Error(val message: String, val action: CardAction) : ImeCard
}

data class ImeUiState(
    val phase: DictationPhase = DictationPhase.Idle,
    val active: LanguageOption? = null,
    val pinned: List<LanguageOption> = emptyList(),
    val arcExpanded: Boolean = false,
    val transcript: String = "",
    val level: Float = 0f,
    val card: ImeCard = ImeCard.None,
    val banner: String? = null,
)

/**
 * Orchestrates the Orb keyboard: captures the focused editor, asks [EngineController] to listen,
 * feeds transcripts to [OrbEditor], and publishes [ImeUiState] for Compose. All public methods run
 * on the main thread.
 */
class ImeController(context: Context, private val graph: AppGraph) {
    private val appContext = context.applicationContext
    private val catalog = graph.catalog
    private val settings = graph.settings
    private val models = graph.models
    private val engine = graph.engine
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private val machine = DictationStateMachine()
    private val assembler = TranscriptAssembler()

    private var currentConnection: EditorConnection? = null
    private var capturedConnection: EditorConnection? = null
    private var editor: OrbEditor? = null
    private var liveTranscript: String = ""
    private var level: Float = 0f
    private var recordingStartedAt: Long = 0L
    private var arcExpanded: Boolean = false
    private var permissionCard: Boolean = false
    private var localError: LocalError? = null
    private var errorKind: ErrorKind? = null
    private var banner: String? = null

    private var autoStopJob: Job? = null
    private var bannerJob: Job? = null

    private var pinned: List<LanguageOption> = emptyList()
    private var active: LanguageOption? = null
    private var activePackId: String? = null

    private val _state = MutableStateFlow(ImeUiState())
    val state: StateFlow<ImeUiState> = _state.asStateFlow()

    /** Wired by the service to the keyboard view so Orb can buzz on taps. */
    var hapticFeedback: (() -> Unit)? = null

    private data class LocalError(val message: String, val kind: ErrorKind)

    init {
        refreshAvailability()
        scope.launch {
            combine(settings.settings, models.installedPackIds) { _, _ -> Unit }
                .collect { refreshAvailability() }
        }
        scope.launch {
            models.vadState.collect { st ->
                if (st is InstallState.Installed && localError != null) {
                    localError = null
                    publish()
                }
            }
        }
    }

    // ---- Input lifecycle (called by OrbImeService) ----

    fun onStartInput(connection: InputConnection?, restarting: Boolean) {
        diag("onStartInput restarting=$restarting conn=${connection != null}")
        currentConnection = connection?.let { AndroidEditorConnection(it) }
        if (permissionCard && hasMicPermission()) permissionCard = false
        when (machine.phase) {
            is DictationPhase.Loading -> cancelPendingLoading()
            is DictationPhase.Recording -> stopCurrent()
            else -> Unit
        }
        publish()
    }

    fun onFinishInput() {
        currentConnection = null
        when (machine.phase) {
            is DictationPhase.Loading -> cancelPendingLoading()
            is DictationPhase.Recording -> stopCurrent()
            else -> Unit
        }
        publish()
    }

    fun onWindowShown() {
        if (permissionCard && hasMicPermission()) permissionCard = false
        refreshAvailability()
    }

    fun onWindowHidden() {
        if (arcExpanded) arcExpanded = false
        when (machine.phase) {
            is DictationPhase.Loading -> cancelPendingLoading()
            is DictationPhase.Recording -> stopCurrent()
            else -> Unit
        }
        publish()
    }

    fun onDestroy() {
        machine.tokenOf(machine.phase)?.let { engine.cancel(it) }
        autoStopJob?.cancel()
        bannerJob?.cancel()
        if (editor != null && capturedConnection === currentConnection) {
            editor?.abandon()
        }
        editor = null
        capturedConnection = null
        currentConnection = null
        machine.reset()
        scope.cancel()
    }

    // ---- User actions (called by the keyboard UI) ----

    fun onOrbTap() {
        diag("onOrbTap phase=${machine.phase} arc=$arcExpanded active=${active?.code} pack=$activePackId mic=${hasMicPermission()}")
        when (machine.phase) {
            is DictationPhase.Loading, is DictationPhase.Finishing -> return
            is DictationPhase.Recording -> {
                haptic()
                stopCurrent()
                return
            }
            else -> Unit
        }

        val lang = active
        val packId = activePackId
        if (lang == null || packId == null) {
            // The orb is disabled without a model; keep the current card as-is.
            publish()
            return
        }

        if (!hasMicPermission()) {
            haptic()
            permissionCard = true
            localError = null
            if (machine.phase is DictationPhase.Error) machine.dismissError()
            errorKind = null
            publish()
            return
        }

        if (!File(models.modelPath(packId)).isFile) {
            haptic()
            models.markDamaged(packId, "The voice model file was missing, so it was removed. Download it again.")
            if (machine.phase is DictationPhase.Error) machine.dismissError()
            errorKind = null
            localError = LocalError("The voice model file is missing. Download it again to continue.", ErrorKind.MODEL)
            publish()
            return
        }

        val vadState = models.vadState.value
        val vadReady = vadState is InstallState.Installed && File(models.vadPath()).isFile
        if (!vadReady) {
            haptic()
            models.ensureVad()
            if (machine.phase is DictationPhase.Error) machine.dismissError()
            errorKind = null
            val detail = (vadState as? InstallState.Failed)?.let { " (${it.reason})" }.orEmpty()
            localError = LocalError(
                "The voice activity detector isn't ready yet. It downloads automatically with your first model.$detail",
                ErrorKind.ENGINE,
            )
            publish()
            return
        }

        haptic()
        permissionCard = false
        localError = null
        errorKind = null
        when (val outcome = machine.onOrbTap(canStart = true)) {
            is TapOutcome.Started -> beginCapture(outcome.token, packId, lang)
            else -> publish()
        }
    }

    fun onCardAction() {
        val phase = machine.phase
        val kind: ErrorKind?
        val isError: Boolean
        when {
            phase is DictationPhase.Error -> {
                kind = errorKind
                isError = true
            }
            localError != null -> {
                kind = localError?.kind
                isError = true
            }
            else -> {
                kind = null
                isError = false
            }
        }
        if (isError) {
            haptic()
            when (actionFor(kind)) {
                CardAction.OPEN_MODELS -> openApp(MainActivity.TAB_MODELS, requestMic = false)
                CardAction.GRANT_MIC -> openApp(MainActivity.TAB_HOME, requestMic = true)
                CardAction.RETRY -> {
                    if (phase is DictationPhase.Error) {
                        machine.dismissError()
                        errorKind = null
                        publish()
                    }
                    // For a local error, onOrbTap re-evaluates everything; it only clears the error on success.
                    onOrbTap()
                }
            }
            return
        }
        when (_state.value.card) {
            ImeCard.NoModel -> {
                haptic()
                openApp(MainActivity.TAB_MODELS, requestMic = false)
            }
            ImeCard.MicrophonePermission -> {
                haptic()
                openApp(MainActivity.TAB_HOME, requestMic = true)
            }
            else -> Unit
        }
    }

    fun onChipTap() {
        diag("onChipTap phase=${machine.phase} pinned=${pinned.size} arcBefore=$arcExpanded")
        when (machine.phase) {
            is DictationPhase.Loading, is DictationPhase.Recording, is DictationPhase.Finishing -> return
            else -> Unit
        }
        if (pinned.isEmpty()) return
        haptic()
        arcExpanded = !arcExpanded
        publish()
    }

    fun onLanguageSelected(code: String) {
        if (!arcExpanded) return
        haptic()
        arcExpanded = false
        if (pinned.none { it.code == code }) {
            publish()
            return
        }
        settings.setActiveLanguage(code)
        refreshAvailability()
        publish()
    }

    fun onSettingsTap() {
        if (!arcExpanded) return
        haptic()
        arcExpanded = false
        publish()
        openApp(MainActivity.TAB_SETTINGS, requestMic = false)
    }

    /** Collapses the language arc. Returns true if it was open (so Back can be consumed). */
    fun collapseArc(): Boolean {
        diag("collapseArc arcBefore=$arcExpanded")
        if (!arcExpanded) return false
        arcExpanded = false
        publish()
        return true
    }

    // ---- Engine callbacks (delivered on the main thread) ----

    private val engineCallbacks = object : EngineCallbacks {
        override fun onCaptureStarted(token: Long) {
            if (!machine.onRecordingStarted(token)) return
            recordingStartedAt = SystemClock.elapsedRealtime()
            permissionCard = false
            localError = null
            publish()
            startAutoStop(token)
        }

        override fun onEvents(token: Long, json: String) {
            if (!isLive(token)) return
            val changed = try {
                assembler.apply(json)
            } catch (_: JSONException) {
                failDictation(token, ErrorKind.ENGINE, "The voice engine sent an unreadable result.")
                return
            }
            if (!changed) return
            liveTranscript = assembler.displayText
            updateEditor()
            publish()
        }

        override fun onLevel(token: Long, level: Float) {
            if (!machine.isRecording(token)) return
            val clamped = level.coerceIn(0f, 1f)
            if (kotlin.math.abs(clamped - this@ImeController.level) < 0.01f) return
            this@ImeController.level = clamped
            publish()
        }

        override fun onFinished(token: Long) {
            if (!isLive(token)) return
            autoStopJob?.cancel()
            val transcript = assembler.finalText
            val ed = editor
            val connectionIsCurrent = capturedConnection != null && capturedConnection === currentConnection
            val outcome = when {
                ed != null -> ed.finish(transcript, connectionIsCurrent)
                transcript.isBlank() -> FinishOutcome.EMPTY
                else -> FinishOutcome.COPIED
            }
            var bannerText: String? = null
            when (outcome) {
                FinishOutcome.INSERTED -> bannerText = "Inserted"
                FinishOutcome.COPIED -> {
                    if (transcript.isNotBlank()) {
                        bannerText = if (copyToClipboard(transcript)) "Copied" else "Clipboard unavailable"
                    }
                }
                FinishOutcome.EMPTY -> Unit
            }
            machine.onFinished(token)
            cleanupSession()
            if (bannerText != null) showBanner(bannerText)
            publish()
        }

        override fun onError(token: Long, message: String, modelLoadFailure: Boolean, packId: String?) {
            if (!isLive(token)) return
            val kind = when {
                modelLoadFailure -> ErrorKind.MODEL
                !hasMicPermission() -> ErrorKind.PERMISSION
                else -> ErrorKind.ENGINE
            }
            failDictation(token, kind, message, if (modelLoadFailure) packId else null)
        }
    }

    // ---- Internals ----

    private fun refreshAvailability() {
        val installed = models.installedPackIds.value
        val available = HashSet<String>()
        for (pack in catalog.packs) {
            if (pack.id in installed) {
                for (l in pack.languages) available.add(l.code)
            }
        }
        val snapshot = settings.settings.value
        val pinnedCodes = snapshot.pinnedLanguages
            .filter { it in available }
            .distinct()
            .take(SettingsRules.MAX_PINNED)
        pinned = pinnedCodes.mapNotNull { code ->
            catalog.languagesByCode[code]?.let { LanguageOption(code, it.short, it.name) }
        }
        val activeCode = snapshot.activeLanguage?.takeIf { it in pinnedCodes } ?: pinnedCodes.firstOrNull()
        active = pinned.firstOrNull { it.code == activeCode }
        activePackId = active?.let { lang ->
            catalog.packs.firstOrNull { p -> p.id in installed && p.languages.any { it.code == lang.code } }?.id
        }
        if (active == null) permissionCard = false
        publish()
    }

    private fun publish() {
        val phase = machine.phase
        val card: ImeCard = when {
            phase is DictationPhase.Error -> ImeCard.Error(phase.message, actionFor(errorKind))
            localError != null -> ImeCard.Error(localError!!.message, actionFor(localError?.kind))
            permissionCard -> ImeCard.MicrophonePermission
            active == null || activePackId == null -> ImeCard.NoModel
            else -> ImeCard.None
        }
        val canOpenArc = (phase is DictationPhase.Idle || phase is DictationPhase.Error) && pinned.isNotEmpty()
        diag("publish phase=$phase arc=${arcExpanded && canOpenArc} active=${active?.code} card=${card::class.simpleName} transcript=${liveTranscript.length}")
        _state.value = ImeUiState(
            phase = phase,
            active = active,
            pinned = pinned,
            arcExpanded = arcExpanded && canOpenArc,
            transcript = liveTranscript,
            level = level,
            card = card,
            banner = banner,
        )
    }

    private fun actionFor(kind: ErrorKind?): CardAction = when {
        kind == ErrorKind.MODEL -> CardAction.OPEN_MODELS
        active == null || activePackId == null -> CardAction.OPEN_MODELS
        kind == ErrorKind.PERMISSION || !hasMicPermission() -> CardAction.GRANT_MIC
        else -> CardAction.RETRY
    }

    private fun beginCapture(token: Long, packId: String, lang: LanguageOption) {
        assembler.reset()
        liveTranscript = ""
        level = 0f
        recordingStartedAt = 0L
        bannerJob?.cancel()
        banner = null
        arcExpanded = false
        val conn = currentConnection
        capturedConnection = conn
        editor = conn?.let { OrbEditor(it) }
        publish()
        engine.startCapture(
            token = token,
            packId = packId,
            asrPath = models.modelPath(packId),
            vadPath = models.vadPath(),
            languageCode = lang.code,
            callbacks = engineCallbacks,
        )
    }

    private fun stopCurrent() {
        val phase = machine.phase
        if (phase !is DictationPhase.Recording) return
        if (!machine.onStopRequested(phase.token)) return
        autoStopJob?.cancel()
        level = 0f
        engine.stopCapture(phase.token)
        publish()
    }

    private fun cancelPendingLoading() {
        val phase = machine.phase
        if (phase !is DictationPhase.Loading) return
        engine.cancel(phase.token)
        machine.onFinished(phase.token)
        editor?.abandon()
        editor = null
        capturedConnection = null
        assembler.reset()
        liveTranscript = ""
        level = 0f
        publish()
    }

    private fun failDictation(token: Long, kind: ErrorKind, message: String, damagePackId: String? = null) {
        if (!isLive(token)) return
        autoStopJob?.cancel()
        machine.onFailed(token, message)
        errorKind = kind
        editor?.abandon()
        editor = null
        capturedConnection = null
        assembler.reset()
        liveTranscript = ""
        level = 0f
        recordingStartedAt = 0L
        if (kind == ErrorKind.MODEL && damagePackId != null) {
            models.markDamaged(damagePackId, message)
        }
        publish()
    }

    private fun cleanupSession() {
        autoStopJob?.cancel()
        editor = null
        capturedConnection = null
        assembler.reset()
        liveTranscript = ""
        level = 0f
        recordingStartedAt = 0L
    }

    private fun isLive(token: Long): Boolean =
        machine.isCurrent(token) && machine.phase !is DictationPhase.Error

    private fun updateEditor() {
        val ed = editor ?: return
        if (capturedConnection == null || capturedConnection !== currentConnection) return
        ed.update(assembler.displayText)
    }

    private fun startAutoStop(token: Long) {
        autoStopJob?.cancel()
        autoStopJob = scope.launch {
            while (true) {
                delay(200L)
                if (!machine.isRecording(token)) return@launch
                val limit = settings.settings.value.maxRecordingSeconds
                if (DictationStateMachine.shouldAutoStop(recordingStartedAt, SystemClock.elapsedRealtime(), limit)) {
                    stopCurrent()
                    return@launch
                }
            }
        }
    }

    private fun showBanner(text: String) {
        banner = text
        bannerJob?.cancel()
        bannerJob = scope.launch {
            delay(BANNER_DURATION_MS)
            if (banner == text) {
                banner = null
                publish()
            }
        }
    }

    private fun copyToClipboard(text: String): Boolean = try {
        val manager = appContext.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        if (manager == null) {
            false
        } else {
            manager.setPrimaryClip(ClipData.newPlainText("Orb transcript", text))
            true
        }
    } catch (_: Throwable) {
        false
    }

    private fun openApp(tab: String, requestMic: Boolean) {
        try {
            val intent = MainActivity.intent(appContext, tab, requestMic)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            appContext.startActivity(intent)
        } catch (_: Throwable) {
            // If the activity cannot be launched, leave the keyboard as it is.
        }
    }

    private fun hasMicPermission(): Boolean =
        ContextCompat.checkSelfPermission(appContext, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED

    private fun haptic() {
        if (settings.settings.value.hapticsEnabled) hapticFeedback?.invoke()
    }

    private fun diag(message: String) {
        Log.i("OrbImeDiag", message)
    }

    private companion object {
        const val BANNER_DURATION_MS = 1800L
    }
}

/** Wraps a live [InputConnection]; every call is guarded so a dead remote editor cannot crash the IME. */
private class AndroidEditorConnection(private val connection: InputConnection) : EditorConnection {
    override fun textBeforeCursor(maxChars: Int): String? =
        try {
            connection.getTextBeforeCursor(maxChars, 0)?.toString()
        } catch (_: Throwable) {
            null
        }

    override fun textAfterCursor(maxChars: Int): String? =
        try {
            connection.getTextAfterCursor(maxChars, 0)?.toString()
        } catch (_: Throwable) {
            null
        }

    override fun setComposingText(text: String): Boolean =
        try {
            connection.setComposingText(text, 1)
        } catch (_: Throwable) {
            false
        }

    override fun commitText(text: String): Boolean =
        try {
            connection.commitText(text, 1)
        } catch (_: Throwable) {
            false
        }

    override fun finishComposingText(): Boolean =
        try {
            connection.finishComposingText()
        } catch (_: Throwable) {
            false
        }
}
