package com.group02.mobile.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.google.firebase.auth.FirebaseAuth
import com.group02.mobile.data.model.content.FuriganaSegment
import com.group02.mobile.data.model.content.PitchAccent
import com.group02.mobile.data.model.content.RichWordDetail
import com.group02.mobile.data.model.srs.SrsData
import com.group02.mobile.data.remote.NihonlishBackendClient
import com.group02.mobile.data.remote.StudySyncBus
import com.group02.mobile.data.remote.StudySyncEvent
import com.group02.mobile.data.repository.ContentRepository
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
import org.json.JSONObject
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
    /** JMdict word ID (matches `words.id` in local DB and backend learned word ID) */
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
    private val auth = FirebaseAuth.getInstance()

    val levels = listOf("N5", "N4", "N3", "N2", "N1", "ALL")

    private val _currentLevel = MutableStateFlow("N5")
    val currentLevel: StateFlow<String> = _currentLevel.asStateFlow()

    private val _words = MutableStateFlow<List<DictionaryWord>>(emptyList())
    private val _learnedWordIds = MutableStateFlow<Set<String>>(emptySet())

    private val _filterType = MutableStateFlow(FilterType.ALL)
    val filterType: StateFlow<FilterType> = _filterType.asStateFlow()

    private val _categoryFilter = MutableStateFlow(WordCategoryFilter.ALL)
    val categoryFilter: StateFlow<WordCategoryFilter> = _categoryFilter.asStateFlow()

    private val _learnedWords = MutableStateFlow<List<SrsData>>(emptyList())
    val allLearnedWords: StateFlow<List<SrsData>> = _learnedWords.asStateFlow()

    private val _togglingWordId = MutableStateFlow<String?>(null)
    val togglingWordId: StateFlow<String?> = _togglingWordId.asStateFlow()

    val words: StateFlow<List<DictionaryWord>> = combine(_words, _learnedWords, _filterType) { words, learnedList, filter ->
        val updatedWords = words.map { item ->
            item.copy(isLearned = isItemLearned(item, learnedList))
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

    private var syncJob: Job? = null
    private var boundUserId: String? = null

    init {
        auth.currentUser?.uid?.let { bindToUser(it) }
        loadWords(isFirstPage = true)
    }

    private fun isItemLearned(item: DictionaryWord, learnedList: List<SrsData> = _learnedWords.value): Boolean {
        if (learnedList.isEmpty()) return false
        return learnedList.any { learned ->
            LearnedWordMapper.isLearnedMatch(item.vocabId, item.word, item.hiragana, learned)
        }
    }

    fun isWordLearnedById(wordId: String, kanji: String = "", kana: String = ""): Boolean {
        val learnedList = _learnedWords.value
        if (learnedList.isEmpty()) return false
        return learnedList.any { learned ->
            LearnedWordMapper.isLearnedMatch(wordId, kanji, kana, learned)
        }
    }

    fun bindToUser(userId: String) {
        if (boundUserId == userId) return
        clearUserSession()
        boundUserId = userId
        refreshLearnedWords()
        syncJob = viewModelScope.launch {
            StudySyncBus.events.collect { event ->
                if (event == StudySyncEvent.LEARNED_WORDS) {
                    refreshLearnedWords()
                }
            }
        }
    }

    private fun refreshLearnedWords() {
        if (auth.currentUser == null) return
        viewModelScope.launch {
            try {
                _learnedWords.value = NihonlishBackendClient.getLearnedWords()
                refreshLearnedIdsForCurrentLevel()
                if (_filterType.value == FilterType.LEARNED) {
                    loadLearnedWords()
                }
            } catch (_: Exception) {
                // Retain last known list on transient error
            }
        }
    }

    private fun refreshLearnedIdsForCurrentLevel() {
        val lvl = _currentLevel.value
        _learnedWordIds.value = _learnedWords.value
            .filter { lvl == "ALL" || LearnedWordMapper.matchesLevel(it, lvl) }
            .map { it.wordId }
            .toSet()
    }

    fun clearUserSession() {
        syncJob?.cancel()
        syncJob = null
        boundUserId = null
        _learnedWords.value = emptyList()
        _learnedWordIds.value = emptySet()
        _togglingWordId.value = null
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
        }
    }

    fun performSearch() {
        val query = _searchQuery.value.trim()
        searchJob?.cancel()
        if (query.isBlank()) {
            if (_filterType.value == FilterType.LEARNED) loadLearnedWords()
            else loadWords(isFirstPage = true)
            return
        }
        searchWords(query)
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
        auth.currentUser?.uid?.let { uid ->
            bindToUser(uid)
            if (_learnedWords.value.isEmpty()) {
                refreshLearnedWords()
            }
        }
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
        val uid = auth.currentUser?.uid ?: return
        bindToUser(uid)
        val lockId = dictionaryWord.vocabId
        if (lockId.isNotEmpty() && _togglingWordId.value == lockId) return
        viewModelScope.launch {
            val prevList = _learnedWords.value
            if (lockId.isNotEmpty()) _togglingWordId.value = lockId
            try {
                val existing = prevList.firstOrNull { learned ->
                    LearnedWordMapper.isLearnedMatch(
                        dictionaryWord.vocabId,
                        dictionaryWord.word,
                        dictionaryWord.hiragana,
                        learned
                    )
                }

                if (dictionaryWord.isLearned || existing != null) {
                    val targetId = existing?.wordId?.takeIf { it.isNotBlank() }
                        ?: dictionaryWord.vocabId.ifEmpty { return@launch }
                    _learnedWords.value = prevList.filterNot { it.wordId == targetId }
                    refreshLearnedIdsForCurrentLevel()
                    try {
                        NihonlishBackendClient.deleteLearnedWord(targetId)
                    } catch (e: Exception) {
                        _learnedWords.value = prevList
                        refreshLearnedIdsForCurrentLevel()
                        throw e
                    }
                    if (_filterType.value == FilterType.LEARNED) {
                        loadLearnedWords()
                    }
                    StudySyncBus.emit(StudySyncEvent.LEARNED_WORDS)
                } else {
                    val vocabId = dictionaryWord.vocabId.ifEmpty { return@launch }
                    val storedLevel = dictionaryWord.jlpt ?: "OTHER"
                    val now = System.currentTimeMillis()
                    val nextReview = nextReviewTimeAt6AM(1)
                    val optimistic = SrsData(
                        wordId = vocabId,
                        level = storedLevel,
                        word = dictionaryWord.word,
                        hiragana = dictionaryWord.hiragana,
                        romaji = dictionaryWord.romaji,
                        meanings = dictionaryWord.meanings,
                        learned = true,
                        timestamp = now,
                        repetition = 0,
                        interval = 1,
                        easeFactor = 2.5f,
                        nextReviewTime = nextReview,
                        isMastered = false
                    )
                    _learnedWords.value = prevList.filterNot { it.wordId == vocabId } + optimistic
                    refreshLearnedIdsForCurrentLevel()
                    val payload = JSONObject().apply {
                        put("level", storedLevel)
                        put("word", dictionaryWord.word)
                        put("hiragana", dictionaryWord.hiragana)
                        put("romaji", dictionaryWord.romaji)
                        put("meanings", dictionaryWord.meanings)
                        put("timestamp", now)
                        put("repetition", 0)
                        put("interval", 1)
                        put("easeFactor", 2.5)
                        put("nextReviewTime", nextReview)
                        put("isMastered", false)
                        put("onlyIfAbsent", true)
                        put("recordActivity", true)
                        put("isReview", false)
                        put("isCorrect", false)
                    }
                    val saved = try {
                        NihonlishBackendClient.upsertLearnedWord(vocabId, payload)
                    } catch (e: Exception) {
                        _learnedWords.value = prevList
                        refreshLearnedIdsForCurrentLevel()
                        throw e
                    }
                    val normalizedSaved = if (saved.wordId.isBlank()) saved.copy(wordId = vocabId) else saved
                    _learnedWords.value = _learnedWords.value
                        .filterNot { it.wordId == vocabId || it.wordId == normalizedSaved.wordId } + normalizedSaved
                    refreshLearnedIdsForCurrentLevel()
                    StudySyncBus.emit(StudySyncEvent.LEARNED_WORDS)
                    StudySyncBus.emit(StudySyncEvent.PROGRESS)
                }
            } catch (e: Exception) {
                _error.value = "Không thể cập nhật trạng thái: ${e.message}"
            } finally {
                if (lockId.isNotEmpty() && _togglingWordId.value == lockId) {
                    _togglingWordId.value = null
                }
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
                val filtered = _learnedWords.value.filter { lvl == "ALL" || LearnedWordMapper.matchesLevel(it, lvl) }
                if (filtered.isEmpty()) {
                    _words.value = emptyList()
                    return@launch
                }
                val docIds = filtered.map { it.wordId }
                val fromDb = contentRepository.getWordsByIds(docIds).associateBy { it.id }
                _words.value = filtered.mapNotNull { item ->
                    val dbWord = fromDb[item.wordId]
                    if (dbWord != null) {
                        dbWord.toDictionaryWord(isLearned = true)
                    } else {
                        if (item.word.isBlank() && item.hiragana.isBlank()) null
                        else DictionaryWord(
                            vocabId = item.wordId,
                            word = item.word,
                            hiragana = item.hiragana,
                            romaji = item.romaji,
                            meanings = item.meanings,
                            isLearned = true,
                            jlpt = item.level.takeIf { it.isNotBlank() && it != "OTHER" }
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

    override fun onCleared() {
        super.onCleared()
        syncJob?.cancel()
        syncJob = null
    }
}
