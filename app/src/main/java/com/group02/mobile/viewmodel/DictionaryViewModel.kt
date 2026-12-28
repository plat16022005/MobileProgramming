package com.group02.mobile.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import com.group02.mobile.data.model.content.FuriganaSegment
import com.group02.mobile.data.model.content.PitchAccent
import com.group02.mobile.data.model.content.RichWordDetail
import com.group02.mobile.data.repository.ContentRepository
import com.group02.mobile.data.repository.DashboardRepository
import com.group02.mobile.utils.LearnedWordMapper
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import java.util.Calendar

enum class FilterType {
    ALL, LEARNED, NOT_LEARNED
}

enum class WordCategoryFilter(val label: String) {
    ALL("Tất cả"),
    COMMON("Phổ biến"),
    VERB("Động từ"),
    ADJECTIVE("Tính từ"),
    NOUN("Danh từ"),
    ATEJI("Ateji")
}

data class DictionaryWord(
    /** JMdict word ID (matches `words.id` in SQLite and Firestore `learned_words` doc ID) */
    val vocabId: String = "",
    val word: String = "",
    val hiragana: String = "",
    val romaji: String = "",
    val meanings: String = "",
    val isLearned: Boolean = false,
    val jlpt: String? = null,
    val pitch: PitchAccent? = null,
    val furigana: List<FuriganaSegment> = emptyList(),
    val pos: String = "",
    val isCommon: Boolean = false,
    val isAteji: Boolean = false
)

class DictionaryViewModel(application: Application) : AndroidViewModel(application) {
    private val contentRepository = ContentRepository(application.applicationContext)
    private val db = FirebaseFirestore.getInstance()
    private val auth = FirebaseAuth.getInstance()
    private val dashboardRepository = DashboardRepository()

    val levels = listOf("N5", "N4", "N3", "N2", "N1", "ALL")

    private val _currentLevel = MutableStateFlow("N5")
    val currentLevel: StateFlow<String> = _currentLevel.asStateFlow()

    private val _words = MutableStateFlow<List<DictionaryWord>>(emptyList())
    private val _learnedWordIds = MutableStateFlow<Set<String>>(emptySet())

    private val _filterType = MutableStateFlow(FilterType.ALL)
    val filterType: StateFlow<FilterType> = _filterType.asStateFlow()

    private val _categoryFilter = MutableStateFlow(WordCategoryFilter.ALL)
    val categoryFilter: StateFlow<WordCategoryFilter> = _categoryFilter.asStateFlow()

    private var learnedWordDocuments: List<DocumentSnapshot> = emptyList()

    val words: StateFlow<List<DictionaryWord>> = combine(_words, _learnedWordIds, _filterType) { words, _, filter ->
        val updatedWords = words.map { item ->
            item.copy(isLearned = isItemLearned(item))
        }
        when (filter) {
            FilterType.ALL -> updatedWords
            FilterType.LEARNED -> updatedWords.filter { it.isLearned }
            FilterType.NOT_LEARNED -> updatedWords.filter { !it.isLearned }
        }
    }.stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

    private val _selectedWordDetail = MutableStateFlow<RichWordDetail?>(null)
    val selectedWordDetail: StateFlow<RichWordDetail?> = _selectedWordDetail.asStateFlow()

    private val _isDetailLoading = MutableStateFlow(false)
    val isDetailLoading: StateFlow<Boolean> = _isDetailLoading.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error.asStateFlow()

    private val _isEndReached = MutableStateFlow(false)
    val isEndReached: StateFlow<Boolean> = _isEndReached.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _isSearching = MutableStateFlow(false)
    val isSearching: StateFlow<Boolean> = _isSearching.asStateFlow()

    private var currentOffset = 0
    private val pageSize = 40
    private var searchJob: Job? = null

    private var learnedWordsListener: ListenerRegistration? = null
    private var boundUserId: String? = null

    init {
        auth.currentUser?.uid?.let { bindToUser(it) }
        loadWords(isFirstPage = true)
    }

    private fun isItemLearned(item: DictionaryWord): Boolean {
        if (learnedWordDocuments.isEmpty()) return false
        return learnedWordDocuments.any { doc ->
            LearnedWordMapper.isLearnedMatch(item.vocabId, item.word, item.hiragana, doc)
        }
    }

    fun isWordLearnedById(wordId: String, kanji: String = "", kana: String = ""): Boolean {
        if (learnedWordDocuments.isEmpty()) return false
        return learnedWordDocuments.any { doc ->
            LearnedWordMapper.isLearnedMatch(wordId, kanji, kana, doc)
        }
    }

