package com.group02.mobile.viewmodel

import android.app.Application
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.google.firebase.auth.FirebaseAuth
import com.group02.mobile.data.model.content.CurriculumExercise
import com.group02.mobile.data.model.content.CurriculumUnit
import com.group02.mobile.data.model.content.LessonContent
import com.group02.mobile.data.model.content.UnitCounterChallenge
import com.group02.mobile.data.remote.NihonlishBackendClient
import com.group02.mobile.data.remote.StreakCelebrationBus
import com.group02.mobile.data.remote.StreakCelebrationEvent
import com.group02.mobile.data.remote.StudySyncBus
import com.group02.mobile.data.remote.StudySyncEvent
import com.group02.mobile.data.repository.ContentRepository
import com.group02.mobile.data.repository.DashboardRepository
import com.group02.mobile.utils.LearnedWordMapper
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import org.json.JSONObject
import java.util.Calendar

class CurriculumViewModel(application: Application) : AndroidViewModel(application) {
    private val contentRepository = ContentRepository(application.applicationContext)
    private val dashboardRepository = DashboardRepository()
    private val auth = FirebaseAuth.getInstance()

    private val _units = MutableStateFlow<List<CurriculumUnit>>(emptyList())
    val units: StateFlow<List<CurriculumUnit>> = _units.asStateFlow()

    private val _completedLessonIds = MutableStateFlow<Set<String>>(emptySet())
    val completedLessonIds: StateFlow<Set<String>> = _completedLessonIds.asStateFlow()

    private val _completedUnitIds = MutableStateFlow<Set<String>>(emptySet())
    val completedUnitIds: StateFlow<Set<String>> = _completedUnitIds.asStateFlow()

    private val _lessonStars = MutableStateFlow<Map<String, Int>>(emptyMap())
    val lessonStars: StateFlow<Map<String, Int>> = _lessonStars.asStateFlow()

    private val _userGold = MutableStateFlow(0)
    val userGold: StateFlow<Int> = _userGold.asStateFlow()

    private val _lastLessonRewardGold = MutableStateFlow(0)
    val lastLessonRewardGold: StateFlow<Int> = _lastLessonRewardGold.asStateFlow()

    private val _lastBossRewardGold = MutableStateFlow(0)
    val lastBossRewardGold: StateFlow<Int> = _lastBossRewardGold.asStateFlow()

    private val _lastBossFirstClear = MutableStateFlow(false)
    val lastBossFirstClear: StateFlow<Boolean> = _lastBossFirstClear.asStateFlow()

    private val _unitTestQuestions = MutableStateFlow<List<CurriculumExercise>>(emptyList())
    val unitTestQuestions: StateFlow<List<CurriculumExercise>> = _unitTestQuestions.asStateFlow()

    private val _unitCounterChallenges = MutableStateFlow<List<UnitCounterChallenge>>(emptyList())
    val unitCounterChallenges: StateFlow<List<UnitCounterChallenge>> = _unitCounterChallenges.asStateFlow()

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

