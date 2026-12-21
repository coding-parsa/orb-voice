package io.github.codingparsa.orb.keyboard

import java.util.Locale

/** Algorithmic 2-set Hangul composition. Input is a sequence of compatibility jamo. */
object HangulComposer {
    private const val L_LIST = "ㄱㄲㄴㄷㄸㄹㅁㅂㅃㅅㅆㅇㅈㅉㅊㅋㅌㅍㅎ"
    private val L = L_LIST.withIndex().associate { (i, c) -> c to i }
    private const val V_LIST = "ㅏㅐㅑㅒㅓㅔㅕㅖㅗㅘㅙㅚㅛㅜㅝㅞㅟㅠㅡㅢㅣ"
    private val V = V_LIST.withIndex().associate { (i, c) -> c to i }
    private const val T_LIST = "\u0000ㄱㄲㄳㄴㄵㄶㄷㄹㄺㄻㄼㄽㄾㄿㅀㅁㅂㅄㅅㅆㅇㅈㅊㅋㅌㅍㅎ"
    private val T = T_LIST.withIndex().associate { (i, c) -> c to i }

    private val compoundL = mapOf(
        'ㄱ' to 'ㄲ', 'ㄷ' to 'ㄸ', 'ㅂ' to 'ㅃ', 'ㅅ' to 'ㅆ', 'ㅈ' to 'ㅉ',
    )
    private val compoundV = mapOf(
        "ㅗㅏ" to 'ㅘ', "ㅗㅐ" to 'ㅙ', "ㅗㅣ" to 'ㅚ', "ㅜㅓ" to 'ㅝ',
        "ㅜㅔ" to 'ㅞ', "ㅜㅣ" to 'ㅟ', "ㅡㅣ" to 'ㅢ',
    )
    private val compoundT = mapOf(
        "ㄱㅅ" to 'ㄳ', "ㄴㅈ" to 'ㄵ', "ㄴㅎ" to 'ㄶ', "ㄹㄱ" to 'ㄺ',
        "ㄹㅁ" to 'ㄻ', "ㄹㅂ" to 'ㄼ', "ㄹㅅ" to 'ㄽ', "ㄹㅌ" to 'ㄾ',
        "ㄹㅍ" to 'ㄿ', "ㄹㅎ" to 'ㅀ', "ㅂㅅ" to 'ㅄ',
    )
    private val splitT = mapOf(
        'ㄳ' to "ㄱㅅ", 'ㄵ' to "ㄴㅈ", 'ㄶ' to "ㄴㅎ", 'ㄺ' to "ㄹㄱ",
        'ㄻ' to "ㄹㅁ", 'ㄼ' to "ㄹㅂ", 'ㄽ' to "ㄹㅅ", 'ㄾ' to "ㄹㅌ",
        'ㄿ' to "ㄹㅍ", 'ㅀ' to "ㄹㅎ", 'ㅄ' to "ㅂㅅ",
    )
    private val splitV = mapOf(
        'ㅘ' to "ㅗㅏ", 'ㅙ' to "ㅗㅐ", 'ㅚ' to "ㅗㅣ", 'ㅝ' to "ㅜㅓ",
        'ㅞ' to "ㅜㅔ", 'ㅟ' to "ㅜㅣ", 'ㅢ' to "ㅡㅣ",
    )

    fun compose(jamo: CharSequence): String {
        if (jamo.isEmpty()) return ""
        val out = StringBuilder()
        var l: Char? = null
        var v: Char? = null
        var t: Char? = null

        fun flushSyllable() {
            val lv = l
            val vv = v
            val tv = t
            if (lv != null && vv != null) {
                val code = 0xAC00 + (L.getValue(lv) * 21 + V.getValue(vv)) * 28 + (tv?.let { T[it] } ?: 0)
                out.append(code.toChar())
            } else if (lv != null) {
                out.append(lv)
            } else if (vv != null) {
                out.append(vv)
            }
            l = null; v = null; t = null
        }

        for (ch in jamo) {
            when {
                ch in L -> {
                    if (l == null) {
                        l = ch
                    } else if (v == null) {
                        val combined = compoundL[l]
                        if (combined != null) {
                            l = combined
                        } else {
                            out.append(l)
                            l = ch
                        }
                    } else if (t == null) {
                        if (ch in T) {
                            t = ch
                        } else {
                            flushSyllable()
                            l = ch
                        }
                    } else {
                        // A consonant after a full syllable: try to extend the batchim with a compound,
                        // otherwise start a new syllable.
                        val combined = compoundT["$t$ch"]
                        if (combined != null) {
                            t = combined
                        } else {
                            flushSyllable()
                            l = ch
                        }
                    }
                }
                ch in V -> {
                    when {
                        l != null && v == null -> v = ch
                        l != null && v != null && t == null -> {
                            val combined = compoundV["$v$ch"]
                            if (combined != null) v = combined else {
                                flushSyllable()
                                v = ch
                            }
                        }
                        l != null && v != null && t != null -> {
                            // Move the batchim to the next syllable's initial position (가사 not 갓ㅏ).
                            val previous = splitT[t]
                            if (previous != null) {
                                t = previous[0]
                                val carry = previous[1]
                                flushSyllable()
                                l = carry
                                val combinedV = compoundV["$l$ch"]
                                if (combinedV != null) { l = null; v = combinedV } else v = ch
                            } else {
                                val carry = t
                                t = null
                                flushSyllable()
                                l = carry
                                v = ch
                            }
                        }
                        else -> v = ch
                    }
                }
                else -> {
                    flushSyllable()
                    out.append(ch)
                }
            }
        }
        flushSyllable()
        return out.toString()
    }

