package com.group02.mobile.viewmodel

import com.google.firebase.auth.FirebaseAuth
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldPath
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.Query
import com.group02.mobile.data.remote.JishoService
import com.group02.mobile.data.repository.DashboardRepository
import com.group02.mobile.utils.LearnedWordMapper
import com.group02.mobile.utils.TranslationUtils
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay

import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn

enum class FilterType {
    ALL, LEARNED, NOT_LEARNED
}

data class DictionaryWord(
    /** Document id in TuVung_{level} */
    val vocabId: String = "",
    val word: String = "",
    val hiragana: String = "",
    val romaji: String = "",
    val meanings: String = "",
    val isLearned: Boolean = false
)

class DictionaryViewModel : ViewModel() {
    private val db = FirebaseFirestore.getInstance()
    private val auth = FirebaseAuth.getInstance()
    private val jishoService = JishoService()
    private val dashboardRepository = DashboardRepository()

    val levels = listOf("N5", "N4", "N3", "N2", "N1")

    private val _currentLevel = MutableStateFlow(levels[0])
    val currentLevel: StateFlow<String> = _currentLevel

    private val _words = MutableStateFlow<List<DictionaryWord>>(emptyList())
    
    // Real-time learned word IDs
    private val _learnedWordIds = MutableStateFlow<Set<String>>(emptySet())

    private val _filterType = MutableStateFlow(FilterType.ALL)
    val filterType: StateFlow<FilterType> = _filterType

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

    private fun isItemLearned(item: DictionaryWord): Boolean {
        if (learnedWordDocuments.isEmpty()) return false
        return learnedWordDocuments.any { doc ->
            LearnedWordMapper.isLearnedMatch(item.vocabId, item.word, item.hiragana, doc)
        }
    }

    private val _isLoading = MutableStateFlow(value = false)
    val isLoading: StateFlow<Boolean> = _isLoading

    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error

    private val _isEndReached = MutableStateFlow(false)
    val isEndReached: StateFlow<Boolean> = _isEndReached

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery

    private val _isSearching = MutableStateFlow(false)
    val isSearching: StateFlow<Boolean> = _isSearching

    private var lastVisibleDocument: DocumentSnapshot? = null
    private val pageSize = 10L

    private var learnedWordsListener: ListenerRegistration? = null
    private var boundUserId: String? = null

