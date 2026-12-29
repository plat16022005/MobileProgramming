package com.group02.mobile.utils

import com.group02.mobile.data.model.srs.SrsData
import org.json.JSONObject

object LearnedWordMapper {

    fun normalizeLevel(raw: String): String = when {
        raw.startsWith("N1", ignoreCase = true) -> "N1"
        raw.startsWith("N2", ignoreCase = true) -> "N2"
        raw.startsWith("N3", ignoreCase = true) -> "N3"
        raw.startsWith("N4", ignoreCase = true) -> "N4"
        else -> "N5"
    }

    /**
     * Payload sent to NihonlishBackend when marking or updating a learned word.
     */
    fun newLearnedWordPayload(
        vocabId: String,
        level: String,
        word: String,
        hiragana: String,
        romaji: String,
        meanings: String,
        nextReviewTime: Long,
        timestamp: Long = System.currentTimeMillis(),
        repetition: Int = 0,
        interval: Int = 1,
        easeFactor: Float = 2.5f,
        isMastered: Boolean = false
    ): Map<String, Any> {
        return mapOf(
            "wordId" to vocabId,
            "level" to level,
            "word" to word,
            "hiragana" to hiragana,
            "romaji" to romaji,
            "meanings" to meanings,
            "learned" to true,
            "timestamp" to timestamp,
            "repetition" to repetition,
            "interval" to interval,
            "easeFactor" to easeFactor,
            "nextReviewTime" to nextReviewTime,
            "isMastered" to isMastered
        )
    }

    fun srsFromJson(obj: JSONObject): SrsData {
        val rawLevel = obj.optString("level").trim()
        val normalized = if (rawLevel.isNotEmpty() && !rawLevel.equals("OTHER", ignoreCase = true)) {
            normalizeLevel(rawLevel)
        } else {
            rawLevel
        }
        return SrsData(
            wordId = obj.optString("wordId"),
            level = normalized,
            word = obj.optString("word"),
            hiragana = obj.optString("hiragana"),
            romaji = obj.optString("romaji"),
            meanings = obj.optString("meanings"),
            learned = obj.optBoolean("learned", true),
            timestamp = obj.optLong("timestamp", 0L),
            repetition = obj.optInt("repetition", 0),
            interval = obj.optInt("interval", 1),
            easeFactor = obj.optDouble("easeFactor", 2.5).toFloat(),
            nextReviewTime = obj.optLong("nextReviewTime", 0L),
            isMastered = obj.optBoolean("isMastered", false)
        )
    }

    /** Legacy records (empty/OTHER level) still count as learned for any level view. */
    fun matchesLevel(item: SrsData, level: String): Boolean {
        val itemLevel = item.level.trim()
        if (itemLevel.isEmpty() || itemLevel.equals("OTHER", ignoreCase = true)) return true
        return normalizeLevel(itemLevel) == normalizeLevel(level)
    }

    fun textKey(word: String?, hiragana: String?): String {
        val w = word?.trim().orEmpty()
        val h = hiragana?.trim().orEmpty()
        return when {
            w.isNotEmpty() -> w
            h.isNotEmpty() -> h
            else -> ""
        }
    }

    fun textKeys(word: String?, hiragana: String?): Set<String> = buildSet {
        val w = word?.trim().orEmpty()
        val h = hiragana?.trim().orEmpty()
        if (w.isNotEmpty()) add(w)
        if (h.isNotEmpty()) add(h)
    }

    /**
     * True if this dictionary row is already in learned_words (by vocab id or word text).
     */
    fun isLearnedMatch(
        itemVocabId: String,
        itemWord: String,
        itemHiragana: String,
        learned: SrsData
    ): Boolean {
        if (itemVocabId.isNotEmpty() && itemVocabId == learned.wordId) return true

        val itemKeys = textKeys(itemWord, itemHiragana)
        if (itemKeys.isEmpty()) return false

        val docKeys = textKeys(learned.word, learned.hiragana)
        if (itemKeys.intersect(docKeys).isNotEmpty()) return true

        // Legacy: wordId was the Japanese surface form
        return learned.wordId in itemKeys
    }
}
