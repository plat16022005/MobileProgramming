package com.group02.mobile.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.group02.mobile.data.model.progress.UserProgress
import com.group02.mobile.data.model.srs.SrsData
import com.group02.mobile.data.repository.DashboardRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

data class RetentionStats(
    val learning: Int = 0,
    val reviewing: Int = 0,
    val mastered: Int = 0,
    val retentionIndex: Int = 0
)

class DashboardViewModel : ViewModel() {
    private val auth = FirebaseAuth.getInstance()
    private val db = FirebaseFirestore.getInstance()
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

    fun loadStats() {
        val uid = auth.currentUser?.uid ?: return
        viewModelScope.launch {
            _isLoading.value = true
            _error.value = null
            try {
                // 1. Load learned words to count total and calculate retention stats
                val wordsSnapshot = db.collection("users")
                    .document(uid)
                    .collection("learned_words")
                    .get()
                    .await()

                val allWords = wordsSnapshot.documents.mapNotNull { doc ->
                    doc.toObject(SrsData::class.java)
                }
                _learnedWordsCount.value = allWords.size

                // 2. Fetch User Progress (Stats, Streak, etc.)
                var progress = repository.getUserProgress(uid)
                if (progress == null || progress.activityLog.isEmpty()) {
                    // Reconstruct history if no progress or empty logs exist
                    repository.reconstructHistory(uid)
                    progress = repository.getUserProgress(uid) ?: UserProgress(uid = uid)
                }
                _userProgress.value = progress

                // 3. Calculate Accuracy
                if (progress.totalReviews > 0) {
                    _accuracyPercent.value = (progress.correctReviews * 100) / progress.totalReviews
                } else {
                    _accuracyPercent.value = 0
                }

                // 4. Calculate Daily Activity (last 7 days)
                val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
                val displaySdf = SimpleDateFormat("dd/MM", Locale.getDefault())
                val activityList = mutableListOf<Pair<String, Int>>()

                val cal = Calendar.getInstance()
                // Start from 6 days ago
                cal.add(Calendar.DAY_OF_YEAR, -6)

                for (i in 0 until 7) {
                    val dateKey = sdf.format(cal.time)
                    val label = displaySdf.format(cal.time)
                    val count = progress.activityLog[dateKey] ?: 0
                    activityList.add(label to count)
                    cal.add(Calendar.DAY_OF_YEAR, 1)
                }
                _dailyActivityData.value = activityList

                // 5. Calculate Retention Stats based on SM-2 repetition
                // Learning (SRS level 0 or 1): short-term
                // Reviewing (SRS level 2): medium-term
                // Mastered (SRS level >= 3 or marked as mastered): long-term
                var learning = 0
                var reviewing = 0
                var mastered = 0

                allWords.forEach { word ->
                    when {
                        word.isMastered || word.repetition >= 3 -> mastered++
                        word.repetition == 2 -> reviewing++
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

            } catch (e: Exception) {
                _error.value = "Lỗi khi tải dữ liệu thống kê: ${e.message}"
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun forceReconstructHistory() {
        val uid = auth.currentUser?.uid ?: return
        viewModelScope.launch {
            _isLoading.value = true
            try {
                repository.reconstructHistory(uid)
                loadStats()
            } catch (e: Exception) {
                _error.value = "Lỗi khi khôi phục lịch sử: ${e.message}"
                _isLoading.value = false
            }
        }
    }
}
