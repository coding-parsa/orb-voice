package io.github.codingparsa.orb.data

import android.content.Context
import io.github.codingparsa.orb.download.AndroidDownloadBackend
import io.github.codingparsa.orb.download.DownloadBackend
import io.github.codingparsa.orb.download.DownloadPhase
import io.github.codingparsa.orb.download.DownloadStatus
import java.io.File
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

sealed interface InstallState {
    @androidx.compose.runtime.Immutable
    data object NotInstalled : InstallState

    @androidx.compose.runtime.Immutable
    data class Downloading(val downloadedBytes: Long, val totalBytes: Long) : InstallState {
        val progress: Float?
            get() = if (totalBytes > 0) (downloadedBytes.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f) else null
    }

    @androidx.compose.runtime.Immutable
    data object Verifying : InstallState

    @androidx.compose.runtime.Immutable
    data object Installed : InstallState

    @androidx.compose.runtime.Immutable
    data class Failed(val reason: String) : InstallState
}

/**
 * Decides whether a download progress tick is worth publishing to the UI.
 * Polling DownloadManager can tick several times per second; coalescing tiny deltas keeps
 * Compose lists from recomposing for invisible progress changes.
 */
object DownloadProgressRules {
    private const val MIN_STEP_BYTES = 256L * 1024
    private const val PROGRESS_STEPS = 100L

    fun shouldEmit(previous: InstallState?, next: InstallState.Downloading): Boolean {
        if (previous !is InstallState.Downloading) return true
        if (previous.downloadedBytes == next.downloadedBytes && previous.totalBytes == next.totalBytes) return false
        if (previous.totalBytes != next.totalBytes) return true
        if (next.totalBytes <= 0L) return true
        if (next.downloadedBytes >= next.totalBytes) return true
        if (previous.downloadedBytes >= previous.totalBytes) return true
        val step = maxOf(MIN_STEP_BYTES, next.totalBytes / PROGRESS_STEPS)
        return kotlin.math.abs(next.downloadedBytes - previous.downloadedBytes) >= step
    }
}

/**
 * Owns model files, DownloadManager records and the install/verify pipeline.
 * All public methods are called on the main thread; state is exposed through StateFlows.
 */
