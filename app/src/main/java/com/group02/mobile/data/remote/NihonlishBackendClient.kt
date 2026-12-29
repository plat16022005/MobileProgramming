package com.group02.mobile.data.remote

import com.google.firebase.auth.FirebaseAuth
import com.group02.mobile.data.model.alphabet.KanjiSrsState
import com.group02.mobile.data.model.progress.UserProgress
import com.group02.mobile.data.model.reading.ReadingPractice
import com.group02.mobile.data.model.srs.SrsData
import com.group02.mobile.data.model.vocabulary.UserVocabulary
import com.group02.mobile.data.repository.UserAccount
import com.group02.mobile.data.repository.UserProfile
import com.group02.mobile.utils.LearnedWordMapper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.net.SocketTimeoutException
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit

data class CurriculumProgressState(
    val completedLessonIds: Set<String> = emptySet(),
    val completedUnitIds: Set<String> = emptySet(),
    val lessonStars: Map<String, Int> = emptyMap()
)

data class CompleteLessonResult(
    val lessonId: String,
    val wordsAdded: Int = 0,
    val kanjiAdded: Int = 0,
    val goldEarned: Int = 0,
    val stars: Int = 1
)

data class UnitTestResultResponse(
    val unitId: String,
    val passed: Boolean,
    val bestScore: Int,
    val totalQuestions: Int,
    val goldEarned: Int = 0,
    val firstClear: Boolean = false,
    val streakUpdated: Boolean = false,
    val previousStreak: Int = 0,
    val newStreak: Int = 0,
    val weekDaysActive: List<Boolean> = emptyList()
)

data class RecordActivityResult(
    val progress: UserProgress,
    val streakUpdated: Boolean = false,
    val previousStreak: Int = 0,
    val newStreak: Int = 0,
    val weekDaysActive: List<Boolean> = emptyList()
)

data class DailyPlanRecord(
    val date: String,
    val level: String,
    val wordIds: List<String>
)

data class GameStatSummary(
    val gameId: String,
    val highScore: Int = 0,
    val gamesPlayed: Int = 0,
    val maxCombo: Int = 0,
    val totalCorrect: Int = 0,
    val totalGoldEarned: Int = 0
)

data class ProfileGameOverview(
    val gold: Int = 0,
    val totalPoints: Int = 0,
    val stats: Map<String, GameStatSummary> = emptyMap()
)

data class UserAchievementRecord(
    val id: String,
    val title: String,
    val hint: String,
    val unlocked: Boolean,
    val unlockedAt: Long? = null,
    val progress: Int = 0,
    val target: Int = 1
)

data class AchievementsSyncResponse(
    val unlockedCount: Int = 0,
    val totalCount: Int = 0,
    val newlyUnlockedIds: List<String> = emptyList(),
    val items: List<UserAchievementRecord> = emptyList()
)

data class DailyPlansPair(
    val todayPlan: DailyPlanRecord?,
    val latestPlan: DailyPlanRecord?
)

object NihonlishBackendClient {
    const val BASE_URL = "https://nihonlish-backend.onrender.com/api"
    const val MASTERED_NEXT_REVIEW_TIME = 4102444800000L // 2100-01-01T00:00:00Z

    private val JSON_MEDIA_TYPE = "application/json; charset=utf-8".toMediaType()

    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(35, TimeUnit.SECONDS)
        .writeTimeout(35, TimeUnit.SECONDS)
        .build()

