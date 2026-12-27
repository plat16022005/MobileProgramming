package com.group02.mobile.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.Source
import com.group02.mobile.data.model.alphabet.KanjiCompound
import com.group02.mobile.data.model.alphabet.KanjiDetail
import com.group02.mobile.data.model.alphabet.KanjiFilterType
import com.group02.mobile.data.model.alphabet.KanjiSrsState
import com.group02.mobile.data.repository.DashboardRepository
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import java.util.Calendar

class KanjiViewModel : ViewModel() {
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

    private val _learnedKanjiMap = MutableStateFlow<Map<String, KanjiSrsState>>(emptyMap())
    val learnedKanjiMap: StateFlow<Map<String, KanjiSrsState>> = _learnedKanjiMap

    private val _dueReviewKanji = MutableStateFlow<List<KanjiDetail>>(emptyList())
    val dueReviewKanji: StateFlow<List<KanjiDetail>> = _dueReviewKanji

    private val _confusableDetails = MutableStateFlow<List<KanjiDetail>>(emptyList())
    val confusableDetails: StateFlow<List<KanjiDetail>> = _confusableDetails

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

    private fun readCompounds(doc: DocumentSnapshot): List<KanjiCompound> {
        val raw = doc.get("compounds") as? List<*> ?: return emptyList()
        val out = ArrayList<KanjiCompound>(raw.size)
        for (entry in raw) {
            when (entry) {
                is Map<*, *> -> {
                    val word = (entry["word"] as? String)?.trim().orEmpty()
                    val reading = (entry["reading"] as? String)?.trim().orEmpty()
                    val meaning = (entry["meaning"] as? String)?.trim().orEmpty()
                    if (word.isNotEmpty() && meaning.isNotEmpty()) {
                        out.add(KanjiCompound(word = word, reading = reading, meaning = meaning))
                    }
                }
                is String -> {
                    val parts = entry.split("|")
                    if (parts.size >= 3) {
                        val word = parts[0].trim()
                        val reading = parts[1].trim()
                        val meaning = parts[2].trim()
                        if (word.isNotEmpty() && meaning.isNotEmpty()) {
                            out.add(KanjiCompound(word = word, reading = reading, meaning = meaning))
                        }
                    }
                }
            }
        }
        return out
    }

    private fun docToKanjiDetail(doc: DocumentSnapshot): KanjiDetail? {
        if (!doc.exists()) return null
        val kanji = doc.getString("kanji")?.trim().takeUnless { it.isNullOrEmpty() } ?: doc.id
        if (kanji.isEmpty()) return null

        return KanjiDetail(
            kanji = kanji,
            grade = doc.getLong("grade")?.toInt(),
            strokeCount = doc.getLong("strokeCount")?.toInt(),
            meanings = readStringList(doc, "meanings"),
            kunReadings = readStringList(doc, "kunReadings"),
            onReadings = readStringList(doc, "onReadings"),
            jlpt = doc.getLong("jlpt")?.toInt(),
            unicode = doc.getString("unicode")?.takeIf { it.isNotBlank() },
            heisigEn = doc.getString("heisigEn")?.takeIf { it.isNotBlank() },
            hanViet = doc.getString("hanViet")?.trim().orEmpty(),
            radicals = readStringList(doc, "radicals"),
            mnemonic = doc.getString("mnemonic")?.trim().orEmpty(),
            compounds = readCompounds(doc),
            confusables = readStringList(doc, "confusables")
        )
    }

    private suspend fun fetchLevelDetailsFromFirestore(level: String): List<KanjiDetail> {
        levelDetailsCache[level]?.let { cached ->
            if (cached.isNotEmpty()) return cached
        }

        val colRef = db.collection("Kanji_$level")
        // Source.CACHE-first: 0 server reads after first download;
        // automatically upgrades from SERVER if cache is empty or lacks enriched hanViet fields.
        val cachedSnap = try {
            colRef.get(Source.CACHE).await()
        } catch (_: Exception) {
            null
        }
        val cacheHasEnrichedData = cachedSnap != null &&
            !cachedSnap.isEmpty &&
            cachedSnap.documents.any { !it.getString("hanViet").isNullOrBlank() }

        val snapshot = if (cacheHasEnrichedData) {
            cachedSnap!!
        } else {
            colRef.get(Source.SERVER).await()
        }

        val items = snapshot.documents
            .mapNotNull { docToKanjiDetail(it) }
            .sortedWith(compareBy({ it.strokeCount ?: Int.MAX_VALUE }, { it.kanji }))

        items.forEach { detailCache[it.kanji] = it }
        levelDetailsCache[level] = items
        return items
    }

    fun fetchAllKanji(jlptLevel: String? = null) {
        val label = if (jlptLevel.isNullOrBlank()) "ALL" else normalizeLevel(jlptLevel)
        _selectedLevel.value = label
        if (_kanjiDetails.value.isNotEmpty() && _currentJlptLevel.value == label) return
        _currentJlptLevel.value = label

        viewModelScope.launch {
            _isLoading.value = true
            _error.value = null
            try {
                val details = if (label != "ALL") {
                    fetchLevelDetailsFromFirestore(label)
                } else {
                    coroutineScope {
                        levelsOrder.map { lvl ->
                            async { fetchLevelDetailsFromFirestore(lvl) }
                        }.awaitAll().flatten().distinctBy { it.kanji }
                    }
                }
                _kanjiDetails.value = details
                _kanjiList.value = details.map { it.kanji }
                refreshDueReviewList()
            } catch (e: Exception) {
                _error.value = e.message ?: "Không thể tải danh sách Kanji từ Firestore"
            } finally {
                _isLoading.value = false
            }
        }
    }

    private suspend fun resolveDetailByKanji(kanji: String): KanjiDetail? {
        detailCache[kanji]?.let { return it }

        val cachedFound = coroutineScope {
            levelsOrder.map { lvl ->
                async {
                    try {
                        val doc = db.collection("Kanji_$lvl").document(kanji).get(Source.CACHE).await()
                        if (doc.exists() && !doc.getString("hanViet").isNullOrBlank()) {
                            docToKanjiDetail(doc)
                        } else {
                            null
                        }
                    } catch (_: Exception) {
                        null
                    }
                }
            }.awaitAll().firstOrNull { it != null }
        }
        if (cachedFound != null) {
            detailCache[cachedFound.kanji] = cachedFound
            return cachedFound
        }

        val found = coroutineScope {
            levelsOrder.map { lvl ->
                async {
                    try {
                        val doc = db.collection("Kanji_$lvl").document(kanji).get(Source.SERVER).await()
                        docToKanjiDetail(doc)
                    } catch (_: Exception) {
                        null
                    }
                }
            }.awaitAll().firstOrNull { it != null }
        }
        if (found != null) {
            detailCache[found.kanji] = found
        }
        return found
    }

    fun fetchKanjiDetail(kanji: String) {
        viewModelScope.launch {
            _isDetailLoading.value = true
            _detailError.value = null
            _kanjiDetail.value = null
            _confusableDetails.value = emptyList()
            try {
                val found = resolveDetailByKanji(kanji)
                if (found != null) {
                    _kanjiDetail.value = found
                    loadConfusableDetails(found)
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
                    async { resolveDetailByKanji(ch) }
                }.awaitAll().filterNotNull()
            }
            _confusableDetails.value = resolved
        }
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
