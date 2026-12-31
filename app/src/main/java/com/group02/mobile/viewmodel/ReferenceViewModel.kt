package com.group02.mobile.viewmodel

import android.app.Application
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.group02.mobile.data.model.content.AtejiItem
import com.group02.mobile.data.model.content.CounterWordItem
import com.group02.mobile.data.model.content.ExpressionItem
import com.group02.mobile.data.model.content.KanjiSummary
import com.group02.mobile.data.model.content.RadicalItem
import com.group02.mobile.data.repository.ContentRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class ReferenceViewModel(application: Application) : AndroidViewModel(application) {
    private val contentRepository = ContentRepository(application.applicationContext)

    // Radicals
    private val _radicals = MutableStateFlow<List<RadicalItem>>(emptyList())
    val radicals: StateFlow<List<RadicalItem>> = _radicals.asStateFlow()

    private val _selectedRadical = MutableStateFlow<RadicalItem?>(null)
    val selectedRadical: StateFlow<RadicalItem?> = _selectedRadical.asStateFlow()

    private val _radicalKanji = MutableStateFlow<List<KanjiSummary>>(emptyList())
    val radicalKanji: StateFlow<List<KanjiSummary>> = _radicalKanji.asStateFlow()

    private val _isRadicalsLoading = MutableStateFlow(false)
    val isRadicalsLoading: StateFlow<Boolean> = _isRadicalsLoading.asStateFlow()

    // Counter words
    private val _counterWords = MutableStateFlow<List<CounterWordItem>>(emptyList())
    val counterWords: StateFlow<List<CounterWordItem>> = _counterWords.asStateFlow()

    private val _isCountersLoading = MutableStateFlow(false)
    val isCountersLoading: StateFlow<Boolean> = _isCountersLoading.asStateFlow()

    // Expressions
    private val _expressions = MutableStateFlow<List<ExpressionItem>>(emptyList())
    val expressions: StateFlow<List<ExpressionItem>> = _expressions.asStateFlow()

    private val _expressionLevel = MutableStateFlow("ALL")
    val expressionLevel: StateFlow<String> = _expressionLevel.asStateFlow()

    private val _expressionQuery = MutableStateFlow("")
    val expressionQuery: StateFlow<String> = _expressionQuery.asStateFlow()

    private val _isExpressionsLoading = MutableStateFlow(false)
    val isExpressionsLoading: StateFlow<Boolean> = _isExpressionsLoading.asStateFlow()

    private val _isExpressionsEndReached = MutableStateFlow(false)
    val isExpressionsEndReached: StateFlow<Boolean> = _isExpressionsEndReached.asStateFlow()

    // Ateji words
    private val _atejiWords = MutableStateFlow<List<AtejiItem>>(emptyList())
    val atejiWords: StateFlow<List<AtejiItem>> = _atejiWords.asStateFlow()

    private val _atejiLevel = MutableStateFlow("ALL")
    val atejiLevel: StateFlow<String> = _atejiLevel.asStateFlow()

    private val _atejiQuery = MutableStateFlow("")
    val atejiQuery: StateFlow<String> = _atejiQuery.asStateFlow()

    private val _isAtejiLoading = MutableStateFlow(false)
    val isAtejiLoading: StateFlow<Boolean> = _isAtejiLoading.asStateFlow()

    private var expressionOffset = 0
    private val expressionPageSize = 40
    private var exprSearchJob: Job? = null
    private var atejiSearchJob: Job? = null

    fun loadRadicals() {
        if (_radicals.value.isNotEmpty()) return
        viewModelScope.launch {
            _isRadicalsLoading.value = true
            try {
                _radicals.value = contentRepository.getAllRadicals()
            } catch (e: Exception) {
                Log.e("ReferenceViewModel", "Failed to load radicals", e)
                _radicals.value = emptyList()
            } finally {
                _isRadicalsLoading.value = false
            }
        }
    }

    fun selectRadical(radical: RadicalItem) {
        _selectedRadical.value = radical
        _radicalKanji.value = emptyList()
        viewModelScope.launch {
            try {
                _radicalKanji.value = contentRepository.getKanjiForRadical(radical.kanjiList, limit = 160)
            } catch (e: Exception) {
                Log.e("ReferenceViewModel", "Failed to load kanji for radical ${radical.radical}", e)
                _radicalKanji.value = emptyList()
            }
        }
    }

    fun clearSelectedRadical() {
        _selectedRadical.value = null
        _radicalKanji.value = emptyList()
    }

    fun loadCounterWords(query: String = "") {
        viewModelScope.launch {
            _isCountersLoading.value = true
            try {
                _counterWords.value = contentRepository.getCounterWords(query)
            } catch (e: Exception) {
                Log.e("ReferenceViewModel", "Failed to load counter words", e)
                _counterWords.value = emptyList()
            } finally {
                _isCountersLoading.value = false
            }
        }
    }

    fun setExpressionLevel(level: String) {
        if (_expressionLevel.value == level) return
        _expressionLevel.value = level
        loadExpressions(reset = true)
    }

    fun onExpressionQueryChange(query: String) {
        _expressionQuery.value = query
        exprSearchJob?.cancel()
        if (query.isBlank()) {
            loadExpressions(reset = true)
        }
    }

    fun performExpressionSearch() {
        exprSearchJob?.cancel()
        loadExpressions(reset = true)
    }

    fun loadExpressions(reset: Boolean = false) {
        viewModelScope.launch {
            if (reset) {
                expressionOffset = 0
                _isExpressionsEndReached.value = false
            }
            _isExpressionsLoading.value = true
            try {
                val page = contentRepository.getExpressions(
                    query = _expressionQuery.value,
                    level = _expressionLevel.value,
                    limit = expressionPageSize,
                    offset = expressionOffset
                )
                _expressions.value = if (reset) page else (_expressions.value + page)
                expressionOffset += page.size
                if (page.size < expressionPageSize) _isExpressionsEndReached.value = true
            } catch (e: Exception) {
                Log.e("ReferenceViewModel", "Failed to load expressions", e)
                if (reset) _expressions.value = emptyList()
            } finally {
                _isExpressionsLoading.value = false
            }
        }
    }

    fun setAtejiLevel(level: String) {
        if (_atejiLevel.value == level) return
        _atejiLevel.value = level
        loadAtejiWords()
    }

    fun onAtejiQueryChange(query: String) {
        _atejiQuery.value = query
        atejiSearchJob?.cancel()
        if (query.isBlank()) {
            loadAtejiWords()
        }
    }

    fun performAtejiSearch() {
        atejiSearchJob?.cancel()
        loadAtejiWords()
    }

    fun loadAtejiWords() {
        viewModelScope.launch {
            _isAtejiLoading.value = true
            try {
                _atejiWords.value = contentRepository.getAtejiWords(
                    query = _atejiQuery.value,
                    level = _atejiLevel.value
                )
            } catch (e: Exception) {
                Log.e("ReferenceViewModel", "Failed to load ateji words", e)
                _atejiWords.value = emptyList()
            } finally {
                _isAtejiLoading.value = false
            }
        }
    }
}
