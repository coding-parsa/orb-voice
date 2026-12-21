package io.github.codingparsa.orb.data

import androidx.compose.runtime.Immutable
import org.json.JSONException
import org.json.JSONObject

/** A selectable language inside an official TinyASR model pack. `code` is the code the engine expects. */
@Immutable
data class CatalogLanguage(
    val code: String,
    val name: String,
    val nativeName: String,
    val short: String,
)

/** Metadata for one official TinyASR model pack, generated from the pinned upstream release. */
@Immutable
data class CatalogPack(
    val id: String,
    val file: String,
    val name: String,
    val summary: String?,
    val gzBytes: Long,
    val gzSha256: String,
    val url: String,
    val languages: List<CatalogLanguage>,
    val legacy: Boolean,
)

/** A shared helper model (currently Silero VAD). */
@Immutable
data class CatalogHelper(
    val id: String,
    val file: String,
    val gzBytes: Long,
    val gzSha256: String,
    val url: String,
    val outputName: String,
)

@Immutable
data class Catalog(
    val catalogVersion: Int,
    val engineCommit: String,
    val engineApiVersion: Int,
    val packs: List<CatalogPack>,
    val helpers: Map<String, CatalogHelper>,
) {
    val packsById: Map<String, CatalogPack> = packs.associateBy { it.id }
    val languagesByCode: Map<String, CatalogLanguage> =
        packs.flatMap { it.languages }.associateBy { it.code }
    val vad: CatalogHelper get() = helpers.getValue("vad")
    val totalLanguageEntries: Int get() = packs.sumOf { it.languages.size }

    companion object {
        @Throws(JSONException::class)
        fun parse(json: String): Catalog {
            val root = JSONObject(json)
            val packsArray = root.getJSONArray("packs")
            val packs = ArrayList<CatalogPack>(packsArray.length())
            for (i in 0 until packsArray.length()) {
                val p = packsArray.getJSONObject(i)
                val langsArray = p.getJSONArray("languages")
                val langs = ArrayList<CatalogLanguage>(langsArray.length())
                for (j in 0 until langsArray.length()) {
                    val l = langsArray.getJSONObject(j)
                    langs.add(
                        CatalogLanguage(
                            code = l.getString("code"),
                            name = l.getString("name"),
                            nativeName = l.getString("nativeName"),
                            short = l.getString("short"),
                        )
                    )
                }
                packs.add(
                    CatalogPack(
                        id = p.getString("id"),
                        file = p.getString("file"),
                        name = p.getString("name"),
                        summary = if (p.has("summary") && !p.isNull("summary")) p.getString("summary") else null,
                        gzBytes = p.getLong("gzBytes"),
                        gzSha256 = p.getString("gzSha256"),
                        url = p.getString("url"),
                        languages = langs,
                        legacy = p.optBoolean("legacy", false),
                    )
                )
            }
            val helpersObject = root.getJSONObject("helpers")
            val helpers = LinkedHashMap<String, CatalogHelper>()
            val keys = helpersObject.keys()
            while (keys.hasNext()) {
                val key = keys.next()
                val h = helpersObject.getJSONObject(key)
                helpers[key] = CatalogHelper(
                    id = h.getString("id"),
                    file = h.getString("file"),
                    gzBytes = h.getLong("gzBytes"),
                    gzSha256 = h.getString("gzSha256"),
                    url = h.getString("url"),
                    outputName = h.getString("outputName"),
                )
            }
            return Catalog(
                catalogVersion = root.getInt("catalogVersion"),
                engineCommit = root.getString("engineCommit"),
                engineApiVersion = root.getInt("engineApiVersion"),
                packs = packs,
                helpers = helpers,
            )
        }
    }
}

/** Structural validation for the bundled catalog. Returns human-readable problems; an empty list means valid. */
object CatalogValidator {
    private val SHA256 = Regex("^[0-9a-f]{64}$")
    private val ENGINE_COMMIT = Regex("^[0-9a-f]{40}$")
    private val PACK_ID = Regex("^[a-z0-9]+(?:-[a-z0-9]+)*$")
    private val OUTPUT_NAME = Regex("^[A-Za-z0-9._-]+$")

    fun validate(c: Catalog): List<String> {
        val problems = ArrayList<String>()
        if (c.catalogVersion < 1) problems.add("catalogVersion must be >= 1")
        if (!ENGINE_COMMIT.matches(c.engineCommit)) problems.add("engineCommit must be a 40-character lowercase SHA-1")
        if (c.engineApiVersion < 1) problems.add("engineApiVersion must be >= 1")
        if (c.packs.isEmpty()) problems.add("catalog has no packs")
        val seenPacks = HashSet<String>()
        for (p in c.packs) {
            val where = "pack \"${p.id}\""
            if (!PACK_ID.matches(p.id)) problems.add("$where: id must be kebab-case")
            if (!seenPacks.add(p.id)) problems.add("$where: duplicate pack id")
            if (p.file != "${p.id}.tzf.gz") problems.add("$where: file must be ${p.id}.tzf.gz")
            if (p.name.isBlank()) problems.add("$where: name is blank")
            if (p.gzBytes <= 0) problems.add("$where: gzBytes must be > 0")
            if (!SHA256.matches(p.gzSha256)) problems.add("$where: gzSha256 must be 64 lowercase hex characters")
            if (!isPinnedHttpsUrl(p.url, p.file, c.engineCommit)) problems.add("$where: url must be HTTPS for the pinned engine commit and end with /${p.file}")
            if (p.languages.isEmpty()) problems.add("$where: has no languages")
            val seenLangs = HashSet<String>()
            for (l in p.languages) {
                if (l.code.isBlank()) problems.add("$where: language code is blank")
                if (!seenLangs.add(l.code)) problems.add("$where: duplicate language code \"${l.code}\"")
                if (l.name.isBlank()) problems.add("$where: language \"${l.code}\" has a blank name")
                if (l.nativeName.isBlank()) problems.add("$where: language \"${l.code}\" has a blank nativeName")
                if (l.short.isBlank() || l.short.length > 6) problems.add("$where: language \"${l.code}\" short label must be 1..6 characters")
            }
        }
        for ((key, h) in c.helpers) {
            val where = "helper \"$key\""
            if (h.id != key) problems.add("$where: id \"${h.id}\" must match its key")
            if (h.file.isBlank()) problems.add("$where: file is blank")
            if (h.gzBytes <= 0) problems.add("$where: gzBytes must be > 0")
            if (!SHA256.matches(h.gzSha256)) problems.add("$where: gzSha256 must be 64 lowercase hex characters")
            if (!isPinnedHttpsUrl(h.url, h.file, c.engineCommit)) problems.add("$where: url must be HTTPS for the pinned engine commit and end with /${h.file}")
            if (!OUTPUT_NAME.matches(h.outputName) || h.outputName == "." || h.outputName == "..") {
                problems.add("$where: outputName must be a plain file name")
            }
        }
        if (!c.helpers.containsKey("vad")) problems.add("helper \"vad\" is required")
        if (c.helpers["vad"]?.outputName != "silero_vad.onnx") problems.add("helper \"vad\" must output silero_vad.onnx")
        return problems
    }

    private fun isPinnedHttpsUrl(url: String, file: String, engineCommit: String): Boolean {
        if (!url.startsWith("https://")) return false
        if (!url.endsWith("/$file")) return false
        return url.contains("/$engineCommit/")
    }
}
