package com.group02.mobile.data.model.practice

enum class SmartPracticeMode(
    val titleVi: String,
    val subtitleVi: String,
    val jpBadge: String
) {
    MIXED(
        titleVi = "Thử thách Tổng hợp",
        subtitleVi = "Trộn nghe, điền câu, chia thể, ngữ pháp, Kanji & trái nghĩa",
        jpBadge = "総合"
    ),
    LISTENING(
        titleVi = "Luyện Nghe phản xạ",
        subtitleVi = "Ẩn mặt chữ, nghe tốc độ thường & chậm để chọn nghĩa",
        jpBadge = "聴解"
    ),
    CONTEXT_CLOZE(
        titleVi = "Điền từ vào Câu",
        subtitleVi = "Chọn đúng từ phù hợp ngữ cảnh câu song ngữ thật",
        jpBadge = "文脈"
    ),
    CONJUGATION(
        titleVi = "Chia thể Động / Tính từ",
        subtitleVi = "Trắc nghiệm hoặc gõ trực tiếp thể て, ない, た, khả năng...",
        jpBadge = "活用"
    ),
    GRAMMAR(
        titleVi = "Ngữ pháp ứng dụng",
        subtitleVi = "Nhận diện mẫu ngữ pháp qua nghĩa và câu ví dụ",
        jpBadge = "文法"
    ),
    KANJI(
        titleVi = "Kanji & Chữ dễ nhầm",
        subtitleVi = "Hán–Việt, âm On/Kun và phân biệt chữ na ná kèm mẹo nhớ",
        jpBadge = "漢字"
    ),
    SPEED_MATCH(
        titleVi = "Ghép cặp Tốc độ",
        subtitleVi = "3 vòng ghép nhanh Nhật ↔ Việt & trái nghĩa có combo",
        jpBadge = "一致"
    )
}

enum class SmartQuestionType {
    MULTIPLE_CHOICE,
    TYPING,
    SPEED_MATCH_ROUND
}

data class ClozePracticeItem(
    val sentenceId: String,
    val japanese: String,
    val vietnamese: String,
    val wordId: String,
    val targetDisplay: String,
    val targetKana: String,
    val targetMeaning: String,
    val jlpt: String?
)

data class ConjugationPracticeItem(
    val wordId: String,
    val dictionaryForm: String,
    val reading: String,
    val meaningVi: String,
    val wordClass: String,
    val displayForms: Map<String, String>,
    val readingForms: Map<String, String>,
    val jlpt: String?
)

data class SmartQuestion(
    val id: String,
    val type: SmartQuestionType,
    val categoryLabel: String,
    val prompt: String,
    val subPrompt: String = "",
    val contextJp: String = "",
    val contextVi: String = "",
    val hidePromptUntilAnswered: Boolean = false,
    val speakText: String = "",
    val correctAnswer: String = "",
    val acceptedAnswers: List<String> = emptyList(),
    val options: List<String> = emptyList(),
    val explanation: String = "",
    val allowTypingToggle: Boolean = false,
    val matchPairs: List<Pair<String, String>> = emptyList(),
    val matchSpeakMap: Map<String, String> = emptyMap()
)

data class PracticeMistake(
    val question: SmartQuestion,
    val userAnswer: String
)
