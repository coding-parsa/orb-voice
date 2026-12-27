package io.github.codingparsa.orb.keyboard

import androidx.compose.runtime.Immutable
import kotlin.math.ceil

/** Writing system and case behavior of a touch keyboard layout. */
enum class Script(val hasCase: Boolean) {
    LATIN(true),
    CYRILLIC(true),
    GREEK(true),
    ARMENIAN(true),
    GEORGIAN(true),
    ARABIC(false),
    HEBREW(false),
    ETHIOPIC(false),
    DEVANAGARI(false),
    BENGALI(false),
    GURMUKHI(false),
    GUJARATI(false),
    ODIA(false),
    TAMIL(false),
    TELUGU(false),
    KANNADA(false),
    MALAYALAM(false),
    SINHALA(false),
    THAI(false),
    LAO(false),
    KHMER(false),
    MYANMAR(false),
    HANGUL(false),
    JAPANESE(false),
    CHINESE(false),
}

/** Text composition strategy applied on top of key input. */
enum class CompositionMode { NONE, HANGUL, JAPANESE, CHINESE }

/** What a pressed key does. [Char] carries the lowercase/base text of the key. */
sealed interface KeyAction {
    data class Char(val text: String) : KeyAction
    data object Backspace : KeyAction
    data object Shift : KeyAction
    data object Symbols : KeyAction
    data object SymbolsPage : KeyAction
    data object NumberPad : KeyAction
    data object Letters : KeyAction
    data object Space : KeyAction
    data object Enter : KeyAction
    data object Emoji : KeyAction
    data object LanguageSwitch : KeyAction
}

@Immutable
data class KeySpec(
    val label: String,
    val action: KeyAction,
    val weight: Float = 1f,
    val popups: List<String> = emptyList(),
    val modifier: Boolean = false,
) {
    val isCharacter: Boolean get() = action is KeyAction.Char
}

@Immutable
data class KeyboardLanguage(
    val code: String,
    val layoutId: String,
    val displayName: String,
    val isRtl: Boolean,
    val dictionaryId: String?,
    val composition: CompositionMode,
)

/**
 * One touch keyboard layout. Rows contain letter/script keys plus the modifier keys that belong to
 * the last row (Shift/Backspace). [bottomRow] is script-independent. For caseless scripts that need
 * a second character page (Indic/Brahmic), [secondaryRows] holds that page; Shift toggles it.
 */
@Immutable
data class KeyboardLayout(
    val id: String,
    val name: String,
    val script: Script,
    val isRtl: Boolean,
    val primaryRows: List<List<KeySpec>>,
    val secondaryRows: List<List<KeySpec>>?,
    val bottomRow: List<KeySpec>,
    val composition: CompositionMode,
) {
    val hasCase: Boolean get() = script.hasCase
    val hasSecondaryPage: Boolean get() = secondaryRows != null
    val hasShift: Boolean get() = hasCase || hasSecondaryPage

    /**
     * Column count used by the Gboard-style grid: the widest row measured in key columns
     * (Latin 10, Gboard Persian 11, Cyrillic 12, etc.), rounded up for fractional weights.
     */
    val gridColumns: Int
        get() {
            var maxSpan = 10f
            fun inspect(rows: List<List<KeySpec>>) {
                for (row in rows) {
                    val span = row.sumOf { it.weight.toDouble() }.toFloat()
                    if (span > maxSpan) maxSpan = span
                }
            }
            inspect(primaryRows)
            secondaryRows?.let { inspect(it) }
            return ceil(maxSpan.toDouble()).toInt().coerceAtLeast(1)
        }
}
