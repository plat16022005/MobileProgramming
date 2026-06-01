package com.group02.mobile.utils

import com.group02.mobile.data.model.reading.ReadingComparisonResult
import com.group02.mobile.data.model.reading.ReadingFeedbackItem
import com.group02.mobile.data.model.reading.ReadingTokenSpan

object ReadingTextComparer {

    private val punctuation = setOf('、', '。', '！', '？', '「', '」', '『', '』', '・', '…', '．', ',', '.', '!', '?', '\n')

    fun compareVocabularyWord(
        word: String,
        hiragana: String,
        romaji: String,
        recognizedText: String
    ): ReadingComparisonResult {
        val expectedDisplay = word.ifEmpty { hiragana }
        val targets = listOf(word, hiragana, romaji).filter { it.isNotBlank() }.distinct()
        val heard = recognizedText.trim()
        val isCorrect = targets.any { tokensSimilar(it, heard) }

        return ReadingComparisonResult(
            spans = listOf(
                ReadingTokenSpan(
                    text = expectedDisplay,
                    isCorrect = isCorrect,
                    heardText = heard.ifBlank { null }
                )
            ),
            accuracyPercent = if (isCorrect) 100 else 0,
            feedbackItems = if (isCorrect) {
                emptyList()
            } else {
                listOf(
                    ReadingFeedbackItem(
                        expected = expectedDisplay,
                        heard = heard.ifBlank { "(không nghe thấy)" }
                    )
                )
            },
            recognizedText = heard
        )
    }

    fun compare(originalText: String, recognizedText: String): ReadingComparisonResult {
        val expectedTokens = tokenize(originalText)
        val heardTokens = tokenize(recognizedText)
        val aligned = alignTokens(expectedTokens, heardTokens)

        val feedback = aligned
            .filter { !it.isCorrect && it.text.isNotBlank() && !isPunctuationOnly(it.text) }
            .mapNotNull { span ->
                val heard = span.heardText?.takeIf { it.isNotBlank() } ?: "(không nghe thấy)"
                ReadingFeedbackItem(expected = span.text, heard = heard)
            }

        val scorable = aligned.filter { it.text.isNotBlank() && !isPunctuationOnly(it.text) }
        val correctCount = scorable.count { it.isCorrect }
        val accuracy = if (scorable.isEmpty()) 0
        else ((correctCount * 100f) / scorable.size).toInt()

        return ReadingComparisonResult(
            spans = aligned,
            accuracyPercent = accuracy,
            feedbackItems = feedback,
            recognizedText = recognizedText.trim()
        )
    }

    fun tokenize(text: String): List<String> {
        val tokens = mutableListOf<String>()
        val buffer = StringBuilder()

        fun flush() {
            if (buffer.isNotEmpty()) {
                tokens.add(buffer.toString())
                buffer.clear()
            }
        }

        for (ch in text) {
            when {
                ch in punctuation -> {
                    flush()
                    tokens.add(ch.toString())
                }
                ch.isWhitespace() -> flush()
                else -> buffer.append(ch)
            }
        }
        flush()
        return tokens
    }

    private fun alignTokens(expected: List<String>, heard: List<String>): List<ReadingTokenSpan> {
        val n = expected.size
        val m = heard.size
        if (n == 0) return emptyList()

        val dp = Array(n + 1) { IntArray(m + 1) }
        for (i in 1..n) {
            for (j in 1..m) {
                val matchScore = if (tokensSimilar(expected[i - 1], heard[j - 1])) 2 else 0
                dp[i][j] = maxOf(
                    dp[i - 1][j - 1] + matchScore,
                    dp[i - 1][j],
                    dp[i][j - 1]
                )
            }
        }

        val result = mutableListOf<ReadingTokenSpan>()
        var i = n
        var j = m
        while (i > 0 || j > 0) {
            when {
                i > 0 && j > 0 && dp[i][j] == dp[i - 1][j - 1] + if (tokensSimilar(expected[i - 1], heard[j - 1])) 2 else 0 -> {
                    val exp = expected[i - 1]
                    val act = heard[j - 1]
                    val similar = tokensSimilar(exp, act)
                    result.add(
                        ReadingTokenSpan(
                            text = exp,
                            isCorrect = similar,
                            heardText = if (similar) act else act
                        )
                    )
                    i--
                    j--
                }
                j > 0 && (i == 0 || dp[i][j] == dp[i][j - 1]) -> {
                    j--
                }
                i > 0 -> {
                    result.add(
                        ReadingTokenSpan(
                            text = expected[i - 1],
                            isCorrect = false,
                            heardText = null
                        )
                    )
                    i--
                }
                else -> break
            }
        }
        return result.reversed()
    }

    private fun tokensSimilar(a: String, b: String): Boolean {
        if (isPunctuationOnly(a) && isPunctuationOnly(b)) return a == b
        if (isPunctuationOnly(a) || isPunctuationOnly(b)) return false

        val na = normalize(a)
        val nb = normalize(b)
        if (na.isEmpty() && nb.isEmpty()) return true
        if (na == nb) return true
        if (na.contains(nb) || nb.contains(na)) return true

        val maxLen = maxOf(na.length, nb.length)
        if (maxLen == 0) return true
        return levenshtein(na, nb).toFloat() / maxLen <= 0.4f
    }

    private fun normalize(s: String): String =
        s.replace(Regex("[\\s、。！？「」『』・…．，,.!?\"'\\-0-9０-９]"), "")

    private fun isPunctuationOnly(s: String): Boolean =
        s.all { it in punctuation || it.isWhitespace() }

    private fun levenshtein(a: String, b: String): Int {
        if (a == b) return 0
        if (a.isEmpty()) return b.length
        if (b.isEmpty()) return a.length

        val prev = IntArray(b.length + 1) { it }
        val curr = IntArray(b.length + 1)

        for (i in a.indices) {
            curr[0] = i + 1
            for (j in b.indices) {
                val cost = if (a[i] == b[j]) 0 else 1
                curr[j + 1] = minOf(
                    curr[j] + 1,
                    prev[j + 1] + 1,
                    prev[j] + cost
                )
            }
            for (k in prev.indices) prev[k] = curr[k]
        }
        return prev[b.length]
    }
}
