package io.github.codingparsa.orb.ime

import android.annotation.SuppressLint
import android.graphics.Color
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.SoundPool
import android.graphics.drawable.ColorDrawable
import android.view.HapticFeedbackConstants
import android.view.KeyEvent
import android.view.View
import android.inputmethodservice.InputMethodService
import android.view.inputmethod.EditorInfo
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.lifecycle.setViewTreeViewModelStoreOwner
import androidx.savedstate.SavedStateRegistry
import androidx.savedstate.SavedStateRegistryController
import androidx.savedstate.SavedStateRegistryOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import io.github.codingparsa.orb.OrbApp
import io.github.codingparsa.orb.data.OrbKeyboardTheme
import io.github.codingparsa.orb.i18n.LocalOrbStrings
import io.github.codingparsa.orb.i18n.OrbStrings
import io.github.codingparsa.orb.ui.ime.KeyboardThemeSpecs
import io.github.codingparsa.orb.ui.ime.OrbKeyboardScreen
import io.github.codingparsa.orb.ui.theme.OrbTheme

/**
 * Orb Voice input method: renders the Compose keyboard and forwards input lifecycle events to
 * [ImeController]. No text is committed unless the user explicitly dictates with the orb.
 */
class OrbImeService : InputMethodService() {
    private val viewOwner = OrbImeViewOwner()
    private lateinit var controller: ImeController
    private var keyboardView: View? = null
    private var themeSoundPool: SoundPool? = null
    private val themeSoundIds = HashMap<OrbKeyboardTheme, Int>()

    override fun onCreate() {
        super.onCreate()
        val graph = (application as OrbApp).graph
        controller = ImeController(this, graph)
        controller.hapticFeedback = {
            keyboardView?.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
        }
        val soundPool = SoundPool.Builder()
            .setMaxStreams(4)
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build(),
            )
            .build()
        for (theme in OrbKeyboardTheme.entries) {
            themeSoundIds[theme] = soundPool.load(this, KeyboardThemeSpecs.soundRes(theme), 1)
        }
        themeSoundPool = soundPool
        controller.keySoundFeedback = { theme ->
            val audioManager = getSystemService(AudioManager::class.java)
            if (audioManager == null || audioManager.ringerMode == AudioManager.RINGER_MODE_NORMAL) {
                val id = themeSoundIds[theme] ?: themeSoundIds[OrbKeyboardTheme.ORB]
                if (id != null && id != 0) themeSoundPool?.play(id, 0.62f, 0.62f, 1, 0, 1f)
            }
        }
        viewOwner.create()
        window?.window?.let { w ->
            w.setDimAmount(0f)
            w.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
            // Compose resolves its window recomposer from the window's content root and
            // requires the ViewTree owners there, not only on the ComposeView itself.
            // On older releases InputMethodService's decor is not owned by an Activity.
            w.decorView.setViewTreeLifecycleOwner(viewOwner)
            w.decorView.setViewTreeViewModelStoreOwner(viewOwner)
            w.decorView.setViewTreeSavedStateRegistryOwner(viewOwner)
        }
    }

    override fun onCreateInputView(): View {
        val view = ComposeView(this).apply {
            setViewTreeLifecycleOwner(viewOwner)
            setViewTreeViewModelStoreOwner(viewOwner)
            setViewTreeSavedStateRegistryOwner(viewOwner)
            setContent {
                val graph = (application as OrbApp).graph
                val state by controller.state.collectAsState()
                val keyboardState by controller.keyboard.state.collectAsState()
                val settings by graph.settings.settings.collectAsState()
                val configuration = LocalConfiguration.current
                val deviceLocale = configuration.locales[0]
                val strings = remember(settings.appLanguage, deviceLocale) {
                    OrbStrings.forSetting(settings.appLanguage, deviceLocale)
                }
                OrbTheme(settings.theme, settings.appPalette) {
                    CompositionLocalProvider(
                        LocalOrbStrings provides strings,
                        // Keys and the voice bubble keep physical left-to-right positions even
                        // when the UI copy is Persian/Arabic.
                        LocalLayoutDirection provides LayoutDirection.Ltr,
                    ) {
                        OrbKeyboardScreen(
                            controller = controller,
                            emojiCatalog = graph.emojiCatalog,
                            quoteCatalog = graph.quoteCatalog,
                            voiceHintCatalog = graph.voiceHintCatalog,
                            state = state,
                            keyboardState = keyboardState,
                            settings = settings,
                        )
                    }
                }
            }
        }
        keyboardView = view
        return view
    }

    override fun onStartInput(attribute: EditorInfo?, restarting: Boolean) {
        super.onStartInput(attribute, restarting)
        controller.onStartInput(currentInputConnection, attribute, restarting)
    }

    override fun onFinishInput() {
        controller.onFinishInput()
        super.onFinishInput()
    }

    override fun onStartInputView(info: EditorInfo?, restarting: Boolean) {
        super.onStartInputView(info, restarting)
        viewOwner.resume()
        controller.onStartInputView(currentInputConnection, info)
        controller.onWindowShown(currentInputConnection)
    }

    override fun onFinishInputView(finishingInput: Boolean) {
        viewOwner.pause()
        controller.onFinishInput()
        super.onFinishInputView(finishingInput)
    }

    override fun onWindowShown() {
        super.onWindowShown()
        controller.onWindowShown(currentInputConnection)
    }

    override fun onWindowHidden() {
        controller.onWindowHidden()
        super.onWindowHidden()
    }

    override fun onKeyDown(keyCode: Int, event: KeyEvent?): Boolean {
        if (keyCode == KeyEvent.KEYCODE_BACK) {
            if (controller.collapseArc()) return true
            if (controller.onKeyboardBack()) return true
        }
        return super.onKeyDown(keyCode, event)
    }

    override fun onEvaluateFullscreenMode(): Boolean = false

    override fun onDestroy() {
        controller.onDestroy()
        keyboardView = null
        themeSoundPool?.release()
        themeSoundPool = null
        themeSoundIds.clear()
        viewOwner.destroy()
        super.onDestroy()
    }
}

/** Minimal owners Compose needs outside an Activity, scoped to the IME service. */
@SuppressLint("VisibleForTests")
private class OrbImeViewOwner : LifecycleOwner, ViewModelStoreOwner, SavedStateRegistryOwner {
    private val lifecycleRegistry = LifecycleRegistry.createUnsafe(this)
    private val store = ViewModelStore()
    private val savedStateController = SavedStateRegistryController.create(this)

    override val lifecycle: Lifecycle get() = lifecycleRegistry
    override val viewModelStore: ViewModelStore get() = store
    override val savedStateRegistry: SavedStateRegistry get() = savedStateController.savedStateRegistry

    fun create() {
        savedStateController.performRestore(null)
        lifecycleRegistry.currentState = Lifecycle.State.CREATED
    }

    fun resume() {
        if (lifecycleRegistry.currentState != Lifecycle.State.DESTROYED) {
            lifecycleRegistry.currentState = Lifecycle.State.RESUMED
        }
    }

    fun pause() {
        if (lifecycleRegistry.currentState == Lifecycle.State.RESUMED) {
            lifecycleRegistry.currentState = Lifecycle.State.STARTED
        }
    }

    fun destroy() {
        if (lifecycleRegistry.currentState != Lifecycle.State.DESTROYED) {
            lifecycleRegistry.currentState = Lifecycle.State.DESTROYED
        }
        store.clear()
    }
}
