package com.group02.mobile.viewmodel

import android.app.Application
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import com.group02.mobile.data.model.content.CurriculumExercise
import com.group02.mobile.data.model.content.CurriculumUnit
import com.group02.mobile.data.model.content.LessonContent
import com.group02.mobile.data.repository.ContentRepository
import com.group02.mobile.data.repository.DashboardRepository
import com.group02.mobile.utils.LearnedWordMapper
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import java.util.Calendar

class CurriculumViewModel(application: Application) : AndroidViewModel(application) {
    private val contentRepository = ContentRepository(application.applicationContext)
    private val db = FirebaseFirestore.getInstance()
    private val auth = FirebaseAuth.getInstance()
    private val dashboardRepository = DashboardRepository()

    private val _units = MutableStateFlow<List<CurriculumUnit>>(emptyList())
    val units: StateFlow<List<CurriculumUnit>> = _units.asStateFlow()

    private val _completedLessonIds = MutableStateFlow<Set<String>>(emptySet())
    val completedLessonIds: StateFlow<Set<String>> = _completedLessonIds.asStateFlow()

    private val _completedUnitIds = MutableStateFlow<Set<String>>(emptySet())
    val completedUnitIds: StateFlow<Set<String>> = _completedUnitIds.asStateFlow()

    private val _unitTestQuestions = MutableStateFlow<List<CurriculumExercise>>(emptyList())
    val unitTestQuestions: StateFlow<List<CurriculumExercise>> = _unitTestQuestions.asStateFlow()

    private val _unitTestUnit = MutableStateFlow<CurriculumUnit?>(null)
    val unitTestUnit: StateFlow<CurriculumUnit?> = _unitTestUnit.asStateFlow()

    private val _isUnitTestLoading = MutableStateFlow(false)
    val isUnitTestLoading: StateFlow<Boolean> = _isUnitTestLoading.asStateFlow()

    private val _currentLessonContent = MutableStateFlow<LessonContent?>(null)
    val currentLessonContent: StateFlow<LessonContent?> = _currentLessonContent.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _isLessonLoading = MutableStateFlow(false)
    val isLessonLoading: StateFlow<Boolean> = _isLessonLoading.asStateFlow()

    private val _isCompleting = MutableStateFlow(false)
    val isCompleting: StateFlow<Boolean> = _isCompleting.asStateFlow()

    private val _completionMessage = MutableStateFlow<String?>(null)
    val completionMessage: StateFlow<String?> = _completionMessage.asStateFlow()

    private var listener: ListenerRegistration? = null
    private var unitsListener: ListenerRegistration? = null
    private var boundUserId: String? = null

    init {
        loadCurriculum("N5")
        auth.currentUser?.uid?.let { bindToUser(it) }
    }

