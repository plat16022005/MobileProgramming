package com.group02.mobile.data.remote

import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

data class StreakCelebrationEvent(
    val previousStreak: Int,
    val newStreak: Int,
    val weekDaysActive: List<Boolean>,
    val todayDayIndex: Int,
    val freezeUsed: Boolean = false,
    val remainingStreakFreezes: Int? = null,
    val isPreview: Boolean = false
)

object StreakCelebrationBus {
    private val _events = MutableSharedFlow<StreakCelebrationEvent>(extraBufferCapacity = 4)
    val events: SharedFlow<StreakCelebrationEvent> = _events.asSharedFlow()

    @Volatile
    private var lastEmittedKey: String = ""

    @Volatile
    private var lastCelebratedDate: String = ""

    fun todayKey(): String =
        SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

    /**
     * Returns index within Monday..Sunday week: 0 = T2, 1 = T3, ..., 6 = CN.
     */
    fun currentDayOfWeekIndex(): Int {
        val cal = Calendar.getInstance()
        return (cal.get(Calendar.DAY_OF_WEEK) + 5) % 7
    }

    /**
     * Builds a 7-element boolean array for the current Monday..Sunday week using YYYY-MM-DD dates.
     */
    fun computeWeekDaysActiveFromDates(streakDates: List<String>, fallbackStreak: Int = 0): List<Boolean> {
        val todayIdx = currentDayOfWeekIndex()
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val cal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            add(Calendar.DAY_OF_YEAR, -todayIdx)
        }
        val dateSet = streakDates.toSet()
        if (dateSet.isNotEmpty()) {
            return List(7) { idx ->
                val key = sdf.format(cal.time)
                cal.add(Calendar.DAY_OF_YEAR, 1)
                key in dateSet || idx == todayIdx
            }
        }
        val safeStreak = fallbackStreak.coerceAtLeast(1)
        return List(7) { idx ->
            idx <= todayIdx && (todayIdx - idx) < safeStreak
        }
    }

    fun hasCelebratedToday(): Boolean = lastCelebratedDate == todayKey()

    fun emit(event: StreakCelebrationEvent): Boolean {
        if (event.newStreak <= 0) return false
        if (event.isPreview) {
            return _events.tryEmit(event)
        }
        val dateKey = todayKey()
        val key = "$dateKey:${event.newStreak}"
        if (lastEmittedKey == key) return false
        lastEmittedKey = key
        lastCelebratedDate = dateKey
        val normalizedWeek = if (event.weekDaysActive.size == 7) {
            event.weekDaysActive.mapIndexed { idx, v -> v || idx == event.todayDayIndex }
        } else {
            computeWeekDaysActiveFromDates(emptyList(), event.newStreak)
        }
        return _events.tryEmit(event.copy(weekDaysActive = normalizedWeek))
    }

    fun resetSession() {
        lastEmittedKey = ""
        lastCelebratedDate = ""
    }
}
