package com.group02.mobile.utils

/**
 * Tách câu trả lời Hanabi (Nhật + Việt) để TTS chỉ đọc phần tiếng Nhật.
 */
object HanabiResponseParser {

    data class ParsedResponse(
        val japanese: String,
        val vietnamese: String,
        val raw: String = ""
    )

    private val vietnameseDiacritic = Regex("[àáảãạăằắẳẵặâầấẩẫậèéẻẽẹêềếểễệìíỉĩịòóỏõọôồốổỗơờớởỡùúủũụưừứửữựỳýỷỹỵđÀÁẢÃẠĂẰẮẳẴẶÂẦẤẨẪẬÈÉẺẼẸÊỀẾỂỄỆÌÍỈĨỊÒÓỎÕỌÔỒỐỔỖƠỜỚỞỠÙÚỦŨỤƯỪỨỬỮỰỲÝỶỸỴĐ]")
    private val japaneseChar = Regex("[\\p{IsHan}\\p{IsHiragana}\\p{IsKatakana}ー々〻]")
    private val translationHeader = Regex(
        """^\s*(\(?(Bản dịch|Dịch|Nghĩa|Tiếng Việt|Ý nghĩa)\)?\s*[:：\-–—]?)""",
        RegexOption.IGNORE_CASE
    )

    fun parse(raw: String): ParsedResponse {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return ParsedResponse("", "", raw)

        parseTagged(trimmed)?.let { return it.copy(raw = raw) }

        val bySeparator = splitBySeparator(trimmed)
        if (bySeparator != null) return bySeparator.copy(raw = raw)

        val byLines = splitByLines(trimmed)
        return byLines.copy(raw = raw)
    }

    fun japaneseForSpeech(raw: String): String {
        val jp = parse(raw).japanese.trim()
        return stripVietnameseInParentheses(jp).ifBlank { raw.trim() }
    }

    private fun parseTagged(text: String): ParsedResponse? {
        val jpMatch = Regex("""\[JAPANESE\]\s*([\s\S]*?)\s*\[/JAPANESE\]""", RegexOption.IGNORE_CASE)
            .find(text)
        val viMatch = Regex("""\[VIETNAMESE\]\s*([\s\S]*?)\s*\[/VIETNAMESE\]""", RegexOption.IGNORE_CASE)
            .find(text)
        if (jpMatch == null && viMatch == null) return null

        return ParsedResponse(
            japanese = jpMatch?.groupValues?.get(1)?.trim().orEmpty(),
            vietnamese = viMatch?.groupValues?.get(1)?.trim().orEmpty()
        )
    }

    private fun splitBySeparator(text: String): ParsedResponse? {
        val parts = text.split(
            Regex("""\n\s*[-—]{2,}\s*\n"""),
            limit = 2
        )
        if (parts.size == 2) {
            return classifyParts(parts[0].trim(), parts[1].trim())
        }
        return null
    }

    private fun splitByLines(text: String): ParsedResponse {
        val japaneseLines = mutableListOf<String>()
        val vietnameseLines = mutableListOf<String>()
        var inVietnameseBlock = false

        for (line in text.lines()) {
            val trimmed = line.trim()
            if (trimmed.isEmpty()) continue

            if (translationHeader.containsMatchIn(trimmed)) {
                inVietnameseBlock = true
                val afterHeader = trimmed.replace(translationHeader, "").trim()
                if (afterHeader.isNotBlank()) vietnameseLines.add(afterHeader)
                continue
            }

            val lineKind = classifyLine(trimmed)
            when {
                lineKind == LineKind.VIETNAMESE -> {
                    inVietnameseBlock = true
                    vietnameseLines.add(trimmed)
                }
                lineKind == LineKind.JAPANESE -> {
                    japaneseLines.add(stripVietnameseInParentheses(trimmed))
                }
                inVietnameseBlock -> vietnameseLines.add(trimmed)
                else -> japaneseLines.add(stripVietnameseInParentheses(trimmed))
            }
        }

        return ParsedResponse(
            japanese = japaneseLines.joinToString("\n").trim(),
            vietnamese = vietnameseLines.joinToString("\n").trim()
        )
    }

    private fun classifyParts(first: String, second: String): ParsedResponse {
        val firstJp = japaneseScore(first) >= vietnameseScore(first)
        return if (firstJp) {
            ParsedResponse(japanese = first, vietnamese = second)
        } else {
            ParsedResponse(japanese = second, vietnamese = first)
        }
    }

    private enum class LineKind { JAPANESE, VIETNAMESE, MIXED }

    private fun classifyLine(line: String): LineKind {
        val jp = japaneseScore(line)
        val vi = vietnameseScore(line)
        return when {
            jp > vi && jp >= 1 -> LineKind.JAPANESE
            vi > jp && vi >= 3 -> LineKind.VIETNAMESE
            jp >= 1 && vi >= 3 -> LineKind.MIXED
            jp >= 1 -> LineKind.JAPANESE
            vi >= 3 -> LineKind.VIETNAMESE
            else -> LineKind.JAPANESE
        }
    }

    private fun japaneseScore(text: String): Int =
        japaneseChar.findAll(text).count()

    private fun vietnameseScore(text: String): Int {
        var score = vietnameseDiacritic.findAll(text).count()
        if (translationHeader.containsMatchIn(text)) score += 5
        return score
    }

    private fun stripVietnameseInParentheses(text: String): String {
        return text.replace(Regex("\\([^)]*\\)")) { match ->
            val inner = match.value.removeSurrounding("(", ")")
            if (vietnameseScore(inner) > japaneseScore(inner)) "" else match.value
        }.replace(Regex("\\s+"), " ").trim()
    }
}
