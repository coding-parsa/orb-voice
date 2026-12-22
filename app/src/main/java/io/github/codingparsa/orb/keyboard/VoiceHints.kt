package io.github.codingparsa.orb.keyboard

/** First-use helper and support text in the active keyboard language. */
data class VoiceHint(
    val hold: String,
    val tap: String,
    val support: String = "",
    val supportCta: String = "",
)

/** Pure rule: the idle helper hint is shown only during the first 2 days after first use. */
object HelperHintRules {
    const val WINDOW_MS: Long = 2L * 24L * 60L * 60L * 1000L

    fun isWithinFirstWindow(firstSeenAt: Long, now: Long): Boolean =
        firstSeenAt > 0L && now >= firstSeenAt && now - firstSeenAt <= WINDOW_MS
}

/** Offline localized helper strings loaded from assets/keyboard/voice_hints.txt. */
class VoiceHintCatalog(private val loadAsset: (String) -> String?) {
    private var loaded = false
    private val hints = HashMap<String, VoiceHint>()

    fun hintFor(languageCode: String?): VoiceHint? {
        val canonical = QuoteCatalog.canonicalLanguage(languageCode) ?: return null
        ensureLoaded()
        return hints[canonical]
    }

    private fun ensureLoaded() {
        if (loaded) return
        loaded = true
        val raw = loadAsset("keyboard/voice_hints.txt") ?: return
        for (line in raw.lineSequence()) {
            val parts = line.split('\u001F')
            if (parts.size < 3) continue
            val lang = parts[0].trim().lowercase()
            val hold = parts[1].trim()
            val tap = parts[2].trim()
            val support = parts.getOrNull(3)?.trim().orEmpty()
            val supportCta = parts.getOrNull(4)?.trim().orEmpty()
            if (lang.isEmpty() || hold.isEmpty() || tap.isEmpty()) continue
            hints[lang] = VoiceHint(hold, tap, support, supportCta)
        }
    }
}
