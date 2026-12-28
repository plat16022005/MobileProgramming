package com.group02.mobile.viewmodel

import android.app.Application
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.group02.mobile.data.model.alphabet.KanjiDetail
import com.group02.mobile.data.model.content.ConjugationLabels
import com.group02.mobile.data.model.content.RichWordDetail
import com.group02.mobile.data.model.content.WordSummary
import com.group02.mobile.data.model.grammar.Grammar
import com.group02.mobile.data.model.practice.ClozePracticeItem
import com.group02.mobile.data.model.practice.ConjugationPracticeItem
import com.group02.mobile.data.model.practice.PracticeMistake
import com.group02.mobile.data.model.practice.SmartPracticeMode
import com.group02.mobile.data.model.practice.SmartQuestion
import com.group02.mobile.data.model.practice.SmartQuestionType
import com.group02.mobile.data.repository.ContentRepository
import com.group02.mobile.data.repository.DashboardRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

class SmartPracticeViewModel(application: Application) : AndroidViewModel(application) {
    private val contentRepository = ContentRepository(application.applicationContext)
    private val db = FirebaseFirestore.getInstance()
    private val auth = FirebaseAuth.getInstance()
    private val dashboardRepository = DashboardRepository()

    private val _questions = MutableStateFlow<List<SmartQuestion>>(emptyList())
    val questions: StateFlow<List<SmartQuestion>> = _questions.asStateFlow()

    private val _currentIndex = MutableStateFlow(0)
    val currentIndex: StateFlow<Int> = _currentIndex.asStateFlow()

    private val _score = MutableStateFlow(0)
    val score: StateFlow<Int> = _score.asStateFlow()

    private val _combo = MutableStateFlow(0)
    val combo: StateFlow<Int> = _combo.asStateFlow()

    private val _bestCombo = MutableStateFlow(0)
    val bestCombo: StateFlow<Int> = _bestCombo.asStateFlow()

    private val _totalAnswered = MutableStateFlow(0)
    val totalAnswered: StateFlow<Int> = _totalAnswered.asStateFlow()

    private val _mistakes = MutableStateFlow<List<PracticeMistake>>(emptyList())
    val mistakes: StateFlow<List<PracticeMistake>> = _mistakes.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _isFinished = MutableStateFlow(false)
    val isFinished: StateFlow<Boolean> = _isFinished.asStateFlow()

    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error.asStateFlow()

    private val _isLearnedPoolTooSmall = MutableStateFlow(false)
    val isLearnedPoolTooSmall: StateFlow<Boolean> = _isLearnedPoolTooSmall.asStateFlow()

    private val _typingMode = MutableStateFlow(false)
    val typingMode: StateFlow<Boolean> = _typingMode.asStateFlow()

    private val _currentMode = MutableStateFlow(SmartPracticeMode.MIXED)
    val currentMode: StateFlow<SmartPracticeMode> = _currentMode.asStateFlow()

    private val _currentLevel = MutableStateFlow("N5")
    val currentLevel: StateFlow<String> = _currentLevel.asStateFlow()

    private val _currentCount = MutableStateFlow(10)
    val currentCount: StateFlow<Int> = _currentCount.asStateFlow()

    private var activityLogged = false

    fun toggleTypingMode() {
        _typingMode.value = !_typingMode.value
    }

    fun startSession(mode: SmartPracticeMode, level: String, count: Int) {
        _currentMode.value = mode
        _currentLevel.value = level
        _currentCount.value = count.coerceIn(5, 30)
        resetCounters()
        _isLoading.value = true
        _error.value = null
        _isLearnedPoolTooSmall.value = false
        _questions.value = emptyList()

        viewModelScope.launch {
            try {
                val built = if (level == "LEARNED") {
                    buildLearnedSession(mode, _currentCount.value)
                } else {
                    buildLevelSession(mode, level, _currentCount.value)
                }
                if (built.isEmpty()) {
                    if (level == "LEARNED") {
                        _isLearnedPoolTooSmall.value = true
                        _error.value = "Bạn cần học ít nhất 4 từ vựng (hoặc Kanji) để luyện từ kho đã học."
                    } else {
                        _error.value = "Chưa đủ dữ liệu cho chế độ này ở cấp $level."
                    }
                } else {
                    _questions.value = built
                }
            } catch (e: Exception) {
                Log.e("SmartPracticeVM", "Failed to build practice session", e)
                _error.value = "Không thể tạo bài luyện tập: ${e.message}"
            } finally {
                _isLoading.value = false
            }
        }
    }

