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
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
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
    val category: String = "",
    val tier: String = "",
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

data class OmikujiHistoryRemote(
    val date: String,
    val id: String
)

data class OmikujiRemoteState(
    val todayDate: String = "",
    val todayEntryId: String = "",
    val todayIsTied: Boolean = false,
    val todayLuckyKanji: String = "",
    val todayLuckyColorVi: String = "",
    val collectedIds: Set<String> = emptySet(),
    val history: List<OmikujiHistoryRemote> = emptyList(),
    val updatedAt: Long = 0L
)

object NihonlishBackendClient {
    const val BASE_URL = "https://nihonlish-backend.onrender.com/api"
    const val MASTERED_NEXT_REVIEW_TIME = 4102444800000L // 2100-01-01T00:00:00Z

    private const val LIST_CACHE_TTL_MS = 5 * 60_000L
    private const val SHORT_CACHE_TTL_MS = 2 * 60_000L

    private val JSON_MEDIA_TYPE = "application/json; charset=utf-8".toMediaType()

    @Volatile
    private var cachedUid: String? = null
    @Volatile
    private var achievementsDirty: Boolean = true

    private val learnedWordsMutex = Mutex()
    private var cachedLearnedWords: List<SrsData>? = null
    private var learnedWordsAt: Long = 0L

    private val learnedKanjiMutex = Mutex()
    private var cachedLearnedKanji: Map<String, KanjiSrsState>? = null
    private var learnedKanjiAt: Long = 0L

    private val curriculumMutex = Mutex()
    private var cachedCurriculum: CurriculumProgressState? = null
    private var curriculumAt: Long = 0L

    private val progressMutex = Mutex()
    private var cachedUserProgress: UserProgress? = null
    private var hasCachedProgress: Boolean = false
    private var progressAt: Long = 0L

    private val profileDetailsMutex = Mutex()
    private var cachedProfileDetails: UserProfile? = null
    private var hasCachedProfileDetails: Boolean = false
    private var profileDetailsAt: Long = 0L

    private val profileOverviewMutex = Mutex()
    private var cachedProfileOverview: ProfileGameOverview? = null
    private var profileOverviewAt: Long = 0L

    private val achievementsMutex = Mutex()
    private var cachedAchievements: AchievementsSyncResponse? = null
    private var achievementsAt: Long = 0L

    private val omikujiMutex = Mutex()
    private var cachedOmikujiState: OmikujiRemoteState? = null
    private var omikujiAt: Long = 0L

    fun clearSessionCache() {
        cachedUid = null
        achievementsDirty = true
        cachedLearnedWords = null
        learnedWordsAt = 0L
        cachedLearnedKanji = null
        learnedKanjiAt = 0L
        cachedCurriculum = null
        curriculumAt = 0L
        cachedUserProgress = null
        hasCachedProgress = false
        progressAt = 0L
        cachedProfileDetails = null
        hasCachedProfileDetails = false
        profileDetailsAt = 0L
        cachedProfileOverview = null
        profileOverviewAt = 0L
        cachedAchievements = null
        achievementsAt = 0L
        cachedOmikujiState = null
        omikujiAt = 0L
    }

    private fun ensureCacheUser() {
        val uid = FirebaseAuth.getInstance().currentUser?.uid
        if (uid != cachedUid) {
            clearSessionCache()
            cachedUid = uid
        }
    }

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

