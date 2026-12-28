package com.group02.mobile.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.Source
import com.group02.mobile.data.model.alphabet.KanjiDetail
import com.group02.mobile.data.model.alphabet.KanjiFilterType
import com.group02.mobile.data.model.alphabet.KanjiSortMode
import com.group02.mobile.data.model.alphabet.KanjiSrsState
import com.group02.mobile.data.repository.ContentRepository
import com.group02.mobile.data.repository.DashboardRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import java.util.Calendar

/**
 * Offline-first Kanji ViewModel backed by `nihonlish_content.db` (13,108 Kanji + 6,416 KanjiVG strokes + jukugo + sentences).
 * Optionally overlays cached `hanViet` / `mnemonic` / `confusables` from Firestore `Source.CACHE` (0 server reads).
 * Keeps all `users/{uid}/learned_kanji` SRS sync with Firestore intact.
 */
class KanjiViewModel(application: Application) : AndroidViewModel(application) {
    private val contentRepository = ContentRepository(application.applicationContext)
    private val db = FirebaseFirestore.getInstance()
    private val auth = FirebaseAuth.getInstance()
    private val dashboardRepository = DashboardRepository()
    private val levelsOrder = listOf("N5", "N4", "N3", "N2", "N1")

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

    private var learnedListener: ListenerRegistration? = null
    private var boundUserId: String? = null
    private var searchJob: Job? = null

    init {
        auth.currentUser?.uid?.let { bindToUser(it) }
    }

    fun bindToUser(userId: String) {
        if (boundUserId == userId) return
        clearUserSession()
        boundUserId = userId
        learnedListener = db.collection("users").document(userId)
            .collection("learned_kanji")
            .addSnapshotListener { snapshot, error ->
                if (error != null) return@addSnapshotListener
                val map = mutableMapOf<String, KanjiSrsState>()
                snapshot?.documents?.forEach { doc ->
                    val kanji = doc.getString("kanji")?.trim().takeUnless { it.isNullOrEmpty() } ?: doc.id
                    if (kanji.isEmpty()) return@forEach
                    val learned = doc.getBoolean("learned") ?: true
                    if (!learned) return@forEach
                    map[kanji] = KanjiSrsState(
                        kanji = kanji,
                        level = doc.getString("level") ?: "",
                        learned = true,
                        timestamp = doc.getLong("timestamp") ?: 0L,
                        repetition = (doc.getLong("repetition") ?: 0L).toInt(),
                        interval = (doc.getLong("interval") ?: 1L).toInt(),
                        easeFactor = (doc.getDouble("easeFactor") ?: 2.5).toFloat(),
                        nextReviewTime = doc.getLong("nextReviewTime") ?: 0L,
                        isMastered = doc.getBoolean("isMastered") ?: false
                    )
                }
                _learnedKanjiMap.value = map
                refreshDueReviewList()
            }
    }

    fun clearUserSession() {
        learnedListener?.remove()
        learnedListener = null
        boundUserId = null
        _learnedKanjiMap.value = emptyMap()
        _dueReviewKanji.value = emptyList()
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

    private fun readStringList(doc: DocumentSnapshot, field: String): List<String> {
        val raw = doc.get(field) as? List<*> ?: return emptyList()
        return raw.mapNotNull { it as? String }
            .map { it.trim() }
            .filter { it.isNotEmpty() }
    }

    /**
     * Reads cached-only enrichment (`hanViet`, `mnemonic`, `confusables`) from Firestore `Source.CACHE`.
     * Never triggers a server read.
     */
    private suspend fun overlayCachedEnrichment(base: KanjiDetail): KanjiDetail {
        if (base.hanViet.isNotBlank() && base.mnemonic.isNotBlank() && base.confusables.isNotEmpty()) {
            return base
        }
        val lvl = base.jlpt?.let { "N$it" }
        val candidates = if (lvl != null) listOf(lvl) else levelsOrder
        for (l in candidates) {
            val cached = try {
                db.collection("Kanji_$l").document(base.kanji).get(Source.CACHE).await()
            } catch (_: Exception) {
                null
            }
            if (cached != null && cached.exists()) {
                val hv = cached.getString("hanViet")?.trim().orEmpty()
                val mn = cached.getString("mnemonic")?.trim().orEmpty()
                val cf = readStringList(cached, "confusables")
                if (hv.isNotEmpty() || mn.isNotEmpty() || cf.isNotEmpty()) {
                    return base.copy(
                        hanViet = hv.ifEmpty { base.hanViet },
                        mnemonic = mn.ifEmpty { base.mnemonic },
                        confusables = if (cf.isNotEmpty()) cf else base.confusables
                    )
                }
            }
        }
        return base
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
                    // Try lightweight cached overlay for hanViet on already-cached docs
                    val withCache = fetched.map { detail ->
                        detailCache[detail.kanji]?.let { if (it.hanViet.isNotBlank()) it else detail } ?: detail
                    }
                    levelDetailsCache[label] = withCache
                    withCache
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
            delay(150)
            try {
                val res = contentRepository.searchKanji(trimmed, limit = 80)
                res.forEach { detailCache.putIfAbsent(it.kanji, it) }
                _searchResults.value = res
            } catch (_: Exception) {
                _searchResults.value = emptyList()
            }
        }
    }

