package io.github.codingparsa.orb

import android.app.Application
import android.content.Context
import io.github.codingparsa.orb.data.Catalog
import io.github.codingparsa.orb.data.CatalogValidator
import io.github.codingparsa.orb.data.KeyboardRecentsStore
import io.github.codingparsa.orb.data.ModelManager
import io.github.codingparsa.orb.data.SettingsStore
import io.github.codingparsa.orb.engine.EngineController
import io.github.codingparsa.orb.keyboard.EmojiCatalog
import io.github.codingparsa.orb.keyboard.KeyboardData
import io.github.codingparsa.orb.keyboard.QuoteCatalog
import io.github.codingparsa.orb.keyboard.VoiceHintCatalog

class OrbApp : Application() {
    lateinit var graph: AppGraph
        private set

    override fun onCreate() {
        super.onCreate()
        graph = AppGraph(this)
    }
}

/** Process-wide singletons shared by the app UI and the Orb keyboard service. */
@androidx.compose.runtime.Stable
class AppGraph(context: Context) {
    val catalog: Catalog = loadCatalog(context)
    val settings = SettingsStore(context)
    val models = ModelManager(context, catalog, settings)
    val engine = EngineController.get(context)
    val keyboardRecents = KeyboardRecentsStore(context)

    /** Loaded lazily so the app's first frame does not parse keyboard assets. */
    val keyboardData: KeyboardData by lazy {
        val app = context.applicationContext
        KeyboardData { path ->
            try {
                app.assets.open(path).bufferedReader(Charsets.UTF_8).use { it.readText() }
            } catch (_: Exception) {
                null
            }
        }
    }

    val quoteCatalog: QuoteCatalog by lazy {
        val app = context.applicationContext
        QuoteCatalog { path ->
            try {
                app.assets.open(path).bufferedReader(Charsets.UTF_8).use { it.readText() }
            } catch (_: Exception) {
                null
            }
        }
    }

    val voiceHintCatalog: VoiceHintCatalog by lazy {
        val app = context.applicationContext
        VoiceHintCatalog { path ->
            try {
                app.assets.open(path).bufferedReader(Charsets.UTF_8).use { it.readText() }
            } catch (_: Exception) {
                null
            }
        }
    }

    val emojiCatalog: EmojiCatalog by lazy {
        val app = context.applicationContext
        val json = app.assets.open("keyboard/emoji.json").bufferedReader(Charsets.UTF_8).use { it.readText() }
        // Filter out emojis newer than the device's bundled color-emoji font (avoids tofu boxes).
        val maxVersion = when {
            android.os.Build.VERSION.SDK_INT >= 36 -> 16.0
            android.os.Build.VERSION.SDK_INT >= 34 -> 15.1
            android.os.Build.VERSION.SDK_INT >= 33 -> 14.0
            android.os.Build.VERSION.SDK_INT >= 31 -> 13.1
            android.os.Build.VERSION.SDK_INT >= 30 -> 12.1
            android.os.Build.VERSION.SDK_INT >= 29 -> 12.0
            else -> 11.0
        }
        EmojiCatalog.parse(json, maxVersion)
    }

    init {
        models.onPackRemoved = { packId -> engine.releasePack(packId) }
        models.onAllRemoved = { engine.releaseAll() }
    }

    companion object {
        fun loadCatalog(context: Context): Catalog {
            val json = context.assets.open("catalog.json").bufferedReader(Charsets.UTF_8).use { it.readText() }
            val catalog = Catalog.parse(json)
            val problems = CatalogValidator.validate(catalog)
            check(problems.isEmpty()) { "Bundled model catalog is invalid: ${problems.joinToString("; ")}" }
            return catalog
        }
    }
}