    suspend fun getProfileOverview(forceRefresh: Boolean = false): ProfileGameOverview =
        profileOverviewMutex.withLock {
            ensureCacheUser()
            val now = System.currentTimeMillis()
            val cached = cachedProfileOverview
            if (!forceRefresh && cached != null && (now - profileOverviewAt) < SHORT_CACHE_TTL_MS) {
                return@withLock cached
            }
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
            val fresh = ProfileGameOverview(
                gold = gold,
                totalPoints = totalPoints,
                stats = statsMap
            )
            cachedProfileOverview = fresh
            profileOverviewAt = System.currentTimeMillis()
            fresh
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
                        category = obj.optString("category", ""),
                        tier = obj.optString("tier", ""),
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

    suspend fun getAchievements(): AchievementsSyncResponse =
        achievementsMutex.withLock {
            ensureCacheUser()
            val json = executeJson("GET", listOf("profile", "achievements"))
            val parsed = parseAchievementsResponse(json)
            cachedAchievements = parsed.copy(newlyUnlockedIds = emptyList())
            achievementsAt = System.currentTimeMillis()
            parsed
        }

    suspend fun syncAchievements(): AchievementsSyncResponse =
        achievementsMutex.withLock {
            ensureCacheUser()
            val json = executeJson("POST", listOf("profile", "achievements", "sync"), body = JSONObject())
            val parsed = parseAchievementsResponse(json)
            cachedAchievements = parsed.copy(newlyUnlockedIds = emptyList())
            achievementsDirty = false
            achievementsAt = System.currentTimeMillis()
            parsed
        }

    suspend fun getAchievementsSmart(forceSync: Boolean = false): AchievementsSyncResponse =
        achievementsMutex.withLock {
            ensureCacheUser()
            val now = System.currentTimeMillis()
            val cached = cachedAchievements
            if (!forceSync && !achievementsDirty && cached != null && (now - achievementsAt) < LIST_CACHE_TTL_MS) {
                return@withLock cached.copy(newlyUnlockedIds = emptyList())
            }
            val parsed = if (forceSync || achievementsDirty) {
                val json = executeJson("POST", listOf("profile", "achievements", "sync"), body = JSONObject())
                achievementsDirty = false
                parseAchievementsResponse(json)
            } else {
                val json = executeJson("GET", listOf("profile", "achievements"))
                parseAchievementsResponse(json)
            }
            cachedAchievements = parsed.copy(newlyUnlockedIds = emptyList())
            achievementsAt = System.currentTimeMillis()
            parsed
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
        achievementsDirty = true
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

    suspend fun getProfileDetails(forceRefresh: Boolean = false): UserProfile? =
        profileDetailsMutex.withLock {
            ensureCacheUser()
            val now = System.currentTimeMillis()
            if (!forceRefresh && hasCachedProfileDetails && (now - profileDetailsAt) < LIST_CACHE_TTL_MS) {
                return@withLock cachedProfileDetails
            }
            val json = executeJson("GET", listOf("profile", "details"))
            val parsed = if (!json.optBoolean("exists", false)) {
                null
            } else {
                json.optJSONObject("profile")?.let(::parseProfileJson)
            }
            cachedProfileDetails = parsed
            hasCachedProfileDetails = true
            profileDetailsAt = System.currentTimeMillis()
            parsed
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
        val obj = json.optJSONObject("profile")
        val saved = if (obj != null) parseProfileJson(obj) else profile
        profileDetailsMutex.withLock {
            ensureCacheUser()
            cachedProfileDetails = saved
            hasCachedProfileDetails = true
            profileDetailsAt = System.currentTimeMillis()
        }
        achievementsDirty = true
        StudySyncBus.emit(StudySyncEvent.PROFILE)
        return saved
    }

    suspend fun updateAvatar(avatarUrl: String): String {
        val payload = JSONObject().put("avatarUrl", avatarUrl)
        val json = executeJson("PATCH", listOf("profile", "avatar"), body = payload)
        val resolved = json.optString("avatarUrl", avatarUrl)
        profileDetailsMutex.withLock {
            ensureCacheUser()
            cachedProfileDetails?.let {
                cachedProfileDetails = it.copy(avatarUrl = resolved)
                hasCachedProfileDetails = true
                profileDetailsAt = System.currentTimeMillis()
            }
        }
        achievementsDirty = true
        StudySyncBus.emit(StudySyncEvent.PROFILE)
        return resolved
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

    suspend fun getCurriculumProgress(forceRefresh: Boolean = false): CurriculumProgressState =
        curriculumMutex.withLock {
            ensureCacheUser()
            val now = System.currentTimeMillis()
            val cached = cachedCurriculum
            if (!forceRefresh && cached != null && (now - curriculumAt) < LIST_CACHE_TTL_MS) {
                return@withLock cached
            }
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
            val fresh = CurriculumProgressState(lessons, units, stars)
            cachedCurriculum = fresh
            curriculumAt = System.currentTimeMillis()
            fresh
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
        val result = CompleteLessonResult(
            lessonId = json.optString("lessonId", lessonId),
            wordsAdded = json.optInt("wordsAdded", words.size),
            kanjiAdded = json.optInt("kanjiAdded", kanji.size),
            goldEarned = json.optInt("goldEarned", 0),
            stars = json.optInt("stars", stars).coerceIn(1, 3)
        )
        curriculumMutex.withLock {
            ensureCacheUser()
            cachedCurriculum?.let { prev ->
                val prevStars = prev.lessonStars[result.lessonId] ?: 0
                val bestStars = maxOf(prevStars, result.stars)
                cachedCurriculum = prev.copy(
                    completedLessonIds = prev.completedLessonIds + result.lessonId,
                    lessonStars = prev.lessonStars + (result.lessonId to bestStars)
                )
                curriculumAt = System.currentTimeMillis()
            }
        }
        if (result.goldEarned > 0) {
            profileOverviewMutex.withLock {
                ensureCacheUser()
                cachedProfileOverview?.let { prev ->
                    cachedProfileOverview = prev.copy(gold = prev.gold + result.goldEarned)
                    profileOverviewAt = System.currentTimeMillis()
                }
            }
        }
        if (words.isNotEmpty()) {
            learnedWordsMutex.withLock {
                ensureCacheUser()
                cachedLearnedWords?.let { prev ->
                    val merged = LinkedHashMap<String, SrsData>(prev.size + words.size)
                    prev.forEach { merged[it.wordId] = it }
                    words.forEach { w ->
                        val item = LearnedWordMapper.srsFromJson(w)
                        if (item.wordId.isNotBlank()) merged[item.wordId] = item
                    }
                    cachedLearnedWords = merged.values.toList()
                    learnedWordsAt = System.currentTimeMillis()
                }
            }
        }
        if (kanji.isNotEmpty()) {
            learnedKanjiMutex.withLock {
                ensureCacheUser()
                cachedLearnedKanji?.let { prev ->
                    val merged = LinkedHashMap(prev)
                    kanji.forEach { k ->
                        val item = parseKanjiSrsJson(k)
                        if (item.kanji.isNotBlank()) merged[item.kanji] = item
                    }
                    cachedLearnedKanji = merged
                    learnedKanjiAt = System.currentTimeMillis()
                }
            }
        }
        if (activityCount > 0) {
            progressAt = 0L
        }
        achievementsDirty = true
        return result
    }

    suspend fun submitUnitTestResult(
        unitId: String,
        level: String,
        score: Int,
        total: Int,
        bossRemainingHpPct: Int? = null,
        playerRemainingHp: Int? = null
    ): UnitTestResultResponse {
        val payload = JSONObject().apply {
            put("level", level)
            put("score", score)
            put("total", total)
            if (bossRemainingHpPct != null) {
                put("bossRemainingHpPct", bossRemainingHpPct.coerceIn(0, 100))
            }
            if (playerRemainingHp != null) {
                put("playerRemainingHp", playerRemainingHp.coerceIn(0, 200))
            }
            put("dateKey", todayDateKey())
        }
        val json = executeJson("POST", listOf("study", "units", unitId, "test-result"), body = payload)
        val weekArr = parseWeekDaysActive(json, emptyList(), json.optInt("newStreak", 0))
        val response = UnitTestResultResponse(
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
        if (response.passed) {
            curriculumMutex.withLock {
                ensureCacheUser()
                cachedCurriculum?.let { prev ->
                    cachedCurriculum = prev.copy(
                        completedUnitIds = prev.completedUnitIds + response.unitId
                    )
                    curriculumAt = System.currentTimeMillis()
                }
            }
            if (response.goldEarned > 0) {
                profileOverviewMutex.withLock {
                    ensureCacheUser()
                    cachedProfileOverview?.let { prev ->
                        cachedProfileOverview = prev.copy(gold = prev.gold + response.goldEarned)
                        profileOverviewAt = System.currentTimeMillis()
                    }
                }
            }
        }
        progressAt = 0L
        achievementsDirty = true
        return response
    }

    // ===============================================================
    // Learned Words
    // ===============================================================

    suspend fun getLearnedWords(forceRefresh: Boolean = false): List<SrsData> =
        learnedWordsMutex.withLock {
            ensureCacheUser()
            val now = System.currentTimeMillis()
            val cached = cachedLearnedWords
            if (!forceRefresh && cached != null && (now - learnedWordsAt) < LIST_CACHE_TTL_MS) {
                return@withLock cached
            }
            val json = executeJson("GET", listOf("study", "learned-words"))
            val arr = json.optJSONArray("items") ?: JSONArray()
            val out = ArrayList<SrsData>(arr.length())
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                out.add(LearnedWordMapper.srsFromJson(obj))
            }
            cachedLearnedWords = out
            learnedWordsAt = System.currentTimeMillis()
            out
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
        val saved = if (obj != null) {
            LearnedWordMapper.srsFromJson(obj)
        } else {
            SrsData(wordId = wordId)
        }
        val normalized = if (saved.wordId.isBlank()) saved.copy(wordId = wordId) else saved
        learnedWordsMutex.withLock {
            ensureCacheUser()
            cachedLearnedWords?.let { prev ->
                cachedLearnedWords = prev.filterNot {
                    it.wordId == wordId || it.wordId == normalized.wordId
                } + normalized
                learnedWordsAt = System.currentTimeMillis()
            }
        }
        if (body.optBoolean("recordActivity", false)) {
            progressAt = 0L
        }
        achievementsDirty = true
        return normalized
    }

    suspend fun deleteLearnedWord(wordId: String) {
        executeJson("DELETE", listOf("study", "learned-words", wordId))
        learnedWordsMutex.withLock {
            ensureCacheUser()
            cachedLearnedWords?.let { prev ->
                cachedLearnedWords = prev.filterNot { it.wordId == wordId }
                learnedWordsAt = System.currentTimeMillis()
            }
        }
        achievementsDirty = true
    }

    // ===============================================================
    // Learned Kanji
    // ===============================================================

    suspend fun getLearnedKanji(forceRefresh: Boolean = false): Map<String, KanjiSrsState> =
        learnedKanjiMutex.withLock {
            ensureCacheUser()
            val now = System.currentTimeMillis()
            val cached = cachedLearnedKanji
            if (!forceRefresh && cached != null && (now - learnedKanjiAt) < LIST_CACHE_TTL_MS) {
                return@withLock cached
            }
            val json = executeJson("GET", listOf("study", "learned-kanji"))
            val arr = json.optJSONArray("items") ?: JSONArray()
            val map = LinkedHashMap<String, KanjiSrsState>(arr.length())
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val kanji = obj.optString("kanji").trim()
                if (kanji.isEmpty()) continue
                map[kanji] = parseKanjiSrsJson(obj)
            }
            cachedLearnedKanji = map
            learnedKanjiAt = System.currentTimeMillis()
            map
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
        val saved = if (obj != null) parseKanjiSrsJson(obj) else KanjiSrsState(kanji = kanji)
        val key = saved.kanji.ifBlank { kanji }
        val normalized = saved.copy(kanji = key)
        learnedKanjiMutex.withLock {
            ensureCacheUser()
            cachedLearnedKanji?.let { prev ->
                cachedLearnedKanji = prev + (key to normalized)
                learnedKanjiAt = System.currentTimeMillis()
            }
        }
        if (body.optBoolean("recordActivity", false)) {
            progressAt = 0L
        }
        achievementsDirty = true
        return normalized
    }

    suspend fun deleteLearnedKanji(kanji: String) {
        executeJson("DELETE", listOf("study", "learned-kanji", kanji))
        learnedKanjiMutex.withLock {
            ensureCacheUser()
            cachedLearnedKanji?.let { prev ->
                cachedLearnedKanji = prev - kanji
                learnedKanjiAt = System.currentTimeMillis()
            }
        }
        achievementsDirty = true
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

    suspend fun getUserProgress(forceRefresh: Boolean = false): UserProgress? =
        progressMutex.withLock {
            ensureCacheUser()
            val now = System.currentTimeMillis()
            if (!forceRefresh && hasCachedProgress && (now - progressAt) < SHORT_CACHE_TTL_MS) {
                return@withLock cachedUserProgress
            }
            val json = executeJson("GET", listOf("study", "progress"))
            val exists = json.optBoolean("exists", false)
            val obj = json.optJSONObject("progress")
            val parsed = if (obj == null || (!exists && obj.optJSONObject("activityLog")?.length() == 0 && obj.optInt("totalReviews", 0) == 0)) {
                null
            } else {
                parseProgressJson(obj)
            }
            cachedUserProgress = parsed
            hasCachedProgress = true
            progressAt = System.currentTimeMillis()
            parsed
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
        progressMutex.withLock {
            ensureCacheUser()
            cachedUserProgress = progress
            hasCachedProgress = true
            progressAt = System.currentTimeMillis()
        }
        achievementsDirty = true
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
        val progress = if (obj != null) parseProgressJson(obj) else UserProgress()
        progressMutex.withLock {
            ensureCacheUser()
            cachedUserProgress = progress
            hasCachedProgress = true
            progressAt = System.currentTimeMillis()
        }
        return progress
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

    // ===============================================================
    // Daily Omikuji State (single document per user)
    // ===============================================================

    private fun parseOmikujiStateJson(obj: JSONObject): OmikujiRemoteState {
        val collectedSet = LinkedHashSet<String>()
        val collectedArr = obj.optJSONArray("collectedIds")
        if (collectedArr != null) {
            for (i in 0 until collectedArr.length()) {
                val id = collectedArr.optString(i).trim()
                if (id.isNotEmpty()) collectedSet.add(id)
            }
        }

        val historyList = ArrayList<OmikujiHistoryRemote>()
        val historyArr = obj.optJSONArray("history")
        if (historyArr != null) {
            for (i in 0 until historyArr.length()) {
                val item = historyArr.optJSONObject(i) ?: continue
                val date = item.optString("date").trim()
                val id = item.optString("id").trim()
                if (date.isNotEmpty() && id.isNotEmpty()) {
                    historyList.add(OmikujiHistoryRemote(date = date, id = id))
                }
            }
        }

        return OmikujiRemoteState(
            todayDate = obj.optString("todayDate").trim(),
            todayEntryId = obj.optString("todayEntryId").trim(),
            todayIsTied = obj.optBoolean("todayIsTied", false),
            todayLuckyKanji = obj.optString("todayLuckyKanji").trim(),
            todayLuckyColorVi = obj.optString("todayLuckyColorVi").trim(),
            collectedIds = collectedSet,
            history = historyList,
            updatedAt = obj.optLong("updatedAt", 0L)
        )
    }

    suspend fun getOmikujiState(forceRefresh: Boolean = false): OmikujiRemoteState {
        ensureCacheUser()
        return omikujiMutex.withLock {
            val now = System.currentTimeMillis()
            val cached = cachedOmikujiState
            if (!forceRefresh && cached != null && now - omikujiAt < LIST_CACHE_TTL_MS) {
                return@withLock cached
            }
            val json = executeJson("GET", listOf("study", "omikuji"))
            val parsed = parseOmikujiStateJson(json)
            cachedOmikujiState = parsed
            omikujiAt = System.currentTimeMillis()
            parsed
        }
    }

    suspend fun saveOmikujiState(state: OmikujiRemoteState): OmikujiRemoteState {
        ensureCacheUser()
        val payload = JSONObject().apply {
            put("todayDate", state.todayDate)
            put("todayEntryId", state.todayEntryId)
            put("todayIsTied", state.todayIsTied)
            put("todayLuckyKanji", state.todayLuckyKanji)
            put("todayLuckyColorVi", state.todayLuckyColorVi)
            put("collectedIds", JSONArray().apply { state.collectedIds.forEach { put(it) } })
            put("history", JSONArray().apply {
                state.history.take(60).forEach { entry ->
                    put(JSONObject().apply {
                        put("date", entry.date)
                        put("id", entry.id)
                    })
                }
            })
        }
        val json = executeJson("PUT", listOf("study", "omikuji"), body = payload)
        val merged = parseOmikujiStateJson(json)
        omikujiMutex.withLock {
            cachedOmikujiState = merged
            omikujiAt = System.currentTimeMillis()
        }
        return merged
    }
}
