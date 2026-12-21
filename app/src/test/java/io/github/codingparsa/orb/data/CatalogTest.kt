package io.github.codingparsa.orb.data

import org.json.JSONException
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import java.io.File

class CatalogTest {
    private val catalogFile = File("src/main/assets/catalog.json")

    private fun load(): Catalog {
        assertTrue("catalog.json is missing at ${catalogFile.absolutePath}", catalogFile.isFile)
        return Catalog.parse(catalogFile.readText(Charsets.UTF_8))
    }

    @Test
    fun bundledCatalogIsValid() {
        val catalog = load()
        val problems = CatalogValidator.validate(catalog)
        assertEquals("Catalog problems: $problems", emptyList<String>(), problems)
        assertEquals(9, catalog.engineApiVersion)
        assertEquals("fcb04d3b46fde69a6f73461a75567f94d613f0f9", catalog.engineCommit)
    }

    @Test
    fun bundledCatalogHasAllOfficialPacks() {
        val catalog = load()
        assertEquals(38, catalog.packs.size)
        assertEquals(38, catalog.packsById.size)
        assertTrue("expected at least 75 language variants", catalog.totalLanguageEntries >= 75)
        assertEquals(99, catalog.totalLanguageEntries)

        val enRuUk = catalog.packsById.getValue("en-ru-uk")
        assertEquals(listOf("en", "ru", "uk"), enRuUk.languages.map { it.code })
        assertEquals(33_400_935L, enRuUk.gzBytes)
        assertEquals("5215d4e6c90b9c119f1267862d83833ba5b6ea9c28c5df4ebefe4265e26f2f53", enRuUk.gzSha256)
        assertTrue(enRuUk.url.startsWith("https://"))
        assertTrue(enRuUk.url.contains(catalog.engineCommit))
        assertFalse(enRuUk.legacy)

        // Regression: v0.1.1 pinned Hugging Face metadata for some packs while downloading the
        // different GitHub raw bytes; these values must match the URL the app actually fetches.
        val fa = catalog.packsById.getValue("fa")
        assertEquals(35_815_700L, fa.gzBytes)
        assertEquals("aaec798b1752cac92070a21f76ade1eb5773d118990345006f92891978a81514", fa.gzSha256)
        val ar = catalog.packsById.getValue("ar")
        assertEquals(31_288_207L, ar.gzBytes)
        assertEquals("5fe1ead077de58c3ad899b9ca8f25bf64797872ca8f8a380d41a8ed927e8cbb4", ar.gzSha256)

        val legacy = catalog.packs.last()
        assertEquals("en-fa", legacy.id)
        assertTrue(legacy.legacy)
        assertEquals(1, catalog.packs.count { it.legacy })

        // Every pack has a unique id, sane size, sha, https pinned url and at least one language with a short label.
        for (p in catalog.packs) {
            assertTrue(p.id, p.gzBytes in 5_000_000L..120_000_000L)
            assertTrue(p.gzSha256.matches(Regex("[0-9a-f]{64}")))
            assertTrue(p.url, p.url.startsWith("https://raw.githubusercontent.com/"))
            assertTrue(p.name.isNotBlank())
            assertTrue(p.languages.isNotEmpty())
            for (l in p.languages) {
                assertTrue("${p.id}/${l.code}: short ${l.short}", l.short.length in 1..6)
                assertEquals(l.short.uppercase(), l.short)
                assertTrue(l.name.isNotBlank())
                assertTrue(l.nativeName.isNotBlank())
            }
        }
    }

    @Test
    fun vadHelperIsCatalogued() {
        val catalog = load()
        val vad = catalog.helpers.getValue("vad")
        assertEquals("vad", vad.id)
        assertEquals("silero_vad.onnx.gz", vad.file)
        assertEquals("silero_vad.onnx", vad.outputName)
        assertEquals(1_936_861L, vad.gzBytes)
        assertEquals("4f4fd094f7d05a852d037c5c190c91fd2c0b87047f4f788da63ad7322e7fbc13", vad.gzSha256)
        assertTrue(vad.url.contains(catalog.engineCommit))
        assertTrue(vad.url.endsWith("/silero_vad.onnx.gz"))
        assertEquals("silero_vad.onnx", catalog.vad.outputName)
    }

    @Test
    fun lookupMapsCoverEveryPackLanguage() {
        val catalog = load()
        val byCode = catalog.languagesByCode
        for (p in catalog.packs) {
            for (l in p.languages) {
                val found = byCode.getValue(l.code)
                assertEquals(l, found)
            }
        }
        assertEquals("English", byCode.getValue("en").name)
        assertEquals("EN", byCode.getValue("en").short)
        assertEquals("Українська", byCode.getValue("uk").nativeName)
    }

