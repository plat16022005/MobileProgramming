package com.group02.mobile.data.model.alphabet

data class KanjiCompound(
    val word: String,
    val reading: String,
    val meaning: String
)

data class KanjiSrsState(
    val kanji: String = "",
    val level: String = "",
    val learned: Boolean = true,
    val timestamp: Long = 0L,
    val repetition: Int = 0,
    val interval: Int = 1,
    val easeFactor: Float = 2.5f,
    val nextReviewTime: Long = 0L,
    val isMastered: Boolean = false
)

enum class KanjiFilterType(val label: String) {
    ALL("Tất cả"),
    NOT_LEARNED("Chưa học"),
    DUE_REVIEW("Cần ôn"),
    LEARNED("Đã học"),
    MASTERED("Thuộc lòng")
}

enum class KanjiPracticeMode(val label: String) {
    SRS_FLASHCARD("Ôn SRS"),
    MEANING_QUIZ("Hán-Việt"),
    COMPOUND_QUIZ("Từ ghép"),
    CONFUSABLE_DRILL("Dễ nhầm")
}

data class KanjiDetail(
    val kanji: String,
    val grade: Int?,
    val strokeCount: Int?,
    val meanings: List<String>,
    val kunReadings: List<String>,
    val onReadings: List<String>,
    val jlpt: Int?,
    val unicode: String?,
    val heisigEn: String?,
    val hanViet: String = "",
    val radicals: List<String> = emptyList(),
    val mnemonic: String = "",
    val compounds: List<KanjiCompound> = emptyList(),
    val confusables: List<String> = emptyList()
)
