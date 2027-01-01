package com.group02.mobile.data.repository

import com.group02.mobile.data.model.progress.UserProgress
import com.group02.mobile.data.remote.NihonlishBackendClient
import com.group02.mobile.data.remote.StreakCelebrationBus
import com.group02.mobile.data.remote.StreakCelebrationEvent
import com.group02.mobile.data.remote.StudySyncBus
import com.group02.mobile.data.remote.StudySyncEvent

class DashboardRepository {

    suspend fun getUserProgress(uid: String): UserProgress? {
        if (uid.isBlank()) return null
        return try {
            NihonlishBackendClient.getUserProgress()
        } catch (_: Exception) {
            null
        }
    }

    /**
     * Records a study action via NihonlishBackend (computes streak, activity log, and accuracy).
     * Streak ONLY advances when [countsForStreak] is true (completed an exercise).
     */
    suspend fun recordActivity(
        uid: String,
        isReview: Boolean,
        isCorrect: Boolean,
        activityCount: Int = 1,
        countsForStreak: Boolean = false
    ): Result<Unit> {
        if (uid.isBlank()) return Result.success(Unit)
        return try {
            val result = NihonlishBackendClient.recordActivity(
                isReview = isReview,
                isCorrect = isCorrect,
                activityCount = activityCount,
                countsForStreak = countsForStreak
            )
            StudySyncBus.emit(StudySyncEvent.PROGRESS)
            if (countsForStreak && result.streakUpdated && result.newStreak > 0) {
                StreakCelebrationBus.emit(
                    StreakCelebrationEvent(
                        previousStreak = result.previousStreak,
                        newStreak = result.newStreak,
                        weekDaysActive = result.weekDaysActive,
                        todayDayIndex = StreakCelebrationBus.currentDayOfWeekIndex(),
                        freezeUsed = result.freezeUsed,
                        remainingStreakFreezes = result.remainingStreakFreezes
                    )
                )
            }
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * Reconstructs study activity history on NihonlishBackend using learned words timestamps.
     */
    suspend fun reconstructHistory(uid: String): Result<Unit> {
        if (uid.isBlank()) return Result.success(Unit)
        return try {
            NihonlishBackendClient.reconstructProgress()
            StudySyncBus.emit(StudySyncEvent.PROGRESS)
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
