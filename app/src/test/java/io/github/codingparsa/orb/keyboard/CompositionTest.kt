package io.github.codingparsa.orb.keyboard

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CompositionTest {
    @Test
    fun hangulComposesSimpleAndCompoundSyllables() {
        assertEquals("가", HangulComposer.compose("ㄱㅏ"))
        assertEquals("갓", HangulComposer.compose("ㄱㅏㅅ"))
        assertEquals("간", HangulComposer.compose("ㄱㅏㄴ"))
        assertEquals("한글", HangulComposer.compose("ㅎㅏㄴㄱㅡㄹ"))
        assertEquals("한국어", HangulComposer.compose("ㅎㅏㄴㄱㅜㄱㅇㅓ"))
        assertEquals("까", HangulComposer.compose("ㄱㄱㅏ"))
        assertEquals("밥", HangulComposer.compose("ㅂㅏㅂ"))
    }

    @Test
    fun hangulMovesBatchimToNextSyllableWhenVowelFollows() {
        assertEquals("가사", HangulComposer.compose("ㄱㅏㅅㅏ"))
        assertEquals("가나", HangulComposer.compose("ㄱㅏㄴㅏ"))
        assertEquals("가다", HangulComposer.compose("ㄱㅏㄷㅏ"))
    }

    @Test
    fun hangulBackspaceRemovesOneJamoAndRecomposes() {
        val buffer = "ㅎㅏㄴㄱㅡㄹ"
        val shorter = HangulComposer.removeLast(buffer)
        assertEquals("ㅎㅏㄴㄱㅡ", shorter)
        assertEquals("한그", HangulComposer.compose(shorter))
        assertEquals("", HangulComposer.removeLast(""))
        assertEquals("", HangulComposer.compose(""))
    }

    @Test
    fun romajiConvertsBasicSyllablesAndDigraphs() {
        assertEquals("にほんご", RomajiKana.convert("nihongo").kana)
        assertEquals("かんじ", RomajiKana.convert("kanji").kana)
        assertEquals("しゃしん", RomajiKana.convert("shashin").kana)
        assertEquals("ちゃ", RomajiKana.convert("cha").kana)
        assertEquals("じゃ", RomajiKana.convert("ja").kana)
        assertEquals("きょう", RomajiKana.convert("kyou").kana)
        assertEquals("がっこう", RomajiKana.convert("gakkou").kana)
        assertEquals("きって", RomajiKana.convert("kitte").kana)
        assertEquals("", RomajiKana.convert("").kana)
    }

    @Test
    fun romajiHandlesNAndLongVowelMark() {
        assertEquals("ん", RomajiKana.convert("n").kana)
        assertEquals("かんい", RomajiKana.convert("kanni").kana)
        assertEquals("しんぶん", RomajiKana.convert("shinbun").kana)
        assertEquals("らーめん", RomajiKana.convert("ra-men").kana)
    }

    @Test
    fun romajiKeepsIncompleteSyllablePending() {
        val partial = RomajiKana.convert("kanj")
        assertEquals("かん", partial.kana)
        assertEquals("j", partial.pending)
        assertTrue(RomajiKana.convert("k").kana.isEmpty())
        assertEquals("k", RomajiKana.convert("k").pending)
        assertEquals("ニホンゴ", RomajiKana.toKatakana("にほんご"))
        assertEquals("ニホンゴ", RomajiKana.convert("nihongo", katakana = true).kana)
    }

    @Test
    fun pinyinKeyStripsSeparatorsAndNormalizesCase() {
        assertEquals("nihao", Pinyin.key("Ni'Hao"))
        assertEquals("lv", Pinyin.key("lü"))
        assertEquals("xian", Pinyin.key("xi'an"))
        assertEquals("", Pinyin.key("  "))
    }
}