    fun bindToUser(userId: String) {
        if (boundUserId == userId) return
        clearUserSession()
        boundUserId = userId
        learnedWordsListener = db.collection("users").document(userId)
            .collection("learned_words")
            .addSnapshotListener { snapshot, error ->
                if (error != null) return@addSnapshotListener
                learnedWordDocuments = snapshot?.documents ?: emptyList()
                refreshLearnedIdsForCurrentLevel()
                if (_filterType.value == FilterType.LEARNED) {
                    loadLearnedWords()
                }
            }
    }

    private fun refreshLearnedIdsForCurrentLevel() {
        val lvl = _currentLevel.value
        _learnedWordIds.value = learnedWordDocuments
            .filter { lvl == "ALL" || LearnedWordMapper.matchesLevel(it, lvl) }
            .map { it.id }
            .toSet()
    }

    fun clearUserSession() {
        learnedWordsListener?.remove()
        learnedWordsListener = null
        boundUserId = null
        learnedWordDocuments = emptyList()
        _learnedWordIds.value = emptySet()
    }

    fun setFilterType(filterType: FilterType) {
        if (_filterType.value == filterType) return
        _filterType.value = filterType
        when (filterType) {
            FilterType.LEARNED -> loadLearnedWords()
            FilterType.ALL, FilterType.NOT_LEARNED -> {
                if (_searchQuery.value.isBlank()) loadWords(isFirstPage = true)
            }
        }
    }

    fun setCategoryFilter(filter: WordCategoryFilter) {
        if (_categoryFilter.value == filter) return
        _categoryFilter.value = filter
        if (_searchQuery.value.isNotBlank()) {
            searchWords(_searchQuery.value)
        } else if (_filterType.value != FilterType.LEARNED) {
            loadWords(isFirstPage = true)
        }
    }

    fun onSearchQueryChange(query: String) {
        _searchQuery.value = query
        searchJob?.cancel()
        if (query.isBlank()) {
            if (_filterType.value == FilterType.LEARNED) loadLearnedWords()
            else loadWords(isFirstPage = true)
            return
        }
        // Fast offline debounce search (150ms)
        searchJob = viewModelScope.launch {
            delay(150)
            searchWords(query)
        }
    }

    fun performSearch() {
        val query = _searchQuery.value
        if (query.isNotBlank()) {
            searchJob?.cancel()
            searchWords(query)
        }
    }

    fun setLevel(level: String) {
        val normalized = if (level in levels) level else "N5"
        if (_currentLevel.value != normalized) {
            _currentLevel.value = normalized
            refreshLearnedIdsForCurrentLevel()
            if (_searchQuery.value.isNotBlank()) {
                searchWords(_searchQuery.value)
            } else {
                when (_filterType.value) {
                    FilterType.LEARNED -> loadLearnedWords()
                    else -> loadWords(isFirstPage = true)
                }
            }
        }
    }

    fun loadMoreWords() {
        if (_filterType.value == FilterType.LEARNED || _searchQuery.value.isNotBlank()) return
        if (!_isLoading.value && !_isEndReached.value) {
            loadWords(isFirstPage = false)
        }
    }

