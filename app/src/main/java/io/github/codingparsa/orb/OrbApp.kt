package io.github.codingparsa.orb

import android.app.Application
import android.content.Context
import io.github.codingparsa.orb.data.Catalog
import io.github.codingparsa.orb.data.CatalogValidator
import io.github.codingparsa.orb.data.ModelManager
import io.github.codingparsa.orb.data.SettingsStore
import io.github.codingparsa.orb.engine.EngineController

class OrbApp : Application() {
    lateinit var graph: AppGraph
        private set

    override fun onCreate() {
        super.onCreate()
        graph = AppGraph(this)
    }
}

/** Process-wide singletons shared by the app UI and the Orb keyboard service. */
class AppGraph(context: Context) {
    val catalog: Catalog = loadCatalog(context)
    val settings = SettingsStore(context)
    val models = ModelManager(context, catalog, settings)
    val engine = EngineController.get(context)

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
