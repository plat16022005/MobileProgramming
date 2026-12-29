package com.group02.mobile.data.model.progress

data class UserProgress(
    val uid: String = "",
    val streak: Int = 0,
    val lastActiveDate: String = "", // yyyy-MM-dd
    val totalReviews: Int = 0,
    val correctReviews: Int = 0,
    val activityLog: Map<String, Int> = emptyMap(), // date -> activeCount
    val streakDates: List<String> = emptyList() // yyyy-MM-dd dates with completed exercises
)
