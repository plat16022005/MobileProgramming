package com.group02.mobile.data.model.content

import com.group02.mobile.data.model.alphabet.KanjiDetail
import com.group02.mobile.data.model.grammar.Grammar

data class FuriganaSegment(
    val ruby: String,
    val rt: String? = null
)

data class PitchAccent(
    val positions: List<Int>,
    val moraCount: Int
) {
    /**
     * Human-readable Vietnamese label for the primary Tokyo pitch-accent pattern.
     */
    fun patternLabelVi(): String {
        val pos = positions.firstOrNull() ?: return "Chưa rõ"
        return when {
            pos == 0 -> "Heiban · Bằng [0]"
            pos == 1 -> "Atamadaka · Đầu cao [1]"
            moraCount > 0 && pos >= moraCount -> "Odaka · Cuối cao [$pos]"
            else -> "Nakadaka · Giữa cao [$pos]"
        }
    }

    /**
     * Short badge string like `[0]`, `[1]`, `[2]`.
     */
    fun badgeText(): String {
        val pos = positions.firstOrNull() ?: return ""
        return "[$pos]"
    }
}

data class WordSense(
    val glosses: List<String>,
    val pos: List<String> = emptyList(),
    val info: List<String> = emptyList()
)

data class SentenceItem(
    val id: String,
    val japanese: String,
    val vietnamese: String,
    val curated: Boolean = false,
    val words: List<WordSummary> = emptyList()
)

data class WordSummary(
    val id: String,
    val kanji: String,
    val kana: String,
    val meaningsVi: String,
    val jlpt: String? = null
) {
    val displayText: String get() = kanji.ifEmpty { kana }
}

data class RelatedWordItem(
    val targetId: String,
    val text: String,
    val reading: String,
    val meaningsVi: String,
    val relation: String,
    val jlpt: String? = null
)

data class GrammarSummary(
    val id: String,
    val level: String,
    val pattern: String,
    val meaningVi: String
)

data class AtejiItem(
    val wordId: String,
    val text: String,
    val reading: String,
    val meaningsVi: String,
    val jlpt: String? = null
)

data class KanaDbInfo(
    val character: String,
    val script: String,
    val romaji: String,
    val romajiAlt: List<String>,
    val type: String,
    val strokeCount: Int?
)

data class ConjugationTable(
    val id: String,
    val dictionaryForm: String,
    val reading: String,
    val wordClass: String,
    val displayForms: Map<String, String>,
    val readingForms: Map<String, String>
) {
    fun classLabelVi(): String = when {
        wordClass == "v1" -> "Động từ nhóm 2 (Ichidan)"
        wordClass.startsWith("v5") -> "Động từ nhóm 1 (Godan)"
        wordClass == "vk" -> "Động từ bất quy tắc (来る)"
        wordClass.startsWith("vs") -> "Động từ bất quy tắc (する)"
        wordClass.startsWith("adj-i") -> "Tính từ đuôi い"
        wordClass == "adj-na" -> "Tính từ đuôi な"
        else -> wordClass
    }
}

data class RichWordDetail(
    val id: String,
    val kanji: String,
    val kana: String,
    val allKanji: List<String> = emptyList(),
    val allKana: List<String> = emptyList(),
    val jlpt: String? = null,
    val isCommon: Boolean = false,
    val meaningsVi: String = "",
    val senses: List<WordSense> = emptyList(),
    val posList: List<String> = emptyList(),
    val pitch: PitchAccent? = null,
    val furigana: List<FuriganaSegment> = emptyList(),
    val freqRank: Int? = null,
    val isAteji: Boolean = false,
    val sentences: List<SentenceItem> = emptyList(),
    val kanjiChars: List<KanjiSummary> = emptyList(),
    val conjugation: ConjugationTable? = null,
    val relatedWords: List<RelatedWordItem> = emptyList(),
    val relatedGrammar: List<GrammarSummary> = emptyList()
) {
    val displayWord: String
        get() = kanji.ifEmpty { kana }
}