    fun fetchKanjiDetail(kanji: String) {
        viewModelScope.launch {
            _isDetailLoading.value = true
            _detailError.value = null
            _kanjiDetail.value = null
            _confusableDetails.value = emptyList()
            try {
                val offline = contentRepository.getKanjiDetail(kanji)
                if (offline != null) {
                    val enriched = overlayCachedEnrichment(offline)
                    detailCache[enriched.kanji] = enriched
                    _kanjiDetail.value = enriched
                    loadConfusableDetails(enriched)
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
        viewModelScope.launch {
            try {
                val lvl = detail.jlpt?.let { "N$it" } ?: _selectedLevel.value.takeIf { it != "ALL" } ?: "N5"
                val payload = mapOf(
                    "kanji" to detail.kanji,
                    "level" to lvl,
                    "learned" to true,
                    "timestamp" to System.currentTimeMillis(),
                    "repetition" to 0,
                    "interval" to 1,
                    "easeFactor" to 2.5,
                    "nextReviewTime" to nextReviewTimeAt6AM(1),
                    "isMastered" to false
                )
                db.collection("users").document(userId)
                    .collection("learned_kanji")
                    .document(detail.kanji)
                    .set(payload)
                    .await()

                dashboardRepository.recordActivity(
                    uid = userId,
                    isReview = false,
                    isCorrect = false,
                    activityCount = 1
                )
            } catch (e: Exception) {
                _error.value = "Không thể lưu Kanji đã học: ${e.message}"
            }
        }
    }

    fun unmarkKanjiLearned(kanji: String) {
        val userId = auth.currentUser?.uid ?: return
        viewModelScope.launch {
            try {
                db.collection("users").document(userId)
                    .collection("learned_kanji")
                    .document(kanji)
                    .delete()
                    .await()
            } catch (e: Exception) {
                _error.value = "Không thể bỏ đánh dấu Kanji: ${e.message}"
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

                val payload = mapOf(
                    "kanji" to detail.kanji,
                    "level" to lvl,
                    "learned" to true,
                    "timestamp" to (existing?.timestamp?.takeIf { it > 0L } ?: System.currentTimeMillis()),
                    "repetition" to newRep,
                    "interval" to newInterval,
                    "easeFactor" to newEase.toDouble(),
                    "nextReviewTime" to nextReviewTimeAt6AM(newInterval),
                    "isMastered" to false
                )

                db.collection("users").document(userId)
                    .collection("learned_kanji")
                    .document(detail.kanji)
                    .set(payload)
                    .await()

                dashboardRepository.recordActivity(
                    uid = userId,
                    isReview = true,
                    isCorrect = quality >= 3,
                    activityCount = 1
                )
            } catch (e: Exception) {
                _error.value = "Không thể lưu kết quả ôn Kanji: ${e.message}"
            }
        }
    }

    fun markKanjiMastered(detail: KanjiDetail) {
        val userId = auth.currentUser?.uid ?: return
        bindToUser(userId)
        viewModelScope.launch {
            try {
                val existing = _learnedKanjiMap.value[detail.kanji]
                val lvl = existing?.level?.ifEmpty { null }
                    ?: detail.jlpt?.let { "N$it" }
                    ?: "N5"
                val payload = mapOf(
                    "kanji" to detail.kanji,
                    "level" to lvl,
                    "learned" to true,
                    "timestamp" to (existing?.timestamp?.takeIf { it > 0L } ?: System.currentTimeMillis()),
                    "repetition" to ((existing?.repetition ?: 0) + 1),
                    "interval" to 365,
                    "easeFactor" to (existing?.easeFactor ?: 2.5f).toDouble(),
                    "nextReviewTime" to Long.MAX_VALUE,
                    "isMastered" to true
                )
                db.collection("users").document(userId)
                    .collection("learned_kanji")
                    .document(detail.kanji)
                    .set(payload)
                    .await()

                dashboardRepository.recordActivity(
                    uid = userId,
                    isReview = true,
                    isCorrect = true,
                    activityCount = 1
                )
            } catch (e: Exception) {
                _error.value = "Không thể đánh dấu thuộc lòng Kanji: ${e.message}"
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
        learnedListener?.remove()
        learnedListener = null
    }
}