    fun todayDateKey(): String =
        SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())

    private suspend fun getIdToken(forceRefresh: Boolean): String {
        val user = FirebaseAuth.getInstance().currentUser
            ?: throw IOException("Bạn cần đăng nhập để thực hiện thao tác này.")
        return user.getIdToken(forceRefresh).await()?.token
            ?.takeIf { it.isNotBlank() }
            ?: throw IOException("Không thể xác thực phiên đăng nhập. Vui lòng đăng nhập lại.")
    }

    private fun buildUrl(segments: List<String>, query: Map<String, String> = emptyMap()): String {
        val builder = BASE_URL.toHttpUrl().newBuilder()
        segments.forEach { builder.addPathSegment(it) }
        query.forEach { (k, v) -> builder.addQueryParameter(k, v) }
        return builder.build().toString()
    }

    private fun parseFriendlyError(code: Int, rawBody: String): String {
        val serverMessage = runCatching {
            val json = JSONObject(rawBody)
            when (val m = json.opt("message")) {
                is String -> m
                is JSONArray -> (0 until m.length()).mapNotNull { m.optString(it).takeIf(String::isNotBlank) }.joinToString(", ")
                else -> ""
            }
        }.getOrDefault("")

        return when {
            code == 401 -> "Phiên đăng nhập đã hết hạn. Vui lòng đăng nhập lại."
            code == 403 -> "Bạn không có quyền thực hiện thao tác này."
            code == 429 -> "Thao tác quá nhanh. Vui lòng thử lại sau giây lát."
            code >= 500 -> "Hệ thống đang bận, vui lòng thử lại sau."
            serverMessage.isNotBlank() -> serverMessage
            else -> "Không thể hoàn tất yêu cầu lúc này."
        }
    }

    private suspend fun executeJson(
        method: String,
        segments: List<String>,
        query: Map<String, String> = emptyMap(),
        body: JSONObject? = null
    ): JSONObject = withContext(Dispatchers.IO) {
        val url = buildUrl(segments, query)

        suspend fun attempt(forceRefreshToken: Boolean): Pair<Int, String> {
            val token = getIdToken(forceRefreshToken)
            val reqBuilder = Request.Builder()
                .url(url)
                .header("Authorization", "Bearer $token")
                .header("Accept", "application/json")

            val reqBody = body?.toString()?.toRequestBody(JSON_MEDIA_TYPE)
                ?: if (method == "POST" || method == "PUT" || method == "PATCH") {
                    "{}".toRequestBody(JSON_MEDIA_TYPE)
                } else {
                    null
                }

            when (method) {
                "GET" -> reqBuilder.get()
                "POST" -> reqBuilder.post(reqBody!!)
                "PUT" -> reqBuilder.put(reqBody!!)
                "PATCH" -> reqBuilder.patch(reqBody!!)
                "DELETE" -> reqBuilder.delete(reqBody)
                else -> reqBuilder.method(method, reqBody)
            }

            client.newCall(reqBuilder.build()).execute().use { resp ->
                return resp.code to (resp.body?.string().orEmpty())
            }
        }

        try {
            var (code, raw) = attempt(false)
            if (code == 401) {
                val retry = attempt(true)
                code = retry.first
                raw = retry.second
            }
            if (code !in 200..299) {
                throw IOException(parseFriendlyError(code, raw))
            }
            if (raw.isBlank()) JSONObject() else JSONObject(raw)
        } catch (e: SocketTimeoutException) {
            throw IOException("Kết nối đang chậm, vui lòng thử lại sau giây lát.", e)
        } catch (e: IOException) {
            val msg = e.message.orEmpty()
            if (msg.contains("Unable to resolve host", ignoreCase = true) ||
                msg.contains("Failed to connect", ignoreCase = true) ||
                msg.contains("Network is unreachable", ignoreCase = true)
            ) {
                throw IOException("Không có kết nối mạng. Vui lòng kiểm tra lại.", e)
            }
            throw e
        }
    }

    // ===============================================================
    // Profile & Account
    // ===============================================================

    suspend fun getProfileOverview(): ProfileGameOverview {
        val json = executeJson("GET", listOf("profile", "me"))
        val gold = json.optInt("gold", 0)
        val totalPoints = json.optInt("totalPoints", 0)
        val statsObj = json.optJSONObject("stats")
        val statsMap = linkedMapOf<String, GameStatSummary>()
        if (statsObj != null) {
            val keys = statsObj.keys()
            while (keys.hasNext()) {
                val gameId = keys.next()
                val item = statsObj.optJSONObject(gameId) ?: continue
                statsMap[gameId] = GameStatSummary(
                    gameId = gameId,
                    highScore = item.optInt("highScore", 0),
                    gamesPlayed = item.optInt("gamesPlayed", 0),
                    maxCombo = item.optInt("maxCombo", 0),
                    totalCorrect = item.optInt("totalCorrect", 0),
                    totalGoldEarned = item.optInt("totalGoldEarned", 0)
                )
            }
        }
        return ProfileGameOverview(
            gold = gold,
            totalPoints = totalPoints,
            stats = statsMap
        )
    }

    private fun parseAchievementsResponse(json: JSONObject): AchievementsSyncResponse {
        val newlyArr = json.optJSONArray("newlyUnlockedIds") ?: JSONArray()
        val newlyIds = buildList {
            for (i in 0 until newlyArr.length()) {
                val id = newlyArr.optString(i).trim()
                if (id.isNotEmpty()) add(id)
            }
        }
        val itemsArr = json.optJSONArray("items") ?: JSONArray()
        val items = buildList {
            for (i in 0 until itemsArr.length()) {
                val obj = itemsArr.optJSONObject(i) ?: continue
                add(
                    UserAchievementRecord(
                        id = obj.optString("id"),
                        title = obj.optString("title"),
                        hint = obj.optString("hint"),
                        unlocked = obj.optBoolean("unlocked", false),
                        unlockedAt = if (!obj.isNull("unlockedAt")) obj.optLong("unlockedAt") else null,
                        progress = obj.optInt("progress", 0),
                        target = obj.optInt("target", 1).coerceAtLeast(1)
                    )
                )
            }
        }
        return AchievementsSyncResponse(
            unlockedCount = json.optInt("unlockedCount", items.count { it.unlocked }),
            totalCount = json.optInt("totalCount", items.size),
            newlyUnlockedIds = newlyIds,
            items = items
        )
    }

    suspend fun getAchievements(): AchievementsSyncResponse {
        val json = executeJson("GET", listOf("profile", "achievements"))
        return parseAchievementsResponse(json)
    }

    suspend fun syncAchievements(): AchievementsSyncResponse {
        val json = executeJson("POST", listOf("profile", "achievements", "sync"), body = JSONObject())
        return parseAchievementsResponse(json)
    }

    suspend fun getAccount(): UserAccount? {
        val json = executeJson("GET", listOf("profile", "account"))
        if (!json.optBoolean("exists", false)) return null
        val obj = json.optJSONObject("account") ?: return null
        return UserAccount(
            uid = obj.optString("uid"),
            displayName = obj.optString("displayName"),
            email = obj.optString("email"),
            createdAt = obj.optLong("createdAt", System.currentTimeMillis()),
            totalPoints = obj.optInt("totalPoints", 0),
            profileCompleted = obj.optBoolean("profileCompleted", false)
        )
    }

    suspend fun upsertAccount(account: UserAccount): UserAccount {
        val payload = JSONObject().apply {
            put("displayName", account.displayName)
            put("email", account.email)
            put("profileCompleted", account.profileCompleted)
        }
        val json = executeJson("PUT", listOf("profile", "account"), body = payload)
        val obj = json.optJSONObject("account") ?: return account
        return UserAccount(
            uid = obj.optString("uid", account.uid),
            displayName = obj.optString("displayName", account.displayName),
            email = obj.optString("email", account.email),
            createdAt = obj.optLong("createdAt", account.createdAt),
            totalPoints = obj.optInt("totalPoints", account.totalPoints),
            profileCompleted = obj.optBoolean("profileCompleted", account.profileCompleted)
        )
    }

    suspend fun getProfileDetails(): UserProfile? {
        val json = executeJson("GET", listOf("profile", "details"))
        if (!json.optBoolean("exists", false)) return null
        val obj = json.optJSONObject("profile") ?: return null
        return parseProfileJson(obj)
    }

    suspend fun upsertProfileDetails(profile: UserProfile): UserProfile {
        val payload = JSONObject().apply {
            put("displayName", profile.displayName)
            put("photoUrl", profile.photoUrl)
            put("phoneNumber", profile.phoneNumber)
            put("birthDate", profile.birthDate)
            put("gender", profile.gender)
            put("studyLevel", profile.studyLevel)
            put("address", profile.address)
            put("avatarUrl", profile.avatarUrl)
            put("lastLevelChange", profile.lastLevelChange.coerceAtLeast(0L))
        }
        val json = executeJson("PUT", listOf("profile", "details"), body = payload)
        StudySyncBus.emit(StudySyncEvent.PROFILE)
        val obj = json.optJSONObject("profile") ?: return profile
        return parseProfileJson(obj)
    }

    suspend fun updateAvatar(avatarUrl: String): String {
        val payload = JSONObject().put("avatarUrl", avatarUrl)
        val json = executeJson("PATCH", listOf("profile", "avatar"), body = payload)
        StudySyncBus.emit(StudySyncEvent.PROFILE)
        return json.optString("avatarUrl", avatarUrl)
    }

    private fun parseProfileJson(obj: JSONObject): UserProfile = UserProfile(
        uid = obj.optString("uid"),
        displayName = obj.optString("displayName"),
        photoUrl = obj.optString("photoUrl"),
        phoneNumber = obj.optString("phoneNumber"),
        birthDate = obj.optString("birthDate"),
        gender = obj.optString("gender"),
        studyLevel = obj.optString("studyLevel", "").trim(),
        address = obj.optString("address"),
        avatarUrl = obj.optString("avatarUrl"),
        lastLevelChange = obj.optLong("lastLevelChange", 0L)
    )

    // ===============================================================
    // Curriculum
    // ===============================================================

    suspend fun getCurriculumProgress(): CurriculumProgressState {
        val json = executeJson("GET", listOf("study", "curriculum"))
        val lessonArr = json.optJSONArray("completedLessonIds") ?: JSONArray()
        val unitArr = json.optJSONArray("completedUnitIds") ?: JSONArray()
        val starsObj = json.optJSONObject("lessonStars")
        val lessons = buildSet {
            for (i in 0 until lessonArr.length()) {
                lessonArr.optString(i).takeIf(String::isNotBlank)?.let(::add)
            }
        }
        val units = buildSet {
            for (i in 0 until unitArr.length()) {
                unitArr.optString(i).takeIf(String::isNotBlank)?.let(::add)
            }
        }
        val stars = buildMap {
            if (starsObj != null) {
                val keys = starsObj.keys()
                while (keys.hasNext()) {
                    val id = keys.next()
                    val v = starsObj.optInt(id, 1).coerceIn(1, 3)
                    put(id, v)
                }
            }
        }
        return CurriculumProgressState(lessons, units, stars)
    }

    suspend fun completeLesson(
        lessonId: String,
        unitId: String,
        level: String,
        activityCount: Int,
        words: List<JSONObject> = emptyList(),
        kanji: List<JSONObject> = emptyList(),
        stars: Int = 1
    ): CompleteLessonResult {
        val payload = JSONObject().apply {
            put("unitId", unitId)
            put("level", level)
            put("activityCount", activityCount.coerceAtLeast(0))
            put("stars", stars.coerceIn(1, 3))
            put("dateKey", todayDateKey())
            if (words.isNotEmpty()) {
                put("words", JSONArray().apply { words.forEach { put(it) } })
            }
            if (kanji.isNotEmpty()) {
                put("kanji", JSONArray().apply { kanji.forEach { put(it) } })
            }
        }
        val json = executeJson("POST", listOf("study", "lessons", lessonId, "complete"), body = payload)
        return CompleteLessonResult(
            lessonId = json.optString("lessonId", lessonId),
            wordsAdded = json.optInt("wordsAdded", words.size),
            kanjiAdded = json.optInt("kanjiAdded", kanji.size),
            goldEarned = json.optInt("goldEarned", 0),
            stars = json.optInt("stars", stars).coerceIn(1, 3)
        )
    }

    suspend fun submitUnitTestResult(
        unitId: String,
        level: String,
        score: Int,
        total: Int
    ): UnitTestResultResponse {
        val payload = JSONObject().apply {
            put("level", level)
            put("score", score)
            put("total", total)
            put("dateKey", todayDateKey())
        }
        val json = executeJson("POST", listOf("study", "units", unitId, "test-result"), body = payload)
        val weekArr = parseWeekDaysActive(json, emptyList(), json.optInt("newStreak", 0))
        return UnitTestResultResponse(
            unitId = json.optString("unitId", unitId),
            passed = json.optBoolean("passed", false),
            bestScore = json.optInt("bestScore", score),
            totalQuestions = json.optInt("totalQuestions", total),
            goldEarned = json.optInt("goldEarned", 0),
            firstClear = json.optBoolean("firstClear", false),
            streakUpdated = json.optBoolean("streakUpdated", false),
            previousStreak = json.optInt("previousStreak", 0),
            newStreak = json.optInt("newStreak", 0),
            weekDaysActive = weekArr
        )
    }

    // ===============================================================
    // Learned Words
    // ===============================================================

    suspend fun getLearnedWords(): List<SrsData> {
        val json = executeJson("GET", listOf("study", "learned-words"))
        val arr = json.optJSONArray("items") ?: JSONArray()
        val out = ArrayList<SrsData>(arr.length())
        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            out.add(LearnedWordMapper.srsFromJson(obj))
        }
        return out
    }

    suspend fun upsertLearnedWord(
        wordId: String,
        body: JSONObject
    ): SrsData {
        if (!body.has("dateKey")) {
            body.put("dateKey", todayDateKey())
        }
        val json = executeJson("PUT", listOf("study", "learned-words", wordId), body = body)
        val obj = json.optJSONObject("item")
        return if (obj != null) {
            LearnedWordMapper.srsFromJson(obj)
        } else {
            SrsData(wordId = wordId)
        }
    }

    suspend fun deleteLearnedWord(wordId: String) {
        executeJson("DELETE", listOf("study", "learned-words", wordId))
    }

    // ===============================================================
    // Learned Kanji
    // ===============================================================

    suspend fun getLearnedKanji(): Map<String, KanjiSrsState> {
        val json = executeJson("GET", listOf("study", "learned-kanji"))
        val arr = json.optJSONArray("items") ?: JSONArray()
        val map = LinkedHashMap<String, KanjiSrsState>(arr.length())
        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            val kanji = obj.optString("kanji").trim()
            if (kanji.isEmpty()) continue
            map[kanji] = parseKanjiSrsJson(obj)
        }
        return map
    }

    suspend fun upsertLearnedKanji(
        kanji: String,
        body: JSONObject
    ): KanjiSrsState {
        if (!body.has("dateKey")) {
            body.put("dateKey", todayDateKey())
        }
        val json = executeJson("PUT", listOf("study", "learned-kanji", kanji), body = body)
        val obj = json.optJSONObject("item")
        return if (obj != null) parseKanjiSrsJson(obj) else KanjiSrsState(kanji = kanji)
    }

    suspend fun deleteLearnedKanji(kanji: String) {
        executeJson("DELETE", listOf("study", "learned-kanji", kanji))
    }

    private fun parseKanjiSrsJson(obj: JSONObject): KanjiSrsState = KanjiSrsState(
        kanji = obj.optString("kanji"),
        level = obj.optString("level", "N5"),
        learned = obj.optBoolean("learned", true),
        timestamp = obj.optLong("timestamp", 0L),
        repetition = obj.optInt("repetition", 0),
        interval = obj.optInt("interval", 1),
        easeFactor = obj.optDouble("easeFactor", 2.5).toFloat(),
        nextReviewTime = obj.optLong("nextReviewTime", 0L),
        isMastered = obj.optBoolean("isMastered", false)
    )

    // ===============================================================
    // Daily Plans
    // ===============================================================

    suspend fun getLatestDailyPlans(dateKey: String = todayDateKey()): DailyPlansPair {
        val json = executeJson("GET", listOf("study", "daily-plans", "latest"), query = mapOf("date" to dateKey))
        return DailyPlansPair(
            todayPlan = json.optJSONObject("todayPlan")?.let(::parseDailyPlanJson),
            latestPlan = json.optJSONObject("latestPlan")?.let(::parseDailyPlanJson)
        )
    }

    suspend fun saveDailyPlan(dateKey: String, level: String, wordIds: List<String>) {
        val payload = JSONObject().apply {
            put("level", level)
            put("wordIds", JSONArray().apply { wordIds.forEach { put(it) } })
        }
        executeJson("PUT", listOf("study", "daily-plans", dateKey), body = payload)
    }

    suspend fun deleteDailyPlan(dateKey: String) {
        executeJson("DELETE", listOf("study", "daily-plans", dateKey))
    }

    private fun parseDailyPlanJson(obj: JSONObject): DailyPlanRecord {
        val arr = obj.optJSONArray("wordIds") ?: JSONArray()
        val ids = buildList {
            for (i in 0 until arr.length()) {
                arr.optString(i).takeIf(String::isNotBlank)?.let(::add)
            }
        }
        return DailyPlanRecord(
            date = obj.optString("date"),
            level = obj.optString("level", "N5"),
            wordIds = ids
        )
    }

    // ===============================================================
    // User Progress
    // ===============================================================

    suspend fun getUserProgress(): UserProgress? {
        val json = executeJson("GET", listOf("study", "progress"))
        val exists = json.optBoolean("exists", false)
        val obj = json.optJSONObject("progress") ?: return null
        if (!exists && obj.optJSONObject("activityLog")?.length() == 0 && obj.optInt("totalReviews", 0) == 0) {
            return null
        }
        return parseProgressJson(obj)
    }

    suspend fun recordActivity(
        isReview: Boolean,
        isCorrect: Boolean,
        activityCount: Int = 1,
        countsForStreak: Boolean = false
    ): RecordActivityResult {
        val payload = JSONObject().apply {
            put("isReview", isReview)
            put("isCorrect", isCorrect)
            put("activityCount", activityCount.coerceAtLeast(0))
            put("countsForStreak", countsForStreak)
            put("dateKey", todayDateKey())
        }
        val json = executeJson("POST", listOf("study", "progress", "activity"), body = payload)
        val obj = json.optJSONObject("progress")
        val progress = if (obj != null) parseProgressJson(obj) else UserProgress()
        val hasServerStreakFlag = json.has("streakUpdated")
        val streakUpdated = if (hasServerStreakFlag) {
            json.optBoolean("streakUpdated", false)
        } else {
            countsForStreak && progress.streak > 0 && !StreakCelebrationBus.hasCelebratedToday()
        }
        val newStreak = if (json.has("newStreak")) json.optInt("newStreak", progress.streak) else progress.streak
        val previousStreak = if (json.has("previousStreak")) {
            json.optInt("previousStreak", (newStreak - 1).coerceAtLeast(0))
        } else {
            (newStreak - 1).coerceAtLeast(0)
        }
        val weekDaysActive = parseWeekDaysActive(json, progress.streakDates, newStreak)
        return RecordActivityResult(
            progress = progress,
            streakUpdated = streakUpdated,
            previousStreak = previousStreak,
            newStreak = newStreak,
            weekDaysActive = weekDaysActive
        )
    }

    suspend fun reconstructProgress(): UserProgress {
        val payload = JSONObject().apply {
            put("dateKey", todayDateKey())
        }
        val json = executeJson("POST", listOf("study", "progress", "reconstruct"), body = payload)
        val obj = json.optJSONObject("progress")
        return if (obj != null) parseProgressJson(obj) else UserProgress()
    }

    private fun parseWeekDaysActive(
        json: JSONObject,
        fallbackDates: List<String>,
        fallbackStreak: Int
    ): List<Boolean> {
        val arr = json.optJSONArray("weekDaysActive")
        if (arr != null && arr.length() == 7) {
            return List(7) { i -> arr.optBoolean(i, false) }
        }
        return StreakCelebrationBus.computeWeekDaysActiveFromDates(fallbackDates, fallbackStreak)
    }

    private fun parseProgressJson(obj: JSONObject): UserProgress {
        val logObj = obj.optJSONObject("activityLog")
        val logMap = LinkedHashMap<String, Int>()
        if (logObj != null) {
            val keys = logObj.keys()
            while (keys.hasNext()) {
                val k = keys.next()
                logMap[k] = logObj.optInt(k, 0)
            }
        }
        val datesArr = obj.optJSONArray("streakDates")
        val streakDates = if (datesArr != null) {
            List(datesArr.length()) { i -> datesArr.optString(i) }.filter { it.isNotBlank() }
        } else {
            emptyList()
        }
        return UserProgress(
            uid = obj.optString("uid"),
            streak = obj.optInt("streak", 0),
            lastActiveDate = obj.optString("lastActiveDate"),
            totalReviews = obj.optInt("totalReviews", 0),
            correctReviews = obj.optInt("correctReviews", 0),
            activityLog = logMap,
            streakDates = streakDates
        )
    }

    // ===============================================================
    // Notifications
    // ===============================================================

    suspend fun getNotificationSchedules(): Map<String, List<String>> {
        val json = executeJson("GET", listOf("study", "notifications"))
        val obj = json.optJSONObject("scheduledHours") ?: return emptyMap()
        val out = LinkedHashMap<String, List<String>>()
        val keys = obj.keys()
        while (keys.hasNext()) {
            val k = keys.next()
            val arr = obj.optJSONArray(k) ?: continue
            val times = buildList {
                for (i in 0 until arr.length()) {
                    arr.optString(i).takeIf(String::isNotBlank)?.let(::add)
                }
            }
            out[k] = times
        }
        return out
    }

    suspend fun updateNotificationToken(fcmToken: String, lastTimeOpenApp: Long = System.currentTimeMillis()) {
        val payload = JSONObject().apply {
            put("fcmToken", fcmToken)
            put("lastTimeOpenApp", lastTimeOpenApp.coerceAtLeast(0L))
        }
        executeJson("PUT", listOf("study", "notifications", "token"), body = payload)
    }

    suspend fun updateNotificationSchedules(scheduledHours: Map<String, List<String>>) {
        val hoursObj = JSONObject()
        scheduledHours.forEach { (k, v) ->
            hoursObj.put(k, JSONArray().apply { v.forEach { put(it) } })
        }
        val payload = JSONObject().put("scheduledHours", hoursObj)
        executeJson("PUT", listOf("study", "notifications", "schedules"), body = payload)
    }

    // ===============================================================
    // Custom User Vocabularies
    // ===============================================================

    suspend fun getCustomVocabularies(): List<UserVocabulary> {
        val json = executeJson("GET", listOf("study", "custom-vocab"))
        val arr = json.optJSONArray("items") ?: JSONArray()
        val out = ArrayList<UserVocabulary>(arr.length())
        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            out.add(
                UserVocabulary(
                    id = obj.optString("id"),
                    kanji = obj.optString("kanji"),
                    hiragana = obj.optString("hiragana"),
                    romaji = obj.optString("romaji"),
                    meaning = obj.optString("meaning"),
                    studyCount = obj.optInt("studyCount", 0),
                    createdAt = obj.optLong("createdAt", System.currentTimeMillis()),
                    updatedAt = obj.optLong("updatedAt", System.currentTimeMillis())
                )
            )
        }
        return out
    }

    suspend fun upsertCustomVocabulary(item: UserVocabulary) {
        val payload = JSONObject().apply {
            put("kanji", item.kanji)
            put("hiragana", item.hiragana)
            put("romaji", item.romaji)
            put("meaning", item.meaning)
            put("studyCount", item.studyCount)
            put("createdAt", item.createdAt)
            put("updatedAt", item.updatedAt)
        }
        executeJson("PUT", listOf("study", "custom-vocab", item.id), body = payload)
    }

    suspend fun batchUpsertCustomVocabularies(items: List<UserVocabulary>) {
        if (items.isEmpty()) return
        val arr = JSONArray()
        items.forEach { item ->
            arr.put(
                JSONObject().apply {
                    put("id", item.id)
                    put("kanji", item.kanji)
                    put("hiragana", item.hiragana)
                    put("romaji", item.romaji)
                    put("meaning", item.meaning)
                    put("studyCount", item.studyCount)
                    put("createdAt", item.createdAt)
                    put("updatedAt", item.updatedAt)
                }
            )
        }
        val payload = JSONObject().put("items", arr)
        executeJson("POST", listOf("study", "custom-vocab", "batch"), body = payload)
    }

    suspend fun deleteCustomVocabulary(id: String) {
        executeJson("DELETE", listOf("study", "custom-vocab", id))
    }

    // ===============================================================
    // Reading Practice
    // ===============================================================

    suspend fun getReadingPracticeByLevel(level: String): List<ReadingPractice> {
        val json = executeJson("GET", listOf("study", "reading-practice"), query = mapOf("level" to level))
        val arr = json.optJSONArray("items") ?: JSONArray()
        val out = ArrayList<ReadingPractice>(arr.length())
        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            out.add(
                ReadingPractice(
                    id = obj.optString("id"),
                    level = obj.optString("level", level),
                    title = obj.optString("title"),
                    text = obj.optString("text"),
                    romaji = obj.optString("romaji"),
                    vietnamTranslation = obj.optString("vietnamTranslation")
                )
            )
        }
        return out
    }
}