    private fun resetCounters() {
        _currentIndex.value = 0
        _score.value = 0
        _combo.value = 0
        _bestCombo.value = 0
        _totalAnswered.value = 0
        _mistakes.value = emptyList()
        _isFinished.value = false
        activityLogged = false
    }

    private suspend fun buildLearnedSession(mode: SmartPracticeMode, count: Int): List<SmartQuestion> {
        val uid = auth.currentUser?.uid ?: return emptyList()
        val learnedWordIds = runCatching {
            db.collection("users").document(uid)
                .collection("learned_words")
                .get()
                .await()
                .documents
                .map { it.id }
        }.getOrDefault(emptyList())

        val learnedKanjiIds = runCatching {
            db.collection("users").document(uid)
                .collection("learned_kanji")
                .get()
                .await()
                .documents
                .map { it.id }
        }.getOrDefault(emptyList())

        val words = if (learnedWordIds.isNotEmpty()) {
            contentRepository.getWordsByIds(learnedWordIds.shuffled().take(60))
                .filter { it.meaningsVi.isNotBlank() }
        } else emptyList()

        val kanji = if (learnedKanjiIds.isNotEmpty()) {
            learnedKanjiIds.shuffled().take(30).mapNotNull { contentRepository.getKanjiDetail(it) }
        } else emptyList()

        if (mode == SmartPracticeMode.KANJI) {
            if (kanji.size < 4) return emptyList()
            val extraKanji = contentRepository.getRandomKanjiForPractice("N5", 20)
            return buildKanjiQuestions(kanji, extraKanji, count)
        }

        if (words.size < 4) return emptyList()
        val fallbackDistractors = contentRepository.getRandomWordsForPractice("N5", 25)
        return when (mode) {
            SmartPracticeMode.LISTENING -> buildListeningQuestions(words, fallbackDistractors, count)
            SmartPracticeMode.SPEED_MATCH -> buildSpeedMatchRounds(words, emptyList(), 3)
            else -> {
                // Mix listening + speed match + optional kanji for learned deck
                val out = mutableListOf<SmartQuestion>()
                out += buildListeningQuestions(words, fallbackDistractors, (count * 0.6f).toInt().coerceAtLeast(3))
                if (kanji.size >= 4) {
                    val extraK = contentRepository.getRandomKanjiForPractice("N5", 15)
                    out += buildKanjiQuestions(kanji, extraK, (count - out.size).coerceAtLeast(2))
                }
                if (out.size < count && words.size >= 5) {
                    out += buildSpeedMatchRounds(words, emptyList(), 1)
                }
                out.shuffled().take(count)
            }
        }
    }

    private suspend fun buildLevelSession(
        mode: SmartPracticeMode,
        level: String,
        count: Int
    ): List<SmartQuestion> {
        return when (mode) {
            SmartPracticeMode.LISTENING -> {
                val words = contentRepository.getRandomWordsForPractice(level, (count + 20).coerceAtLeast(35))
                buildListeningQuestions(words, words, count)
            }
            SmartPracticeMode.CONTEXT_CLOZE -> {
                val cloze = contentRepository.getPracticeClozeItems(level, count + 12)
                val distractors = contentRepository.getRandomWordsForPractice(level, 35)
                buildClozeQuestions(cloze, distractors, count)
            }
            SmartPracticeMode.CONJUGATION -> {
                val conj = contentRepository.getRandomConjugations(level, count + 10)
                buildConjugationQuestions(conj, count)
            }
            SmartPracticeMode.GRAMMAR -> {
                val gram = contentRepository.getRandomGrammarForPractice(level, count + 15)
                buildGrammarQuestions(gram, count)
            }
            SmartPracticeMode.KANJI -> {
                val kanji = contentRepository.getRandomKanjiForPractice(level, count + 15)
                val fallback = if (kanji.size < 10) contentRepository.getRandomKanjiForPractice("ALL", 25) else kanji
                buildKanjiQuestions(kanji, fallback, count)
            }
            SmartPracticeMode.SPEED_MATCH -> {
                val words = contentRepository.getRandomWordsForPractice(level, 30)
                val antonyms = contentRepository.getRandomAntonyms(12)
                buildSpeedMatchRounds(words, antonyms, 3)
            }
            SmartPracticeMode.MIXED -> {
                val words = contentRepository.getRandomWordsForPractice(level, 35)
                val cloze = contentRepository.getPracticeClozeItems(level, 12)
                val conj = contentRepository.getRandomConjugations(level, 12)
                val gram = contentRepository.getRandomGrammarForPractice(level, 12)
                val kanji = contentRepository.getRandomKanjiForPractice(level, 15)
                val antonyms = contentRepository.getRandomAntonyms(8)

                val bucket = mutableListOf<SmartQuestion>()
                bucket += buildListeningQuestions(words, words, 3)
                bucket += buildClozeQuestions(cloze, words, 3)
                bucket += buildConjugationQuestions(conj, 3)
                bucket += buildGrammarQuestions(gram, 3)
                bucket += buildKanjiQuestions(kanji, kanji, 3)
                bucket += buildAntonymQuestions(antonyms, words, 2)
                bucket.shuffled().take(count)
            }
        }
    }

