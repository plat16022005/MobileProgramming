package com.group02.mobile.utils

import com.google.firebase.firestore.DocumentSnapshot
import com.group02.mobile.data.model.srs.SrsData

object LearnedWordMapper {

    fun normalizeLevel(raw: String): String = when {
        raw.startsWith("N1", ignoreCase = true) -> "N1"
        raw.startsWith("N2", ignoreCase = true) -> "N2"
        raw.startsWith("N3", ignoreCase = true) -> "N3"
        raw.startsWith("N4", ignoreCase = true) -> "N4"
        else -> "N5"
    }

    /**
     * Document ID in learned_words = vocabId (Firestore document id in TuVung_{level}).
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

    fun srsFromDocument(doc: DocumentSnapshot): SrsData? {
        val parsed = doc.toObject(SrsData::class.java) ?: return null
        val level = doc.getString("level")?.let { normalizeLevel(it) }.orEmpty()
        return parsed.copy(
            wordId = doc.id,
            level = level.ifEmpty { parsed.level }
        )
    }

    /** Legacy docs (no level) still count as learned for any level view. */
    fun matchesLevel(doc: DocumentSnapshot, level: String): Boolean {
        val docLevel = doc.getString("level") ?: return true
        return normalizeLevel(docLevel) == normalizeLevel(level)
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
     * True if this TuVung/Jisho row is already in learned_words (by vocab id or word text).
     */
    fun isLearnedMatch(
        itemVocabId: String,
        itemWord: String,
        itemHiragana: String,
        learnedDoc: DocumentSnapshot
    ): Boolean {
        if (itemVocabId.isNotEmpty() && itemVocabId == learnedDoc.id) return true

        val itemKeys = textKeys(itemWord, itemHiragana)
        if (itemKeys.isEmpty()) return false

        val docWord = learnedDoc.getString("word").orEmpty().trim()
        val docHira = learnedDoc.getString("hiragana").orEmpty().trim()
        val docKeys = textKeys(docWord, docHira)
        if (itemKeys.intersect(docKeys).isNotEmpty()) return true

        // Legacy: document id was the Japanese surface form
        return learnedDoc.id in itemKeys
    }
}