    fun loadWordDetail(wordId: String) {
        viewModelScope.launch {
            _isDetailLoading.value = true
            _selectedWordDetail.value = null
            try {
                _selectedWordDetail.value = contentRepository.getWordDetail(wordId)
            } catch (e: Exception) {
                _error.value = e.message ?: "Không thể tải chi tiết từ vựng"
            } finally {
                _isDetailLoading.value = false
            }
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

    fun toggleLearned(dictionaryWord: DictionaryWord) {
        val userId = auth.currentUser?.uid ?: return
        viewModelScope.launch {
            try {
                val existingDoc = learnedWordDocuments.firstOrNull { doc ->
                    LearnedWordMapper.isLearnedMatch(
                        dictionaryWord.vocabId,
                        dictionaryWord.word,
                        dictionaryWord.hiragana,
                        doc
                    )
                }

                if (dictionaryWord.isLearned || existingDoc != null) {
                    when {
                        existingDoc != null -> existingDoc.reference.delete().await()
                        dictionaryWord.vocabId.isNotEmpty() -> {
                            db.collection("users").document(userId)
                                .collection("learned_words")
                                .document(dictionaryWord.vocabId)
                                .delete()
                                .await()
                        }
                        else -> return@launch
                    }
                } else {
                    val vocabId = dictionaryWord.vocabId.ifEmpty { return@launch }
                    val storedLevel = dictionaryWord.jlpt ?: "OTHER"
                    val learnedRef = db.collection("users").document(userId)
                        .collection("learned_words").document(vocabId)

                    val existing = learnedRef.get().await()
                    if (!existing.exists()) {
                        learnedRef.set(
                            LearnedWordMapper.newLearnedWordPayload(
                                vocabId = vocabId,
                                level = storedLevel,
                                word = dictionaryWord.word,
                                hiragana = dictionaryWord.hiragana,
                                romaji = dictionaryWord.romaji,
                                meanings = dictionaryWord.meanings,
                                nextReviewTime = nextReviewTimeAt6AM(1)
                            )
                        ).await()

                        dashboardRepository.recordActivity(
                            uid = userId,
                            isReview = false,
                            isCorrect = false,
                            activityCount = 1
                        )
                    }
                }
            } catch (e: Exception) {
                _error.value = "Không thể cập nhật trạng thái: ${e.message}"
            }
        }
    }

    fun toggleLearnedRich(detail: RichWordDetail) {
        val learned = isWordLearnedById(detail.id, detail.kanji, detail.kana)
        toggleLearned(detail.toDictionaryWord(isLearned = learned))
    }

    private fun searchWords(query: String) {
        viewModelScope.launch {
            _isSearching.value = true
            _isLoading.value = true
            _error.value = null
            _isEndReached.value = true
            try {
                val results = contentRepository.searchWords(
                    query = query,
                    level = _currentLevel.value,
                    limit = 60,
                    categoryFilter = _categoryFilter.value.name
                )
                _words.value = results.map { it.toDictionaryWord(isLearned = false) }
            } catch (e: Exception) {
                _error.value = e.message ?: "Lỗi khi tìm kiếm từ vựng"
            } finally {
                _isLoading.value = false
                _isSearching.value = false
            }
        }
    }

    private fun loadLearnedWords() {
        viewModelScope.launch {
            _isLoading.value = true
            _error.value = null
            _isEndReached.value = true
            try {
                val lvl = _currentLevel.value
                val docs = learnedWordDocuments.filter { lvl == "ALL" || LearnedWordMapper.matchesLevel(it, lvl) }
                if (docs.isEmpty()) {
                    _words.value = emptyList()
                    return@launch
                }
                val docIds = docs.map { it.id }
                val fromDb = contentRepository.getWordsByIds(docIds).associateBy { it.id }
                _words.value = docs.mapNotNull { doc ->
                    val dbWord = fromDb[doc.id]
                    if (dbWord != null) {
                        dbWord.toDictionaryWord(isLearned = true)
                    } else {
                        val word = doc.getString("word").orEmpty()
                        val hira = doc.getString("hiragana").orEmpty()
                        if (word.isBlank() && hira.isBlank()) null
                        else DictionaryWord(
                            vocabId = doc.id,
                            word = word,
                            hiragana = hira,
                            romaji = doc.getString("romaji").orEmpty(),
                            meanings = doc.getString("meanings").orEmpty(),
                            isLearned = true,
                            jlpt = doc.getString("level")?.takeIf { it != "OTHER" }
                        )
                    }
                }.sortedBy { it.word.ifEmpty { it.hiragana } }
            } catch (e: Exception) {
                _error.value = e.message ?: "Không thể tải từ đã thuộc"
                _words.value = emptyList()
            } finally {
                _isLoading.value = false
            }
        }
    }

    private fun loadWords(isFirstPage: Boolean) {
        viewModelScope.launch {
            if (isFirstPage) {
                _words.value = emptyList()
                currentOffset = 0
                _isEndReached.value = false
            }
            _isLoading.value = true
            _error.value = null
            try {
                val raw = contentRepository.getWordsByLevel(
                    level = _currentLevel.value,
                    limit = pageSize,
                    offset = currentOffset,
                    categoryFilter = _categoryFilter.value.name
                )
                val mapped = raw.map { it.toDictionaryWord(isLearned = false) }
                _words.value = if (isFirstPage) mapped else (_words.value + mapped)
                currentOffset += raw.size
                if (raw.size < pageSize) _isEndReached.value = true
            } catch (e: Exception) {
                _error.value = e.message ?: "Không thể tải danh sách từ vựng"
            } finally {
                _isLoading.value = false
            }
        }
    }

    private fun RichWordDetail.toDictionaryWord(isLearned: Boolean): DictionaryWord = DictionaryWord(
        vocabId = id,
        word = kanji,
        hiragana = kana,
        romaji = "",
        meanings = meaningsVi,
        isLearned = isLearned,
        jlpt = jlpt,
        pitch = pitch,
        furigana = furigana,
        pos = posList.firstOrNull().orEmpty(),
        isCommon = isCommon,
        isAteji = isAteji
    )
}