    private fun shortMeaning(raw: String): String =
        raw.substringBefore(";").trim().ifBlank { raw.trim() }

    private fun buildListeningQuestions(
        pool: List<RichWordDetail>,
        distractorPool: List<RichWordDetail>,
        limit: Int
    ): List<SmartQuestion> {
        val allMeanings = (pool + distractorPool)
            .map { shortMeaning(it.meaningsVi) }
            .filter { it.isNotBlank() }
            .distinct()
        return pool.shuffled().take(limit).mapNotNull { w ->
            val correct = shortMeaning(w.meaningsVi)
            if (correct.isBlank()) return@mapNotNull null
            val distractors = allMeanings.filter { it != correct }.shuffled().take(3)
            val opts = (listOf(correct) + distractors).distinct().shuffled()
            if (opts.size < 2) return@mapNotNull null
            val speak = w.kana.ifEmpty { w.kanji }
            SmartQuestion(
                id = "listen_${w.id}_${System.nanoTime()}",
                type = SmartQuestionType.MULTIPLE_CHOICE,
                categoryLabel = "Nghe hiểu",
                prompt = w.displayWord,
                subPrompt = if (w.kanji.isNotEmpty() && w.kana.isNotEmpty()) w.kana else "",
                hidePromptUntilAnswered = true,
                speakText = speak,
                correctAnswer = correct,
                options = opts,
                explanation = buildString {
                    append("${w.displayWord}")
                    if (w.kanji.isNotEmpty() && w.kana.isNotEmpty()) append(" (${w.kana})")
                    append(" — ${w.meaningsVi}")
                }
            )
        }
    }

    private fun buildClozeQuestions(
        clozePool: List<ClozePracticeItem>,
        distractorWords: List<RichWordDetail>,
        limit: Int
    ): List<SmartQuestion> {
        val displayPool = (clozePool.map { it.targetDisplay } + distractorWords.map { it.displayWord })
            .filter { it.isNotBlank() }
            .distinct()
        return clozePool.shuffled().take(limit).mapNotNull { item ->
            val blanked = item.japanese.replaceFirst(item.targetDisplay, "【 ___ 】")
            if (blanked == item.japanese) return@mapNotNull null
            val distractors = displayPool.filter { it != item.targetDisplay }.shuffled().take(3)
            val opts = (listOf(item.targetDisplay) + distractors).distinct().shuffled()
            if (opts.size < 2) return@mapNotNull null
            SmartQuestion(
                id = "cloze_${item.sentenceId}_${item.wordId}",
                type = SmartQuestionType.MULTIPLE_CHOICE,
                categoryLabel = "Điền từ vào câu",
                prompt = "Chọn từ thích hợp điền vào chỗ trống",
                contextJp = blanked,
                contextVi = item.vietnamese,
                speakText = item.japanese,
                correctAnswer = item.targetDisplay,
                options = opts,
                explanation = "${item.japanese}\n→ ${item.targetDisplay} (${item.targetKana}): ${shortMeaning(item.targetMeaning)}"
            )
        }
    }

