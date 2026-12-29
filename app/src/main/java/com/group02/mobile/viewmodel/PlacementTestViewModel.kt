package com.group02.mobile.viewmodel

import android.app.Application
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.group02.mobile.data.model.content.PlacementBandScore
import com.group02.mobile.data.model.content.PlacementQuestion
import com.group02.mobile.data.model.content.PlacementResult
import com.group02.mobile.data.repository.ContentRepository
import com.group02.mobile.utils.SoundEffectManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class PlacementTestViewModel(application: Application) : AndroidViewModel(application) {
    private val contentRepository = ContentRepository(application.applicationContext)

    private val _questions = MutableStateFlow<List<PlacementQuestion>>(emptyList())
    val questions: StateFlow<List<PlacementQuestion>> = _questions.asStateFlow()

    private val _currentIndex = MutableStateFlow(0)
    val currentIndex: StateFlow<Int> = _currentIndex.asStateFlow()

    private val _selectedOption = MutableStateFlow<String?>(null)
    val selectedOption: StateFlow<String?> = _selectedOption.asStateFlow()

    private val _hasAnsweredCurrent = MutableStateFlow(false)
    val hasAnsweredCurrent: StateFlow<Boolean> = _hasAnsweredCurrent.asStateFlow()

    private val _skippedCurrent = MutableStateFlow(false)
    val skippedCurrent: StateFlow<Boolean> = _skippedCurrent.asStateFlow()

    private val _isStarted = MutableStateFlow(false)
    val isStarted: StateFlow<Boolean> = _isStarted.asStateFlow()

    private val _isFinished = MutableStateFlow(false)
    val isFinished: StateFlow<Boolean> = _isFinished.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _result = MutableStateFlow<PlacementResult?>(null)
    val result: StateFlow<PlacementResult?> = _result.asStateFlow()

    private val answersBySlot = LinkedHashMap<Int, Boolean>()
    private var consecutiveWrongAfterN5 = 0

    init {
        loadNewExam()
    }

    fun loadNewExam() {
        viewModelScope.launch {
            _isLoading.value = true
            resetState()
            try {
                _questions.value = contentRepository.generateRandomizedPlacementTest()
            } catch (e: Exception) {
                Log.e("PlacementTestVM", "Failed to load placement questions", e)
                _questions.value = emptyList()
            } finally {
                _isLoading.value = false
            }
        }
    }

    private fun resetState() {
        _currentIndex.value = 0
        _selectedOption.value = null
        _hasAnsweredCurrent.value = false
        _skippedCurrent.value = false
        _isStarted.value = false
        _isFinished.value = false
        _result.value = null
        answersBySlot.clear()
        consecutiveWrongAfterN5 = 0
    }

    fun startExam() {
        if (_questions.value.isNotEmpty()) {
            _isStarted.value = true
        }
    }

    fun submitAnswer(option: String?) {
        if (_hasAnsweredCurrent.value || _isFinished.value) return
        val q = _questions.value.getOrNull(_currentIndex.value) ?: return

        val isSkip = option == null
        val isCorrect = !isSkip && option == q.correctAnswer

        _selectedOption.value = option
        _skippedCurrent.value = isSkip
        _hasAnsweredCurrent.value = true
        answersBySlot[q.slotNumber] = isCorrect

        if (q.slotNumber > 8) {
            if (isCorrect) {
                consecutiveWrongAfterN5 = 0
            } else {
                consecutiveWrongAfterN5++
            }
        }

        if (!isSkip) {
            SoundEffectManager.playSound(isCorrect)
        }
    }

    fun nextQuestion() {
        if (!_hasAnsweredCurrent.value || _isFinished.value) return
        val list = _questions.value
        val slot = list.getOrNull(_currentIndex.value)?.slotNumber ?: 0
        fun countCorrect(range: IntRange): Int = range.count { answersBySlot[it] == true }

        val shouldStopEarly = _currentIndex.value + 1 < list.size && (
            consecutiveWrongAfterN5 >= 6 ||
                (slot == 8 && countCorrect(1..8) <= 3) ||
                (slot == 16 && (countCorrect(1..8) < 6 || countCorrect(9..16) <= 4)) ||
                (slot == 24 && (countCorrect(9..16) < 6 || countCorrect(17..24) <= 4)) ||
                (slot == 32 && (countCorrect(17..24) < 6 || countCorrect(25..32) <= 4))
            )

        if (shouldStopEarly || _currentIndex.value >= list.lastIndex) {
            finalizeResult(stoppedEarly = shouldStopEarly)
        } else {
            _currentIndex.value += 1
            _selectedOption.value = null
            _skippedCurrent.value = false
            _hasAnsweredCurrent.value = false
        }
    }

    fun skipToBeginnerN5() {
        answersBySlot.clear()
        val bands = listOf(
            PlacementBandScore("N5", "Bảng chữ cái & N5", 0, 8, 6),
            PlacementBandScore("N4", "JLPT N4", 0, 8, 6),
            PlacementBandScore("N3", "JLPT N3", 0, 8, 6),
            PlacementBandScore("N2", "JLPT N2", 0, 8, 6),
            PlacementBandScore("N1", "JLPT N1", 0, 8, 6)
        )
        _result.value = PlacementResult(
            assignedLevel = "N5",
            totalCorrect = 0,
            totalAnswered = 0,
            totalQuestions = _questions.value.size.takeIf { it > 0 } ?: 40,
            stoppedEarly = false,
            bandScores = bands
        )
        _isStarted.value = true
        _isFinished.value = true
    }

    private fun finalizeResult(stoppedEarly: Boolean) {
        fun countCorrect(range: IntRange): Int = range.count { answersBySlot[it] == true }

        val n5Score = PlacementBandScore("N5", "Bảng chữ cái & N5", countCorrect(1..8), 8, 6)
        val n4Score = PlacementBandScore("N4", "JLPT N4", countCorrect(9..16), 8, 6)
        val n3Score = PlacementBandScore("N3", "JLPT N3", countCorrect(17..24), 8, 6)
        val n2Score = PlacementBandScore("N2", "JLPT N2", countCorrect(25..32), 8, 6)
        val n1Score = PlacementBandScore("N1", "JLPT N1", countCorrect(33..40), 8, 6)

        val assignedLevel = when {
            !n5Score.passed -> "N5"
            !n4Score.passed -> "N4"
            !n3Score.passed -> "N3"
            !n2Score.passed -> "N2"
            else -> "N1"
        }

        _result.value = PlacementResult(
            assignedLevel = assignedLevel,
            totalCorrect = answersBySlot.values.count { it },
            totalAnswered = answersBySlot.size,
            totalQuestions = _questions.value.size.takeIf { it > 0 } ?: 40,
            stoppedEarly = stoppedEarly,
            bandScores = listOf(n5Score, n4Score, n3Score, n2Score, n1Score)
        )
        _isFinished.value = true
    }
}