    init {
        auth.currentUser?.uid?.let { bindToUser(it) }
        loadWords(isFirstPage = true)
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
                    refreshLearnedWordsListFromCache()
                }
            }
    }

    private fun refreshLearnedIdsForCurrentLevel() {
        _learnedWordIds.value = learnedWordDocuments
            .filter { LearnedWordMapper.matchesLevel(it, _currentLevel.value) }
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
            FilterType.ALL, FilterType.NOT_LEARNED -> loadWords(isFirstPage = true)
        }
    }

    fun onSearchQueryChange(query: String) {
        _searchQuery.value = query
        if (query.isBlank()) {
            loadWords(isFirstPage = true)
        }
    }

    fun performSearch() {
        val query = _searchQuery.value
        if (query.isNotEmpty()) {
            searchWords(query)
        }
    }

    private fun nextReviewTimeAt6AM(days: Int): Long {
        val cal = java.util.Calendar.getInstance()
        cal.add(java.util.Calendar.DAY_OF_YEAR, days)
        cal.set(java.util.Calendar.HOUR_OF_DAY, 6)
        cal.set(java.util.Calendar.MINUTE, 0)
        cal.set(java.util.Calendar.SECOND, 0)
        cal.set(java.util.Calendar.MILLISECOND, 0)
        return cal.timeInMillis
    }

    fun toggleLearned(dictionaryWord: DictionaryWord) {
        val userId = auth.currentUser?.uid ?: return
        viewModelScope.launch {
            try {
                val level = _currentLevel.value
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
                    var vocabId = dictionaryWord.vocabId
                    if (vocabId.isEmpty()) {
                        vocabId = resolveVocabIdInTuVung(
                            level,
                            dictionaryWord.word,
                            dictionaryWord.hiragana
                        )
                    }
                    if (vocabId.isEmpty()) {
                        _error.value = "Không tìm thấy từ này trong bộ JLPT $level."
                        return@launch
                    }
                    
                    val learnedRef = db.collection("users").document(userId)
                        .collection("learned_words").document(vocabId)
                    
                    // Check if already learned to avoid resetting timestamp
                    val existing = learnedRef.get().await()
                    if (!existing.exists()) {
                        val nextReview = nextReviewTimeAt6AM(1)
                        learnedRef.set(
                            LearnedWordMapper.newLearnedWordPayload(
                                vocabId = vocabId,
                                level = level,
                                word = dictionaryWord.word,
                                hiragana = dictionaryWord.hiragana,
                                romaji = dictionaryWord.romaji,
                                meanings = dictionaryWord.meanings,
                                nextReviewTime = nextReview
                            )
                        ).await()

                        // Record activity in dashboard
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

    private suspend fun resolveVocabIdInTuVung(
        level: String,
        word: String,
        hiragana: String
    ): String {
        val keys = LearnedWordMapper.textKeys(word, hiragana)
        if (keys.isEmpty()) return ""
        val snapshot = db.collection("TuVung_$level").get().await()
        for (doc in snapshot.documents) {
            val docKeys = LearnedWordMapper.textKeys(
                doc.getString("word"),
                doc.getString("hiragana")
            )
            if (keys.intersect(docKeys).isNotEmpty()) return doc.id
        }
        return ""
    }

    private suspend fun enrichSearchResultsWithTuVung(
        results: List<DictionaryWord>,
        level: String
    ): List<DictionaryWord> {
        if (results.isEmpty()) return results
        val snapshot = db.collection("TuVung_$level").get().await()
        val idByText = mutableMapOf<String, String>()
        snapshot.documents.forEach { doc ->
            LearnedWordMapper.textKeys(doc.getString("word"), doc.getString("hiragana"))
                .forEach { key -> idByText[key] = doc.id }
        }
        return results.map { item ->
            if (item.vocabId.isNotEmpty()) return@map item
            val keys = LearnedWordMapper.textKeys(item.word, item.hiragana)
            val vocabId = keys.firstNotNullOfOrNull { idByText[it] }.orEmpty()
            if (vocabId.isEmpty()) item else item.copy(vocabId = vocabId)
        }
    }

    private fun searchWords(query: String) {
        viewModelScope.launch {
            _isSearching.value = true
            _isLoading.value = true
            _words.value = emptyList()
            _isEndReached.value = true // Disable pagination during search

            try {
                // Determine if query is Vietnamese and translate it to English for Jisho
                val searchTerms = TranslationUtils.translateToEnglish(query).lowercase().trim()
                
                // Call Jisho API
                val jishoResults = jishoService.searchWords(searchTerms)
                
                if (jishoResults.isEmpty()) {
                    _words.value = emptyList()
                    return@launch
                }

                // Translate results back to Vietnamese
                val translatedResults = coroutineScope {
                    jishoResults.take(15).map { word ->
                        async {
                            word.copy(
                                meanings = TranslationUtils.translateMeaningsString(word.meanings)
                            )
                        }
                    }.awaitAll()
                }

                _words.value = enrichSearchResultsWithTuVung(translatedResults, _currentLevel.value)
            } catch (e: Exception) {
                _error.value = e.message ?: "An error occurred during search"
            } finally {
                _isLoading.value = false
                _isSearching.value = false
            }
        }
    }

    fun setLevel(level: String) {
        if (_currentLevel.value != level) {
            _currentLevel.value = level
            refreshLearnedIdsForCurrentLevel()
            when (_filterType.value) {
                FilterType.LEARNED -> loadLearnedWords()
                else -> loadWords(isFirstPage = true)
            }
        }
    }

    fun loadMoreWords() {
        if (_filterType.value == FilterType.LEARNED) return
        if (!_isLoading.value && !_isEndReached.value) {
            loadWords(isFirstPage = false)
        }
    }

    /** Load all learned words for current JLPT level — no TuVung pagination. */
    private fun loadLearnedWords() {
        viewModelScope.launch {
            _isLoading.value = true
            _error.value = null
            _isEndReached.value = true
            try {
                _words.value = buildLearnedWordList(fetchMissingFromTuVung = true)
            } catch (e: Exception) {
                _error.value = e.message ?: "Không thể tải từ đã thuộc"
                _words.value = emptyList()
            } finally {
                _isLoading.value = false
            }
        }
    }

    private fun refreshLearnedWordsListFromCache() {
        viewModelScope.launch {
            _words.value = buildLearnedWordList(fetchMissingFromTuVung = false)
        }
    }

    private suspend fun buildLearnedWordList(fetchMissingFromTuVung: Boolean): List<DictionaryWord> {
        val level = _currentLevel.value
        val docs = learnedWordDocuments.filter { LearnedWordMapper.matchesLevel(it, level) }
        if (docs.isEmpty()) return emptyList()

        val fromFirestore = docs.mapNotNull { dictionaryWordFromLearnedDoc(it) }.toMutableList()
        if (fetchMissingFromTuVung) {
            enrichFromTuVungIfNeeded(fromFirestore, level)
        } else {
            val translated = coroutineScope {
                fromFirestore.map { item ->
                    async {
                        item.copy(meanings = TranslationUtils.translateMeaningsString(item.meanings))
                    }
                }.awaitAll()
            }
            fromFirestore.clear()
            fromFirestore.addAll(translated)
        }
        return fromFirestore
            .map { it.copy(isLearned = true) }
            .sortedBy { it.word.ifEmpty { it.hiragana } }
    }

    private fun dictionaryWordFromLearnedDoc(doc: DocumentSnapshot): DictionaryWord? {
        val word = doc.getString("word").orEmpty()
        val hiragana = doc.getString("hiragana").orEmpty()
        if (word.isBlank() && hiragana.isBlank()) return null
        return DictionaryWord(
            vocabId = doc.id,
            word = word,
            hiragana = hiragana,
            romaji = doc.getString("romaji").orEmpty(),
            meanings = doc.getString("meanings").orEmpty(),
            isLearned = true
        )
    }

    private suspend fun enrichFromTuVungIfNeeded(words: MutableList<DictionaryWord>, level: String) {
        val missingIds = words
            .filter { it.meanings.isBlank() || (it.word.isBlank() && it.hiragana.isBlank()) }
            .map { it.vocabId }
            .filter { it.isNotEmpty() }
        if (missingIds.isEmpty()) return

        val tuVungById = mutableMapOf<String, DictionaryWord>()
        missingIds.chunked(10).forEach { chunk ->
            val snapshot = db.collection("TuVung_$level")
                .whereIn(FieldPath.documentId(), chunk)
                .get()
                .await()
            snapshot.documents.forEach { doc ->
                doc.toObject(DictionaryWord::class.java)?.copy(vocabId = doc.id)?.let {
                    tuVungById[doc.id] = it
                }
            }
        }

        val enrichedWords = coroutineScope {
            words.mapIndexed { index, item ->
                async {
                    val fromTuVung = tuVungById[item.vocabId] ?: return@async item
                    val word = item.word.ifEmpty { fromTuVung.word }
                    val hiragana = item.hiragana.ifEmpty { fromTuVung.hiragana }
                    val romaji = item.romaji.ifEmpty { fromTuVung.romaji }
                    val rawMeanings = item.meanings.ifEmpty { fromTuVung.meanings }
                    val translatedMeanings = TranslationUtils.translateMeaningsString(rawMeanings)
                    item.copy(
                        word = word,
                        hiragana = hiragana,
                        romaji = romaji,
                        meanings = translatedMeanings
                    )
                }
            }.awaitAll()
        }

        for (i in words.indices) {
            words[i] = enrichedWords[i]
        }
    }

    private fun loadWords(isFirstPage: Boolean) {
        viewModelScope.launch {
            if (isFirstPage) {
                _words.value = emptyList()
                lastVisibleDocument = null
                _isEndReached.value = false
                // Small delay to ensure network/environment stability on app startup
                delay(300)
            }

            _isLoading.value = true
            _error.value = null

            try {
                val collectionName = "TuVung_${_currentLevel.value}"
                var query: Query = db.collection(collectionName)
                    .orderBy(com.google.firebase.firestore.FieldPath.documentId())
                    .limit(pageSize)

                if (!isFirstPage && (lastVisibleDocument != null)) {
                    query = query.startAfter(lastVisibleDocument!!)
                }

                val snapshot = query.get().await()

                if (!snapshot.isEmpty) {
                    lastVisibleDocument = snapshot.documents[snapshot.size() - 1]
                    val rawWords = snapshot.documents.mapNotNull { doc ->
                        doc.toObject(DictionaryWord::class.java)?.copy(vocabId = doc.id)
                    }

                    val newWords = coroutineScope {
                        rawWords.map { word ->
                            async {
                                val meanings = word.meanings
                                if (meanings.isBlank()) word
                                else word.copy(meanings = TranslationUtils.translateMeaningsString(meanings))
                            }
                        }.awaitAll()
                    }

                    val currentList = _words.value.toMutableList()
                    currentList.addAll(newWords)
                    _words.value = currentList
                    
                    if (snapshot.size() < pageSize) {
                        _isEndReached.value = true
                    }
                } else {
                    _isEndReached.value = true
                }
            } catch (e: Exception) {
                _error.value = e.message ?: "An error occurred while loading words"
            } finally {
                _isLoading.value = false
            }
        }
    }
}

