package com.group02.mobile.utils

object RomajiUtils {
    private val trigraphs = mapOf(
        "kya" to "きゃ", "kyu" to "きゅ", "kyo" to "きょ",
        "sha" to "しゃ", "shu" to "しゅ", "sho" to "しょ",
        "cha" to "ちゃ", "chu" to "ちゅ", "cho" to "ちょ",
        "nya" to "にゃ", "nyu" to "にゅ", "nyo" to "にょ",
        "hya" to "ひゃ", "hyu" to "ひゅ", "hyo" to "ひょ",
        "mya" to "みゃ", "myu" to "みゅ", "myo" to "みょ",
        "rya" to "りゃ", "ryu" to "りゅ", "ryo" to "りょ",
        "gya" to "ぎゃ", "gyu" to "ぎゅ", "gyo" to "ぎょ",
        "jya" to "じゃ", "jyu" to "じゅ", "jyo" to "じょ",
        "bya" to "びゃ", "byu" to "びゅ", "byo" to "びょ",
        "pya" to "ぴゃ", "pyu" to "ぴゅ", "pyo" to "ぴょ",
        "shi" to "し", "chi" to "ち", "tsu" to "つ",
        "sya" to "しゃ", "syu" to "しゅ", "syo" to "しょ",
        "tya" to "ちゃ", "tyu" to "ちゅ", "tyo" to "ちょ",
        "dja" to "じゃ", "dju" to "じゅ", "djo" to "じょ"
    )

    private val digraphs = mapOf(
        "ka" to "か", "ki" to "き", "ku" to "く", "ke" to "け", "ko" to "こ",
        "sa" to "さ", "si" to "し", "su" to "す", "se" to "せ", "so" to "そ",
        "ta" to "た", "ti" to "ち", "tu" to "つ", "te" to "て", "to" to "と",
        "na" to "な", "ni" to "に", "nu" to "ぬ", "ne" to "ね", "no" to "の",
        "ha" to "は", "hi" to "ひ", "fu" to "ふ", "hu" to "ふ", "he" to "へ", "ho" to "ほ",
        "ma" to "ま", "mi" to "み", "mu" to "む", "me" to "め", "mo" to "も",
        "ya" to "や", "yu" to "ゆ", "yo" to "よ",
        "ra" to "ら", "ri" to "り", "ru" to "る", "re" to "れ", "ro" to "ろ",
        "wa" to "わ", "wi" to "ゐ", "we" to "ゑ", "wo" to "を",
        "ga" to "が", "gi" to "ぎ", "gu" to "ぐ", "ge" to "げ", "go" to "ご",
        "za" to "ざ", "zi" to "じ", "ji" to "じ", "zu" to "ず", "ze" to "ぜ", "zo" to "ぞ",
        "da" to "だ", "di" to "ぢ", "du" to "づ", "de" to "で", "do" to "ど",
        "ba" to "ば", "bi" to "び", "bu" to "ぶ", "be" to "べ", "bo" to "ぼ",
        "pa" to "ぱ", "pi" to "ぴ", "pu" to "ぷ", "pe" to "ぺ", "po" to "ぽ",
        "ja" to "じゃ", "ju" to "じゅ", "jo" to "じょ",
        "fa" to "ふぁ", "fi" to "ふぃ", "fe" to "ふぇ", "fo" to "ふぉ",
        "nn" to "ん", "n'" to "ん"
    )

    private val vowels = mapOf(
        "a" to "あ", "i" to "い", "u" to "う", "e" to "え", "o" to "お"
    )

    private val vowelChars = setOf('a', 'i', 'u', 'e', 'o')

    /**
     * Converts Romaji input to Hiragana, supporting yōon, double-consonant sokuon (っ),
     * Hepburn/Kunrei variants (shi/si, chi/ti, tsu/tu, fu/hu, ji/zi), and nasal ん.
     */
    fun toHiragana(romaji: String): String {
        val input = romaji.lowercase().trim()
        val result = StringBuilder()
        var i = 0
        while (i < input.length) {
            val c = input[i]

            // Handle double consonants -> sokuon っ (e.g., kk, tt, pp, ss, tch)
            if (i + 1 < input.length && c.isLetter() && c !in vowelChars && c != 'n') {
                val next = input[i + 1]
                if (next == c || (c == 't' && i + 2 < input.length && next == 'c' && input[i + 2] == 'h')) {
                    result.append('っ')
                    i += 1
                    continue
                }
            }

            // 3-char match
            if (i + 2 < input.length) {
                val tri = input.substring(i, i + 3)
                val mapped = trigraphs[tri]
                if (mapped != null) {
                    result.append(mapped)
                    i += 3
                    continue
                }
            }

            // 2-char match
            if (i + 1 < input.length) {
                val di = input.substring(i, i + 2)
                val mapped = digraphs[di]
                if (mapped != null) {
                    result.append(mapped)
                    i += 2
                    continue
                }
            }

            // Single 'n' before non-vowel/non-y consonant or end-of-string -> ん
            if (c == 'n') {
                val next = input.getOrNull(i + 1)
                if (next == null || (next !in vowelChars && next != 'y')) {
                    result.append('ん')
                    i += 1
                    continue
                }
            }

            // Single vowel
            val v = vowels[c.toString()]
            if (v != null) {
                result.append(v)
            } else {
                result.append(c)
            }
            i += 1
        }
        return result.toString()
    }

    /**
     * Converts Katakana characters (ァ-ヶ) to Hiragana (ぁ-ゖ).
     */
    fun katakanaToHiragana(text: String): String {
        val sb = StringBuilder(text.length)
        for (ch in text) {
            if (ch in '\u30A1'..'\u30F6') {
                sb.append((ch.code - 0x60).toChar())
            } else {
                sb.append(ch)
            }
        }
        return sb.toString()
    }

    /**
     * Normalizes Japanese or Romaji text for forgiving speech/typing comparison.
     */
    fun normalizeJapaneseForMatch(text: String): String {
        val stripped = text
            .replace(Regex("""[。、！？「」『』（）()\[\]【】・.,!?\-\s　]"""), "")
            .lowercase()
        return katakanaToHiragana(stripped)
    }
}
