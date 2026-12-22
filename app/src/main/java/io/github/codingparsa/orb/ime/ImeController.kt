package io.github.codingparsa.orb.ime

import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.SystemClock
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputConnection
import androidx.core.content.ContextCompat
import io.github.codingparsa.orb.AppGraph
import io.github.codingparsa.orb.MainActivity
import io.github.codingparsa.orb.data.InstallState
import io.github.codingparsa.orb.data.KeyboardVoiceMode
import io.github.codingparsa.orb.data.OrbKeyboardTheme
import io.github.codingparsa.orb.data.SettingsRules
import io.github.codingparsa.orb.engine.EngineCallbacks
import io.github.codingparsa.orb.engine.TranscriptAssembler
import io.github.codingparsa.orb.i18n.OrbStrings
import io.github.codingparsa.orb.keyboard.ClipboardAction
import io.github.codingparsa.orb.keyboard.KeySpec
import io.github.codingparsa.orb.keyboard.KeyboardController
import io.github.codingparsa.orb.keyboard.HelperHintRules
import io.github.codingparsa.orb.keyboard.KeyboardLayouts
import io.github.codingparsa.orb.keyboard.SwipePoint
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
@androidx.compose.runtime.Immutable
data class LanguageOption(val code: String, val short: String, val name: String, val nativeName: String = name)

enum class ErrorKind { ENGINE, MODEL, PERMISSION }

enum class CardAction { RETRY, OPEN_MODELS, GRANT_MIC }

sealed interface ImeCard {
    data object None : ImeCard
    data object NoModel : ImeCard
    data object MicrophonePermission : ImeCard
    data class Error(val message: String, val action: CardAction) : ImeCard
}