data class KanjiSummary(
    val character: String,
    val jlpt: String? = null,
    val strokeCount: Int? = null,
    val meaningsVi: String = ""
)

data class KanjiStrokeData(
    val character: String,
    val strokeCount: Int,
    val paths: List<String>
)

data class RadicalItem(
    val radical: String,
    val strokeCount: Int,
    val classicalNumber: Int?,
    val meaningsVi: String,
    val kanjiList: List<String>
)

data class CounterWordItem(
    val wordId: String,
    val text: String,
    val reading: String,
    val meaningsVi: String,
    val jlpt: String? = null
)

data class ExpressionItem(
    val id: String,
    val text: String,
    val reading: String,
    val meaningsVi: String,
    val isCommon: Boolean = false,
    val jlpt: String? = null
)

data class CurriculumLesson(
    val id: String,
    val unitId: String,
    val level: String,
    val lessonOrder: Int,
    val titleVi: String,
    val summaryVi: String,
    val wordCount: Int,
    val kanjiCount: Int,
    val grammarCount: Int,
    val kanaCount: Int = 0
)

data class CurriculumUnit(
    val id: String,
    val level: String,
    val unitOrder: Int,
    val titleVi: String,
    val titleJp: String,
    val descriptionVi: String,
    val lessons: List<CurriculumLesson>
)

data class CurriculumExercise(
    val id: String,
    val lessonId: String,
    val unitId: String,
    val section: String,
    val targetId: String,
    val order: Int,
    val questionType: String,
    val prompt: String,
    val subPrompt: String,
    val contextJp: String,
    val contextVi: String,
    val speakText: String,
    val correctAnswer: String,
    val options: List<String>,
    val explanation: String
)

data class KaiwaLine(
    val speaker: String,
    val roleVi: String,
    val jp: String,
    val kana: String,
    val romaji: String,
    val vi: String,
    val highlight: String = ""
)

data class KaiwaKeyPhrase(
    val jp: String,
    val kana: String,
    val vi: String
)

data class LessonKaiwaDialogue(
    val id: String,
    val lessonId: String,
    val order: Int,
    val titleVi: String,
    val situationVi: String,
    val lines: List<KaiwaLine>,
    val keyPhrases: List<KaiwaKeyPhrase>
)

data class DailyKaiwaSpotlight(
    val jp: String,
    val kana: String,
    val romaji: String,
    val vi: String,
    val topicVi: String
)

sealed class UnitCounterChallenge {
    abstract val uniqueKey: String

    data class DrawCharacter(
        val targetChar: String,
        val hanViet: String,
        val meaningVi: String,
        val radicals: List<String>,
        val strokeCount: Int?,
        val isKana: Boolean = false
    ) : UnitCounterChallenge() {
        override val uniqueKey: String get() = "draw:$targetChar"
    }

    data class SpeakKaiwa(
        val jp: String,
        val kana: String,
        val romaji: String,
        val vi: String,
        val situationVi: String
    ) : UnitCounterChallenge() {
        override val uniqueKey: String get() = "speak:$jp"
    }
}

data class LessonContent(
    val lesson: CurriculumLesson,
    val unit: CurriculumUnit?,
    val words: List<RichWordDetail>,
    val kanji: List<KanjiDetail>,
    val grammar: List<Grammar>,
    val kana: List<KanaDbInfo> = emptyList(),
    val exercises: List<CurriculumExercise> = emptyList(),
    val grammarExercisesById: Map<String, List<CurriculumExercise>> = emptyMap(),
    val kaiwa: List<LessonKaiwaDialogue> = emptyList()
)

data class PlacementQuestion(
    val id: String,
    val slotNumber: Int,
    val band: String,
    val skill: String,
    val questionType: String,
    val prompt: String,
    val subPrompt: String,
    val contextJp: String,
    val contextVi: String,
    val speakText: String,
    val correctAnswer: String,
    val options: List<String>,
    val explanation: String
)

