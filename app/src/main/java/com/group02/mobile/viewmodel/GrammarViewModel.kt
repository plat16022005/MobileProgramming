package com.group02.mobile.viewmodel

import android.app.Application
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.google.firebase.auth.FirebaseAuth
import com.group02.mobile.data.model.content.CurriculumExercise
import com.group02.mobile.data.model.content.SentenceItem
import com.group02.mobile.data.model.content.WordSummary
import com.group02.mobile.data.model.grammar.Grammar
import com.group02.mobile.data.repository.DashboardRepository
import com.group02.mobile.data.repository.GrammarRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class GrammarViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = GrammarRepository(application)
    private val dashboardRepository = DashboardRepository()

    private val _grammarList = MutableStateFlow<List<Grammar>>(emptyList())
    val grammarList: StateFlow<List<Grammar>> = _grammarList.asStateFlow()

    private val _grammarExerciseCounts = MutableStateFlow<Map<String, Int>>(emptyMap())
    val grammarExerciseCounts: StateFlow<Map<String, Int>> = _grammarExerciseCounts.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _selectedLevel = MutableStateFlow("N5")
    val selectedLevel: StateFlow<String> = _selectedLevel.asStateFlow()

    private val _grammarCountByLevel = MutableStateFlow<Map<String, Int>>(emptyMap())
    val grammarCountByLevel: StateFlow<Map<String, Int>> = _grammarCountByLevel.asStateFlow()

    private val _isCountLoading = MutableStateFlow(true)
    val isCountLoading: StateFlow<Boolean> = _isCountLoading.asStateFlow()

    private val _selectedGrammar = MutableStateFlow<Grammar?>(null)
    val selectedGrammar: StateFlow<Grammar?> = _selectedGrammar.asStateFlow()

    private val _relatedGrammar = MutableStateFlow<List<Grammar>>(emptyList())
    val relatedGrammar: StateFlow<List<Grammar>> = _relatedGrammar.asStateFlow()

    private val _relatedWords = MutableStateFlow<List<WordSummary>>(emptyList())
    val relatedWords: StateFlow<List<WordSummary>> = _relatedWords.asStateFlow()

    private val _corpusSentences = MutableStateFlow<List<SentenceItem>>(emptyList())
    val corpusSentences: StateFlow<List<SentenceItem>> = _corpusSentences.asStateFlow()

    private val _grammarExercises = MutableStateFlow<List<CurriculumExercise>>(emptyList())
    val grammarExercises: StateFlow<List<CurriculumExercise>> = _grammarExercises.asStateFlow()

    private val _isDetailLoading = MutableStateFlow(false)
    val isDetailLoading: StateFlow<Boolean> = _isDetailLoading.asStateFlow()

    val levels = listOf("N5", "N4", "N3", "N2", "N1")

    init {
        loadAllCounts()
    }

    private fun loadAllCounts() {
        viewModelScope.launch {
            _isCountLoading.value = true
            try {
                _grammarCountByLevel.value = repository.getGrammarCountsByLevel()
            } catch (e: Exception) {
                Log.e("GrammarViewModel", "Failed to load grammar counts", e)
                _grammarCountByLevel.value = emptyMap()
            } finally {
                _isCountLoading.value = false
            }
        }
    }

    fun selectLevel(level: String) {
        if (_selectedLevel.value == level && _grammarList.value.isNotEmpty()) return
        _selectedLevel.value = level
        viewModelScope.launch {
            _isLoading.value = true
            try {
                _grammarList.value = repository.getGrammarList(level)
                _grammarExerciseCounts.value = repository.getGrammarExerciseCountsByLevel(level)
            } catch (e: Exception) {
                Log.e("GrammarViewModel", "Failed to load grammar list for $level", e)
                _grammarList.value = emptyList()
                _grammarExerciseCounts.value = emptyMap()
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun loadGrammarDetail(idOrTitle: String) {
        viewModelScope.launch {
            _isDetailLoading.value = true
            _relatedGrammar.value = emptyList()
            _relatedWords.value = emptyList()
            _corpusSentences.value = emptyList()
            _grammarExercises.value = emptyList()
            try {
                val found = _grammarList.value.firstOrNull { it.id == idOrTitle || it.title == idOrTitle }
                    ?: repository.getGrammarById(idOrTitle)
                _selectedGrammar.value = found
                if (found != null) {
                    if (found.relatedIds.isNotEmpty()) {
                        _relatedGrammar.value = repository.getGrammarByIds(found.relatedIds)
                    }
                    _relatedWords.value = repository.getWordsForGrammar(found.id, limit = 20)
                    _corpusSentences.value = repository.getSentencesForGrammar(found.id, limit = 8)
                    _grammarExercises.value = repository.getGrammarExercises(found.id)
                }
            } catch (e: Exception) {
                Log.e("GrammarViewModel", "Failed to load grammar detail for $idOrTitle", e)
                _selectedGrammar.value = null
            } finally {
                _isDetailLoading.value = false
            }
        }
    }

    fun recordGrammarExerciseResult(score: Int, total: Int) {
        if (total <= 0) return
        val uid = FirebaseAuth.getInstance().currentUser?.uid ?: return
        val isCorrect = score * 100 >= total * 70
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
}
