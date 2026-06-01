package com.group02.mobile.data.repository

import com.google.firebase.firestore.FirebaseFirestore
import com.group02.mobile.data.model.progress.UserProgress
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.tasks.await
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

class DashboardRepository {
    private val db = FirebaseFirestore.getInstance()

    suspend fun getUserProgress(uid: String): UserProgress? {
        return try {
            val doc = db.collection("user_progress").document(uid).get().await()
            if (doc.exists()) {
                doc.toObject(UserProgress::class.java)
            } else {
                null
            }
        } catch (e: Exception) {
            null
        }
    }

    suspend fun saveUserProgress(progress: UserProgress): Result<Unit> {
        return try {
            db.collection("user_progress").document(progress.uid).set(progress).await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * Records a study action (either a review or learning a word).
     * Automatically adjusts streaks, updates activity logs, and updates correctness counters.
     */
    suspend fun recordActivity(uid: String, isReview: Boolean, isCorrect: Boolean, activityCount: Int = 1): Result<Unit> {
        return try {
            val progressRef = db.collection("user_progress").document(uid)
            val doc = progressRef.get().await()
            
            val todayStr = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())
            val progress = if (doc.exists()) {
                doc.toObject(UserProgress::class.java) ?: UserProgress(uid = uid)
            } else {
                val newProg = UserProgress(uid = uid)
                reconstructHistoryInternal(uid, newProg)
            }

            val currentLog = progress.activityLog.toMutableMap()
            currentLog[todayStr] = (currentLog[todayStr] ?: 0) + activityCount

            // Streak calculations
            var newStreak = progress.streak
            val lastActive = progress.lastActiveDate

            if (lastActive.isEmpty()) {
                newStreak = 1
            } else if (lastActive != todayStr) {
                // Check if lastActive was yesterday
                val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
                try {
                    val lastDate = sdf.parse(lastActive)
                    val cal = Calendar.getInstance()
                    cal.time = lastDate
                    cal.add(Calendar.DAY_OF_YEAR, 1)
                    val yesterdayPlusOne = sdf.format(cal.time)

                    if (yesterdayPlusOne == todayStr) {
                        newStreak += 1
                    } else {
                        newStreak = 1
                    }
                } catch (e: Exception) {
                    newStreak = 1
                }
            }

            // Accuracy calculations
            var total = progress.totalReviews
            var correct = progress.correctReviews
            if (isReview) {
                total += 1
                if (isCorrect) {
                    correct += 1
                }
            }

            val updatedProgress = progress.copy(
                streak = newStreak,
                lastActiveDate = todayStr,
                totalReviews = total,
                correctReviews = correct,
                activityLog = currentLog
            )

            progressRef.set(updatedProgress).await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * Reconstructs study activity history using existing learned_words timestamps.
     * This is useful for migrating existing accounts or correcting logs.
     */
    suspend fun reconstructHistory(uid: String): Result<Unit> {
        return try {
            val progressRef = db.collection("user_progress").document(uid)
            val doc = progressRef.get().await()
            val baseProgress = if (doc.exists()) {
                doc.toObject(UserProgress::class.java) ?: UserProgress(uid = uid)
            } else {
                UserProgress(uid = uid)
            }

            val reconstructed = reconstructHistoryInternal(uid, baseProgress)
            progressRef.set(reconstructed).await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private suspend fun reconstructHistoryInternal(uid: String, baseProgress: UserProgress): UserProgress {
        val learnedWordsRef = db.collection("users").document(uid).collection("learned_words")
        val snapshot = learnedWordsRef.get().await()
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())

        val historyMap = mutableMapOf<String, Int>()
        // Initialize with existing progress activity logs
        baseProgress.activityLog.forEach { (k, v) -> historyMap[k] = v }

        snapshot.documents.forEach { doc ->
            val timestamp = doc.getLong("timestamp") ?: 0L
            if (timestamp > 0) {
                val dateStr = sdf.format(Date(timestamp))
                historyMap[dateStr] = (historyMap[dateStr] ?: 0) + 1
            }
        }

        // Check if there is an active streak based on historyMap keys
        var calculatedStreak = baseProgress.streak
        var newLastActiveDate = baseProgress.lastActiveDate

        if (historyMap.isNotEmpty()) {
            val sortedDates = historyMap.keys.sorted().mapNotNull { 
                try { sdf.parse(it) } catch (e: Exception) { null }
            }
            if (sortedDates.isNotEmpty()) {
                val today = Calendar.getInstance()
                today.set(Calendar.HOUR_OF_DAY, 0)
                today.set(Calendar.MINUTE, 0)
                today.set(Calendar.SECOND, 0)
                today.set(Calendar.MILLISECOND, 0)

                val lastStudiedDate = Calendar.getInstance()
                lastStudiedDate.time = sortedDates.last()
                lastStudiedDate.set(Calendar.HOUR_OF_DAY, 0)
                lastStudiedDate.set(Calendar.MINUTE, 0)
                lastStudiedDate.set(Calendar.SECOND, 0)
                lastStudiedDate.set(Calendar.MILLISECOND, 0)

                val diffDays = ((today.timeInMillis - lastStudiedDate.timeInMillis) / (1000 * 60 * 60 * 24)).toInt()
                
                // If last study date is today or yesterday, streak might be calculated
                if (diffDays <= 1) {
                    var streakCount = 1
                    val cal = Calendar.getInstance()
                    cal.time = lastStudiedDate.time
                    
                    while (true) {
                        cal.add(Calendar.DAY_OF_YEAR, -1)
                        val prevDateStr = sdf.format(cal.time)
                        if (historyMap.containsKey(prevDateStr)) {
                            streakCount++
                        } else {
                            break
                        }
                    }
                    calculatedStreak = streakCount
                } else {
                    calculatedStreak = 0 // Streak broken
                }
                newLastActiveDate = sdf.format(sortedDates.last())
            }
        }

        return baseProgress.copy(
            streak = calculatedStreak,
            lastActiveDate = newLastActiveDate,
            activityLog = historyMap
        )
    }
}