data class PlacementBandScore(
    val band: String,
    val label: String,
    val correct: Int,
    val total: Int,
    val requiredToPass: Int
) {
    val passed: Boolean get() = correct >= requiredToPass
}

data class PlacementResult(
    val assignedLevel: String,
    val totalCorrect: Int,
    val totalAnswered: Int,
    val totalQuestions: Int,
    val stoppedEarly: Boolean,
    val bandScores: List<PlacementBandScore>
)

object ConjugationLabels {
    val orderedKeys: List<Pair<String, String>> = listOf(
        "dictionary" to "Thể từ điển",
        "polite_nonpast" to "Lịch sự (hiện tại/tương lai)",
        "polite_past" to "Lịch sự (quá khứ)",
        "polite_negative" to "Lịch sự (phủ định)",
        "polite_past_negative" to "Lịch sự (quá khứ phủ định)",
        "te_form" to "Thể て",
        "nai_form" to "Thể ない (phủ định)",
        "ta_form" to "Thể た (quá khứ)",
        "nakatta_form" to "Thể なかった (QK phủ định)",
        "attributive" to "Dạng bổ nghĩa danh từ",
        "potential" to "Thể khả năng",
        "passive" to "Thể bị động",
        "causative" to "Thể sai khiến",
        "imperative" to "Thể mệnh lệnh",
        "volitional" to "Thể ý chí",
        "conditional_ba" to "Điều kiện (ば)",
        "conditional_tara" to "Điều kiện (たら)"
    )
}

object PosLabels {
    private val map = mapOf(
        "n" to "Danh từ",
        "n-adv" to "Danh từ trạng ngữ",
        "n-suf" to "Hậu tố danh từ",
        "n-pref" to "Tiền tố danh từ",
        "n-t" to "Danh từ thời gian",
        "pn" to "Đại từ",
        "v1" to "Động từ nhóm 2",
        "v5u" to "Động từ nhóm 1",
        "v5k" to "Động từ nhóm 1",
        "v5g" to "Động từ nhóm 1",
        "v5s" to "Động từ nhóm 1",
        "v5t" to "Động từ nhóm 1",
        "v5n" to "Động từ nhóm 1",
        "v5b" to "Động từ nhóm 1",
        "v5m" to "Động từ nhóm 1",
        "v5r" to "Động từ nhóm 1",
        "v5r-i" to "Động từ bất quy tắc",
        "v5k-s" to "Động từ nhóm 1 (đặc biệt)",
        "v5u-s" to "Động từ nhóm 1 (đặc biệt)",
        "v5aru" to "Động từ nhóm 1 (đặc biệt)",
        "vk" to "Động từ 来る",
        "vs" to "Danh từ + する",
        "vs-i" to "Động từ する",
        "vt" to "Tha động từ",
        "vi" to "Tự động từ",
        "adj-i" to "Tính từ い",
        "adj-ix" to "Tính từ いい",
        "adj-na" to "Tính từ な",
        "adj-no" to "Tính từ の",
        "adj-pn" to "Liên thể từ",
        "adv" to "Trạng từ",
        "adv-to" to "Trạng từ + と",
        "conj" to "Liên từ",
        "prt" to "Trợ từ",
        "int" to "Thán từ",
        "exp" to "Biểu đạt / cụm từ",
        "ctr" to "Lượng từ",
        "pref" to "Tiền tố",
        "suf" to "Hậu tố",
        "aux" to "Trợ động từ",
        "aux-v" to "Trợ động từ",
        "aux-adj" to "Trợ tính từ",
        "num" to "Số từ",
        "on-mim" to "Từ tượng thanh/tượng hình",
        "uk" to "Thường viết kana"
    )

    fun labelVi(code: String): String = map[code] ?: code
}
