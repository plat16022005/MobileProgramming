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

    private var learnedWordsListener: com.google.firebase.firestore.ListenerRegistration? = null
    private var progressListener: com.google.firebase.firestore.ListenerRegistration? = null

    init {
        startListening()
    }

    fun startListening() {
        val uid = auth.currentUser?.uid ?: return
        
        // 1. Listen to learned_words for retention stats
        learnedWordsListener?.remove()
        learnedWordsListener = db.collection("users")
            .document(uid)
            .collection("learned_words")
            .addSnapshotListener { snapshot, e ->
                if (e != null) {
                    _error.value = "Lỗi đồng bộ từ vựng: ${e.message}"
                    return@addSnapshotListener
                }
                
                val allWords = snapshot?.documents?.mapNotNull { doc ->
                    doc.toObject(SrsData::class.java)
                } ?: emptyList()
                
                _learnedWordsCount.value = allWords.size
                calculateRetention(allWords)
            }

        // 2. Listen to user_progress for activity and accuracy
        progressListener?.remove()
        progressListener = db.collection("user_progress")
            .document(uid)
            .addSnapshotListener { snapshot, e ->
                if (e != null) {
                    _error.value = "Lỗi đồng bộ tiến trình: ${e.message}"
                    return@addSnapshotListener
                }
                
                val progress = snapshot?.toObject(UserProgress::class.java) ?: UserProgress(uid = uid)
                _userProgress.value = progress
                updateActivityAndAccuracy(progress)
            }
    }

    private fun calculateRetention(allWords: List<SrsData>) {
        // Updated categories based on user feedback:
        // Exclude "Mastered" from this chart to focus on active learning.
        // Retention chart will now only show Learning vs Reviewing.
        var learning = 0
        var reviewing = 0
        var mastered = 0

        allWords.forEach { word ->
            when {
                word.isMastered -> mastered++ // Still track for stats, but we'll hide in chart
                word.repetition >= 1 -> reviewing++
                else -> learning++
            }
        }

        // Retention Index reflects overall progress including Mastered
        val retentionIndex = if (allWords.isNotEmpty()) {
            ((reviewing + mastered) * 100) / allWords.size
        } else {
            0
        }

        _retentionData.value = RetentionStats(
            learning = learning,
            reviewing = reviewing,
            mastered = 0, // Set to 0 for chart display (to "hide" the slice)
            retentionIndex = retentionIndex
        )
    }

    private fun updateActivityAndAccuracy(progress: UserProgress) {
        // Calculate Accuracy
        if (progress.totalReviews > 0) {
            _accuracyPercent.value = (progress.correctReviews * 100) / progress.totalReviews
        } else {
            _accuracyPercent.value = 0
        }

        // Calculate Daily Activity (last 7 days)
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
        // stats are now real-time via listeners
        // but we can trigger a manual check or reconstruction if needed
        val uid = auth.currentUser?.uid ?: return
        viewModelScope.launch {
            _isLoading.value = true
            try {
                val progress = repository.getUserProgress(uid)
                if (progress == null || progress.activityLog.isEmpty()) {
                    repository.reconstructHistory(uid)
                }
            } catch (e: Exception) {
                _error.value = e.message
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
            } catch (e: Exception) {
                _error.value = "Lỗi khi khôi phục lịch sử: ${e.message}"
            } finally {
                _isLoading.value = false
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        learnedWordsListener?.remove()
        progressListener?.remove()
    }
}