    private var syncJob: Job? = null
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
        refreshProgress()
        syncJob = viewModelScope.launch {
            StudySyncBus.events.collect { event ->
                if (event == StudySyncEvent.CURRICULUM || event == StudySyncEvent.PROFILE) {
                    refreshProgress()
                }
            }
        }
    }

    private fun refreshProgress() {
        if (auth.currentUser == null) return
        viewModelScope.launch {
            try {
                val state = NihonlishBackendClient.getCurriculumProgress()
                _completedLessonIds.value = state.completedLessonIds
                _completedUnitIds.value = state.completedUnitIds
                _lessonStars.value = state.lessonStars
            } catch (e: Exception) {
                Log.e("CurriculumViewModel", "Failed to refresh curriculum progress", e)
            }
            runCatching {
                _userGold.value = NihonlishBackendClient.getProfileOverview().gold
            }
        }
    }

    fun clearUserSession() {
        syncJob?.cancel()
        syncJob = null
        boundUserId = null
        _completedLessonIds.value = emptySet()
        _completedUnitIds.value = emptySet()
        _lessonStars.value = emptyMap()
        _userGold.value = 0
        _lastLessonRewardGold.value = 0
        _lastBossRewardGold.value = 0
        _lastBossFirstClear.value = false
    }

    fun clearBossRewardState() {
        _lastBossRewardGold.value = 0
        _lastBossFirstClear.value = false
    }

    fun clearLessonRewardGold() {
        _lastLessonRewardGold.value = 0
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
            _unitCounterChallenges.value = emptyList()
            _unitTestUnit.value = _units.value.firstOrNull { it.id == unitId }
            try {
                if (_unitTestUnit.value == null) {
                    _unitTestUnit.value = contentRepository.getUnitById(unitId)
                }
                _unitTestQuestions.value = contentRepository.getUnitTestQuestions(unitId)
                _unitCounterChallenges.value = contentRepository.getUnitCounterChallenges(unitId)
            } catch (e: Exception) {
                Log.e("CurriculumViewModel", "Failed to load unit test $unitId", e)
                _unitTestQuestions.value = emptyList()
                _unitCounterChallenges.value = emptyList()
            } finally {
                _isUnitTestLoading.value = false
            }
        }
    }

    fun submitUnitTestResult(
        unitId: String,
        score: Int,
        total: Int,
        bossRemainingHpPct: Int? = null,
        playerRemainingHp: Int? = null
    ) {
        if (total <= 0) return
        val userId = auth.currentUser?.uid
        val passedLocally = if (bossRemainingHpPct != null) {
            (playerRemainingHp ?: 1) > 0 && bossRemainingHpPct <= 30 && score * 100 >= total * 50
        } else {
            score * 100 >= total * 70
        }
        _lastBossRewardGold.value = 0
        _lastBossFirstClear.value = false
        if (passedLocally) {
            _completedUnitIds.value = _completedUnitIds.value + unitId
        }
        if (userId == null) return
        viewModelScope.launch {
            try {
                val unitLevel = _unitTestUnit.value?.level ?: "N5"
                val result = NihonlishBackendClient.submitUnitTestResult(
                    unitId = unitId,
                    level = unitLevel,
                    score = score,
                    total = total,
                    bossRemainingHpPct = bossRemainingHpPct,
                    playerRemainingHp = playerRemainingHp
                )
                if (result.passed) {
                    _completedUnitIds.value = _completedUnitIds.value + unitId
                    _lastBossRewardGold.value = result.goldEarned
                    _lastBossFirstClear.value = result.firstClear
                    if (result.goldEarned > 0) {
                        _userGold.value = _userGold.value + result.goldEarned
                        StudySyncBus.emit(StudySyncEvent.PROFILE)
                    }
                } else {
                    refreshProgress()
                }
                if (result.streakUpdated && result.newStreak > 0) {
                    StreakCelebrationBus.emit(
                        StreakCelebrationEvent(
                            previousStreak = result.previousStreak,
                            newStreak = result.newStreak,
                            weekDaysActive = result.weekDaysActive,
                            todayDayIndex = StreakCelebrationBus.currentDayOfWeekIndex(),
                            freezeUsed = result.freezeUsed,
                            remainingStreakFreezes = result.remainingStreakFreezes
                        )
                    )
                }
                StudySyncBus.emit(StudySyncEvent.CURRICULUM)
                StudySyncBus.emit(StudySyncEvent.PROGRESS)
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
            _lastLessonRewardGold.value = 0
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

    fun recordLessonExerciseCompleted(score: Int, total: Int) {
        if (total <= 0) return
        val uid = auth.currentUser?.uid ?: return
        val isCorrect = score * 100 >= total * 60
        viewModelScope.launch {
            runCatching {
                dashboardRepository.recordActivity(
                    uid = uid,
                    isReview = true,
                    isCorrect = isCorrect,
                    activityCount = total,
                    countsForStreak = true
                )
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

    fun saveLessonSectionLearned(
        content: LessonContent,
        section: String,
        onSaved: (Int) -> Unit = {}
    ) {
        if (auth.currentUser == null) return
        if (section != "word" && section != "kanji") return
        viewModelScope.launch {
            val now = System.currentTimeMillis()
            val nextReview = nextReviewTimeAt6AM(1)
            when (section) {
                "word" -> {
                    val existing = runCatching { NihonlishBackendClient.getLearnedWords() }
                        .getOrDefault(emptyList())
                    val toSave = content.words.filter { w ->
                        w.id.isNotBlank() && existing.none {
                            LearnedWordMapper.isLearnedMatch(w.id, w.kanji, w.kana, it)
                        }
                    }
                    if (toSave.isEmpty()) return@launch
                    var savedCount = 0
                    for (word in toSave) {
                        val payload = JSONObject().apply {
                            put("level", word.jlpt ?: content.lesson.level)
                            put("word", word.kanji)
                            put("hiragana", word.kana)
                            put("romaji", "")
                            put("meanings", word.meaningsVi)
                            put("timestamp", now)
                            put("repetition", 0)
                            put("interval", 1)
                            put("easeFactor", 2.5)
                            put("nextReviewTime", nextReview)
                            put("isMastered", false)
                            put("onlyIfAbsent", true)
                            put("recordActivity", false)
                            put("isReview", false)
                            put("isCorrect", false)
                        }
                        if (runCatching { NihonlishBackendClient.upsertLearnedWord(word.id, payload) }.isSuccess) {
                            savedCount++
                        }
                    }
                    if (savedCount > 0) {
                        StudySyncBus.emit(StudySyncEvent.LEARNED_WORDS)
                        onSaved(savedCount)
                    }
                }

                "kanji" -> {
                    val existingMap = runCatching { NihonlishBackendClient.getLearnedKanji() }
                        .getOrDefault(emptyMap())
                    val toSave = content.kanji.filter { k ->
                        k.kanji.isNotBlank() && k.kanji !in existingMap
                    }
                    if (toSave.isEmpty()) return@launch
                    var savedCount = 0
                    for (k in toSave) {
                        val payload = JSONObject().apply {
                            put("level", k.jlpt?.let { "N$it" } ?: content.lesson.level)
                            put("timestamp", now)
                            put("repetition", 0)
                            put("interval", 1)
                            put("easeFactor", 2.5)
                            put("nextReviewTime", nextReview)
                            put("isMastered", false)
                            put("recordActivity", false)
                            put("isReview", false)
                            put("isCorrect", false)
                        }
                        if (runCatching { NihonlishBackendClient.upsertLearnedKanji(k.kanji, payload) }.isSuccess) {
                            savedCount++
                        }
                    }
                    if (savedCount > 0) {
                        StudySyncBus.emit(StudySyncEvent.LEARNED_KANJI)
                        onSaved(savedCount)
                    }
                }
            }
        }
    }

    fun completeLesson(content: LessonContent, markItemsLearned: Boolean = true, stars: Int = 1) {
        if (auth.currentUser == null) {
            _completionMessage.value = "Bạn cần đăng nhập để lưu tiến độ bài học."
            return
        }
        viewModelScope.launch {
            _isCompleting.value = true
            _lastLessonRewardGold.value = 0
            try {
                val safeStars = stars.coerceIn(1, 3)
                val now = System.currentTimeMillis()
                val nextReview = nextReviewTimeAt6AM(1)

                val existingWords = if (markItemsLearned && content.words.isNotEmpty()) {
                    runCatching { NihonlishBackendClient.getLearnedWords() }.getOrDefault(emptyList())
                } else {
                    emptyList()
                }
                val wordPayloads = if (markItemsLearned) {
                    content.words.filter { word ->
                        existingWords.none { LearnedWordMapper.isLearnedMatch(word.id, word.kanji, word.kana, it) }
                    }.map { word ->
                        JSONObject().apply {
                            put("wordId", word.id)
                            put("level", word.jlpt ?: content.lesson.level)
                            put("word", word.kanji)
                            put("hiragana", word.kana)
                            put("romaji", "")
                            put("meanings", word.meaningsVi)
                            put("timestamp", now)
                            put("repetition", 0)
                            put("interval", 1)
                            put("easeFactor", 2.5)
                            put("nextReviewTime", nextReview)
                            put("isMastered", false)
                        }
                    }
                } else {
                    emptyList()
                }

                val existingKanji = if (markItemsLearned && content.kanji.isNotEmpty()) {
                    runCatching { NihonlishBackendClient.getLearnedKanji() }.getOrDefault(emptyMap())
                } else {
                    emptyMap()
                }
                val kanjiPayloads = if (markItemsLearned) {
                    content.kanji.filter { k -> k.kanji !in existingKanji }.map { k ->
                        JSONObject().apply {
                            put("kanji", k.kanji)
                            put("level", k.jlpt?.let { "N$it" } ?: content.lesson.level)
                            put("timestamp", now)
                            put("repetition", 0)
                            put("interval", 1)
                            put("easeFactor", 2.5)
                            put("nextReviewTime", nextReview)
                            put("isMastered", false)
                        }
                    }
                } else {
                    emptyList()
                }

                val count = if (content.kana.isNotEmpty()) {
                    content.kana.size.coerceAtMost(15)
                } else {
                    wordPayloads.size + kanjiPayloads.size
                }

                val result = NihonlishBackendClient.completeLesson(
                    lessonId = content.lesson.id,
                    unitId = content.lesson.unitId,
                    level = content.lesson.level,
                    activityCount = count,
                    words = wordPayloads,
                    kanji = kanjiPayloads,
                    stars = safeStars
                )

                val prevBest = _lessonStars.value[content.lesson.id] ?: 0
                val bestStars = maxOf(prevBest, result.stars)
                _completedLessonIds.value = _completedLessonIds.value + content.lesson.id
                _lessonStars.value = _lessonStars.value + (content.lesson.id to bestStars)
                _lastLessonRewardGold.value = result.goldEarned
                if (result.goldEarned > 0) {
                    _userGold.value = _userGold.value + result.goldEarned
                    StudySyncBus.emit(StudySyncEvent.PROFILE)
                }
                StudySyncBus.emit(StudySyncEvent.CURRICULUM)
                if (markItemsLearned && wordPayloads.isNotEmpty()) {
                    StudySyncBus.emit(StudySyncEvent.LEARNED_WORDS)
                }
                if (markItemsLearned && kanjiPayloads.isNotEmpty()) {
                    StudySyncBus.emit(StudySyncEvent.LEARNED_KANJI)
                }
                if (count > 0) {
                    StudySyncBus.emit(StudySyncEvent.PROGRESS)
                }

                val rewardSuffix = if (result.goldEarned > 0) " · Nhận +${result.goldEarned} Xu!" else ""
                _completionMessage.value = when {
                    content.kana.isNotEmpty() ->
                        "Đã hoàn thành bài bảng chữ cái (${content.kana.size} ký tự)$rewardSuffix"
                    markItemsLearned && (wordPayloads.isNotEmpty() || kanjiPayloads.isNotEmpty()) ->
                        "Đã hoàn thành bài học! Đã thêm ${wordPayloads.size} từ và ${kanjiPayloads.size} Kanji mới vào lịch ôn tập$rewardSuffix"
                    else ->
                        "Đã hoàn thành bài học!$rewardSuffix"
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
        syncJob?.cancel()
        syncJob = null
    }
}