    private fun buildConjugationQuestions(
        pool: List<ConjugationPracticeItem>,
        limit: Int
    ): List<SmartQuestion> {
        val preferredKeys = listOf(
            "polite_nonpast", "polite_past", "polite_negative", "polite_past_negative",
            "te_form", "nai_form", "ta_form", "nakatta_form",
            "potential", "passive", "causative", "volitional",
            "conditional_ba", "conditional_tara"
        )
        val labelMap = ConjugationLabels.orderedKeys.toMap()
        return pool.shuffled().take(limit).mapNotNull { item ->
            val available = preferredKeys.filter { k -> !item.displayForms[k].isNullOrBlank() }
            if (available.size < 3) return@mapNotNull null
            val targetKey = available.random()
            val correctDisplay = item.displayForms[targetKey] ?: return@mapNotNull null
            val correctReading = item.readingForms[targetKey].orEmpty()
            val labelVi = labelMap[targetKey] ?: targetKey

            val otherForms = item.displayForms.entries
                .filter { it.key != targetKey && it.value.isNotBlank() && it.value != correctDisplay }
                .map { it.value }
                .distinct()
                .shuffled()
                .take(3)
            val opts = (listOf(correctDisplay) + otherForms).distinct().shuffled()
            if (opts.size < 2) return@mapNotNull null

            val accepted = listOf(correctDisplay, correctReading).filter { it.isNotBlank() }.distinct()
            val dictMeaning = shortMeaning(item.meaningVi)
            SmartQuestion(
                id = "conj_${item.wordId}_$targetKey",
                type = SmartQuestionType.MULTIPLE_CHOICE,
                categoryLabel = "Chia thể",
                prompt = item.dictionaryForm,
                subPrompt = buildString {
                    if (item.reading.isNotBlank() && item.reading != item.dictionaryForm) append("${item.reading} · ")
                    if (dictMeaning.isNotBlank()) append("$dictMeaning\n")
                    append("Đổi sang: $labelVi")
                },
                speakText = correctReading.ifBlank { correctDisplay },
                correctAnswer = correctDisplay,
                acceptedAnswers = accepted,
                options = opts,
                allowTypingToggle = true,
                explanation = "${item.dictionaryForm} → $labelVi: $correctDisplay" +
                    (if (correctReading.isNotBlank() && correctReading != correctDisplay) " ($correctReading)" else "")
            )
        }
    }

    private fun buildGrammarQuestions(
        pool: List<Grammar>,
        limit: Int
    ): List<SmartQuestion> {
        val patternPool = pool.map { it.title }.filter { it.isNotBlank() }.distinct()
        return pool.shuffled().take(limit).mapNotNull { g ->
            val correct = g.title
            if (correct.isBlank()) return@mapNotNull null
            val distractors = patternPool.filter { it != correct }.shuffled().take(3)
            val opts = (listOf(correct) + distractors).distinct().shuffled()
            if (opts.size < 2) return@mapNotNull null
            val sampleEx = g.examples.firstOrNull { it.en.isNotBlank() }
            SmartQuestion(
                id = "gram_${g.id}",
                type = SmartQuestionType.MULTIPLE_CHOICE,
                categoryLabel = "Ngữ pháp ${g.level}",
                prompt = g.shortExplanation.ifBlank { "Chọn mẫu ngữ pháp phù hợp" },
                subPrompt = if (g.formation.isNotBlank()) "Cấu trúc gợi ý: ${g.formation.take(60)}" else "",
                contextJp = sampleEx?.jp ?: "",
                contextVi = sampleEx?.en ?: "",
                speakText = sampleEx?.jp ?: "",
                correctAnswer = correct,
                options = opts,
                explanation = buildString {
                    append("${g.title}: ${g.shortExplanation}")
                    if (g.formation.isNotBlank()) append("\nCấu trúc: ${g.formation}")
                }
            )
        }
    }

