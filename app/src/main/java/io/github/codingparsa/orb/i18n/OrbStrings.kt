package io.github.codingparsa.orb.i18n

import androidx.compose.runtime.staticCompositionLocalOf
import java.util.Locale

/** Languages the app UI itself can speak (independent of TinyASR model languages). */
enum class AppLocale(val key: String, val label: String, val rtl: Boolean = false) {
    SYSTEM("system", "System"),
    ENGLISH("en", "English"),
    PERSIAN("fa", "فارسی", rtl = true),
    ARABIC("ar", "العربية", rtl = true),
    TURKISH("tr", "Türkçe"),
    SPANISH("es", "Español"),
    FRENCH("fr", "Français"),
    GERMAN("de", "Deutsch");

    val javaLocale: Locale
        get() = when (this) {
            SYSTEM, ENGLISH -> Locale.ENGLISH
            PERSIAN -> Locale.forLanguageTag("fa")
            ARABIC -> Locale.forLanguageTag("ar")
            TURKISH -> Locale.forLanguageTag("tr")
            SPANISH -> Locale.forLanguageTag("es")
            FRENCH -> Locale.forLanguageTag("fr")
            GERMAN -> Locale.forLanguageTag("de")
        }

    companion object {
        val selectable: List<AppLocale> = entries.filter { it != SYSTEM }

        fun fromKey(key: String?): AppLocale =
            entries.firstOrNull { it.key.equals(key?.trim(), ignoreCase = true) } ?: SYSTEM
    }
}

/**
 * Tiny, dependency-free UI localization. English strings are the lookup keys; a locale map
 * overrides them with human-written copy (falling back to English for anything missing).
 */
class OrbStrings(
    val locale: AppLocale,
    private val map: Map<String, String>,
) {
    operator fun get(key: String): String = map[key] ?: key

    fun f(key: String, vararg args: Any?): String {
        val template = get(key)
        return try {
            String.format(locale.javaLocale, template, *args)
        } catch (_: Throwable) {
            var out = template
            for (arg in args) out = out.replaceFirst("%s", arg?.toString() ?: "")
            out
        }
    }

    companion object {
        fun forSetting(settingKey: String?, deviceLocale: Locale = Locale.getDefault()): OrbStrings {
            val locale = resolveLocale(settingKey, deviceLocale)
            return OrbStrings(locale, translationsFor(locale))
        }

        fun forLocale(locale: AppLocale): OrbStrings = OrbStrings(locale, translationsFor(locale))

        fun resolveLocale(settingKey: String?, deviceLocale: Locale): AppLocale {
            val explicit = AppLocale.fromKey(settingKey)
            if (explicit != AppLocale.SYSTEM) return explicit
            val lang = deviceLocale.language.lowercase(Locale.ROOT)
            return when (lang) {
                "fa" -> AppLocale.PERSIAN
                "ar" -> AppLocale.ARABIC
                "tr" -> AppLocale.TURKISH
                "es" -> AppLocale.SPANISH
                "fr" -> AppLocale.FRENCH
                "de" -> AppLocale.GERMAN
                else -> AppLocale.ENGLISH
            }
        }
    }
}

val LocalOrbStrings = staticCompositionLocalOf { OrbStrings.forLocale(AppLocale.ENGLISH) }
