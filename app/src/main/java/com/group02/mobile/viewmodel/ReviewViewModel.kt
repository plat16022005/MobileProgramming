package com.group02.mobile.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import com.group02.mobile.data.model.srs.SrsData
import com.group02.mobile.data.repository.ContentRepository
import com.group02.mobile.data.repository.DashboardRepository
import com.group02.mobile.utils.LearnedWordMapper
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

/**
 * Offline-first daily lesson & SRS review ViewModel.
 * New words come from `nihonlish_content.db` (zero `TuVung_*` Firestore reads!).
 * User progress (`learned_words`, `daily_plans`) stays synced with Firestore.
 */
class ReviewViewModel(application: Application) : AndroidViewModel(application) {
    private val contentRepository = ContentRepository(application.applicationContext)
    private val db = FirebaseFirestore.getInstance()
    private val auth = FirebaseAuth.getInstance()
    private val dashboardRepository = DashboardRepository()

    private val _wordsToReview = MutableStateFlow<List<SrsData>>(emptyList())
    val wordsToReview: StateFlow<List<SrsData>> = _wordsToReview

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

    private var learnedWordsListener: ListenerRegistration? = null

    fun startLearnedWordsSync() {
        val userId = auth.currentUser?.uid ?: return
        if (learnedWordsListener != null) return
        learnedWordsListener = db.collection("users").document(userId)
            .collection("learned_words")
            .addSnapshotListener { snapshot, error ->
                if (error != null) return@addSnapshotListener
                val documents = snapshot?.documents ?: emptyList()
                syncDailyProgressFromLearnedDocuments(documents)
            }
    }

    fun stopLearnedWordsSync() {
        learnedWordsListener?.remove()
        learnedWordsListener = null
    }

    fun clearUserSession() {
        stopLearnedWordsSync()
        _dailyNewWords.value = emptyList()
        _learnedDailyWordIds.value = emptySet()
        _wordsToReview.value = emptyList()
        _newWordsToday.value = 0
        _masteredCount.value = 0
    }