    /** Removes one jamo from the composing buffer; empty input stays empty. */
    fun removeLast(jamo: CharSequence): String =
        if (jamo.isEmpty()) "" else jamo.substring(0, jamo.length - 1)
}

/** Greedy romaji-to-kana conversion that keeps an incomplete trailing syllable pending. */
object RomajiKana {
    private val TABLE: Map<String, String> = buildMap {
        fun row(cons: String, kana: String) {
            for (i in 0..4) put(cons + "aiueo"[i], kana[i].toString())
        }
        row("", "あいうえお")
        row("k", "かきくけこ")
        row("s", "さしすせそ")
        row("t", "たちつてと")
        row("n", "なにぬねの")
        row("h", "はひふへほ")
        row("m", "まみむめも")
        row("r", "らりるれろ")
        row("g", "がぎぐげご")
        row("z", "ざじずぜぞ")
        row("d", "だぢづでど")
        row("b", "ばびぶべぼ")
        row("p", "ぱぴぷぺぽ")
        put("shi", "し"); put("chi", "ち"); put("tsu", "つ"); put("fu", "ふ")
        put("ji", "じ"); put("di", "ぢ"); put("du", "づ")
        put("ya", "や"); put("yu", "ゆ"); put("yo", "よ")
        put("wa", "わ"); put("wi", "ゐ"); put("we", "ゑ"); put("wo", "を")
        put("n", "ん"); put("nn", "ん")
        put("fa", "ふぁ"); put("fi", "ふぃ"); put("fe", "ふぇ"); put("fo", "ふぉ")
        put("va", "ヴぁ"); put("vi", "ヴぃ"); put("vu", "ヴ"); put("ve", "ヴぇ"); put("vo", "ヴぉ")
        put("tsa", "つぁ"); put("tsi", "つぃ"); put("tse", "つぇ"); put("tso", "つぉ")
        put("she", "しぇ"); put("je", "じぇ"); put("che", "ちぇ")
        put("ti", "てぃ"); put("tu", "とぅ"); put("fa", "ふぁ")

        // Yoon (contracted sounds): consonant + small ya/yu/yo.
        for ((cons, kana) in mapOf(
            "k" to "き", "g" to "ぎ", "n" to "に", "h" to "ひ", "b" to "び",
            "p" to "ぴ", "m" to "み", "r" to "り",
        )) {
            put(cons + "ya", kana + "ゃ")
            put(cons + "yu", kana + "ゅ")
            put(cons + "yo", kana + "ょ")
        }
        for ((cons, kana) in mapOf("sh" to "し", "ch" to "ち", "j" to "じ")) {
            put(cons + "a", kana + "ゃ")
            put(cons + "u", kana + "ゅ")
            put(cons + "o", kana + "ょ")
        }
        for ((cons, kana) in mapOf("s" to "し", "z" to "じ", "t" to "ち", "d" to "ぢ")) {
            put(cons + "ya", kana + "ゃ")
            put(cons + "yu", kana + "ゅ")
            put(cons + "yo", kana + "ょ")
        }
    }

    data class Partial(val kana: String, val pending: String) {
        val isEmpty: Boolean get() = kana.isEmpty() && pending.isEmpty()
        val fullKana: String get() = kana + pending
    }

    fun convert(raw: String, katakana: Boolean = false): Partial {
        val s = raw.lowercase(Locale.ROOT)
        val out = StringBuilder()
        var i = 0
        while (i < s.length) {
            val ch = s[i]
            if (ch == '-') {
                out.append('ー'); i++; continue
            }
            if (ch == 'n') {
                val next = s.getOrNull(i + 1)
                if (next == null || next == 'n') {
                    out.append('ん'); i += if (next == 'n') 2 else 1; continue
                }
                if (next !in "aeiouy") {
                    out.append('ん'); i++; continue
                }
                if (next == 'y' && s.getOrNull(i + 2)?.let { it in "aeo" } != true) {
                    out.append('ん'); i++; continue
                }
            }
            if (ch in "bcdfghjklmpqrstvwxyz" && i + 1 < s.length && s[i + 1] == ch) {
                out.append('っ'); i++; continue
            }
            var matched: String? = null
            var matchLen = 0
            for (len in minOf(4, s.length - i) downTo 1) {
                val sub = s.substring(i, i + len)
                val hit = TABLE[sub]
                if (hit != null) {
                    matched = hit; matchLen = len; break
                }
            }
            if (matched != null) {
                out.append(matched); i += matchLen; continue
            }
            val rest = s.substring(i)
            if (isPrefixOfAny(rest)) break
            // Unknown character: keep it visible as pending so it can be edited.
            break
        }
        val pending = s.substring(i)
        val kana = if (katakana) toKatakana(out.toString()) else out.toString()
        return Partial(kana, pending)
    }

    private fun isPrefixOfAny(s: String): Boolean {
        if (s.length > 4) return false
        for (key in TABLE.keys) if (key.startsWith(s)) return true
        return false
    }

    fun toKatakana(s: String): String = buildString {
        for (ch in s) {
            val cp = ch.code
            append(if (cp in 0x3041..0x3096) (cp + 0x60).toChar() else ch)
        }
    }
}

/** Normalizes typed pinyin for lookups (matches scripts/gen_keyboard_data.py). */
object Pinyin {
    fun key(raw: String): String {
        val sb = StringBuilder(raw.length)
        for (ch in raw.lowercase(Locale.ROOT)) {
            when {
                ch in 'a'..'z' -> sb.append(ch)
                ch == 'ü' || ch == 'ǖ' || ch == 'ǘ' || ch == 'ǚ' || ch == 'ǜ' -> sb.append('v')
                else -> Unit
            }
        }
        return sb.toString()
    }
}
