package io.github.codingparsa.orb

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.core.view.WindowCompat
import io.github.codingparsa.orb.ui.app.OrbAppRoot
import kotlinx.coroutines.flow.MutableStateFlow

/** The Orb companion app: Home, Models and Settings tabs, plus permission/intent routing. */
class MainActivity : ComponentActivity() {
    data class NavRequest(val tab: String, val requestMic: Boolean, val id: Long)

    private val navRequests = MutableStateFlow<NavRequest?>(null)
    private var nextRequestId = 1L

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        @Suppress("DEPRECATION")
        window.statusBarColor = Color.TRANSPARENT
        @Suppress("DEPRECATION")
        window.navigationBarColor = Color.TRANSPARENT
        if (savedInstanceState == null) {
            val tab = validTab(intent?.getStringExtra(EXTRA_TAB)) ?: TAB_HOME
            val requestMic = intent?.getBooleanExtra(EXTRA_REQUEST_MIC, false) == true
            navRequests.value = NavRequest(tab, requestMic, nextRequestId++)
        }
        setContent {
            val graph = (application as OrbApp).graph
            val nav by navRequests.collectAsState()
            OrbAppRoot(
                graph = graph,
                navRequest = nav,
                onConsumeNavRequest = { navRequests.value = null },
            )
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        val tab = validTab(intent.getStringExtra(EXTRA_TAB))
        if (tab != null) {
            navRequests.value = NavRequest(
                tab = tab,
                requestMic = intent.getBooleanExtra(EXTRA_REQUEST_MIC, false),
                id = nextRequestId++,
            )
        }
    }

    private fun validTab(tab: String?): String? = when (tab) {
        TAB_HOME, TAB_MODELS, TAB_SETTINGS, TAB_SUPPORT -> tab
        else -> null
    }

    companion object {
        const val EXTRA_TAB = "io.github.codingparsa.orb.extra.TAB"
        const val EXTRA_REQUEST_MIC = "io.github.codingparsa.orb.extra.REQUEST_MIC"
        const val TAB_HOME = "home"
        const val TAB_MODELS = "models"
        const val TAB_SETTINGS = "settings"
        const val TAB_SUPPORT = "support"

        fun intent(context: Context, tab: String, requestMic: Boolean = false): Intent =
            Intent(context, MainActivity::class.java)
                .putExtra(EXTRA_TAB, tab)
                .putExtra(EXTRA_REQUEST_MIC, requestMic)
    }
}
