package com.group02.mobile.data.repository

import com.group02.mobile.data.model.content.CurriculumExercise

/**
 * Stratified random sampler for curriculum, grammar, and unit final exam sessions.
 * Ensures every session mixes diverse question types (multiple-choice, listening,
 * sentence build, JLPT ★ star order, matching pairs, speaking, typing, true/false)
 * and distinct items with shuffled options where appropriate.
 */
object ExerciseSampler {
    const val KANA_TAB_SESSION_SIZE = 12
    const val LESSON_TAB_SESSION_SIZE = 12
    const val KANJI_TAB_SESSION_SIZE = 10
    const val GRAMMAR_POINT_SESSION_SIZE = 8
    const val KAIWA_TAB_SESSION_SIZE = 10
    const val UNIT_TEST_SESSION_SIZE = 20

    private val LISTENING_TYPES = setOf(
        "listening",
        "listening_word",
        "listening_jp",
        "kana_listen_romaji",
        "kaiwa_listening"
    )

    private val HIDE_PRE_ANSWER_AUDIO_TYPES = setOf(
        "sentence_match",
        "sentence_build",
        "star_order",
        "match_pairs",
        "typing_input",
        "meaning_to_word",
        "meaning_to_kanji",
        "romaji_to_kana",
        "kana_pair",
        "kana_dakuten",
        "word_reading",
        "kanji_reading",
        "kanji_reading_on",
        "kanji_reading_kun",
        "kanji_confusable",
        "word_conjugation",
        "word_antonym",
        "grammar_cloze",
        "word_cloze",
        "kanji_in_sentence",
        "kaiwa_cloze"
    )

    private val FIXED_OPTION_ORDER_TYPES = setOf(
        "true_false",
        "typing_input",
        "speaking_practice"
    )

    fun isListeningType(questionType: String): Boolean = questionType in LISTENING_TYPES

    fun shouldHidePreAnswerAudio(questionType: String): Boolean =
        questionType in HIDE_PRE_ANSWER_AUDIO_TYPES

    fun questionTypeLabel(questionType: String, section: String): String = when (questionType) {
        // Interactive types
        "sentence_build" -> "Ghép câu"
        "star_order" -> "Điền dấu ★"
        "match_pairs" -> "Nối cặp"
        "speaking_practice" -> "Phát âm"
        "true_false" -> "Đúng / Sai"
        "typing_input" -> "Gõ cách đọc"
        // Grammar
        "grammar_cloze" -> "Điền ngữ pháp"
        "grammar_usage" -> "Nhận diện mẫu"
        "grammar_meaning" -> "Nghĩa ngữ pháp"
        "grammar_formation" -> "Cấu trúc ghép"
        "sentence_match" -> "Chọn câu Nhật"
        "sentence_vi_match" -> "Dịch câu"
        "listening_jp" -> "Nghe chọn câu"
        // Word
        "word_meaning" -> "Nghĩa từ vựng"
        "meaning_to_word" -> "Chọn từ Nhật"
        "word_reading" -> "Cách đọc"
        "word_cloze" -> "Điền vào câu"
        "listening_word" -> "Nghe chọn từ"
        "word_conjugation" -> "Chia động/tính từ"
        "word_antonym" -> "Từ trái nghĩa"
        // Kanji
        "kanji_meaning" -> "Nghĩa & Hán–Việt"
        "meaning_to_kanji" -> "Chọn Kanji"
        "kanji_reading", "kanji_reading_on" -> "Âm On"
        "kanji_reading_kun" -> "Âm Kun"
        "kanji_confusable" -> "Phân biệt Kanji"
        "kanji_compound" -> "Từ ghép"
        "kanji_in_sentence" -> "Kanji trong câu"
        "kanji_radical" -> "Bộ thủ"
        "kanji_stroke_count" -> "Số nét Kanji"
        // Kana
        "kana_to_romaji" -> "Đọc Romaji"
        "romaji_to_kana" -> "Chọn chữ cái"
        "kana_listen_romaji" -> "Nghe chọn Romaji"
        "kana_pair" -> "Cặp Hira ↔ Kata"
        "kana_dakuten" -> "Âm đục/bán đục"
        // Kaiwa
        "kaiwa_reply" -> "Phản xạ đối đáp"
        "kaiwa_listening" -> "Nghe hiểu hội thoại"
        "kaiwa_cloze" -> "Điền vào hội thoại"
        // Generic listening
        "listening" -> "Nghe hiểu"
        else -> when (section) {
            "kana" -> "Bảng chữ cái"
            "kanji" -> "Kanji"
            "grammar" -> "Ngữ pháp"
            "kaiwa" -> "Hội thoại"
            else -> "Từ vựng"
        }
    }