    private fun buildKanjiQuestions(
        pool: List<KanjiDetail>,
        fallbackPool: List<KanjiDetail>,
        limit: Int
    ): List<SmartQuestion> {
        val combined = (pool + fallbackPool).distinctBy { it.kanji }
        val allMeanings = combined.mapNotNull { k ->
            val hv = k.hanViet.takeIf { it.isNotBlank() }
            val m = k.meanings.firstOrNull()?.takeIf { it.isNotBlank() }
            when {
                hv != null && m != null -> "$hv · $m"
                hv != null -> hv
                else -> m
            }
        }.distinct()
        val allReadings = combined.mapNotNull { k ->
            (k.onReadings + k.kunReadings).firstOrNull()?.takeIf { it.isNotBlank() }
        }.distinct()

        return pool.shuffled().take(limit).mapIndexedNotNull { idx, k ->
            val hv = k.hanViet.takeIf { it.isNotBlank() }
            val m = k.meanings.firstOrNull()?.takeIf { it.isNotBlank() }
            val explanation = buildString {
                append(k.kanji)
                if (hv != null) append(" [$hv]")
                if (m != null) append(" — ${k.meanings.joinToString("; ")}")
                if (k.onReadings.isNotEmpty()) append("\nOn: ${k.onReadings.joinToString(", ")}")
                if (k.kunReadings.isNotEmpty()) append(" · Kun: ${k.kunReadings.joinToString(", ")}")
                if (k.mnemonic.isNotBlank()) append("\nMẹo nhớ: ${k.mnemonic}")
            }

            val modePick = idx % 3
            if (modePick == 0 && k.confusables.isNotEmpty() && m != null) {
                val distractors = k.confusables.filter { it != k.kanji }.distinct().take(3)
                val extra = combined.map { it.kanji }.filter { it != k.kanji && it !in distractors }.shuffled().take(3 - distractors.size)
                val opts = (listOf(k.kanji) + distractors + extra).distinct().shuffled()
                if (opts.size < 2) return@mapIndexedNotNull null
                SmartQuestion(
                    id = "kanji_cf_${k.kanji}",
                    type = SmartQuestionType.MULTIPLE_CHOICE,
                    categoryLabel = "Phân biệt Kanji",
                    prompt = hv?.let { "$it ($m)" } ?: m,
                    subPrompt = "Chọn đúng chữ Hán (cẩn thận chữ dễ nhầm!)",
                    speakText = k.kunReadings.firstOrNull()?.replace(".", "")?.replace("-", "") ?: k.kanji,
                    correctAnswer = k.kanji,
                    options = opts,
                    explanation = explanation
                )
            } else if (modePick == 1 && (k.onReadings.isNotEmpty() || k.kunReadings.isNotEmpty())) {
                val isOn = k.onReadings.isNotEmpty()
                val correct = if (isOn) k.onReadings.first() else k.kunReadings.first()
                val distractors = allReadings.filter { it != correct }.shuffled().take(3)
                val opts = (listOf(correct) + distractors).distinct().shuffled()
                if (opts.size < 2) return@mapIndexedNotNull null
                SmartQuestion(
                    id = "kanji_rd_${k.kanji}",
                    type = SmartQuestionType.MULTIPLE_CHOICE,
                    categoryLabel = if (isOn) "Âm On Kanji" else "Âm Kun Kanji",
                    prompt = k.kanji,
                    subPrompt = if (isOn) "Chọn âm On (Onyomi)" else "Chọn âm Kun (Kunyomi)",
                    speakText = correct.replace(".", "").replace("-", ""),
                    correctAnswer = correct,
                    options = opts,
                    explanation = explanation
                )
            } else {
                val correct = when {
                    hv != null && m != null -> "$hv · $m"
                    hv != null -> hv
                    m != null -> m
                    else -> return@mapIndexedNotNull null
                }
                val distractors = allMeanings.filter { it != correct }.shuffled().take(3)
                val opts = (listOf(correct) + distractors).distinct().shuffled()
                if (opts.size < 2) return@mapIndexedNotNull null
                SmartQuestion(
                    id = "kanji_mv_${k.kanji}",
                    type = SmartQuestionType.MULTIPLE_CHOICE,
                    categoryLabel = "Kanji · Hán–Việt",
                    prompt = k.kanji,
                    subPrompt = "Chọn âm Hán–Việt & nghĩa đúng",
                    speakText = k.kunReadings.firstOrNull()?.replace(".", "")?.replace("-", "") ?: k.kanji,
                    correctAnswer = correct,
                    options = opts,
                    explanation = explanation
                )
            }
        }
    }

    private fun buildAntonymQuestions(
        antonyms: List<Pair<WordSummary, WordSummary>>,
        fallbackWords: List<RichWordDetail>,
        limit: Int
    ): List<SmartQuestion> {
        val wordPool = (antonyms.flatMap { listOf(it.first.displayText, it.second.displayText) } +
            fallbackWords.map { it.displayWord }).distinct()
        return antonyms.shuffled().take(limit).mapNotNull { (a, b) ->
            val distractors = wordPool.filter { it != b.displayText && it != a.displayText }.shuffled().take(3)
            val opts = (listOf(b.displayText) + distractors).distinct().shuffled()
            if (opts.size < 2) return@mapNotNull null
            SmartQuestion(
                id = "ant_${a.id}_${b.id}",
                type = SmartQuestionType.MULTIPLE_CHOICE,
                categoryLabel = "Từ trái nghĩa",
                prompt = a.displayText,
                subPrompt = "${shortMeaning(a.meaningsVi)}\nChọn từ trái nghĩa",
                speakText = a.kana.ifBlank { a.kanji },
                correctAnswer = b.displayText,
                options = opts,
                explanation = "${a.displayText} (${shortMeaning(a.meaningsVi)}) ↔ ${b.displayText} (${shortMeaning(b.meaningsVi)})"
            )
        }
    }