    @Test
    fun parseRejectsMalformedJson() {
        try {
            Catalog.parse("{\"packs\": [")
            fail("expected JSONException")
        } catch (_: JSONException) {
        }
        try {
            Catalog.parse("{}")
            fail("expected JSONException")
        } catch (_: JSONException) {
        }
    }

    @Test
    fun parseToleratesMissingOptionalSummaryAndLegacy() {
        val minimal = JSONObject()
        minimal.put("catalogVersion", 1)
        minimal.put("engineCommit", "a".repeat(40))
        minimal.put("engineApiVersion", 9)
        minimal.put(
            "packs",
            org.json.JSONArray().put(
                JSONObject()
                    .put("id", "xx")
                    .put("file", "xx.tzf.gz")
                    .put("name", "Test")
                    .put("summary", JSONObject.NULL)
                    .put("gzBytes", 10)
                    .put("gzSha256", "b".repeat(64))
                    .put("url", "https://example.test/${"a".repeat(40)}/xx.tzf.gz")
                    .put(
                        "languages",
                        org.json.JSONArray().put(
                            JSONObject().put("code", "xx").put("name", "Test").put("nativeName", "Test").put("short", "XX")
                        )
                    ),
            ),
        )
        minimal.put(
            "helpers",
            JSONObject().put(
                "vad",
                JSONObject()
                    .put("id", "vad")
                    .put("file", "vad.gz")
                    .put("gzBytes", 5)
                    .put("gzSha256", "c".repeat(64))
                    .put("url", "https://example.test/${"a".repeat(40)}/vad.gz")
                    .put("outputName", "silero_vad.onnx"),
            ),
        )
        val c = Catalog.parse(minimal.toString())
        assertEquals(1, c.packs.size)
        assertEquals(null, c.packs[0].summary)
        assertFalse(c.packs[0].legacy)
        assertEquals(emptyList<String>(), CatalogValidator.validate(c))
    }

    @Test
    fun validatorFindsProblems() {
        val base = load()

        fun problems(mutate: (Catalog) -> Catalog): List<String> =
            CatalogValidator.validate(mutate(base))

        assertTrue(problems { it.copy(packs = emptyList()) }.any { it.contains("no packs") })
        assertTrue(problems { it.copy(engineCommit = "xyz") }.any { it.contains("engineCommit") })
        assertTrue(problems { it.copy(catalogVersion = 0) }.any { it.contains("catalogVersion") })
        assertTrue(problems { it.copy(packs = it.packs + it.packs.first()) }.any { it.contains("duplicate") })

        val sha = problems { c ->
            val p = c.packs.first()
            c.copy(packs = listOf(p.copy(gzSha256 = "zz")) + c.packs.drop(1))
        }
        assertTrue(sha.any { it.contains("gzSha256") })

        val http = problems { c ->
            val p = c.packs.first()
            c.copy(packs = listOf(p.copy(url = p.url.replace("https://", "http://"))) + c.packs.drop(1))
        }
        assertTrue(http.any { it.contains("url") })

        val unpinned = problems { c ->
            val p = c.packs.first()
            c.copy(packs = listOf(p.copy(url = "https://example.test/${p.file}")) + c.packs.drop(1))
        }
        assertTrue(unpinned.any { it.contains("url") })

        val noLangs = problems { c ->
            val p = c.packs.first()
            c.copy(packs = listOf(p.copy(languages = emptyList())) + c.packs.drop(1))
        }
        assertTrue(noLangs.any { it.contains("no languages") })

        val dupLang = problems { c ->
            val p = c.packs.first()
            c.copy(packs = listOf(p.copy(languages = p.languages + p.languages.first())) + c.packs.drop(1))
        }
        assertTrue(dupLang.any { it.contains("duplicate language") })

        val longShort = problems { c ->
            val p = c.packs.first()
            val l = p.languages.first()
            c.copy(packs = listOf(p.copy(languages = listOf(l.copy(short = "TOOLONG")) + p.languages.drop(1))) + c.packs.drop(1))
        }
        assertTrue(longShort.any { it.contains("short label") })

        val noVad = problems { it.copy(helpers = emptyMap()) }
        assertTrue(noVad.any { it.contains("vad") })

        val badVadName = problems { c ->
            c.copy(helpers = c.helpers + ("vad" to c.vad.copy(outputName = "../evil")))
        }
        assertTrue(badVadName.any { it.contains("outputName") })

        // A subset of packs is allowed; only malformed entries are reported.
        assertEquals(emptyList<String>(), problems { it.copy(packs = it.packs.drop(1)) })
    }
}