@androidx.compose.runtime.Immutable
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
    private var rawConnection: InputConnection? = null
    private var editorInfo: EditorInfo? = null
    private var attachedKeyboardConnection: InputConnection? = null
    private var attachedKeyboardInfo: EditorInfo? = null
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

    private fun strings(): OrbStrings =
        OrbStrings.forSetting(settings.settings.value.appLanguage, java.util.Locale.getDefault())

    private val _state = MutableStateFlow(ImeUiState())
    val state: StateFlow<ImeUiState> = _state.asStateFlow()

    /** Touch keyboard brain; typing can be combined with dictation (see [enqueueKeyboardAction]). */
    val keyboard: KeyboardController = KeyboardController(
        data = graph.keyboardData,
        emojiCatalog = graph.emojiCatalog,
        readSettings = { settings.settings.value },
        availableLanguages = { availableKeyboardLanguages() },
        onKeyboardLanguageSelected = { code ->
            val snapshot = settings.settings.value
            if (code == null) {
                settings.setKeyboardLanguage(null)
            } else if (snapshot.keyboardVoiceMode == KeyboardVoiceMode.SYNC && code in snapshot.pinnedLanguages) {
                // Default: typing language and dictation language are the same.
                settings.setKeyboardLanguage(null)
                settings.setActiveLanguage(code)
            } else {
                settings.setKeyboardLanguage(code)
            }
        },
        languageLabelFor = { code -> catalog.languagesByCode[code]?.nativeName ?: code },
        loadRecents = { graph.keyboardRecents.recents() },
        saveRecents = { graph.keyboardRecents.saveRecents(it) },
        loadPersonalLanguage = { dictId -> graph.keyboardRecents.personalLanguage(dictId) },
        onPersonalLanguageChanged = { dictId, model -> graph.keyboardRecents.savePersonalLanguage(dictId, model) },
    )

    private val pendingKeyboardActions = ArrayDeque<() -> Unit>()
    private var resumeAfterTyping = false

    /** Wired by the service to the keyboard view so Orb can buzz on taps. */
    var hapticFeedback: (() -> Unit)? = null

    /** Wired by the service to play the active theme's optional key sound. */
    var keySoundFeedback: ((OrbKeyboardTheme) -> Unit)? = null

    private data class LocalError(val message: String, val kind: ErrorKind)

    init {
        graph.keyboardRecents.ensureHelperFirstSeenAt(System.currentTimeMillis())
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

    fun onStartInput(connection: InputConnection?, info: EditorInfo?, restarting: Boolean) {
        rawConnection = connection
        editorInfo = info
        currentConnection = connection?.let { AndroidEditorConnection(it) }
        if (permissionCard && hasMicPermission()) permissionCard = false
        pendingKeyboardActions.clear()
        resumeAfterTyping = false
        when (machine.phase) {
            is DictationPhase.Loading -> cancelPendingLoading()
            is DictationPhase.Recording -> stopCurrent()
            else -> Unit
        }
        attachKeyboardEditor()
        keyboard.sync(active?.code)
        publish()
    }

    /** Some apps deliver the connection/EditorInfo only in onStartInputView; attach/refresh then. */
    fun onStartInputView(connection: InputConnection?, info: EditorInfo?) {
        adoptInputConnection(connection)
        if (info != null) editorInfo = info
        attachKeyboardEditor()
        keyboard.sync(active?.code)
    }

    private fun adoptInputConnection(connection: InputConnection?) {
        if (connection == null) return
        if (connection !== rawConnection) {
            rawConnection = connection
            currentConnection = AndroidEditorConnection(connection)
        } else if (currentConnection == null) {
            currentConnection = AndroidEditorConnection(connection)
        }
    }

    private fun attachKeyboardEditor() {
        val conn = rawConnection
        val info = editorInfo
        if (conn === attachedKeyboardConnection && info === attachedKeyboardInfo) return
        attachedKeyboardConnection = conn
        attachedKeyboardInfo = info
        keyboard.onEditorAttached(conn?.let { AndroidKeyboardEditor(it, info, appContext) })
    }

    fun onFinishInput() {
        currentConnection = null
        rawConnection = null
        editorInfo = null
        attachedKeyboardConnection = null
        attachedKeyboardInfo = null
        keyboard.onEditorDetached()
        pendingKeyboardActions.clear()
        resumeAfterTyping = false
        when (machine.phase) {
            is DictationPhase.Loading -> cancelPendingLoading()
            is DictationPhase.Recording -> stopCurrent()
            else -> Unit
        }
        publish()
    }

    fun onWindowShown(connection: InputConnection? = null) {
        adoptInputConnection(connection)
        attachKeyboardEditor()
        if (permissionCard && hasMicPermission()) permissionCard = false
        refreshAvailability()
        keyboard.sync(active?.code)
    }

    fun onWindowHidden() {
        if (arcExpanded) arcExpanded = false
        pendingKeyboardActions.clear()
        resumeAfterTyping = false
        graph.keyboardRecents.flushPersonalLanguages()
        when (machine.phase) {
            is DictationPhase.Loading -> cancelPendingLoading()
            is DictationPhase.Recording -> stopCurrent()
            else -> Unit
        }
        publish()
    }

    fun onDestroy() {
        graph.keyboardRecents.flushPersonalLanguages()
        machine.tokenOf(machine.phase)?.let { engine.cancel(it) }
        autoStopJob?.cancel()
        bannerJob?.cancel()
        if (editor != null && capturedConnection === currentConnection) {
            editor?.abandon()
        }
        editor = null
        capturedConnection = null
        currentConnection = null
        rawConnection = null
        keyboard.onEditorDetached()
        pendingKeyboardActions.clear()
        machine.reset()
        scope.cancel()
    }

    // ---- Touch keyboard actions (with simultaneous-typing support) ----

    /** Haptic + optional key-click feedback for touch keyboard actions. */
    fun onTypingFeedback() {
        val snapshot = settings.settings.value
        if (snapshot.hapticsEnabled) hapticFeedback?.invoke()
        if (snapshot.keyClickSound) keySoundFeedback?.invoke(snapshot.keyboardTheme)
    }

    fun onKey(key: KeySpec) = enqueueKeyboardAction { keyboard.onKey(key) }

    fun onCharInput(text: String) = enqueueKeyboardAction { keyboard.onCharInput(text) }

    fun onSuggestionSelected(word: String) = enqueueKeyboardAction { keyboard.onSuggestionSelected(word) }

    fun onCandidateSelected(index: Int) = enqueueKeyboardAction { keyboard.onCandidateSelected(index) }

    fun onSwipeDecoded(word: String?) = enqueueKeyboardAction { keyboard.onSwipeDecoded(word) }

    fun onEmojiSelected(emoji: String) = enqueueKeyboardAction { keyboard.onEmojiSelected(emoji) }

    fun onEmojiQueryChanged(query: String) = keyboard.onEmojiQueryChanged(query)

    fun onEmojiCategorySelected(categoryId: String) = keyboard.onEmojiCategorySelected(categoryId)

    fun onClipboardAction(action: ClipboardAction) = enqueueKeyboardAction { keyboard.onClipboardAction(action) }

    fun onMoveCursor(delta: Int) = enqueueKeyboardAction { keyboard.onMoveCursor(delta) }

    fun onKeyboardLanguageSelected(code: String) = keyboard.onLanguageSelected(code)

    fun onKeyboardLanguageCycle() = keyboard.onLanguageCycle()

    /** Voice language picked from the optional quick bubbles (Separate voice bubbles mode). */
    fun onVoiceLanguageQuickSelect(code: String) {
        if (pinned.none { it.code == code }) return
        val snapshot = settings.settings.value
        if (snapshot.keyboardVoiceMode == KeyboardVoiceMode.SEPARATE && snapshot.keyboardLanguage == null) {
            val currentTyping = keyboard.state.value.languageCode
            if (currentTyping != code) settings.setKeyboardLanguage(currentTyping)
        }
        if (snapshot.activeLanguage != code) {
            settings.setActiveLanguage(code)
            refreshAvailability()
            publish()
        }
    }

    fun onSpellFixApply() = enqueueKeyboardAction { keyboard.applySpellFix() }

    fun helperHintAllowed(nowMs: Long = System.currentTimeMillis()): Boolean =
        HelperHintRules.isWithinFirstWindow(graph.keyboardRecents.helperFirstSeenAt(), nowMs)

    fun quoteShownCount(): Int = graph.keyboardRecents.quoteShownCount()

    fun recordQuoteShown(): Int {
        val next = graph.keyboardRecents.quoteShownCount() + 1
        graph.keyboardRecents.setQuoteShownCount(next)
        return next
    }

    fun onSupportTap() {
        haptic()
        openApp(MainActivity.TAB_SUPPORT, requestMic = false)
    }

    /** Telegram-style bubble release: hold-release stops, short tap keeps hands-free dictation running. */
    fun onBubbleRelease(wasRecording: Boolean, heldMs: Long) {
        if (wasRecording) {
            if (machine.phase is DictationPhase.Recording) onOrbTap()
            return
        }
        if (heldMs >= 250L) {
            when (machine.phase) {
                is DictationPhase.Recording -> onOrbTap()
                else -> Unit
            }
        }
    }

    fun decodeSwipe(points: List<SwipePoint>, centers: Map<Char, SwipePoint>): List<String> =
        keyboard.decodeSwipe(points, centers)

    fun onKeyboardBack(): Boolean = keyboard.onBack()

    private fun enqueueKeyboardAction(action: () -> Unit) {
        when (machine.phase) {
            is DictationPhase.Recording -> {
                // Pause/finalize the current voice segment, insert the typed text, then resume
                // listening automatically so the user can mix speech and touch input.
                resumeAfterTyping = true
                pendingKeyboardActions.addLast(action)
                stopCurrent()
            }
            is DictationPhase.Loading -> {
                pendingKeyboardActions.addLast(action)
                cancelPendingLoading()
                runPendingKeyboardActions()
            }
            is DictationPhase.Finishing -> pendingKeyboardActions.addLast(action)
            else -> action()
        }
    }

    private fun runPendingKeyboardActions(): Boolean {
        if (pendingKeyboardActions.isEmpty()) return false
        val actions = pendingKeyboardActions.toList()
        pendingKeyboardActions.clear()
        for (action in actions) action()
        return true
    }

    private fun restartDictationAfterTyping() {
        val lang = active ?: return
        val packId = activePackId ?: return
        if (!hasMicPermission()) return
        if (!File(models.modelPath(packId)).isFile) return
        if (machine.phase !is DictationPhase.Idle) return
        when (val outcome = machine.onOrbTap(canStart = true)) {
            is TapOutcome.Started -> beginCapture(outcome.token, packId, lang)
            else -> publish()
        }
    }

    private fun availableKeyboardLanguages(): List<String> {
        val installed = models.installedPackIds.value
        val installedCodes = HashSet<String>()
        for (pack in catalog.packs) {
            if (pack.id in installed) {
                for (lang in pack.languages) {
                    if (lang.code in KeyboardLayouts.languages) installedCodes.add(lang.code)
                }
            }
        }
        // Only languages the user explicitly pinned appear in the globe cycle (max 5),
        // instead of every language bundled inside an installed multi-language pack.
        val pinnedCodes = settings.settings.value.pinnedLanguages
            .filter { it in installedCodes && it in KeyboardLayouts.languages }
            .distinct()
        return if (pinnedCodes.isEmpty()) listOf("en") else pinnedCodes
    }

    // ---- User actions (called by the keyboard UI) ----

    fun onOrbTap() {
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
            models.markDamaged(packId, strings()["The voice model file was missing, so it was removed. Download it again."])
            if (machine.phase is DictationPhase.Error) machine.dismissError()
            errorKind = null
            localError = LocalError(strings()["The voice model file is missing. Download it again to continue."], ErrorKind.MODEL)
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
                strings().f("The voice activity detector isn't ready yet. It downloads automatically with your first model.%s", detail),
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

    /** Toggles the language/Orb-settings fan (long-press the globe key; the old chip was removed). */
    fun onLanguageFanTap() {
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
                failDictation(token, ErrorKind.ENGINE, strings()["The voice engine sent an unreadable result."])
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
                FinishOutcome.INSERTED -> Unit // No "Inserted" pill; the typed text itself is the feedback.
                FinishOutcome.COPIED -> {
                    if (transcript.isNotBlank()) {
                        bannerText = if (copyToClipboard(transcript)) strings()["Copied"] else strings()["Clipboard unavailable"]
                    }
                }
                FinishOutcome.EMPTY -> Unit
            }
            if (transcript.isNotBlank() && outcome != FinishOutcome.EMPTY) {
                keyboard.learnFromText(transcript, active?.code)
            }
            machine.onFinished(token)
            cleanupSession()
            val shouldRestart = resumeAfterTyping
            resumeAfterTyping = false
            runPendingKeyboardActions()
            if (shouldRestart) restartDictationAfterTyping()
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
            catalog.languagesByCode[code]?.let { LanguageOption(code, it.short, it.name, it.nativeName) }
        }
        val activeCode = snapshot.activeLanguage?.takeIf { it in pinnedCodes } ?: pinnedCodes.firstOrNull()
        active = pinned.firstOrNull { it.code == activeCode }
        activePackId = active?.let { lang ->
            catalog.packs.firstOrNull { p -> p.id in installed && p.languages.any { it.code == lang.code } }?.id
        }
        if (active == null) permissionCard = false
        keyboard.sync(active?.code)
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
        // Any half-typed touch-keyboard word is committed before voice takes over composing.
        keyboard.commitPendingForDictation()
        ensureCaptureEditor()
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
        resumeAfterTyping = false
        runPendingKeyboardActions()
        publish()
    }

    private fun ensureCaptureEditor() {
        if (editor != null || capturedConnection != null) return
        if (currentConnection == null) rawConnection?.let { currentConnection = AndroidEditorConnection(it) }
        val conn = currentConnection ?: return
        capturedConnection = conn
        editor = OrbEditor(conn)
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
        ensureCaptureEditor()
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