    private fun buildSpeedMatchRounds(
        words: List<RichWordDetail>,
        antonyms: List<Pair<WordSummary, WordSummary>>,
        rounds: Int
    ): List<SmartQuestion> {
        val result = mutableListOf<SmartQuestion>()
        val shuffledWords = words.filter { it.meaningsVi.isNotBlank() }.shuffled()
        var wordCursor = 0

        for (r in 0 until rounds) {
            if (r == rounds - 1 && antonyms.size >= 5) {
                val chosen = antonyms.shuffled().take(5)
                val pairs = chosen.map { (a, b) -> a.displayText to b.displayText }
                val speakMap = chosen.associate { (a, _) -> a.displayText to a.kana.ifBlank { a.kanji } }
                result.add(
                    SmartQuestion(
                        id = "match_ant_$r",
                        type = SmartQuestionType.SPEED_MATCH_ROUND,
                        categoryLabel = "Ghép cặp Trái nghĩa · Vòng ${r + 1}/$rounds",
                        prompt = "Ghép các cặp từ trái nghĩa",
                        matchPairs = pairs,
                        matchSpeakMap = speakMap
                    )
                )
            } else {
                val slice = shuffledWords.drop(wordCursor).take(5).ifEmpty {
                    shuffledWords.take(5)
                }
                wordCursor += slice.size
                if (slice.size >= 4) {
                    val pairs = slice.map { it.displayWord to shortMeaning(it.meaningsVi) }
                        .distinctBy { it.first }
                        .distinctBy { it.second }
                    if (pairs.size >= 3) {
                        val speakMap = slice.associate { it.displayWord to it.kana.ifBlank { it.kanji } }
                        result.add(
                            SmartQuestion(
                                id = "match_vocab_$r",
                                type = SmartQuestionType.SPEED_MATCH_ROUND,
                                categoryLabel = "Ghép cặp Nhật ↔ Việt · Vòng ${r + 1}/$rounds",
                                prompt = "Chạm ghép từ tiếng Nhật với nghĩa đúng",
                                matchPairs = pairs,
                                matchSpeakMap = speakMap
                            )
                        )
                    }
                }
            }
        }
        return result
    }

    fun submitAnswer(question: SmartQuestion, isCorrect: Boolean, userAnswer: String) {
        _totalAnswered.value += 1
        if (isCorrect) {
            _score.value += 1
            val nextCombo = _combo.value + 1
            _combo.value = nextCombo
            if (nextCombo > _bestCombo.value) _bestCombo.value = nextCombo
        } else {
            _combo.value = 0
            _mistakes.value = _mistakes.value + PracticeMistake(question, userAnswer)
        }
    }

    fun recordSpeedMatchRound(matchedCount: Int, wrongAttempts: Int) {
        _totalAnswered.value += matchedCount
        _score.value += (matchedCount - wrongAttempts.coerceAtMost(matchedCount))
        if (wrongAttempts == 0) {
            val nextCombo = _combo.value + 1
            _combo.value = nextCombo
            if (nextCombo > _bestCombo.value) _bestCombo.value = nextCombo
        } else {
            _combo.value = 0
        }
    }

    fun advanceQuestion() {
        val next = _currentIndex.value + 1
        if (next >= _questions.value.size) {
            _isFinished.value = true
            logActivityIfNeeded()
        } else {
            _currentIndex.value = next
        }
    }

    fun retryMistakes() {
        val missed = _mistakes.value.map { it.question }.distinctBy { it.id }
        if (missed.isEmpty()) return
        resetCounters()
        _questions.value = missed.shuffled()
    }

    private fun logActivityIfNeeded() {
        if (activityLogged) return
        val uid = auth.currentUser?.uid ?: return
        val total = _totalAnswered.value
        if (total <= 0) return
        activityLogged = true
        viewModelScope.launch {
            runCatching {
                dashboardRepository.recordActivity(
                    uid = uid,
                    isReview = true,
                    isCorrect = _score.value >= (total / 2),
                    activityCount = total
                )
            }
        }
    }
}
