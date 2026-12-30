package com.group02.mobile.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.google.firebase.auth.FirebaseAuth
import com.group02.mobile.data.model.srs.SrsData
import com.group02.mobile.data.remote.NihonlishBackendClient
import com.group02.mobile.data.remote.StudySyncBus
import com.group02.mobile.data.remote.StudySyncEvent
import com.group02.mobile.data.repository.ContentRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

/**
 * Daily lesson & review ViewModel backed by local `nihonlish_content.db` for new words
 * and NihonlishBackend for all user progress (`learned_words`, `daily_plans`).
 */
class ReviewViewModel(application: Application) : AndroidViewModel(application) {
    private val contentRepository = ContentRepository(application.applicationContext)
    private val auth = FirebaseAuth.getInstance()

    private val _wordsToReview = MutableStateFlow<List<SrsData>>(emptyList())
    val wordsToReview: StateFlow<List<SrsData>> = _wordsToReview

    private val _learnedWordsPool = MutableStateFlow<List<SrsData>>(emptyList())
    val learnedWordsPool: StateFlow<List<SrsData>> = _learnedWordsPool

    private val _dailyNewWords = MutableStateFlow<List<SrsData>>(emptyList())
    val dailyNewWords: StateFlow<List<SrsData>> = _dailyNewWords

    private val _learnedDailyWordIds = MutableStateFlow<Set<String>>(emptySet())
    val learnedDailyWordIds: StateFlow<Set<String>> = _learnedDailyWordIds

    private val _newWordsToday = MutableStateFlow(0)
    val newWordsToday: StateFlow<Int> = _newWordsToday

    private val _masteredCount = MutableStateFlow(0)
    val masteredCount: StateFlow<Int> = _masteredCount

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading

    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error

    private var syncJob: Job? = null

    fun startLearnedWordsSync() {
        if (auth.currentUser == null) return
        if (syncJob == null) {
            refreshLearnedSummary()
            syncJob = viewModelScope.launch {
                StudySyncBus.events.collect { event ->
                    if (event == StudySyncEvent.LEARNED_WORDS) {
                        refreshLearnedSummary()
                    }
                }
            }
        }
    }

    private fun refreshLearnedSummary() {
        if (auth.currentUser == null) return
        viewModelScope.launch {
            try {
                val allWords = NihonlishBackendClient.getLearnedWords()
                syncDailyProgressFromLearned(allWords)
                updateLearnedWordsPool(allWords)
            } catch (_: Exception) {
                // Keep existing state on transient error
            }
        }
    }

    private suspend fun updateLearnedWordsPool(allWords: List<SrsData>) {
        if (allWords.isEmpty()) {
            _learnedWordsPool.value = emptyList()
            return
        }
        val currentTime = System.currentTimeMillis()
        val due = allWords.filter { !it.isMastered && it.nextReviewTime <= currentTime }
        val others = allWords.filter { it.isMastered || it.nextReviewTime > currentTime }
        val ordered = due + others
        val missingIds = ordered.filter { it.meanings.isBlank() }.take(30).map { it.wordId }
        val dbFallback = if (missingIds.isNotEmpty()) {
            runCatching { contentRepository.getWordsByIds(missingIds).associateBy { it.id } }
                .getOrDefault(emptyMap())
        } else emptyMap()
        _learnedWordsPool.value = ordered.map { w ->
            val fb = dbFallback[w.wordId]
            if (w.meanings.isBlank() && fb != null) w.copy(meanings = fb.meaningsVi) else w
        }
    }

    fun stopLearnedWordsSync() {
        syncJob?.cancel()
        syncJob = null
    }

    fun clearUserSession() {
        stopLearnedWordsSync()
        _dailyNewWords.value = emptyList()
        _learnedDailyWordIds.value = emptySet()
        _wordsToReview.value = emptyList()
        _learnedWordsPool.value = emptyList()
        _newWordsToday.value = 0
        _masteredCount.value = 0
    }

    private fun syncDailyProgressFromLearned(items: List<SrsData>) {
        val learnedIds = items.map { it.wordId }.toSet()
        val dailyWordIds = _dailyNewWords.value.map { it.wordId }.toSet()
        _learnedDailyWordIds.value = dailyWordIds.intersect(learnedIds)

        val todayStart = startOfDayMillis()
        _newWordsToday.value = items.count { it.repetition == 0 && it.timestamp >= todayStart }
    }