    fun loadCurriculum(level: String = "N5") {
        viewModelScope.launch {
            _isLoading.value = true
            try {
                _units.value = contentRepository.getUnitsWithLessons(level)
            } catch (e: Exception) {
                Log.e("CurriculumViewModel", "Failed to load curriculum for $level", e)
                _units.value = emptyList()
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun bindToUser(userId: String) {
        if (boundUserId == userId) return
        clearUserSession()
        boundUserId = userId
        listener = db.collection("users").document(userId)
            .collection("completed_lessons")
            .addSnapshotListener { snapshot, error ->
                if (error != null) return@addSnapshotListener
                _completedLessonIds.value = snapshot?.documents?.map { it.id }?.toSet() ?: emptySet()
            }
        unitsListener = db.collection("users").document(userId)
            .collection("completed_units")
            .addSnapshotListener { snapshot, error ->
                if (error != null) return@addSnapshotListener
                _completedUnitIds.value = snapshot?.documents?.map { it.id }?.toSet() ?: emptySet()
            }
    }

    fun clearUserSession() {
        listener?.remove()
        listener = null
        unitsListener?.remove()
        unitsListener = null
        boundUserId = null
        _completedLessonIds.value = emptySet()
        _completedUnitIds.value = emptySet()
    }

    fun isUnitUnlocked(unit: CurriculumUnit): Boolean {
        if (unit.unitOrder <= 1) return true
        val prevUnit = _units.value.firstOrNull { it.unitOrder == unit.unitOrder - 1 } ?: return true
        return prevUnit.id in _completedUnitIds.value
    }

    fun loadUnitTest(unitId: String) {
        viewModelScope.launch {
            _isUnitTestLoading.value = true
            _unitTestQuestions.value = emptyList()
            _unitTestUnit.value = _units.value.firstOrNull { it.id == unitId }
            try {
                if (_unitTestUnit.value == null) {
                    _unitTestUnit.value = contentRepository.getUnitById(unitId)
                }
                _unitTestQuestions.value = contentRepository.getUnitTestQuestions(unitId)
            } catch (e: Exception) {
                Log.e("CurriculumViewModel", "Failed to load unit test $unitId", e)
                _unitTestQuestions.value = emptyList()
            } finally {
                _isUnitTestLoading.value = false
            }
        }
    }

    fun submitUnitTestResult(unitId: String, score: Int, total: Int) {
        if (total <= 0) return
        val passed = score * 100 >= total * 70
        val userId = auth.currentUser?.uid
        if (passed) {
            _completedUnitIds.value = _completedUnitIds.value + unitId
        }
        if (userId == null) return
        viewModelScope.launch {
            try {
                if (passed) {
                    val unitLevel = _unitTestUnit.value?.level ?: "N5"
                    db.collection("users").document(userId)
                        .collection("completed_units")
                        .document(unitId)
                        .set(
                            mapOf(
                                "unitId" to unitId,
                                "level" to unitLevel,
                                "bestScore" to score,
                                "totalQuestions" to total,
                                "passedAt" to System.currentTimeMillis()
                            )
                        )
                        .await()
                }
                dashboardRepository.recordActivity(
                    uid = userId,
                    isReview = true,
                    isCorrect = passed,
                    activityCount = total
                )
            } catch (e: Exception) {
                Log.e("CurriculumViewModel", "Failed to save unit test result for $unitId", e)
            }
        }
    }

    fun loadLesson(lessonId: String) {
        viewModelScope.launch {
            _isLessonLoading.value = true
            _currentLessonContent.value = null
            _completionMessage.value = null
            try {
                _currentLessonContent.value = contentRepository.getLessonContent(lessonId)
            } catch (e: Exception) {
                Log.e("CurriculumViewModel", "Failed to load lesson $lessonId", e)
                _currentLessonContent.value = null
            } finally {
                _isLessonLoading.value = false
            }
        }
    }

    fun clearCompletionMessage() {
        _completionMessage.value = null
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

    fun completeLesson(content: LessonContent, markItemsLearned: Boolean = true) {
        val userId = auth.currentUser?.uid ?: run {
            _completionMessage.value = "Bạn cần đăng nhập để lưu tiến độ bài học."
            return
        }
        viewModelScope.launch {
            _isCompleting.value = true
            try {
                val now = System.currentTimeMillis()
                val nextReview = nextReviewTimeAt6AM(1)
                val batch = db.batch()
                val userRef = db.collection("users").document(userId)

                batch.set(
                    userRef.collection("completed_lessons").document(content.lesson.id),
                    mapOf(
                        "lessonId" to content.lesson.id,
                        "unitId" to content.lesson.unitId,
                        "level" to content.lesson.level,
                        "completedAt" to now
                    )
                )

                if (markItemsLearned) {
                    content.words.forEach { word ->
                        val ref = userRef.collection("learned_words").document(word.id)
                        batch.set(
                            ref,
                            LearnedWordMapper.newLearnedWordPayload(
                                vocabId = word.id,
                                level = word.jlpt ?: content.lesson.level,
                                word = word.kanji,
                                hiragana = word.kana,
                                romaji = "",
                                meanings = word.meaningsVi,
                                nextReviewTime = nextReview,
                                timestamp = now
                            )
                        )
                    }
                    content.kanji.forEach { k ->
                        val ref = userRef.collection("learned_kanji").document(k.kanji)
                        batch.set(
                            ref,
                            mapOf(
                                "kanji" to k.kanji,
                                "level" to (k.jlpt?.let { "N$it" } ?: content.lesson.level),
                                "learned" to true,
                                "timestamp" to now,
                                "repetition" to 0,
                                "interval" to 1,
                                "easeFactor" to 2.5,
                                "nextReviewTime" to nextReview,
                                "isMastered" to false
                            )
                        )
                    }
                }

                batch.commit().await()
                _completedLessonIds.value = _completedLessonIds.value + content.lesson.id

                val count = if (content.kana.isNotEmpty()) {
                    content.kana.size.coerceAtMost(15)
                } else {
                    content.words.size + content.kanji.size
                }
                if (count > 0) {
                    dashboardRepository.recordActivity(
                        uid = userId,
                        isReview = false,
                        isCorrect = true,
                        activityCount = count
                    )
                }

                _completionMessage.value = when {
                    content.kana.isNotEmpty() ->
                        "Đã hoàn thành bài bảng chữ cái (${content.kana.size} ký tự)!"
                    markItemsLearned ->
                        "Đã hoàn thành bài học! Đã thêm ${content.words.size} từ và ${content.kanji.size} Kanji vào lịch ôn tập."
                    else ->
                        "Đã đánh dấu hoàn thành bài học!"
                }
            } catch (e: Exception) {
                _completionMessage.value = "Không thể lưu tiến độ: ${e.message}"
            } finally {
                _isCompleting.value = false
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        listener?.remove()
        listener = null
        unitsListener?.remove()
        unitsListener = null
    }
}
