package com.group02.mobile.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.google.firebase.auth.FirebaseAuth
import com.group02.mobile.data.model.alphabet.KanjiDetail
import com.group02.mobile.data.model.alphabet.KanjiFilterType
import com.group02.mobile.data.model.alphabet.KanjiSortMode
import com.group02.mobile.data.model.alphabet.KanjiSrsState
import com.group02.mobile.data.remote.NihonlishBackendClient
import com.group02.mobile.data.remote.StudySyncBus
import com.group02.mobile.data.remote.StudySyncEvent
import com.group02.mobile.data.repository.ContentRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import org.json.JSONObject
import java.util.Calendar

/**
 * Kanji ViewModel backed by local `nihonlish_content.db` (13,108 Kanji + 6,416 KanjiVG strokes + enrichment).
 * All user `learned_kanji` progress is synchronized exclusively through NihonlishBackend.
 */
class KanjiViewModel(application: Application) : AndroidViewModel(application) {
    private val contentRepository = ContentRepository(application.applicationContext)
    private val auth = FirebaseAuth.getInstance()

    private val levelDetailsCache = mutableMapOf<String, List<KanjiDetail>>()
    private val detailCache = mutableMapOf<String, KanjiDetail>()

    private val _kanjiDetails = MutableStateFlow<List<KanjiDetail>>(emptyList())
    val kanjiDetails: StateFlow<List<KanjiDetail>> = _kanjiDetails

    private val _kanjiList = MutableStateFlow<List<String>>(emptyList())
    val kanjiList: StateFlow<List<String>> = _kanjiList

    private val _currentJlptLevel = MutableStateFlow<String?>(null)
    val currentJlptLevel: StateFlow<String?> = _currentJlptLevel

    private val _selectedLevel = MutableStateFlow("N5")
    val selectedLevel: StateFlow<String> = _selectedLevel

    private val _filterType = MutableStateFlow(KanjiFilterType.ALL)
    val filterType: StateFlow<KanjiFilterType> = _filterType

    private val _sortMode = MutableStateFlow(KanjiSortMode.FREQUENCY)
    val sortMode: StateFlow<KanjiSortMode> = _sortMode

    private val _learnedKanjiMap = MutableStateFlow<Map<String, KanjiSrsState>>(emptyMap())
    val learnedKanjiMap: StateFlow<Map<String, KanjiSrsState>> = _learnedKanjiMap

    private val _togglingKanji = MutableStateFlow<String?>(null)
    val togglingKanji: StateFlow<String?> = _togglingKanji

    private val _dueReviewKanji = MutableStateFlow<List<KanjiDetail>>(emptyList())
    val dueReviewKanji: StateFlow<List<KanjiDetail>> = _dueReviewKanji

    private val _confusableDetails = MutableStateFlow<List<KanjiDetail>>(emptyList())
    val confusableDetails: StateFlow<List<KanjiDetail>> = _confusableDetails

    private val _searchResults = MutableStateFlow<List<KanjiDetail>?>(null)
    val searchResults: StateFlow<List<KanjiDetail>?> = _searchResults

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading

    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error

    private val _kanjiDetail = MutableStateFlow<KanjiDetail?>(null)
    val kanjiDetail: StateFlow<KanjiDetail?> = _kanjiDetail

    private val _isDetailLoading = MutableStateFlow(false)
    val isDetailLoading: StateFlow<Boolean> = _isDetailLoading

    private val _detailError = MutableStateFlow<String?>(null)
    val detailError: StateFlow<String?> = _detailError

    private var syncJob: Job? = null
    private var boundUserId: String? = null
    private var searchJob: Job? = null

    init {
        auth.currentUser?.uid?.let { bindToUser(it) }
    }

    fun bindToUser(userId: String) {
        if (boundUserId == userId) return
        clearUserSession()
        boundUserId = userId
        refreshLearnedKanji()
        syncJob = viewModelScope.launch {
            StudySyncBus.events.collect { event ->
                if (event == StudySyncEvent.LEARNED_KANJI) {
                    refreshLearnedKanji()
                }
            }
        }
    }