    /**
     * Samples up to [targetCount] exercises from [pool], spreading evenly across question types
     * (and across sections when [balanceBySection] is true for Unit Boss exams).
     * Caps heavier interactive types (speaking_practice & match_pairs) for smooth session pacing.
     */
    fun sampleDiverse(
        pool: List<CurriculumExercise>,
        targetCount: Int,
        balanceBySection: Boolean = false
    ): List<CurriculumExercise> {
        if (pool.isEmpty() || targetCount <= 0) return emptyList()
        val limit = minOf(targetCount, pool.size)

        val maxSpeaking = if (limit >= 15) 2 else 1
        val maxMatchPairs = if (limit >= 15) 2 else 1

        val typeCaps = mapOf(
            "speaking_practice" to maxSpeaking,
            "match_pairs" to maxMatchPairs
        )

        val picked = if (!balanceBySection) {
            drawRoundRobinByType(pool, limit, typeCaps)
        } else {
            val bySection = pool.groupBy { it.section }
            if (bySection.size <= 1) {
                drawRoundRobinByType(pool, limit, typeCaps)
            } else {
                val gPool = bySection["grammar"].orEmpty()
                val kPool = bySection["kanji"].orEmpty()
                val wPool = bySection["word"].orEmpty()
                val hasKanji = kPool.isNotEmpty()

                val gQuota = if (hasKanji) minOf(6, gPool.size) else minOf(8, gPool.size)
                val kQuota = if (hasKanji) minOf(5, kPool.size) else 0
                val wQuota = minOf((limit - gQuota - kQuota).coerceAtLeast(0), wPool.size)

                val typeUsed = HashMap<String, Int>()
                val selected = mutableListOf<CurriculumExercise>()
                selected.addAll(drawRoundRobinByType(gPool, gQuota, typeCaps, typeUsed))
                selected.addAll(drawRoundRobinByType(kPool, kQuota, typeCaps, typeUsed))
                selected.addAll(drawRoundRobinByType(wPool, wQuota, typeCaps, typeUsed))

                if (selected.size < limit) {
                    val usedIds = selected.map { it.id }.toHashSet()
                    val leftovers = pool.filter { it.id !in usedIds }
                    selected.addAll(drawRoundRobinByType(leftovers, limit - selected.size, typeCaps, typeUsed))
                }
                // If caps prevented reaching limit, fill without caps as fallback
                if (selected.size < limit) {
                    val usedIds = selected.map { it.id }.toHashSet()
                    val leftovers = pool.filter { it.id !in usedIds }
                    selected.addAll(drawRoundRobinByType(leftovers, limit - selected.size, emptyMap()))
                }
                selected
            }
        }

        return picked.shuffled().map { ex ->
            if (ex.questionType in FIXED_OPTION_ORDER_TYPES) ex
            else ex.copy(options = ex.options.shuffled())
        }
    }

    private fun drawRoundRobinByType(
        items: List<CurriculumExercise>,
        limit: Int,
        typeCaps: Map<String, Int> = emptyMap(),
        sharedTypeUsed: MutableMap<String, Int> = HashMap()
    ): List<CurriculumExercise> {
        if (items.isEmpty() || limit <= 0) return emptyList()

        val buckets = items
            .groupBy { it.questionType }
            .mapValues { (_, list) -> prioritizeDistinctTargets(list) }
            .toMutableMap()

        val typeKeys = buckets.keys.shuffled()
        val pointers = HashMap<String, Int>(typeKeys.size)
        for (k in typeKeys) pointers[k] = 0

        val result = ArrayList<CurriculumExercise>(limit)
        while (result.size < limit) {
            var progressed = false
            for (k in typeKeys) {
                if (result.size >= limit) break
                val cap = typeCaps[k]
                if (cap != null && (sharedTypeUsed[k] ?: 0) >= cap) continue
                val bucket = buckets[k] ?: continue
                val ptr = pointers[k] ?: 0
                if (ptr < bucket.size) {
                    result.add(bucket[ptr])
                    pointers[k] = ptr + 1
                    sharedTypeUsed[k] = (sharedTypeUsed[k] ?: 0) + 1
                    progressed = true
                }
            }
            if (!progressed) break
        }
        return result
    }

    private fun prioritizeDistinctTargets(items: List<CurriculumExercise>): List<CurriculumExercise> {
        val shuffled = items.shuffled()
        val seenTargets = HashSet<String>()
        val firstPass = ArrayList<CurriculumExercise>(shuffled.size)
        val remainder = ArrayList<CurriculumExercise>()
        for (item in shuffled) {
            if (item.targetId.isNotBlank() && seenTargets.add(item.targetId)) {
                firstPass.add(item)
            } else {
                remainder.add(item)
            }
        }
        firstPass.addAll(remainder)
        return firstPass
    }
}