class ModelManager(
    context: Context,
    private val catalog: Catalog,
    private val settings: SettingsStore,
    private val backend: DownloadBackend = AndroidDownloadBackend(context.applicationContext),
) {
    private val appContext = context.applicationContext
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val modelsDir = File(appContext.filesDir, "models")
    private val vadDir = File(appContext.filesDir, "vad")
    private val io = Dispatchers.IO

    private val _states = MutableStateFlow<Map<String, InstallState>>(emptyMap())
    val states: StateFlow<Map<String, InstallState>> = _states.asStateFlow()

    private val _vadState = MutableStateFlow<InstallState>(InstallState.NotInstalled)
    val vadState: StateFlow<InstallState> = _vadState.asStateFlow()

    private val _installedPackIds = MutableStateFlow<Set<String>>(emptySet())
    val installedPackIds: StateFlow<Set<String>> = _installedPackIds.asStateFlow()

    private val _storageBytes = MutableStateFlow(0L)
    val storageBytes: StateFlow<Long> = _storageBytes.asStateFlow()

    /** Set by AppGraph so removing a pack can release the engine's resident copy. */
    var onPackRemoved: ((String) -> Unit)? = null
    var onAllRemoved: (() -> Unit)? = null

    private val jobs = HashMap<String, Job>()

    @Volatile
    private var generation: Long = 0L

    init {
        modelsDir.mkdirs()
        vadDir.mkdirs()
        // Remove temp files left behind by an install interrupted mid-write.
        for (dir in listOf(modelsDir, vadDir)) {
            dir.listFiles()?.filter { it.name.startsWith(".") && it.name.endsWith(".tmp") }?.forEach { it.deleteQuietly() }
        }
        val storedInstalled = SettingsCodec.decodeList(prefs.getString(KEY_INSTALLED_PACKS, null)).toSet()
        val states = LinkedHashMap<String, InstallState>()
        val validInstalled = LinkedHashSet<String>()
        for (pack in catalog.packs) {
            val file = modelFile(pack.id)
            if (pack.id in storedInstalled && file.isFile && file.length() > 0L) {
                states[pack.id] = InstallState.Installed
                validInstalled.add(pack.id)
            } else {
                states[pack.id] = InstallState.NotInstalled
            }
        }
        _states.value = states
        _installedPackIds.value = validInstalled
        if (validInstalled != storedInstalled) persistInstalled(validInstalled)
        if (validInstalled.isNotEmpty() && settings.settings.value.pinnedLanguages.isEmpty()) {
            val ordered = catalog.packs.filter { it.id in validInstalled }
                .flatMap { pack -> pack.languages.map { it.code } }
                .distinct()
            settings.update { SettingsRules.ensureActive(it, ordered) }
        }

        val storedVad = prefs.getBoolean(KEY_INSTALLED_VAD, false)
        val vadOk = storedVad && vadFile().let { it.isFile && it.length() > 0L }
        _vadState.value = if (vadOk) InstallState.Installed else InstallState.NotInstalled
        if (vadOk != storedVad) prefs.edit().putBoolean(KEY_INSTALLED_VAD, vadOk).apply()

        updateStorage()
        settings.pruneToAvailable(availableLanguageCodes())
        // One-time repair for older installs: a downloaded pack (e.g. Persian) must have at
        // least its primary language pinned so the globe key can reach it.
        if (!prefs.getBoolean(KEY_PRIMARY_PIN_MIGRATED, false)) {
            if (validInstalled.isNotEmpty()) {
                val installedPacks = catalog.packs.filter { it.id in validInstalled }
                settings.update { current ->
                    PackPinRules.autoPinInstalledPrimaries(installedPacks, current, SettingsRules.MAX_PINNED)
                }
            }
            prefs.edit().putBoolean(KEY_PRIMARY_PIN_MIGRATED, true).apply()
        }

        // Reconcile downloads that were in flight when the process last died.
        val downloadRecords = prefs.all.filter { (key, value) ->
            key.startsWith(DL_PREFIX) && value is Long
        }
        for ((prefKey, value) in downloadRecords) {
            val id = value as Long
            val itemKey = prefKey.removePrefix(DL_PREFIX)
            when {
                itemKey == VAD_KEY -> {
                    if (_vadState.value is InstallState.Installed) {
                        clearDownloadRecord(prefKey, id)
                    } else {
                        _vadState.value = InstallState.Downloading(0L, catalog.vad.gzBytes)
                        launchJob(itemKey) { reconcileItem(itemKey, id) }
                    }
                }
                itemKey.startsWith(PACK_PREFIX) -> {
                    val packId = itemKey.removePrefix(PACK_PREFIX)
                    val pack = catalog.packsById[packId]
                    if (pack == null) {
                        clearDownloadRecord(prefKey, id)
                    } else if (_states.value[packId] is InstallState.Installed) {
                        clearDownloadRecord(prefKey, id)
                    } else {
                        setPackState(packId, InstallState.Downloading(0L, pack.gzBytes))
                        launchJob(itemKey) { reconcileItem(itemKey, id) }
                    }
                }
            }
        }
    }

    // ---- Public API (main thread) ----

    /** Starts downloading a pack (and the VAD helper if needed). No-op while already downloading/installed. */
    fun install(packId: String) {
        val pack = catalog.packsById[packId] ?: return
        ensureVad()
        when (_states.value[packId]) {
            is InstallState.Installed, is InstallState.Downloading, is InstallState.Verifying -> return
            else -> Unit
        }
        val itemKey = packKey(packId)
        if (jobs[itemKey]?.isActive == true) return
        startDownload(itemKey, pack.url, pack.file, "Orb model: ${pack.name}", pack.gzBytes)
    }

    /** Downloads a pack and pins [languageCode] once the model has passed verification. */
    fun installAndPin(packId: String, languageCode: String) = installAndPin(packId, listOf(languageCode))

    /**
     * Downloads a pack and pins all [languageCodes] selected by the user once verification passes.
     * If the pack is already installed, the selected languages are pinned immediately.
     */
    fun installAndPin(packId: String, languageCodes: List<String>) {
        val pack = catalog.packsById[packId] ?: return
        val packCodes = pack.languages.map { it.code }.toSet()
        val codes = languageCodes.filter { it in packCodes }.distinct().take(SettingsRules.MAX_PINNED)
        if (_states.value[packId] is InstallState.Installed) {
            ensureVad()
            if (codes.isNotEmpty()) {
                settings.update { current -> codes.fold(current) { acc, code -> SettingsRules.pin(acc, code) } }
            }
            return
        }
        if (codes.isEmpty()) {
            install(packId)
            return
        }
        prefs.edit().putString(pendingPinKey(packId), SettingsCodec.encodeList(codes)).apply()
        install(packId)
    }

    /** Ensures Silero VAD is present, downloading it if necessary. */
    fun ensureVad() {
        when (_vadState.value) {
            is InstallState.Installed, is InstallState.Downloading, is InstallState.Verifying -> return
            else -> Unit
        }
        if (jobs[VAD_KEY]?.isActive == true) return
        val v = catalog.vad
        startDownload(VAD_KEY, v.url, v.file, "Orb helper: Silero VAD", v.gzBytes)
    }

    /** Cancels an in-flight download; verification itself is not cancellable. */
    fun cancel(packId: String) {
        val current = _states.value[packId] ?: return
        if (current !is InstallState.Downloading) return
        val itemKey = packKey(packId)
        jobs.remove(itemKey)?.cancel()
        val id = prefs.getLong(DL_PREFIX + itemKey, -1L)
        clearDownloadPref(itemKey)
        prefs.edit().remove(pendingPinKey(packId)).apply()
        setPackState(packId, InstallState.NotInstalled)
        val fileName = catalog.packsById[packId]?.file
        scope.launch {
            withContext(io + NonCancellable) {
                if (id != -1L) backend.remove(id)
                if (fileName != null) backend.destinationFile(fileName)?.deleteQuietly()
            }
        }
    }

    /** Removes an installed pack (or clears a failed install). Pins are pruned automatically. */
    fun remove(packId: String) {
        val current = _states.value[packId] ?: return
        when (current) {
            is InstallState.Downloading -> {
                cancel(packId)
                return
            }
            is InstallState.Verifying -> return
            else -> Unit
        }
        val itemKey = packKey(packId)
        jobs.remove(itemKey)?.cancel()
        val id = prefs.getLong(DL_PREFIX + itemKey, -1L)
        clearDownloadPref(itemKey)
        prefs.edit().remove(pendingPinKey(packId)).apply()
        val file = modelFile(packId)
        scope.launch {
            withContext(io + NonCancellable) {
                if (id != -1L) backend.remove(id)
                file.deleteQuietly()
            }
            val installed = _installedPackIds.value - packId
            _installedPackIds.value = installed
            persistInstalled(installed)
            setPackState(packId, InstallState.NotInstalled)
            settings.pruneToAvailable(availableLanguageCodes())
            updateStorage()
            onPackRemoved?.invoke(packId)
        }
    }

    /** Removes every model, helper, pending pin and download record. */
    fun removeAll() {
        generation++
        val running = jobs.values.toList()
        jobs.clear()
        running.forEach { it.cancel() }
        val oldDownloads = prefs.all.filter { (key, value) -> key.startsWith(DL_PREFIX) && value is Long }
            .mapValues { it.value as Long }
        prefs.edit().clear().commit()
        _states.value = catalog.packs.associate { it.id to InstallState.NotInstalled }
        _vadState.value = InstallState.NotInstalled
        _installedPackIds.value = emptySet()
        settings.pruneToAvailable(emptySet())
        scope.launch {
            withContext(io + NonCancellable) {
                for (id in oldDownloads.values) backend.remove(id)
                modelsDir.listFiles()?.forEach { it.deleteQuietly() }
                vadDir.listFiles()?.forEach { it.deleteQuietly() }
            }
            updateStorage()
            onAllRemoved?.invoke()
        }
    }

    /** Called when the engine could not load an installed pack, so the UI offers a clean reinstall. */
    fun markDamaged(packId: String, reason: String) {
        val installed = _installedPackIds.value - packId
        _installedPackIds.value = installed
        persistInstalled(installed)
        prefs.edit().remove(pendingPinKey(packId)).apply()
        setPackState(packId, InstallState.Failed(reason))
        settings.pruneToAvailable(availableLanguageCodes())
        val file = modelFile(packId)
        scope.launch {
            withContext(io + NonCancellable) { file.deleteQuietly() }
            updateStorage()
            onPackRemoved?.invoke(packId)
        }
    }

    fun modelPath(packId: String): String = modelFile(packId).absolutePath
    fun vadPath(): String = vadFile().absolutePath
    fun modelFile(packId: String): File = File(modelsDir, "$packId.tzf")
    fun vadFile(): File = File(vadDir, catalog.vad.outputName)

    // ---- Download orchestration ----

    private data class Expected(val file: String, val gzBytes: Long, val gzSha256: String)

    private fun expectedFor(itemKey: String): Expected? = if (itemKey == VAD_KEY) {
        val v = catalog.vad
        Expected(v.file, v.gzBytes, v.gzSha256)
    } else {
        val pack = catalog.packsById[itemKey.removePrefix(PACK_PREFIX)] ?: return null
        Expected(pack.file, pack.gzBytes, pack.gzSha256)
    }

    private fun startDownload(itemKey: String, url: String, fileName: String, title: String, expectedTotal: Long) {
        val oldId = prefs.getLong(DL_PREFIX + itemKey, -1L)
        if (oldId != -1L) {
            clearDownloadPref(itemKey)
            scope.launch { withContext(io + NonCancellable) { backend.remove(oldId) } }
        }
        val destination = backend.destinationFile(fileName)
        if (destination != null) destination.deleteQuietly()
        setItemState(itemKey, InstallState.Downloading(0L, expectedTotal))
        val id = try {
            backend.enqueue(url, fileName, title)
        } catch (e: Exception) {
            setItemState(itemKey, InstallState.Failed("Could not start download: ${e.message ?: "storage unavailable"}"))
            return
        }
        prefs.edit().putLong(DL_PREFIX + itemKey, id).commit()
        launchJob(itemKey) { pollLoop(itemKey, id) }
    }

    private fun launchJob(itemKey: String, block: suspend () -> Unit) {
        val job = scope.launch {
            try {
                block()
            } catch (_: CancellationException) {
                // The caller already updated state.
            } finally {
                if (jobs[itemKey] === currentCoroutineContext()[Job]) jobs.remove(itemKey)
            }
        }
        jobs[itemKey] = job
    }

    private suspend fun reconcileItem(itemKey: String, id: Long) {
        val status = withContext(io) { backend.query(id) }
        when (status.phase) {
            DownloadPhase.PENDING, DownloadPhase.RUNNING, DownloadPhase.PAUSED -> {
                updateProgress(itemKey, status)
                pollLoop(itemKey, id)
            }
            DownloadPhase.SUCCESSFUL -> handleDownloaded(itemKey, id)
            DownloadPhase.FAILED -> failDownload(
                itemKey, id,
                DownloadMessages.forFailureReason(status.failureReason),
                removeBackend = true,
            )
            DownloadPhase.UNKNOWN -> {
                val expected = expectedFor(itemKey)
                val dest = expected?.let { backend.destinationFile(it.file) }
                if (expected != null && dest != null && dest.isFile && dest.length() == expected.gzBytes) {
                    // DownloadManager forgot the record, but the complete file is still on disk: recover it.
                    handleDownloaded(itemKey, id, removeBackend = false)
                } else {
                    if (dest != null) withContext(io + NonCancellable) { dest.deleteQuietly() }
                    failDownload(itemKey, id, "Download was interrupted. Tap Retry to download again.", removeBackend = true)
                }
            }
        }
    }

    private suspend fun pollLoop(itemKey: String, id: Long) {
        while (currentCoroutineContext().isActive) {
            delay(POLL_INTERVAL_MS)
            val status = withContext(io) { backend.query(id) }
            when (status.phase) {
                DownloadPhase.PENDING, DownloadPhase.RUNNING, DownloadPhase.PAUSED -> updateProgress(itemKey, status)
                DownloadPhase.SUCCESSFUL -> {
                    handleDownloaded(itemKey, id)
                    return
                }
                DownloadPhase.FAILED -> {
                    failDownload(itemKey, id, DownloadMessages.forFailureReason(status.failureReason), removeBackend = true)
                    return
                }
                DownloadPhase.UNKNOWN -> {
                    val expected = expectedFor(itemKey)
                    val dest = expected?.let { backend.destinationFile(it.file) }
                    if (expected != null && dest != null && dest.isFile && dest.length() == expected.gzBytes) {
                        handleDownloaded(itemKey, id, removeBackend = false)
                    } else {
                        if (dest != null) withContext(io + NonCancellable) { dest.deleteQuietly() }
                        failDownload(itemKey, id, "Download was interrupted. Tap Retry to download again.", removeBackend = true)
                    }
                    return
                }
            }
        }
    }

    private fun updateProgress(itemKey: String, status: DownloadStatus) {
        val expected = expectedFor(itemKey)?.gzBytes ?: 0L
        val total = if (status.totalBytes > 0L) status.totalBytes else expected
        val downloaded = if (total > 0L) status.downloadedBytes.coerceAtMost(total) else status.downloadedBytes
        val next = InstallState.Downloading(downloaded.coerceAtLeast(0L), total)
        val previous = if (itemKey == VAD_KEY) _vadState.value else _states.value[itemKey.removePrefix(PACK_PREFIX)]
        if (!DownloadProgressRules.shouldEmit(previous, next)) return
        setItemState(itemKey, next)
    }

    private suspend fun handleDownloaded(itemKey: String, id: Long, removeBackend: Boolean = true) {
        val gen = generation
        setItemState(itemKey, InstallState.Verifying)
        val expected = expectedFor(itemKey)
        if (expected == null) {
            failDownload(itemKey, id, "Unknown model file", removeBackend)
            return
        }
        val dest = backend.destinationFile(expected.file)
        if (dest == null) {
            failDownload(itemKey, id, "App storage is unavailable", removeBackend)
            return
        }
        val isVad = itemKey == VAD_KEY
        val output = if (isVad) vadFile() else modelFile(itemKey.removePrefix(PACK_PREFIX))
        val magic = if (isVad) null else ModelInstaller.TZF_MAGIC
        val maxBytes = if (isVad) ModelInstaller.MAX_HELPER_UNCOMPRESSED_BYTES else ModelInstaller.MAX_MODEL_UNCOMPRESSED_BYTES
        val result = withContext(io + NonCancellable) {
            ModelInstaller.install(
                gzFile = dest,
                expectedGzBytes = expected.gzBytes,
                expectedSha256 = expected.gzSha256,
                outputFile = output,
                tempDir = output.parentFile ?: modelsDir,
                magicPrefix = magic,
                maxUncompressedBytes = maxBytes,
            )
        }
        val stale = gen != generation || !currentCoroutineContext().isActive
        if (stale) {
            if (result is InstallResult.Installed) {
                withContext(io + NonCancellable) { result.file.deleteQuietly() }
            }
            return
        }
        when (result) {
            is InstallResult.Installed -> {
                withContext(io + NonCancellable) {
                    dest.deleteQuietly()
                    if (removeBackend) backend.remove(id)
                }
                clearDownloadPref(itemKey)
                if (isVad) {
                    prefs.edit().putBoolean(KEY_INSTALLED_VAD, true).commit()
                    _vadState.value = InstallState.Installed
                } else {
                    val packId = itemKey.removePrefix(PACK_PREFIX)
                    val installed = _installedPackIds.value + packId
                    _installedPackIds.value = installed
                    persistInstalled(installed)
                    setPackState(packId, InstallState.Installed)
                    val pendingCodes = SettingsCodec.decodeList(prefs.getString(pendingPinKey(packId), null))
                    if (pendingCodes.isNotEmpty()) {
                        prefs.edit().remove(pendingPinKey(packId)).apply()
                        settings.update { current ->
                            pendingCodes.fold(current) { acc, code -> SettingsRules.pin(acc, code) }
                        }
                    } else {
                        // Downloading the first pack straight from Models makes it active right away.
                        val packCodes = catalog.packsById[packId]?.languages?.map { it.code }.orEmpty()
                        settings.update { SettingsRules.ensureActive(it, packCodes) }
                    }
                }
                updateStorage()
            }
            is InstallResult.Failed -> {
                withContext(io + NonCancellable) {
                    dest.deleteQuietly()
                    if (removeBackend) backend.remove(id)
                }
                clearDownloadPref(itemKey)
                setItemState(itemKey, InstallState.Failed(result.reason))
            }
        }
    }

    private suspend fun failDownload(itemKey: String, id: Long, reason: String, removeBackend: Boolean) {
        clearDownloadPref(itemKey)
        withContext(io + NonCancellable) {
            expectedFor(itemKey)?.let { backend.destinationFile(it.file)?.deleteQuietly() }
            if (removeBackend) backend.remove(id)
        }
        setItemState(itemKey, InstallState.Failed(reason))
    }

    // ---- State helpers ----

    private fun setItemState(itemKey: String, state: InstallState) {
        if (itemKey == VAD_KEY) {
            if (_vadState.value != state) _vadState.value = state
        } else {
            setPackState(itemKey.removePrefix(PACK_PREFIX), state)
        }
    }

    private fun setPackState(packId: String, state: InstallState) {
        if (_states.value[packId] == state) return
        _states.value = _states.value + (packId to state)
    }

    private fun availableLanguageCodes(): Set<String> {
        val installed = _installedPackIds.value
        val codes = HashSet<String>()
        for (pack in catalog.packs) {
            if (pack.id in installed) {
                for (l in pack.languages) codes.add(l.code)
            }
        }
        return codes
    }

    private fun persistInstalled(installed: Set<String>) {
        prefs.edit().putString(KEY_INSTALLED_PACKS, SettingsCodec.encodeList(installed.toList())).commit()
    }

    private fun updateStorage() {
        var total = 0L
        for (id in _installedPackIds.value) {
            val f = modelFile(id)
            if (f.isFile) total += f.length()
        }
        val vf = vadFile()
        if (vf.isFile) total += vf.length()
        _storageBytes.value = total
    }

    private fun clearDownloadPref(itemKey: String) {
        prefs.edit().remove(DL_PREFIX + itemKey).apply()
    }

    private fun clearDownloadRecord(prefKey: String, id: Long) {
        prefs.edit().remove(prefKey).apply()
        scope.launch { withContext(io + NonCancellable) { backend.remove(id) } }
    }

    private fun packKey(packId: String): String = PACK_PREFIX + packId

    private fun pendingPinKey(packId: String): String = "pending_pin:$packId"

    private companion object {
        const val PREFS_NAME = "orb_models"
        const val KEY_INSTALLED_PACKS = "installed_packs"
        const val KEY_INSTALLED_VAD = "installed_vad"
        const val KEY_PRIMARY_PIN_MIGRATED = "installed_primary_pin_v1"
        const val DL_PREFIX = "dl:"
        const val PACK_PREFIX = "pack:"
        const val VAD_KEY = "vad"
        const val POLL_INTERVAL_MS = 500L
    }
}
