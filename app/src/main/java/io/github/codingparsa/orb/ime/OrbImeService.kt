package io.github.codingparsa.orb.ime

import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.view.HapticFeedbackConstants
import android.view.KeyEvent
import android.view.SoundEffectConstants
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
import io.github.codingparsa.orb.i18n.LocalOrbStrings
import io.github.codingparsa.orb.i18n.OrbStrings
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

    override fun onCreate() {
        super.onCreate()
        val graph = (application as OrbApp).graph
        controller = ImeController(this, graph)
        controller.hapticFeedback = {
            keyboardView?.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
        }
        controller.keySoundFeedback = {
            keyboardView?.playSoundEffect(SoundEffectConstants.CLICK)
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
                OrbTheme(settings.theme) {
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
        viewOwner.destroy()
        super.onDestroy()
    }
}

/** Minimal owners Compose needs outside an Activity, scoped to the IME service. */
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