    private fun syncDailyProgressFromLearnedDocuments(documents: List<DocumentSnapshot>) {
        val learnedIds = documents.map { it.id }.toSet()
        val dailyWordIds = _dailyNewWords.value.map { it.wordId }.toSet()
        _learnedDailyWordIds.value = dailyWordIds.intersect(learnedIds)

        val todayStart = startOfDayMillis()
        _newWordsToday.value = documents.count { doc ->
            val repetition = doc.getLong("repetition")?.toInt() ?: 0
            val timestamp = doc.getLong("timestamp") ?: 0L
            repetition == 0 && timestamp >= todayStart
        }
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
        val userId = auth.currentUser?.uid ?: return
        startLearnedWordsSync()
        viewModelScope.launch {
            _isLoading.value = true
            _error.value = null
            try {
                val snapshot = db.collection("users").document(userId)
                    .collection("learned_words")
                    .get()
                    .await()

                val allWords = snapshot.documents.mapNotNull { LearnedWordMapper.srsFromDocument(it) }
                val currentTime = System.currentTimeMillis()
                val toReview = allWords
                    .filter { !it.isMastered && it.nextReviewTime <= currentTime }
                    .shuffled()

                // Enrich missing meanings from local SQLite if needed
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
        val userId = auth.currentUser?.uid ?: return
        val today = todayKey()
        startLearnedWordsSync()

        viewModelScope.launch {
            _isLoading.value = true
            _error.value = null
            try {
                val planRef = db.collection("users").document(userId)
                    .collection("daily_plans").document(today)
                val planDoc = planRef.get().await()
                val profileLevel = fetchProfileLevel(userId)

                if (planDoc.exists()) {
                    @Suppress("UNCHECKED_CAST")
                    val savedIds = planDoc.get("wordIds") as? List<String> ?: emptyList()
                    val planLevel = normalizeLevel(planDoc.getString("level") ?: profileLevel)
                    val wordsForPlanLevel = fetchWordsByIds(planLevel, savedIds)
                    val levelMismatch = planLevel != profileLevel
                    val incomplete = savedIds.isNotEmpty() && wordsForPlanLevel.size < savedIds.size

                    if (!levelMismatch && !incomplete) {
                        applyDailyPlanToUi(userId, wordsForPlanLevel)
                        return@launch
                    }
                    planRef.delete().await()
                }

                val learnedSnapshot = db.collection("users").document(userId)
                    .collection("learned_words").get().await()
                val learnedWordsSet = learnedSnapshot.documents.map { it.id }.toSet()

                val previousPlansSnapshot = db.collection("users").document(userId)
                    .collection("daily_plans")
                    .orderBy("date", com.google.firebase.firestore.Query.Direction.DESCENDING)
                    .limit(1)
                    .get().await()

                val unfinishedIds = mutableListOf<String>()
                if (!previousPlansSnapshot.isEmpty) {
                    val prevPlan = previousPlansSnapshot.documents.first()
                    @Suppress("UNCHECKED_CAST")
                    val prevWordIds = prevPlan.get("wordIds") as? List<String> ?: emptyList()
                    val prevLevel = normalizeLevel(prevPlan.getString("level") ?: profileLevel)
                    if (prevLevel == profileLevel) {
                        val prevWords = fetchWordsByIds(prevLevel, prevWordIds)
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
                planRef.set(
                    mapOf(
                        "date" to today,
                        "level" to profileLevel,
                        "wordIds" to todayWords.map { it.wordId }
                    )
                ).await()

                _dailyNewWords.value = todayWords
                syncDailyProgressFromLearnedDocuments(learnedSnapshot.documents)
            } catch (e: Exception) {
                _error.value = "Không thể tải từ mới hôm nay: ${e.message}"
            } finally {
                _isLoading.value = false
            }
        }
    }

    private suspend fun fetchProfileLevel(userId: String): String {
        val profileDoc = db.collection("profiles").document(userId).get().await()
        return normalizeLevel(profileDoc.getString("studyLevel") ?: "N5")
    }

    private suspend fun applyDailyPlanToUi(userId: String, words: List<SrsData>) {
        _dailyNewWords.value = words
        val learnedSnap = db.collection("users").document(userId)
            .collection("learned_words").get().await()
        syncDailyProgressFromLearnedDocuments(learnedSnap.documents)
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
        val userId = auth.currentUser?.uid ?: return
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

                val nextReviewTime = nextReviewTimeAt6AM(newInterval)
                db.collection("users").document(userId)
                    .collection("learned_words")
                    .document(word.wordId)
                    .update(
                        mapOf(
                            "repetition" to newRepetition,
                            "interval" to newInterval,
                            "easeFactor" to newEaseFactor,
                            "nextReviewTime" to nextReviewTime
                        )
                    )
                    .await()

                dashboardRepository.recordActivity(
                    uid = userId,
                    isReview = true,
                    isCorrect = quality >= 3,
                    activityCount = 1
                )
                _wordsToReview.value = _wordsToReview.value.filter { it.wordId != word.wordId }
            } catch (_: Exception) {
                _error.value = "Có lỗi xảy ra khi lưu kết quả ôn tập."
            }
        }
    }

    fun markAsMastered(word: SrsData) {
        val userId = auth.currentUser?.uid ?: return
        viewModelScope.launch {
            try {
                db.collection("users").document(userId)
                    .collection("learned_words")
                    .document(word.wordId)
                    .update(
                        mapOf(
                            "isMastered" to true,
                            "nextReviewTime" to Long.MAX_VALUE
                        )
                    )
                    .await()

                dashboardRepository.recordActivity(
                    uid = userId,
                    isReview = true,
                    isCorrect = true,
                    activityCount = 1
                )
                _wordsToReview.value = _wordsToReview.value.filter { it.wordId != word.wordId }
                _masteredCount.value = _masteredCount.value + 1
            } catch (_: Exception) {
                _error.value = "Không thể đánh dấu từ này."
            }
        }
    }

    fun markWordAsLearned(word: SrsData) {
        val userId = auth.currentUser?.uid ?: return
        val vocabId = word.wordId
        if (vocabId.isEmpty()) return

        viewModelScope.launch {
            try {
                val level = word.level.ifEmpty { fetchProfileLevel(userId) }
                val nextReview = nextReviewTimeAt6AM(1)
                db.collection("users").document(userId)
                    .collection("learned_words")
                    .document(vocabId)
                    .set(
                        LearnedWordMapper.newLearnedWordPayload(
                            vocabId = vocabId,
                            level = level,
                            word = word.word,
                            hiragana = word.hiragana,
                            romaji = word.romaji,
                            meanings = word.meanings,
                            nextReviewTime = nextReview
                        )
                    )
                    .await()

                if (vocabId !in _learnedDailyWordIds.value) {
                    _learnedDailyWordIds.value = _learnedDailyWordIds.value + vocabId
                    _newWordsToday.value = _newWordsToday.value + 1
                }

                dashboardRepository.recordActivity(
                    uid = userId,
                    isReview = false,
                    isCorrect = false,
                    activityCount = 1
                )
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
