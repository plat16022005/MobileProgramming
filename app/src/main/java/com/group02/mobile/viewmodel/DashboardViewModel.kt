package com.group02.mobile.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.firebase.auth.FirebaseAuth
import com.group02.mobile.data.model.progress.UserProgress
import com.group02.mobile.data.model.srs.SrsData
import com.group02.mobile.data.remote.NihonlishBackendClient
import com.group02.mobile.data.remote.StudySyncBus
import com.group02.mobile.data.remote.StudySyncEvent
import com.group02.mobile.data.repository.DashboardRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

data class RetentionStats(
    val learning: Int = 0,
    val reviewing: Int = 0,
    val mastered: Int = 0,
    val retentionIndex: Int = 0
)

class DashboardViewModel : ViewModel() {
    private val auth = FirebaseAuth.getInstance()
    private val repository = DashboardRepository()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading

    private val _userProgress = MutableStateFlow<UserProgress?>(null)
    val userProgress: StateFlow<UserProgress?> = _userProgress

    private val _learnedWordsCount = MutableStateFlow(0)
    val learnedWordsCount: StateFlow<Int> = _learnedWordsCount

    private val _accuracyPercent = MutableStateFlow(0)
    val accuracyPercent: StateFlow<Int> = _accuracyPercent

    private val _dailyActivityData = MutableStateFlow<List<Pair<String, Int>>>(emptyList())
    val dailyActivityData: StateFlow<List<Pair<String, Int>>> = _dailyActivityData

    private val _retentionData = MutableStateFlow(RetentionStats())
    val retentionData: StateFlow<RetentionStats> = _retentionData

    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error

    private var syncJob: Job? = null
    private var refreshJob: Job? = null
    private var hasLoadedOnce = false

    init {
        startListening()
    }

    fun startListening() {
        if (auth.currentUser == null) return
        if (syncJob == null) {
            syncJob = viewModelScope.launch {
                StudySyncBus.events.collect { event ->
                    if (event == StudySyncEvent.PROGRESS || event == StudySyncEvent.LEARNED_WORDS) {
                        delay(120)
                        refreshAll(reconstructIfEmpty = false)
                    }
                }
            }
        }
    }

    private fun refreshAll(reconstructIfEmpty: Boolean) {
        val uid = auth.currentUser?.uid ?: return
        refreshJob?.cancel()
        refreshJob = viewModelScope.launch {
            _isLoading.value = true
            _error.value = null
            try {
                val wordsDeferred = async { NihonlishBackendClient.getLearnedWords() }
                val progressDeferred = async { repository.getUserProgress(uid) }

                val allWords = wordsDeferred.await()
                _learnedWordsCount.value = allWords.size
                calculateRetention(allWords)

                var progress = progressDeferred.await()
                if (reconstructIfEmpty && (progress == null || progress.activityLog.isEmpty()) && allWords.isNotEmpty()) {
                    progress = NihonlishBackendClient.reconstructProgress()
                }
                val resolved = progress ?: UserProgress(uid = uid)
                _userProgress.value = resolved
                updateActivityAndAccuracy(resolved)
                hasLoadedOnce = true
            } catch (e: Exception) {
                _error.value = e.message ?: "Không thể đồng bộ thống kê học tập."
            } finally {
                _isLoading.value = false
            }
        }
    }

    private fun calculateRetention(allWords: List<SrsData>) {
        var learning = 0
        var reviewing = 0
        var mastered = 0

        allWords.forEach { word ->
            when {
                word.isMastered -> mastered++
                word.repetition >= 1 -> reviewing++
                else -> learning++
            }
        }

        val retentionIndex = if (allWords.isNotEmpty()) {
            ((reviewing + mastered) * 100) / allWords.size
        } else {
            0
        }

        _retentionData.value = RetentionStats(
            learning = learning,
            reviewing = reviewing,
            mastered = mastered,
            retentionIndex = retentionIndex
        )
    }

    private fun updateActivityAndAccuracy(progress: UserProgress) {
        if (progress.totalReviews > 0) {
            _accuracyPercent.value = (progress.correctReviews * 100) / progress.totalReviews
        } else {
            _accuracyPercent.value = 0
        }

        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
        val displaySdf = SimpleDateFormat("dd/MM", Locale.getDefault())
        val activityList = mutableListOf<Pair<String, Int>>()

        val cal = Calendar.getInstance()
        cal.add(Calendar.DAY_OF_YEAR, -6)

        for (i in 0 until 7) {
            val dateKey = sdf.format(cal.time)
            val label = displaySdf.format(cal.time)
            val count = progress.activityLog[dateKey] ?: 0
            activityList.add(label to count)
            cal.add(Calendar.DAY_OF_YEAR, 1)
        }
        _dailyActivityData.value = activityList
    }

    fun loadStats() {
        refreshAll(reconstructIfEmpty = !hasLoadedOnce)
    }

    fun forceReconstructHistory() {
        val uid = auth.currentUser?.uid ?: return
        viewModelScope.launch {
            _isLoading.value = true
            try {
                repository.reconstructHistory(uid)
                refreshAll(reconstructIfEmpty = false)
            } catch (e: Exception) {
                _error.value = "Lỗi khi khôi phục lịch sử: ${e.message}"
            } finally {
                _isLoading.value = false
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        refreshJob?.cancel()
        refreshJob = null
        syncJob?.cancel()
        syncJob = null
    }
}
