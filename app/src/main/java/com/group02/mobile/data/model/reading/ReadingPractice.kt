package com.group02.mobile.data.model.reading

data class ReadingPractice(
    val id: String = "",
    val level: String = "",
    val title: String = "",
    val text: String = "",
    val romaji: String = "",
    val vietnamTranslation: String = ""
)

data class ReadingTokenSpan(
    val text: String,
    val isCorrect: Boolean,
    val heardText: String? = null
)

data class ReadingFeedbackItem(
    val expected: String,
    val heard: String
)

data class ReadingComparisonResult(
    val spans: List<ReadingTokenSpan>,
    val accuracyPercent: Int,
    val feedbackItems: List<ReadingFeedbackItem>,
    val recognizedText: String
)