    private fun refreshLearnedKanji() {
        if (auth.currentUser == null) return
        viewModelScope.launch {
            try {
                _learnedKanjiMap.value = NihonlishBackendClient.getLearnedKanji()
                refreshDueReviewList()
            } catch (_: Exception) {
                // Keep existing state on transient error
            }
        }
    }

    fun clearUserSession() {
        syncJob?.cancel()
        syncJob = null
        boundUserId = null
        _learnedKanjiMap.value = emptyMap()
        _dueReviewKanji.value = emptyList()
        _togglingKanji.value = null
    }

    fun setFilterType(filter: KanjiFilterType) {
        _filterType.value = filter
    }

    fun setSortMode(mode: KanjiSortMode) {
        _sortMode.value = mode
    }

    private fun refreshDueReviewList() {
        val now = System.currentTimeMillis()
        val dueIds = _learnedKanjiMap.value.values
            .filter { !it.isMastered && it.nextReviewTime <= now }
            .sortedBy { it.nextReviewTime }
            .map { it.kanji }
        _dueReviewKanji.value = dueIds.mapNotNull { id -> detailCache[id] }
    }

    private fun normalizeLevel(raw: String): String {
        val digit = raw.filter { it.isDigit() }
        return when (digit) {
            "1" -> "N1"
            "2" -> "N2"
            "3" -> "N3"
            "4" -> "N4"
            else -> "N5"
        }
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

    fun fetchAllKanji(jlptLevel: String? = null) {
        val label = when {
            jlptLevel.isNullOrBlank() -> "ALL"
            jlptLevel.equals("JOYO", ignoreCase = true) -> "JOYO"
            jlptLevel.equals("JINMEIYO", ignoreCase = true) -> "JINMEIYO"
            jlptLevel.equals("ALL", ignoreCase = true) -> "ALL"
            else -> normalizeLevel(jlptLevel)
        }
        _selectedLevel.value = label
        if (_kanjiDetails.value.isNotEmpty() && _currentJlptLevel.value == label) return
        _currentJlptLevel.value = label

        viewModelScope.launch {
            _isLoading.value = true
            _error.value = null
            try {
                val details = levelDetailsCache[label] ?: run {
                    val fetched = contentRepository.getKanjiByLevel(
                        level = if (label == "ALL") null else label,
                        limit = 2500
                    )
                    levelDetailsCache[label] = fetched
                    fetched
                }
                details.forEach { detailCache[it.kanji] = it }
                _kanjiDetails.value = details
                _kanjiList.value = details.map { it.kanji }
                refreshDueReviewList()
            } catch (e: Exception) {
                _error.value = e.message ?: "Không thể tải danh sách Kanji"
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun searchAllKanji(query: String) {
        searchJob?.cancel()
        val trimmed = query.trim()
        if (trimmed.isEmpty()) {
            _searchResults.value = null
            return
        }
        searchJob = viewModelScope.launch {
            try {
                val res = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                    contentRepository.searchKanji(trimmed, limit = 80)
                }
                res.forEach { detailCache.putIfAbsent(it.kanji, it) }
                _searchResults.value = res
            } catch (_: Exception) {
                _searchResults.value = emptyList()
            }
        }
    }

    fun fetchKanjiDetail(kanji: String) {
        auth.currentUser?.uid?.let { bindToUser(it) }
        viewModelScope.launch {
            _isDetailLoading.value = true
            _detailError.value = null
            _kanjiDetail.value = null
            _confusableDetails.value = emptyList()
            try {
                val detail = contentRepository.getKanjiDetail(kanji)
                if (detail != null) {
                    detailCache[detail.kanji] = detail
                    _kanjiDetail.value = detail
                    loadConfusableDetails(detail)
                } else {
                    _detailError.value = "Không tìm thấy thông tin Kanji $kanji"
                }
            } catch (e: Exception) {
                _detailError.value = e.message ?: "Không thể tải chi tiết Kanji"
            } finally {
                _isDetailLoading.value = false
            }
        }
    }

    fun loadConfusableDetails(detail: KanjiDetail) {
        if (detail.confusables.isEmpty()) {
            _confusableDetails.value = emptyList()
            return
        }
        viewModelScope.launch {
            val resolved = coroutineScope {
                detail.confusables.distinct().filter { it != detail.kanji }.map { ch ->
                    async {
                        detailCache[ch] ?: contentRepository.getKanjiDetail(ch)?.also { detailCache[ch] = it }
                    }
                }.awaitAll().filterNotNull()
            }
            _confusableDetails.value = resolved
        }
    }

    suspend fun getStrokePaths(kanji: String): List<String> {
        detailCache[kanji]?.strokePaths?.takeIf { it.isNotEmpty() }?.let { return it }
        return contentRepository.getKanjiStrokes(kanji)?.paths ?: emptyList()
    }

    fun markKanjiLearned(detail: KanjiDetail) {
        val userId = auth.currentUser?.uid ?: return
        bindToUser(userId)
        if (_togglingKanji.value == detail.kanji) return
        viewModelScope.launch {
            val prevMap = _learnedKanjiMap.value
            _togglingKanji.value = detail.kanji
            try {
                val lvl = detail.jlpt?.let { "N$it" } ?: _selectedLevel.value.takeIf { it != "ALL" } ?: "N5"
                val now = System.currentTimeMillis()
                val nextReview = nextReviewTimeAt6AM(1)
                val optimistic = KanjiSrsState(
                    kanji = detail.kanji,
                    level = lvl,
                    learned = true,
                    timestamp = now,
                    repetition = 0,
                    interval = 1,
                    easeFactor = 2.5f,
                    nextReviewTime = nextReview,
                    isMastered = false
                )
                _learnedKanjiMap.value = prevMap + (detail.kanji to optimistic)
                refreshDueReviewList()
                val payload = JSONObject().apply {
                    put("level", lvl)
                    put("timestamp", now)
                    put("repetition", 0)
                    put("interval", 1)
                    put("easeFactor", 2.5)
                    put("nextReviewTime", nextReview)
                    put("isMastered", false)
                    put("recordActivity", true)
                    put("isReview", false)
                    put("isCorrect", false)
                }
                val saved = try {
                    NihonlishBackendClient.upsertLearnedKanji(detail.kanji, payload)
                } catch (e: Exception) {
                    _learnedKanjiMap.value = prevMap
                    refreshDueReviewList()
                    throw e
                }
                val key = saved.kanji.ifBlank { detail.kanji }
                _learnedKanjiMap.value = _learnedKanjiMap.value + (key to saved.copy(kanji = key))
                refreshDueReviewList()
                StudySyncBus.emit(StudySyncEvent.LEARNED_KANJI)
                StudySyncBus.emit(StudySyncEvent.PROGRESS)
            } catch (e: Exception) {
                _error.value = "Không thể lưu Kanji đã học: ${e.message}"
            } finally {
                if (_togglingKanji.value == detail.kanji) {
                    _togglingKanji.value = null
                }
            }
        }
    }

    fun unmarkKanjiLearned(kanji: String) {
        if (auth.currentUser == null) return
        if (_togglingKanji.value == kanji) return
        viewModelScope.launch {
            val prevMap = _learnedKanjiMap.value
            _togglingKanji.value = kanji
            try {
                _learnedKanjiMap.value = prevMap - kanji
                refreshDueReviewList()
                try {
                    NihonlishBackendClient.deleteLearnedKanji(kanji)
                } catch (e: Exception) {
                    _learnedKanjiMap.value = prevMap
                    refreshDueReviewList()
                    throw e
                }
                StudySyncBus.emit(StudySyncEvent.LEARNED_KANJI)
            } catch (e: Exception) {
                _error.value = "Không thể bỏ đánh dấu Kanji: ${e.message}"
            } finally {
                if (_togglingKanji.value == kanji) {
                    _togglingKanji.value = null
                }
            }
        }
    }

    fun processKanjiReview(detail: KanjiDetail, quality: Int) {
        val userId = auth.currentUser?.uid ?: return
        bindToUser(userId)
        viewModelScope.launch {
            try {
                val existing = _learnedKanjiMap.value[detail.kanji]
                val lvl = existing?.level?.ifEmpty { null }
                    ?: detail.jlpt?.let { "N$it" }
                    ?: "N5"
                var newRep = existing?.repetition ?: 0
                var newInterval = existing?.interval ?: 1
                var newEase = existing?.easeFactor ?: 2.5f

                when (quality) {
                    0 -> {
                        newRep = 0
                        newInterval = 1
                        newEase = (newEase - 0.20f).coerceAtLeast(1.3f)
                    }
                    3 -> {
                        newInterval = 1
                        newEase = (newEase - 0.15f).coerceAtLeast(1.3f)
                        newRep++
                    }
                    4 -> {
                        newInterval = when (newRep) {
                            0 -> 1
                            1 -> 3
                            else -> Math.round(newInterval * newEase)
                        }
                        newRep++
                    }
                    5 -> {
                        newInterval = when (newRep) {
                            0 -> 2
                            1 -> 6
                            else -> Math.round(newInterval * newEase * 1.3f)
                        }
                        newEase = (newEase + 0.15f).coerceAtMost(3.0f)
                        newRep++
                    }
                }

                val autoMastered = quality >= 4 && newRep >= 3 && newInterval >= 14
                val payload = JSONObject().apply {
                    put("level", lvl)
                    put("timestamp", existing?.timestamp?.takeIf { it > 0L } ?: System.currentTimeMillis())
                    put("repetition", newRep)
                    put("interval", if (autoMastered) 365 else newInterval)
                    put("easeFactor", newEase.toDouble())
                    put(
                        "nextReviewTime",
                        if (autoMastered) {
                            NihonlishBackendClient.MASTERED_NEXT_REVIEW_TIME
                        } else {
                            nextReviewTimeAt6AM(newInterval)
                        }
                    )
                    put("isMastered", autoMastered)
                    put("recordActivity", true)
                    put("isReview", true)
                    put("isCorrect", quality >= 3)
                }

                val saved = NihonlishBackendClient.upsertLearnedKanji(detail.kanji, payload)
                val key = saved.kanji.ifBlank { detail.kanji }
                _learnedKanjiMap.value = _learnedKanjiMap.value + (key to saved.copy(kanji = key))
                refreshDueReviewList()
                StudySyncBus.emit(StudySyncEvent.LEARNED_KANJI)
                StudySyncBus.emit(StudySyncEvent.PROGRESS)
            } catch (e: Exception) {
                _error.value = "Không thể lưu kết quả ôn Kanji: ${e.message}"
            }
        }
    }

    fun markKanjiMastered(detail: KanjiDetail) {
        val userId = auth.currentUser?.uid ?: return
        bindToUser(userId)
        if (_togglingKanji.value == detail.kanji) return
        viewModelScope.launch {
            val prevMap = _learnedKanjiMap.value
            _togglingKanji.value = detail.kanji
            try {
                val existing = prevMap[detail.kanji]
                val lvl = existing?.level?.ifEmpty { null }
                    ?: detail.jlpt?.let { "N$it" }
                    ?: _selectedLevel.value.takeIf { it != "ALL" }
                    ?: "N5"
                val ts = existing?.timestamp?.takeIf { it > 0L } ?: System.currentTimeMillis()
                val newRep = (existing?.repetition ?: 0) + 1
                val ease = existing?.easeFactor ?: 2.5f
                val optimistic = KanjiSrsState(
                    kanji = detail.kanji,
                    level = lvl,
                    learned = true,
                    timestamp = ts,
                    repetition = newRep,
                    interval = 365,
                    easeFactor = ease,
                    nextReviewTime = NihonlishBackendClient.MASTERED_NEXT_REVIEW_TIME,
                    isMastered = true
                )
                _learnedKanjiMap.value = prevMap + (detail.kanji to optimistic)
                refreshDueReviewList()
                val payload = JSONObject().apply {
                    put("level", lvl)
                    put("timestamp", ts)
                    put("repetition", newRep)
                    put("interval", 365)
                    put("easeFactor", ease.toDouble())
                    put("nextReviewTime", NihonlishBackendClient.MASTERED_NEXT_REVIEW_TIME)
                    put("isMastered", true)
                    put("recordActivity", true)
                    put("isReview", true)
                    put("isCorrect", true)
                }
                val saved = try {
                    NihonlishBackendClient.upsertLearnedKanji(detail.kanji, payload)
                } catch (e: Exception) {
                    _learnedKanjiMap.value = prevMap
                    refreshDueReviewList()
                    throw e
                }
                val key = saved.kanji.ifBlank { detail.kanji }
                _learnedKanjiMap.value = _learnedKanjiMap.value + (key to saved.copy(kanji = key))
                refreshDueReviewList()
                StudySyncBus.emit(StudySyncEvent.LEARNED_KANJI)
                StudySyncBus.emit(StudySyncEvent.PROGRESS)
            } catch (e: Exception) {
                _error.value = "Không thể đánh dấu thuộc lòng Kanji: ${e.message}"
            } finally {
                if (_togglingKanji.value == detail.kanji) {
                    _togglingKanji.value = null
                }
            }
        }
    }

    fun unmarkKanjiMastered(detail: KanjiDetail) {
        val userId = auth.currentUser?.uid ?: return
        bindToUser(userId)
        if (_togglingKanji.value == detail.kanji) return
        viewModelScope.launch {
            val prevMap = _learnedKanjiMap.value
            _togglingKanji.value = detail.kanji
            try {
                val existing = prevMap[detail.kanji]
                val lvl = existing?.level?.ifEmpty { null }
                    ?: detail.jlpt?.let { "N$it" }
                    ?: _selectedLevel.value.takeIf { it != "ALL" }
                    ?: "N5"
                val ts = existing?.timestamp?.takeIf { it > 0L } ?: System.currentTimeMillis()
                val rep = existing?.repetition ?: 0
                val ease = existing?.easeFactor ?: 2.5f
                val nextReview = nextReviewTimeAt6AM(7)
                val optimistic = KanjiSrsState(
                    kanji = detail.kanji,
                    level = lvl,
                    learned = true,
                    timestamp = ts,
                    repetition = rep,
                    interval = 7,
                    easeFactor = ease,
                    nextReviewTime = nextReview,
                    isMastered = false
                )
                _learnedKanjiMap.value = prevMap + (detail.kanji to optimistic)
                refreshDueReviewList()
                val payload = JSONObject().apply {
                    put("level", lvl)
                    put("timestamp", ts)
                    put("repetition", rep)
                    put("interval", 7)
                    put("easeFactor", ease.toDouble())
                    put("nextReviewTime", nextReview)
                    put("isMastered", false)
                    put("recordActivity", false)
                    put("isReview", false)
                    put("isCorrect", false)
                }
                val saved = try {
                    NihonlishBackendClient.upsertLearnedKanji(detail.kanji, payload)
                } catch (e: Exception) {
                    _learnedKanjiMap.value = prevMap
                    refreshDueReviewList()
                    throw e
                }
                val key = saved.kanji.ifBlank { detail.kanji }
                _learnedKanjiMap.value = _learnedKanjiMap.value + (key to saved.copy(kanji = key))
                refreshDueReviewList()
                StudySyncBus.emit(StudySyncEvent.LEARNED_KANJI)
            } catch (e: Exception) {
                _error.value = "Không thể bỏ đánh dấu thuộc lòng Kanji: ${e.message}"
            } finally {
                if (_togglingKanji.value == detail.kanji) {
                    _togglingKanji.value = null
                }
            }
        }
    }

    fun getCachedDetail(kanji: String): KanjiDetail? = detailCache[kanji]

    fun getPracticePool(level: String? = null, focusKanji: String? = null): List<KanjiDetail> {
        if (!focusKanji.isNullOrBlank()) {
            val focus = detailCache[focusKanji]
            if (focus != null) {
                val twins = focus.confusables.mapNotNull { detailCache[it] }
                return (listOf(focus) + twins).distinctBy { it.kanji }
            }
        }
        return if (!level.isNullOrBlank() && level != "ALL") {
            levelDetailsCache[normalizeLevel(level)] ?: _kanjiDetails.value
        } else {
            _kanjiDetails.value
        }
    }

    override fun onCleared() {
        super.onCleared()
        syncJob?.cancel()
        syncJob = null
    }
}
