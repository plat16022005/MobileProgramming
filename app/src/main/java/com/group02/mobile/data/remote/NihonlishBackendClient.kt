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
    val weekDaysActive: List<Boolean> = emptyList(),
    val freezeUsed: Boolean = false,
    val remainingStreakFreezes: Int? = null
)

data class RecordActivityResult(
    val progress: UserProgress,
    val streakUpdated: Boolean = false,
    val previousStreak: Int = 0,
    val newStreak: Int = 0,
    val weekDaysActive: List<Boolean> = emptyList(),
    val freezeUsed: Boolean = false,
    val remainingStreakFreezes: Int? = null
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

data class OmikujiRackEntryRemote(
    val id: String,
    val uid: String,
    val displayName: String,
    val avatarUrl: String = "",
    val photoUrl: String = "",
    val date: String,
    val entryId: String,
    val fortune: String,
    val tiedAt: Long = 0L,
    val slipStyle: String = "",
    val avatarFrameId: String = ""
)

data class OmikujiRackRemoteResponse(
    val totalTied: Int = 0,
    val items: List<OmikujiRackEntryRemote> = emptyList()
)

data class ShopInventoryRemote(
    val gold: Int = 0,
    val ownedIds: Set<String> = emptySet(),
    val streakFreezes: Int = 0,
    val omikujiTickets: Int = 0,
    val equippedBannerId: String = "",
    val equippedFrameId: String = "",
    val equippedTitleId: String = "",
    val equippedSlipStyleId: String = "",
    val updatedAt: Long = 0L
)

data class BuyShopItemRemote(
    val itemId: String,
    val quantity: Int,
    val totalCost: Int,
    val inventory: ShopInventoryRemote
)

data class UseOmikujiTicketRemote(
    val remainingTickets: Int,
    val state: OmikujiRemoteState
)

data class DailyQuestItemRemote(
    val id: String,
    val titleVi: String,
    val descriptionVi: String,
    val target: Int,
    val current: Int,
    val points: Int,
    val actionType: String,
    val completed: Boolean
)

data class DailyQuestChestRemote(
    val id: String,
    val tier: String,
    val nameVi: String,
    val requiredPoints: Int,
    val goldReward: Int,
    val omikujiTicketReward: Int,
    val unlocked: Boolean,
    val claimed: Boolean
)

data class DailyQuestsRemote(
    val date: String,
    val totalPoints: Int,
    val maxPoints: Int,
    val gold: Int,
    val quests: List<DailyQuestItemRemote>,
    val chests: List<DailyQuestChestRemote>
)

data class ClaimQuestChestRemote(
    val chestId: String,
    val tier: String,
    val nameVi: String,
    val goldAwarded: Int,
    val omikujiTicketsAwarded: Int,
    val ticketConvertedToGold: Boolean,
    val newGold: Int,
    val newOmikujiTickets: Int,
    val daily: DailyQuestsRemote
)

data class SocialFriendRemote(
    val uid: String,
    val friendCode: String = "",
    val displayName: String = "Người học Nihonlish",
    val avatarUrl: String = "",
    val photoUrl: String = "",
    val studyLevel: String = "N5",
    val streak: Int = 0,
    val totalPoints: Int = 0,
    val equippedFrameId: String = "",
    val equippedTitleId: String = "",
    val sinceAt: Long = 0L
)

data class SocialRequestRemote(
    val uid: String,
    val friendCode: String = "",
    val displayName: String = "Người học Nihonlish",
    val avatarUrl: String = "",
    val photoUrl: String = "",
    val studyLevel: String = "N5",
    val equippedFrameId: String = "",
    val createdAt: Long = 0L
)

data class SocialPostcardRemote(
    val id: String,
    val fromUid: String,
    val fromDisplayName: String = "Người học Nihonlish",
    val fromAvatarUrl: String = "",
    val fromPhotoUrl: String = "",
    val fromFrameId: String = "",
    val templateId: String,
    val category: String = "cheer",
    val jp: String = "",
    val kana: String = "",
    val vi: String = "",
    val sentAt: Long = 0L,
    val read: Boolean = false
)

data class SocialOverviewRemote(
    val myFriendCode: String = "",
    val friends: List<SocialFriendRemote> = emptyList(),
    val incomingRequests: List<SocialRequestRemote> = emptyList(),
    val outgoingRequests: List<SocialRequestRemote> = emptyList(),
    val blockedUids: List<String> = emptyList(),
    val unreadInboxCount: Int = 0
)

data class SocialSearchItemRemote(
    val uid: String,
    val friendCode: String = "",
    val displayName: String = "Người học Nihonlish",
    val avatarUrl: String = "",
    val photoUrl: String = "",
    val studyLevel: String = "N5",
    val streak: Int = 0,
    val totalPoints: Int = 0,
    val equippedFrameId: String = "",
    val equippedTitleId: String = "",
    val relationship: String = "none"
)

data class ProfilePrivacyRemote(
    val showStudyStats: Boolean = true,
    val showAchievements: Boolean = true,
    val showGameRecords: Boolean = true,
    val showPersonalInfo: Boolean = false,
    val showGender: Boolean = true,
    val showBirthDate: Boolean = false,
    val showAddress: Boolean = false,
    val showPhone: Boolean = false,
    val showEmail: Boolean = false
)

data class PublicStudyStatsRemote(
    val learnedWordsCount: Int = 0,
    val learnedKanjiCount: Int = 0,
    val masteredKanjiCount: Int = 0,
    val completedLessonsCount: Int = 0,
    val completedUnitsCount: Int = 0,
    val totalReviews: Int = 0,
    val accuracyPercent: Int = 0
)

data class PublicGameStatRemote(
    val highScore: Int = 0,
    val gamesPlayed: Int = 0
)

data class PublicBadgeRemote(
    val id: String,
    val title: String,
    val hint: String = "",
    val category: String = "",
    val tier: String = "bronze",
    val unlockedAt: Long? = null
)

data class PublicPersonalInfoRemote(
    val gender: String = "",
    val birthDate: String = "",
    val address: String = "",
    val phoneNumber: String = "",
    val email: String = ""
) {
    fun hasAnyValue(): Boolean =
        gender.isNotBlank() || birthDate.isNotBlank() || address.isNotBlank() ||
            phoneNumber.isNotBlank() || email.isNotBlank()
}

data class PublicProfileRemote(
    val uid: String,
    val friendCode: String = "",
    val displayName: String = "Người học Nihonlish",
    val avatarUrl: String = "",
    val photoUrl: String = "",
    val studyLevel: String = "N5",
    val totalPoints: Int = 0,
    val streak: Int = 0,
    val equippedBannerId: String = "",
    val equippedFrameId: String = "",
    val equippedTitleId: String = "",
    val joinedAt: Long = 0L,
    val unlockedBadgesCount: Int = 0,
    val topBadgeIds: List<String> = emptyList(),
    val showStudyStats: Boolean = true,
    val studyStats: PublicStudyStatsRemote? = null,
    val showAchievements: Boolean = true,
    val unlockedBadges: List<PublicBadgeRemote> = emptyList(),
    val showGameRecords: Boolean = true,
    val gameStats: Map<String, PublicGameStatRemote>? = null,
    val personalInfo: PublicPersonalInfoRemote? = null,
    val relationship: String = "none",
    val canSendPostcard: Boolean = false
)

data class SocialInboxRemote(
    val unreadCount: Int = 0,
    val items: List<SocialPostcardRemote> = emptyList()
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

    private val omikujiRackMutex = Mutex()
    private var cachedOmikujiRack: OmikujiRackRemoteResponse? = null
    private var omikujiRackAt: Long = 0L

    private val shopInventoryMutex = Mutex()
    private var cachedShopInventory: ShopInventoryRemote? = null
    private var shopInventoryAt: Long = 0L

    private val dailyQuestsMutex = Mutex()
    private var cachedDailyQuests: DailyQuestsRemote? = null
    private var dailyQuestsAt: Long = 0L

    private val socialOverviewMutex = Mutex()
    private var cachedSocialOverview: SocialOverviewRemote? = null
    private var socialOverviewAt: Long = 0L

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
        cachedOmikujiRack = null
        omikujiRackAt = 0L
        cachedShopInventory = null
        shopInventoryAt = 0L
        cachedDailyQuests = null
        dailyQuestsAt = 0L
        cachedSocialOverview = null
        socialOverviewAt = 0L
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
            weekDaysActive = weekArr,
            freezeUsed = json.optBoolean("freezeUsed", false),
            remainingStreakFreezes = if (json.has("remainingStreakFreezes")) json.optInt("remainingStreakFreezes", 0) else null
        )
        if (response.freezeUsed) {
            shopInventoryAt = 0L
        }
        dailyQuestsAt = 0L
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
        val freezeUsed = json.optBoolean("freezeUsed", false)
        val remainingStreakFreezes = if (json.has("remainingStreakFreezes")) {
            json.optInt("remainingStreakFreezes", 0).coerceAtLeast(0)
        } else {
            null
        }
        if (freezeUsed) {
            shopInventoryAt = 0L
        }
        dailyQuestsAt = 0L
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
            weekDaysActive = weekDaysActive,
            freezeUsed = freezeUsed,
            remainingStreakFreezes = remainingStreakFreezes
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
        achievementsDirty = true
        omikujiMutex.withLock {
            cachedOmikujiState = merged
            omikujiAt = System.currentTimeMillis()
        }
        dailyQuestsAt = 0L
        return merged
    }

    private fun parseOmikujiRackJson(json: JSONObject): OmikujiRackRemoteResponse {
        val arr = json.optJSONArray("items")
        val items = ArrayList<OmikujiRackEntryRemote>()
        if (arr != null) {
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val id = obj.optString("id").trim()
                val uid = obj.optString("uid").trim()
                val date = obj.optString("date").trim()
                val entryId = obj.optString("entryId").trim()
                if (id.isEmpty() || uid.isEmpty() || entryId.isEmpty()) continue
                items.add(
                    OmikujiRackEntryRemote(
                        id = id,
                        uid = uid,
                        displayName = obj.optString("displayName").trim().ifEmpty { "Người học Nihonlish" },
                        avatarUrl = obj.optString("avatarUrl").trim(),
                        photoUrl = obj.optString("photoUrl").trim(),
                        date = date,
                        entryId = entryId,
                        fortune = obj.optString("fortune").trim().ifEmpty {
                            val lower = entryId.lowercase()
                            when {
                                lower.startsWith("daikichi_") -> "DAIKICHI"
                                lower.startsWith("chukichi_") -> "CHUKICHI"
                                lower.startsWith("shokichi_") -> "SHOKICHI"
                                lower.startsWith("suekichi_") -> "SUEKICHI"
                                lower.startsWith("kichi_") -> "KICHI"
                                lower.startsWith("daikyo_") -> "DAIKYO"
                                lower.startsWith("kyo_") -> "KYO"
                                else -> "KICHI"
                            }
                        },
                        tiedAt = obj.optLong("tiedAt", 0L),
                        slipStyle = obj.optString("slipStyle").trim(),
                        avatarFrameId = obj.optString("avatarFrameId").trim()
                    )
                )
            }
        }
        return OmikujiRackRemoteResponse(
            totalTied = json.optInt("totalTied", items.size),
            items = items
        )
    }

    suspend fun getOmikujiRack(forceRefresh: Boolean = false): OmikujiRackRemoteResponse {
        ensureCacheUser()
        return omikujiRackMutex.withLock {
            val now = System.currentTimeMillis()
            val cached = cachedOmikujiRack
            if (!forceRefresh && cached != null && now - omikujiRackAt < SHORT_CACHE_TTL_MS) {
                return@withLock cached
            }
            val json = executeJson("GET", listOf("study", "omikuji", "rack"))
            val parsed = parseOmikujiRackJson(json)
            cachedOmikujiRack = parsed
            omikujiRackAt = System.currentTimeMillis()
            parsed
        }
    }

    suspend fun tieOmikujiToRack(date: String, entryId: String): OmikujiRackRemoteResponse {
        ensureCacheUser()
        val payload = JSONObject().apply {
            put("date", date)
            put("entryId", entryId)
        }
        val json = executeJson("POST", listOf("study", "omikuji", "rack", "tie"), body = payload)
        val parsed = parseOmikujiRackJson(json)
        omikujiRackMutex.withLock {
            cachedOmikujiRack = parsed
            omikujiRackAt = System.currentTimeMillis()
        }
        omikujiMutex.withLock {
            omikujiAt = 0L
        }
        achievementsDirty = true
        return parsed
    }

    // ===============================================================
    // Shop (Omamori Utilities, UI Styles, Art Wallpapers)
    // ===============================================================

    private fun parseShopInventoryJson(json: JSONObject): ShopInventoryRemote {
        val ownedSet = LinkedHashSet<String>()
        val arr = json.optJSONArray("ownedIds")
        if (arr != null) {
            for (i in 0 until arr.length()) {
                val id = arr.optString(i).trim()
                if (id.isNotEmpty()) ownedSet.add(id)
            }
        }
        return ShopInventoryRemote(
            gold = json.optInt("gold", 0).coerceAtLeast(0),
            ownedIds = ownedSet,
            streakFreezes = json.optInt("streakFreezes", 0).coerceAtLeast(0),
            omikujiTickets = json.optInt("omikujiTickets", 0).coerceAtLeast(0),
            equippedBannerId = json.optString("equippedBannerId").trim(),
            equippedFrameId = json.optString("equippedFrameId").trim(),
            equippedTitleId = json.optString("equippedTitleId").trim(),
            equippedSlipStyleId = json.optString("equippedSlipStyleId").trim(),
            updatedAt = json.optLong("updatedAt", 0L)
        )
    }

    suspend fun equipShopItem(slot: String, itemId: String): Result<ShopInventoryRemote> = runCatching {
        ensureCacheUser()
        val payload = JSONObject().apply {
            put("slot", slot)
            put("itemId", itemId)
        }
        val json = executeJson("PUT", listOf("shop", "equip"), body = payload)
        val parsed = parseShopInventoryJson(json)
        shopInventoryMutex.withLock {
            cachedShopInventory = parsed
            shopInventoryAt = System.currentTimeMillis()
        }
        parsed
    }

    suspend fun getShopInventory(forceRefresh: Boolean = false): ShopInventoryRemote? {
        ensureCacheUser()
        return shopInventoryMutex.withLock {
            val now = System.currentTimeMillis()
            val cached = cachedShopInventory
            if (!forceRefresh && cached != null && now - shopInventoryAt < SHORT_CACHE_TTL_MS) {
                return@withLock cached
            }
            val parsed = runCatching {
                val json = executeJson("GET", listOf("shop", "inventory"))
                parseShopInventoryJson(json)
            }.getOrNull() ?: return@withLock cached
            cachedShopInventory = parsed
            shopInventoryAt = System.currentTimeMillis()
            parsed
        }
    }

    suspend fun buyShopItem(itemId: String, quantity: Int = 1): Result<BuyShopItemRemote> = runCatching {
        ensureCacheUser()
        val payload = JSONObject().apply {
            put("itemId", itemId)
            put("quantity", quantity)
        }
        val json = executeJson("POST", listOf("shop", "buy"), body = payload)
        val invJson = json.optJSONObject("inventory") ?: JSONObject()
        val parsedInv = parseShopInventoryJson(invJson)
        shopInventoryMutex.withLock {
            cachedShopInventory = parsedInv
            shopInventoryAt = System.currentTimeMillis()
        }
        profileOverviewMutex.withLock {
            profileOverviewAt = 0L
        }
        BuyShopItemRemote(
            itemId = json.optString("itemId", itemId),
            quantity = json.optInt("quantity", quantity),
            totalCost = json.optInt("totalCost", 0),
            inventory = parsedInv
        )
    }

    suspend fun useOmikujiTicket(
        date: String,
        entryId: String,
        luckyKanji: String,
        luckyColorVi: String
    ): Result<UseOmikujiTicketRemote> = runCatching {
        ensureCacheUser()
        val payload = JSONObject().apply {
            put("date", date)
            put("entryId", entryId)
            put("luckyKanji", luckyKanji)
            put("luckyColorVi", luckyColorVi)
        }
        val json = executeJson("POST", listOf("shop", "use-omikuji-ticket"), body = payload)
        val stateJson = json.optJSONObject("state") ?: JSONObject()
        val parsedState = parseOmikujiStateJson(stateJson)
        val remaining = json.optInt("remainingTickets", 0).coerceAtLeast(0)
        omikujiMutex.withLock {
            cachedOmikujiState = parsedState
            omikujiAt = System.currentTimeMillis()
        }
        shopInventoryMutex.withLock {
            cachedShopInventory = cachedShopInventory?.copy(omikujiTickets = remaining)
            shopInventoryAt = System.currentTimeMillis()
        }
        achievementsDirty = true
        dailyQuestsAt = 0L
        UseOmikujiTicketRemote(
            remainingTickets = remaining,
            state = parsedState
        )
    }

    // ===============================================================
    // Daily Quests & Milestone Chests
    // ===============================================================

    private fun parseDailyQuestsJson(json: JSONObject): DailyQuestsRemote {
        val questsArr = json.optJSONArray("quests")
        val quests = ArrayList<DailyQuestItemRemote>()
        if (questsArr != null) {
            for (i in 0 until questsArr.length()) {
                val obj = questsArr.optJSONObject(i) ?: continue
                quests.add(
                    DailyQuestItemRemote(
                        id = obj.optString("id").trim(),
                        titleVi = obj.optString("titleVi").trim(),
                        descriptionVi = obj.optString("descriptionVi").trim(),
                        target = obj.optInt("target", 1).coerceAtLeast(1),
                        current = obj.optInt("current", 0).coerceAtLeast(0),
                        points = obj.optInt("points", 0).coerceAtLeast(0),
                        actionType = obj.optString("actionType", "practice").trim(),
                        completed = obj.optBoolean("completed", false)
                    )
                )
            }
        }
        val chestsArr = json.optJSONArray("chests")
        val chests = ArrayList<DailyQuestChestRemote>()
        if (chestsArr != null) {
            for (i in 0 until chestsArr.length()) {
                val obj = chestsArr.optJSONObject(i) ?: continue
                chests.add(
                    DailyQuestChestRemote(
                        id = obj.optString("id").trim(),
                        tier = obj.optString("tier", "wood").trim(),
                        nameVi = obj.optString("nameVi").trim(),
                        requiredPoints = obj.optInt("requiredPoints", 30).coerceAtLeast(1),
                        goldReward = obj.optInt("goldReward", 0).coerceAtLeast(0),
                        omikujiTicketReward = obj.optInt("omikujiTicketReward", 0).coerceAtLeast(0),
                        unlocked = obj.optBoolean("unlocked", false),
                        claimed = obj.optBoolean("claimed", false)
                    )
                )
            }
        }
        return DailyQuestsRemote(
            date = json.optString("date", todayDateKey()).trim(),
            totalPoints = json.optInt("totalPoints", 0).coerceAtLeast(0),
            maxPoints = json.optInt("maxPoints", 100).coerceAtLeast(1),
            gold = json.optInt("gold", 0).coerceAtLeast(0),
            quests = quests,
            chests = chests
        )
    }

    suspend fun getDailyQuests(forceRefresh: Boolean = false): DailyQuestsRemote? {
        ensureCacheUser()
        val today = todayDateKey()
        return dailyQuestsMutex.withLock {
            val now = System.currentTimeMillis()
            val cached = cachedDailyQuests
            if (!forceRefresh && cached != null && cached.date == today && now - dailyQuestsAt < 30_000L) {
                return@withLock cached
            }
            val parsed = runCatching {
                val json = executeJson(
                    "GET",
                    listOf("quests", "daily"),
                    query = mapOf("dateKey" to today)
                )
                parseDailyQuestsJson(json)
            }.getOrNull() ?: return@withLock cached
            cachedDailyQuests = parsed
            dailyQuestsAt = System.currentTimeMillis()
            parsed
        }
    }

    suspend fun claimQuestChest(chestId: String): Result<ClaimQuestChestRemote> = runCatching {
        ensureCacheUser()
        val payload = JSONObject().apply {
            put("chestId", chestId)
            put("dateKey", todayDateKey())
        }
        val json = executeJson("POST", listOf("quests", "claim-chest"), body = payload)
        val dailyObj = json.optJSONObject("daily") ?: JSONObject()
        val parsedDaily = parseDailyQuestsJson(dailyObj)
        val newGold = json.optInt("newGold", parsedDaily.gold).coerceAtLeast(0)
        val newTickets = json.optInt("newOmikujiTickets", 0).coerceAtLeast(0)
        dailyQuestsMutex.withLock {
            cachedDailyQuests = parsedDaily
            dailyQuestsAt = System.currentTimeMillis()
        }
        shopInventoryMutex.withLock {
            cachedShopInventory = cachedShopInventory?.copy(
                gold = newGold,
                omikujiTickets = newTickets
            )
            shopInventoryAt = System.currentTimeMillis()
        }
        profileOverviewMutex.withLock {
            profileOverviewAt = 0L
        }
        ClaimQuestChestRemote(
            chestId = json.optString("chestId", chestId),
            tier = json.optString("tier", "wood"),
            nameVi = json.optString("nameVi", "Rương nhiệm vụ"),
            goldAwarded = json.optInt("goldAwarded", 0).coerceAtLeast(0),
            omikujiTicketsAwarded = json.optInt("omikujiTicketsAwarded", 0).coerceAtLeast(0),
            ticketConvertedToGold = json.optBoolean("ticketConvertedToGold", false),
            newGold = newGold,
            newOmikujiTickets = newTickets,
            daily = parsedDaily
        )
    }

    // ===============================================================
    // Social (Friends, Friend Code, Public Profiles, Postcards Inbox)
    // ===============================================================

    private fun parseSocialRequestJson(obj: JSONObject): SocialRequestRemote? {
        val uid = obj.optString("uid").trim()
        if (uid.isEmpty()) return null
        return SocialRequestRemote(
            uid = uid,
            friendCode = obj.optString("friendCode").trim(),
            displayName = obj.optString("displayName").trim().ifEmpty { "Người học Nihonlish" },
            avatarUrl = obj.optString("avatarUrl").trim(),
            photoUrl = obj.optString("photoUrl").trim(),
            studyLevel = obj.optString("studyLevel").trim().ifEmpty { "N5" },
            equippedFrameId = obj.optString("equippedFrameId").trim(),
            createdAt = obj.optLong("createdAt", 0L)
        )
    }

    private fun parseSocialOverviewJson(json: JSONObject): SocialOverviewRemote {
        val friendsArr = json.optJSONArray("friends")
        val friends = ArrayList<SocialFriendRemote>()
        if (friendsArr != null) {
            for (i in 0 until friendsArr.length()) {
                val obj = friendsArr.optJSONObject(i) ?: continue
                val uid = obj.optString("uid").trim()
                if (uid.isEmpty()) continue
                friends.add(
                    SocialFriendRemote(
                        uid = uid,
                        friendCode = obj.optString("friendCode").trim(),
                        displayName = obj.optString("displayName").trim().ifEmpty { "Người học Nihonlish" },
                        avatarUrl = obj.optString("avatarUrl").trim(),
                        photoUrl = obj.optString("photoUrl").trim(),
                        studyLevel = obj.optString("studyLevel").trim().ifEmpty { "N5" },
                        streak = obj.optInt("streak", 0).coerceAtLeast(0),
                        totalPoints = obj.optInt("totalPoints", 0).coerceAtLeast(0),
                        equippedFrameId = obj.optString("equippedFrameId").trim(),
                        equippedTitleId = obj.optString("equippedTitleId").trim(),
                        sinceAt = obj.optLong("sinceAt", 0L)
                    )
                )
            }
        }
        val incoming = ArrayList<SocialRequestRemote>()
        json.optJSONArray("incomingRequests")?.let { arr ->
            for (i in 0 until arr.length()) {
                arr.optJSONObject(i)?.let { parseSocialRequestJson(it) }?.let { incoming.add(it) }
            }
        }
        val outgoing = ArrayList<SocialRequestRemote>()
        json.optJSONArray("outgoingRequests")?.let { arr ->
            for (i in 0 until arr.length()) {
                arr.optJSONObject(i)?.let { parseSocialRequestJson(it) }?.let { outgoing.add(it) }
            }
        }
        val blocked = ArrayList<String>()
        json.optJSONArray("blockedUids")?.let { arr ->
            for (i in 0 until arr.length()) {
                val id = arr.optString(i).trim()
                if (id.isNotEmpty()) blocked.add(id)
            }
        }
        return SocialOverviewRemote(
            myFriendCode = json.optString("myFriendCode").trim(),
            friends = friends,
            incomingRequests = incoming,
            outgoingRequests = outgoing,
            blockedUids = blocked,
            unreadInboxCount = json.optInt("unreadInboxCount", 0).coerceAtLeast(0)
        )
    }

    private suspend fun updateSocialOverviewCache(overview: SocialOverviewRemote): SocialOverviewRemote {
        socialOverviewMutex.withLock {
            cachedSocialOverview = overview
            socialOverviewAt = System.currentTimeMillis()
        }
        return overview
    }

    suspend fun getSocialOverview(forceRefresh: Boolean = false): SocialOverviewRemote? {
        ensureCacheUser()
        return socialOverviewMutex.withLock {
            val now = System.currentTimeMillis()
            val cached = cachedSocialOverview
            if (!forceRefresh && cached != null && now - socialOverviewAt < 45_000L) {
                return@withLock cached
            }
            val parsed = runCatching {
                val json = executeJson("GET", listOf("social", "overview"))
                parseSocialOverviewJson(json)
            }.getOrNull() ?: return@withLock cached
            cachedSocialOverview = parsed
            socialOverviewAt = System.currentTimeMillis()
            parsed
        }
    }

    suspend fun searchSocialUsers(
        query: String,
        mode: String = "auto"
    ): Result<List<SocialSearchItemRemote>> = runCatching {
        ensureCacheUser()
        val json = executeJson(
            "GET",
            listOf("social", "search"),
            query = mapOf("q" to query.trim(), "mode" to mode)
        )
        val arr = json.optJSONArray("items")
        val items = ArrayList<SocialSearchItemRemote>()
        if (arr != null) {
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val uid = obj.optString("uid").trim()
                if (uid.isEmpty()) continue
                items.add(
                    SocialSearchItemRemote(
                        uid = uid,
                        friendCode = obj.optString("friendCode").trim(),
                        displayName = obj.optString("displayName").trim().ifEmpty { "Người học Nihonlish" },
                        avatarUrl = obj.optString("avatarUrl").trim(),
                        photoUrl = obj.optString("photoUrl").trim(),
                        studyLevel = obj.optString("studyLevel").trim().ifEmpty { "N5" },
                        streak = obj.optInt("streak", 0).coerceAtLeast(0),
                        totalPoints = obj.optInt("totalPoints", 0).coerceAtLeast(0),
                        equippedFrameId = obj.optString("equippedFrameId").trim(),
                        equippedTitleId = obj.optString("equippedTitleId").trim(),
                        relationship = obj.optString("relationship", "none").trim()
                    )
                )
            }
        }
        items
    }

    suspend fun getPublicProfile(targetUid: String): Result<PublicProfileRemote> = runCatching {
        ensureCacheUser()
        val json = executeJson("GET", listOf("social", "profile", targetUid))
        val topBadges = ArrayList<String>()
        json.optJSONArray("topBadgeIds")?.let { arr ->
            for (i in 0 until arr.length()) {
                val id = arr.optString(i).trim()
                if (id.isNotEmpty()) topBadges.add(id)
            }
        }
        val unlockedBadges = ArrayList<PublicBadgeRemote>()
        json.optJSONArray("unlockedBadges")?.let { arr ->
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val id = o.optString("id").trim()
                if (id.isEmpty()) continue
                val rawAt = if (o.isNull("unlockedAt")) null else o.optLong("unlockedAt", 0L).takeIf { it > 0L }
                unlockedBadges.add(
                    PublicBadgeRemote(
                        id = id,
                        title = o.optString("title").trim().ifEmpty { id },
                        hint = o.optString("hint").trim(),
                        category = o.optString("category").trim(),
                        tier = o.optString("tier", "bronze").trim(),
                        unlockedAt = rawAt
                    )
                )
            }
        }
        val studyStats = json.optJSONObject("studyStats")?.let { s ->
            PublicStudyStatsRemote(
                learnedWordsCount = s.optInt("learnedWordsCount", 0).coerceAtLeast(0),
                learnedKanjiCount = s.optInt("learnedKanjiCount", 0).coerceAtLeast(0),
                masteredKanjiCount = s.optInt("masteredKanjiCount", 0).coerceAtLeast(0),
                completedLessonsCount = s.optInt("completedLessonsCount", 0).coerceAtLeast(0),
                completedUnitsCount = s.optInt("completedUnitsCount", 0).coerceAtLeast(0),
                totalReviews = s.optInt("totalReviews", 0).coerceAtLeast(0),
                accuracyPercent = s.optInt("accuracyPercent", 0).coerceIn(0, 100)
            )
        }
        val gameStats = json.optJSONObject("gameStats")?.let { g ->
            val map = LinkedHashMap<String, PublicGameStatRemote>()
            val keys = g.keys()
            while (keys.hasNext()) {
                val k = keys.next()
                val item = g.optJSONObject(k) ?: continue
                map[k] = PublicGameStatRemote(
                    highScore = item.optInt("highScore", 0).coerceAtLeast(0),
                    gamesPlayed = item.optInt("gamesPlayed", 0).coerceAtLeast(0)
                )
            }
            map
        }
        val personalInfo = json.optJSONObject("personalInfo")?.let { p ->
            PublicPersonalInfoRemote(
                gender = p.optString("gender").trim(),
                birthDate = p.optString("birthDate").trim(),
                address = p.optString("address").trim(),
                phoneNumber = p.optString("phoneNumber").trim(),
                email = p.optString("email").trim()
            ).takeIf { it.hasAnyValue() }
        }
        PublicProfileRemote(
            uid = json.optString("uid", targetUid).trim(),
            friendCode = json.optString("friendCode").trim(),
            displayName = json.optString("displayName").trim().ifEmpty { "Người học Nihonlish" },
            avatarUrl = json.optString("avatarUrl").trim(),
            photoUrl = json.optString("photoUrl").trim(),
            studyLevel = json.optString("studyLevel").trim().ifEmpty { "N5" },
            totalPoints = json.optInt("totalPoints", 0).coerceAtLeast(0),
            streak = json.optInt("streak", 0).coerceAtLeast(0),
            equippedBannerId = json.optString("equippedBannerId").trim(),
            equippedFrameId = json.optString("equippedFrameId").trim(),
            equippedTitleId = json.optString("equippedTitleId").trim(),
            joinedAt = json.optLong("joinedAt", 0L),
            unlockedBadgesCount = json.optInt("unlockedBadgesCount", 0).coerceAtLeast(0),
            topBadgeIds = topBadges,
            showStudyStats = json.optBoolean("showStudyStats", true),
            studyStats = studyStats,
            showAchievements = json.optBoolean("showAchievements", true),
            unlockedBadges = unlockedBadges,
            showGameRecords = json.optBoolean("showGameRecords", true),
            gameStats = gameStats,
            personalInfo = personalInfo,
            relationship = json.optString("relationship", "none").trim(),
            canSendPostcard = json.optBoolean("canSendPostcard", false)
        )
    }

    private fun parsePrivacyJson(json: JSONObject): ProfilePrivacyRemote = ProfilePrivacyRemote(
        showStudyStats = json.optBoolean("showStudyStats", true),
        showAchievements = json.optBoolean("showAchievements", true),
        showGameRecords = json.optBoolean("showGameRecords", true),
        showPersonalInfo = json.optBoolean("showPersonalInfo", false),
        showGender = json.optBoolean("showGender", true),
        showBirthDate = json.optBoolean("showBirthDate", false),
        showAddress = json.optBoolean("showAddress", false),
        showPhone = json.optBoolean("showPhone", false),
        showEmail = json.optBoolean("showEmail", false)
    )

    suspend fun getSocialPrivacy(): Result<ProfilePrivacyRemote> = runCatching {
        ensureCacheUser()
        val json = executeJson("GET", listOf("social", "privacy"))
        parsePrivacyJson(json)
    }

    suspend fun updateSocialPrivacy(privacy: ProfilePrivacyRemote): Result<ProfilePrivacyRemote> = runCatching {
        ensureCacheUser()
        val body = JSONObject().apply {
            put("showStudyStats", privacy.showStudyStats)
            put("showAchievements", privacy.showAchievements)
            put("showGameRecords", privacy.showGameRecords)
            put("showPersonalInfo", privacy.showPersonalInfo)
            put("showGender", privacy.showGender)
            put("showBirthDate", privacy.showBirthDate)
            put("showAddress", privacy.showAddress)
            put("showPhone", privacy.showPhone)
            put("showEmail", privacy.showEmail)
        }
        val json = executeJson("PUT", listOf("social", "privacy"), body = body)
        parsePrivacyJson(json)
    }

    suspend fun sendFriendRequest(targetUid: String): Result<SocialOverviewRemote> = runCatching {
        ensureCacheUser()
        val body = JSONObject().apply { put("targetUid", targetUid) }
        val json = executeJson("POST", listOf("social", "friends", "request"), body = body)
        updateSocialOverviewCache(parseSocialOverviewJson(json))
    }

    suspend fun respondFriendRequest(requesterUid: String, accept: Boolean): Result<SocialOverviewRemote> = runCatching {
        ensureCacheUser()
        val body = JSONObject().apply {
            put("requesterUid", requesterUid)
            put("accept", accept)
        }
        val json = executeJson("POST", listOf("social", "friends", "respond"), body = body)
        updateSocialOverviewCache(parseSocialOverviewJson(json))
    }

    suspend fun cancelFriendRequest(targetUid: String): Result<SocialOverviewRemote> = runCatching {
        ensureCacheUser()
        val json = executeJson("DELETE", listOf("social", "friends", "request", targetUid))
        updateSocialOverviewCache(parseSocialOverviewJson(json))
    }

    suspend fun removeFriend(friendUid: String): Result<SocialOverviewRemote> = runCatching {
        ensureCacheUser()
        val json = executeJson("DELETE", listOf("social", "friends", friendUid))
        updateSocialOverviewCache(parseSocialOverviewJson(json))
    }

    suspend fun blockSocialUser(targetUid: String): Result<SocialOverviewRemote> = runCatching {
        ensureCacheUser()
        val body = JSONObject().apply { put("targetUid", targetUid) }
        val json = executeJson("POST", listOf("social", "block"), body = body)
        updateSocialOverviewCache(parseSocialOverviewJson(json))
    }

    suspend fun unblockSocialUser(targetUid: String): Result<SocialOverviewRemote> = runCatching {
        ensureCacheUser()
        val json = executeJson("DELETE", listOf("social", "block", targetUid))
        updateSocialOverviewCache(parseSocialOverviewJson(json))
    }

    private fun parseSocialInboxJson(json: JSONObject): SocialInboxRemote {
        val arr = json.optJSONArray("items")
        val items = ArrayList<SocialPostcardRemote>()
        if (arr != null) {
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val id = obj.optString("id").trim()
                val fromUid = obj.optString("fromUid").trim()
                if (id.isEmpty() || fromUid.isEmpty()) continue
                items.add(
                    SocialPostcardRemote(
                        id = id,
                        fromUid = fromUid,
                        fromDisplayName = obj.optString("fromDisplayName").trim().ifEmpty { "Người học Nihonlish" },
                        fromAvatarUrl = obj.optString("fromAvatarUrl").trim(),
                        fromPhotoUrl = obj.optString("fromPhotoUrl").trim(),
                        fromFrameId = obj.optString("fromFrameId").trim(),
                        templateId = obj.optString("templateId").trim(),
                        category = obj.optString("category", "cheer").trim(),
                        jp = obj.optString("jp").trim(),
                        kana = obj.optString("kana").trim(),
                        vi = obj.optString("vi").trim(),
                        sentAt = obj.optLong("sentAt", 0L),
                        read = obj.optBoolean("read", false)
                    )
                )
            }
        }
        return SocialInboxRemote(
            unreadCount = json.optInt("unreadCount", 0).coerceAtLeast(0),
            items = items
        )
    }

    suspend fun getSocialInbox(): Result<SocialInboxRemote> = runCatching {
        ensureCacheUser()
        val json = executeJson("GET", listOf("social", "inbox"))
        parseSocialInboxJson(json)
    }

    suspend fun markSocialInboxRead(): Result<Unit> = runCatching {
        ensureCacheUser()
        executeJson("POST", listOf("social", "inbox", "read"), body = JSONObject())
        socialOverviewMutex.withLock {
            cachedSocialOverview = cachedSocialOverview?.copy(unreadInboxCount = 0)
        }
    }

    suspend fun sendSocialPostcard(targetUid: String, templateId: String): Result<Unit> = runCatching {
        ensureCacheUser()
        val body = JSONObject().apply {
            put("targetUid", targetUid)
            put("templateId", templateId)
        }
        executeJson("POST", listOf("social", "postcard"), body = body)
    }
}