    private fun todayKey(): String =
        SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())

    private fun startOfDayMillis(): Long {
        val cal = Calendar.getInstance()
        cal.set(Calendar.HOUR_OF_DAY, 0)
        cal.set(Calendar.MINUTE, 0)
        cal.set(Calendar.SECOND, 0)
        cal.set(Calendar.MILLISECOND, 0)
        return cal.timeInMillis
    }

    private fun nextReviewTimeAt6AM(days: Int): Long {
        val cal = Calendar.getInstance()
        cal.add(Calendar.DAY_OF_YEAR, days)
        cal.set(Calendar.HOUR_OF_DAY, 6)
        cal.set(Calendar.MINUTE, 0)
        cal.set(Calendar.SECOND, 0)
        cal.set(Calendar.MILLISECOND, 0)
        return cal.timeInMillis
    }

    fun fetchDailyPlan() {
        if (auth.currentUser == null) return
        startLearnedWordsSync()
        viewModelScope.launch {
            _isLoading.value = true
            _error.value = null
            try {
                val allWords = NihonlishBackendClient.getLearnedWords()
                val currentTime = System.currentTimeMillis()
                val toReview = allWords
                    .filter { !it.isMastered && it.nextReviewTime <= currentTime }
                    .shuffled()

                val missingMeaningsIds = toReview.filter { it.meanings.isBlank() }.map { it.wordId }
                val dbMeanings = if (missingMeaningsIds.isNotEmpty()) {
                    contentRepository.getWordsByIds(missingMeaningsIds).associateBy { it.id }
                } else emptyMap()

                _wordsToReview.value = toReview.map { w ->
                    val fallback = dbMeanings[w.wordId]
                    if (w.meanings.isBlank() && fallback != null) {
                        w.copy(meanings = fallback.meaningsVi)
                    } else w
                }
                updateLearnedWordsPool(allWords)
                _masteredCount.value = allWords.count { it.isMastered }
                val todayStart = startOfDayMillis()
                _newWordsToday.value = allWords.count { it.repetition == 0 && it.timestamp >= todayStart }
            } catch (e: Exception) {
                _error.value = "Không thể tải kế hoạch học tập: ${e.message}"
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun fetchDailyNewWords() {
        if (auth.currentUser == null) return
        val today = todayKey()
        startLearnedWordsSync()

        viewModelScope.launch {
            _isLoading.value = true
            _error.value = null
            try {
                val plansPair = NihonlishBackendClient.getLatestDailyPlans(today)
                val profileLevel = fetchProfileLevel()
                val todayPlan = plansPair.todayPlan

                if (todayPlan != null) {
                    val savedIds = todayPlan.wordIds
                    val planLevel = normalizeLevel(todayPlan.level.ifBlank { profileLevel })
                    val wordsForPlanLevel = fetchWordsByIds(planLevel, savedIds)
                    val levelMismatch = planLevel != profileLevel
                    val incomplete = savedIds.isNotEmpty() && wordsForPlanLevel.size < savedIds.size

                    if (!levelMismatch && !incomplete) {
                        applyDailyPlanToUi(wordsForPlanLevel)
                        return@launch
                    }
                    NihonlishBackendClient.deleteDailyPlan(today)
                }

                val learnedList = NihonlishBackendClient.getLearnedWords()
                val learnedWordsSet = learnedList.map { it.wordId }.toSet()

                val unfinishedIds = mutableListOf<String>()
                val prevPlan = plansPair.latestPlan
                if (prevPlan != null && prevPlan.date != today) {
                    val prevLevel = normalizeLevel(prevPlan.level.ifBlank { profileLevel })
                    if (prevLevel == profileLevel) {
                        val prevWords = fetchWordsByIds(prevLevel, prevPlan.wordIds)
                        unfinishedIds.addAll(
                            prevWords.filter { it.wordId !in learnedWordsSet }.map { it.wordId }
                        )
                    }
                }

                val newSlotsNeeded = (20 - unfinishedIds.size).coerceAtLeast(0)
                val unfinishedWords = if (unfinishedIds.isNotEmpty()) {
                    fetchWordsByIds(profileLevel, unfinishedIds)
                } else emptyList()

                val newWords = if (newSlotsNeeded > 0) {
                    contentRepository.getRandomUnlearnedWords(
                        level = profileLevel,
                        excludeIds = learnedWordsSet + unfinishedIds,
                        limit = newSlotsNeeded
                    ).map { w ->
                        SrsData(
                            wordId = w.id,
                            level = w.jlpt ?: profileLevel,
                            word = w.kanji,
                            hiragana = w.kana,
                            romaji = "",
                            meanings = w.meaningsVi
                        )
                    }
                } else emptyList()

                val todayWords = (unfinishedWords + newWords).take(20)
                NihonlishBackendClient.saveDailyPlan(
                    dateKey = today,
                    level = profileLevel,
                    wordIds = todayWords.map { it.wordId }
                )

                _dailyNewWords.value = todayWords
                syncDailyProgressFromLearned(learnedList)
            } catch (e: Exception) {
                _error.value = "Không thể tải từ mới hôm nay: ${e.message}"
            } finally {
                _isLoading.value = false
            }
        }
    }

    private suspend fun fetchProfileLevel(): String {
        val profile = runCatching { NihonlishBackendClient.getProfileDetails() }.getOrNull()
        return normalizeLevel(profile?.studyLevel ?: "N5")
    }

    private suspend fun applyDailyPlanToUi(words: List<SrsData>) {
        _dailyNewWords.value = words
        val learnedList = NihonlishBackendClient.getLearnedWords()
        syncDailyProgressFromLearned(learnedList)
    }

    private suspend fun fetchWordsByIds(level: String, ids: List<String>): List<SrsData> {
        if (ids.isEmpty()) return emptyList()
        val normalizedLevel = normalizeLevel(level)
        return try {
            contentRepository.getWordsByIds(ids).map { w ->
                SrsData(
                    wordId = w.id,
                    level = w.jlpt ?: normalizedLevel,
                    word = w.kanji,
                    hiragana = w.kana,
                    romaji = "",
                    meanings = w.meaningsVi
                )
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun normalizeLevel(raw: String): String = when {
        raw.startsWith("N1", ignoreCase = true) -> "N1"
        raw.startsWith("N2", ignoreCase = true) -> "N2"
        raw.startsWith("N3", ignoreCase = true) -> "N3"
        raw.startsWith("N4", ignoreCase = true) -> "N4"
        else -> "N5"
    }

    fun processReview(word: SrsData, quality: Int) {
        if (auth.currentUser == null) return
        viewModelScope.launch {
            try {
                var newRepetition = word.repetition
                var newInterval = word.interval
                var newEaseFactor = word.easeFactor

                when (quality) {
                    0 -> {
                        newRepetition = 0
                        newInterval = 1
                        newEaseFactor = (newEaseFactor - 0.20f).coerceAtLeast(1.3f)
                    }
                    3 -> {
                        newInterval = 1
                        newEaseFactor = (newEaseFactor - 0.15f).coerceAtLeast(1.3f)
                        newRepetition++
                    }
                    4 -> {
                        newInterval = when (newRepetition) {
                            0 -> 1
                            1 -> 3
                            else -> Math.round(newInterval * newEaseFactor)
                        }
                        newRepetition++
                    }
                    5 -> {
                        newInterval = when (newRepetition) {
                            0 -> 2
                            1 -> 6
                            else -> Math.round(newInterval * newEaseFactor * 1.3f)
                        }
                        newEaseFactor = (newEaseFactor + 0.15f).coerceAtMost(3.0f)
                        newRepetition++
                    }
                }

                val payload = JSONObject().apply {
                    put("repetition", newRepetition)
                    put("interval", newInterval)
                    put("easeFactor", newEaseFactor.toDouble())
                    put("nextReviewTime", nextReviewTimeAt6AM(newInterval))
                    put("recordActivity", true)
                    put("isReview", true)
                    put("isCorrect", quality >= 3)
                }
                NihonlishBackendClient.upsertLearnedWord(word.wordId, payload)
                _wordsToReview.value = _wordsToReview.value.filter { it.wordId != word.wordId }
                StudySyncBus.emit(StudySyncEvent.LEARNED_WORDS)
                StudySyncBus.emit(StudySyncEvent.PROGRESS)
            } catch (_: Exception) {
                _error.value = "Có lỗi xảy ra khi lưu kết quả ôn tập."
            }
        }
    }

    fun markAsMastered(word: SrsData) {
        if (auth.currentUser == null) return
        viewModelScope.launch {
            try {
                val payload = JSONObject().apply {
                    put("isMastered", true)
                    put("nextReviewTime", NihonlishBackendClient.MASTERED_NEXT_REVIEW_TIME)
                    put("recordActivity", true)
                    put("isReview", true)
                    put("isCorrect", true)
                }
                NihonlishBackendClient.upsertLearnedWord(word.wordId, payload)
                _wordsToReview.value = _wordsToReview.value.filter { it.wordId != word.wordId }
                _masteredCount.value = _masteredCount.value + 1
                StudySyncBus.emit(StudySyncEvent.LEARNED_WORDS)
                StudySyncBus.emit(StudySyncEvent.PROGRESS)
            } catch (_: Exception) {
                _error.value = "Không thể đánh dấu từ này."
            }
        }
    }

    fun markWordAsLearned(word: SrsData) {
        if (auth.currentUser == null) return
        val vocabId = word.wordId
        if (vocabId.isEmpty()) return

        viewModelScope.launch {
            try {
                val level = word.level.ifEmpty { fetchProfileLevel() }
                val payload = JSONObject().apply {
                    put("level", level)
                    put("word", word.word)
                    put("hiragana", word.hiragana)
                    put("romaji", word.romaji)
                    put("meanings", word.meanings)
                    put("timestamp", System.currentTimeMillis())
                    put("repetition", 0)
                    put("interval", 1)
                    put("easeFactor", 2.5)
                    put("nextReviewTime", nextReviewTimeAt6AM(1))
                    put("isMastered", false)
                    put("recordActivity", true)
                    put("isReview", false)
                    put("isCorrect", false)
                }
                NihonlishBackendClient.upsertLearnedWord(vocabId, payload)

                if (vocabId !in _learnedDailyWordIds.value) {
                    _learnedDailyWordIds.value = _learnedDailyWordIds.value + vocabId
                    _newWordsToday.value = _newWordsToday.value + 1
                }
                StudySyncBus.emit(StudySyncEvent.LEARNED_WORDS)
                StudySyncBus.emit(StudySyncEvent.PROGRESS)
            } catch (e: Exception) {
                _error.value = "Không thể lưu từ đã học: ${e.message}"
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        stopLearnedWordsSync()
    }
}
