package com.group02.mobile.data.repository

import android.content.Context
import com.google.firebase.auth.FirebaseAuth
import com.group02.mobile.data.model.omikuji.OmikujiDailyRecord
import com.group02.mobile.data.model.omikuji.OmikujiFortune
import com.group02.mobile.data.model.omikuji.OmikujiProverb
import com.group02.mobile.data.remote.NihonlishBackendClient
import com.group02.mobile.data.remote.OmikujiHistoryRemote
import com.group02.mobile.data.remote.OmikujiRackRemoteResponse
import com.group02.mobile.data.remote.OmikujiRemoteState
import com.group02.mobile.ui.theme.NihonlishShopState
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.random.Random

object OmikujiRepository {
    private const val PREFS_NAME = "nihonlish_omikuji_prefs"
    private const val ASSET_FILE = "omikuji_proverbs.json"
    private const val LUCKY_POOL_ASSET_FILE = "omikuji_lucky_pool.json"
    private const val DEFAULT_LUCKY_KANJI = "福"
    private const val DEFAULT_LUCKY_COLOR = "Đỏ son & Vàng kim"
    private const val MAX_HISTORY = 60

    @Volatile
    private var cachedEntries: List<OmikujiProverb>? = null

    @Volatile
    private var cachedLuckyPool: Pair<List<String>, List<String>>? = null

    private fun userKeyPrefix(): String {
        val uid = runCatching { FirebaseAuth.getInstance().currentUser?.uid }.getOrNull()
            ?.takeIf { it.isNotBlank() } ?: "guest"
        return "u_${uid}_"
    }

    private fun todayDateKey(): String =
        SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

    fun getAllEntries(context: Context): List<OmikujiProverb> {
        cachedEntries?.let { return it }
        val parsed = runCatching {
            val raw = context.applicationContext.assets.open(ASSET_FILE)
                .bufferedReader(Charsets.UTF_8)
                .use { it.readText() }
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val id = o.optString("id").trim()
                    val jp = o.optString("jp").trim()
                    if (id.isEmpty() || jp.isEmpty()) continue
                    add(
                        OmikujiProverb(
                            id = id,
                            fortune = OmikujiFortune.fromKey(o.optString("fortune")),
                            category = o.optString("category", "ことわざ"),
                            jp = jp,
                            kana = o.optString("kana"),
                            romaji = o.optString("romaji"),
                            vi = o.optString("vi"),
                            viMeaning = o.optString("viMeaning"),
                            en = o.optString("en"),
                            enMeaning = o.optString("enMeaning"),
                            author = o.optString("author"),
                            studyAdvice = o.optString("studyAdvice"),
                            workAdvice = o.optString("workAdvice"),
                            moodAdvice = o.optString("moodAdvice")
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
        if (parsed.isNotEmpty()) {
            cachedEntries = parsed
        }
        return parsed
    }

    fun getLuckyPool(context: Context): Pair<List<String>, List<String>> {
        cachedLuckyPool?.let { return it }
        val parsed = runCatching {
            val raw = context.applicationContext.assets.open(LUCKY_POOL_ASSET_FILE)
                .bufferedReader(Charsets.UTF_8)
                .use { it.readText() }
            val obj = JSONObject(raw)
            val kanjiArr = obj.optJSONArray("luckyKanji")
            val colorArr = obj.optJSONArray("luckyColorsVi")
            val kanjiList = buildList {
                if (kanjiArr != null) {
                    for (i in 0 until kanjiArr.length()) {
                        val value = kanjiArr.optString(i).trim()
                        if (value.isNotEmpty()) add(value)
                    }
                }
            }.distinct()
            val colorList = buildList {
                if (colorArr != null) {
                    for (i in 0 until colorArr.length()) {
                        val value = colorArr.optString(i).trim()
                        if (value.isNotEmpty()) add(value)
                    }
                }
            }.distinct()
            kanjiList to colorList
        }.getOrDefault(emptyList<String>() to emptyList())

        if (parsed.first.isNotEmpty() && parsed.second.isNotEmpty()) {
            cachedLuckyPool = parsed
            return parsed
        }
        return listOf(DEFAULT_LUCKY_KANJI) to listOf(DEFAULT_LUCKY_COLOR)
    }

    fun getTodayRecord(context: Context): OmikujiDailyRecord? {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val p = userKeyPrefix()
        val savedDate = prefs.getString("${p}date", null) ?: return null
        val today = todayDateKey()
        if (savedDate != today) return null
        val entryId = prefs.getString("${p}entry_id", null) ?: return null
        val entry = getAllEntries(context).firstOrNull { it.id == entryId } ?: return null
        val isTied = prefs.getBoolean("${p}tied", false)
        val luckyKanji = prefs.getString("${p}lucky_kanji", null)?.takeIf { it.isNotBlank() } ?: DEFAULT_LUCKY_KANJI
        val luckyColor = prefs.getString("${p}lucky_color", null)?.takeIf { it.isNotBlank() } ?: DEFAULT_LUCKY_COLOR
        return OmikujiDailyRecord(
            dateKey = savedDate,
            entry = entry,
            isTied = isTied,
            luckyKanji = luckyKanji,
            luckyColorVi = luckyColor
        )
    }

    fun drawToday(context: Context): OmikujiDailyRecord {
        getTodayRecord(context)?.let { return it }

        val all = getAllEntries(context)
        require(all.isNotEmpty()) { "Dữ liệu Omikuji trống" }

        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val p = userKeyPrefix()
        val collected = getCollectedIds(context)
        val rolledFortune = rollWeightedFortune()
        val tierPool = all.filter { it.fortune == rolledFortune }.ifEmpty { all }
        val uncollectedInTier = tierPool.filter { it.id !in collected }
        val picked = (if (uncollectedInTier.isNotEmpty()) uncollectedInTier else tierPool).random()

        val today = todayDateKey()
        val newCollected = collected.toMutableSet().apply { add(picked.id) }
        val historyArr = runCatching {
            JSONArray(prefs.getString("${p}history_json", "[]") ?: "[]")
        }.getOrDefault(JSONArray())
        val updatedHistory = JSONArray().apply {
            put(JSONObject().apply {
                put("date", today)
                put("id", picked.id)
            })
            val limit = minOf(historyArr.length(), MAX_HISTORY - 1)
            for (i in 0 until limit) {
                val obj = historyArr.optJSONObject(i) ?: continue
                if (obj.optString("date") != today) {
                    put(obj)
                }
            }
        }

        val (kanjiPool, colorPool) = getLuckyPool(context)
        val randomKanji = kanjiPool.random()
        val randomColor = colorPool.random()

        prefs.edit()
            .putString("${p}date", today)
            .putString("${p}entry_id", picked.id)
            .putBoolean("${p}tied", false)
            .putString("${p}lucky_kanji", randomKanji)
            .putString("${p}lucky_color", randomColor)
            .putStringSet("${p}collected_ids", newCollected)
            .putString("${p}history_json", updatedHistory.toString())
            .apply()

        return OmikujiDailyRecord(
            dateKey = today,
            entry = picked,
            isTied = false,
            luckyKanji = randomKanji,
            luckyColorVi = randomColor
        )
    }

    fun markTodayTied(context: Context): OmikujiDailyRecord? {
        val current = getTodayRecord(context) ?: return null
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val p = userKeyPrefix()
        prefs.edit().putBoolean("${p}tied", true).apply()
        return current.copy(isTied = true)
    }

    fun getCollectedIds(context: Context): Set<String> {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val p = userKeyPrefix()
        return prefs.getStringSet("${p}collected_ids", emptySet()).orEmpty().toSet()
    }

    fun getHistory(context: Context): List<Pair<String, OmikujiProverb>> {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val p = userKeyPrefix()
        val raw = prefs.getString("${p}history_json", "[]") ?: "[]"
        val byId = getAllEntries(context).associateBy { it.id }
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val date = o.optString("date")
                    val id = o.optString("id")
                    val entry = byId[id] ?: continue
                    add(date to entry)
                }
            }
        }.getOrDefault(emptyList())
    }

    private fun rollWeightedFortune(): OmikujiFortune {
        val total = OmikujiFortune.entries.sumOf { it.weight }
        var roll = Random.nextInt(total)
        for (f in OmikujiFortune.entries) {
            roll -= f.weight
            if (roll < 0) return f
        }
        return OmikujiFortune.CHUKICHI
    }

    private fun readLocalState(context: Context): OmikujiRemoteState {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val p = userKeyPrefix()
        val savedDate = prefs.getString("${p}date", "").orEmpty().trim()
        val entryId = prefs.getString("${p}entry_id", "").orEmpty().trim()
        val isTied = prefs.getBoolean("${p}tied", false)
        val luckyKanji = prefs.getString("${p}lucky_kanji", "").orEmpty().trim()
        val luckyColor = prefs.getString("${p}lucky_color", "").orEmpty().trim()
        val collected = prefs.getStringSet("${p}collected_ids", emptySet()).orEmpty()
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .toSet()
        val rawHistory = prefs.getString("${p}history_json", "[]") ?: "[]"
        val historyList = runCatching {
            val arr = JSONArray(rawHistory)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val date = o.optString("date").trim()
                    val id = o.optString("id").trim()
                    if (date.isNotEmpty() && id.isNotEmpty()) {
                        add(OmikujiHistoryRemote(date = date, id = id))
                    }
                }
            }
        }.getOrDefault(emptyList())

        return OmikujiRemoteState(
            todayDate = savedDate,
            todayEntryId = entryId,
            todayIsTied = isTied,
            todayLuckyKanji = luckyKanji,
            todayLuckyColorVi = luckyColor,
            collectedIds = collected,
            history = historyList
        )
    }

    private fun writeLocalState(context: Context, state: OmikujiRemoteState) {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val p = userKeyPrefix()
        val historyArr = JSONArray().apply {
            state.history.take(MAX_HISTORY).forEach { entry ->
                put(JSONObject().apply {
                    put("date", entry.date)
                    put("id", entry.id)
                })
            }
        }
        prefs.edit()
            .putString("${p}date", state.todayDate)
            .putString("${p}entry_id", state.todayEntryId)
            .putBoolean("${p}tied", state.todayIsTied)
            .putString("${p}lucky_kanji", state.todayLuckyKanji)
            .putString("${p}lucky_color", state.todayLuckyColorVi)
            .putStringSet("${p}collected_ids", state.collectedIds.toSet())
            .putString("${p}history_json", historyArr.toString())
            .apply()
    }

    suspend fun syncFromCloud(
        context: Context,
        forceRefresh: Boolean = false
    ): OmikujiDailyRecord? {
        if (runCatching { FirebaseAuth.getInstance().currentUser }.getOrNull() == null) {
            return getTodayRecord(context)
        }
        val local = readLocalState(context)
        val remote = runCatching {
            NihonlishBackendClient.getOmikujiState(forceRefresh)
        }.getOrNull() ?: return getTodayRecord(context)

        var mergedDate = remote.todayDate
        var mergedEntryId = remote.todayEntryId
        var mergedIsTied = remote.todayIsTied
        var mergedLuckyKanji = remote.todayLuckyKanji
        var mergedLuckyColor = remote.todayLuckyColorVi

        if (local.todayDate.isNotEmpty() && local.todayEntryId.isNotEmpty()) {
            when {
                remote.todayDate.isEmpty() || local.todayDate > remote.todayDate -> {
                    mergedDate = local.todayDate
                    mergedEntryId = local.todayEntryId
                    mergedIsTied = local.todayIsTied
                    mergedLuckyKanji = local.todayLuckyKanji
                    mergedLuckyColor = local.todayLuckyColorVi
                }
                local.todayDate == remote.todayDate -> {
                    if (mergedEntryId.isEmpty()) mergedEntryId = local.todayEntryId
                    if (mergedLuckyKanji.isEmpty()) mergedLuckyKanji = local.todayLuckyKanji
                    if (mergedLuckyColor.isEmpty()) mergedLuckyColor = local.todayLuckyColorVi
                    mergedIsTied = local.todayIsTied || remote.todayIsTied
                }
            }
        }

        val historyMap = LinkedHashMap<String, String>()
        remote.history.forEach { if (!historyMap.containsKey(it.date)) historyMap[it.date] = it.id }
        local.history.forEach { if (!historyMap.containsKey(it.date)) historyMap[it.date] = it.id }
        if (mergedDate.isNotEmpty() && mergedEntryId.isNotEmpty()) {
            historyMap[mergedDate] = mergedEntryId
        }
        val mergedHistory = historyMap.entries
            .sortedByDescending { it.key }
            .take(MAX_HISTORY)
            .map { OmikujiHistoryRemote(date = it.key, id = it.value) }

        val mergedCollected = LinkedHashSet<String>().apply {
            addAll(remote.collectedIds)
            addAll(local.collectedIds)
            if (mergedEntryId.isNotEmpty()) add(mergedEntryId)
            mergedHistory.forEach { add(it.id) }
        }

        val merged = OmikujiRemoteState(
            todayDate = mergedDate,
            todayEntryId = mergedEntryId,
            todayIsTied = mergedIsTied,
            todayLuckyKanji = mergedLuckyKanji,
            todayLuckyColorVi = mergedLuckyColor,
            collectedIds = mergedCollected,
            history = mergedHistory,
            updatedAt = remote.updatedAt
        )
        writeLocalState(context, merged)

        val remoteHistoryDates = remote.history.map { it.date }.toSet()
        val localHasUnsynced =
            local.collectedIds.any { it !in remote.collectedIds } ||
            (local.todayDate.isNotEmpty() && local.todayEntryId.isNotEmpty() &&
                (remote.todayDate.isEmpty() || local.todayDate > remote.todayDate)) ||
            (local.todayDate.isNotEmpty() && local.todayDate == remote.todayDate &&
                local.todayIsTied && !remote.todayIsTied) ||
            local.history.any { it.date !in remoteHistoryDates }

        if (localHasUnsynced) {
            runCatching { NihonlishBackendClient.saveOmikujiState(merged) }
                .getOrNull()
                ?.let { writeLocalState(context, it) }
        }

        return getTodayRecord(context)
    }

    suspend fun pushToCloud(context: Context) {
        if (runCatching { FirebaseAuth.getInstance().currentUser }.getOrNull() == null) {
            return
        }
        val local = readLocalState(context)
        runCatching { NihonlishBackendClient.saveOmikujiState(local) }
            .getOrNull()
            ?.let { writeLocalState(context, it) }
    }

    suspend fun getCommunityRack(forceRefresh: Boolean = false): OmikujiRackRemoteResponse {
        if (runCatching { FirebaseAuth.getInstance().currentUser }.getOrNull() == null) {
            return OmikujiRackRemoteResponse()
        }
        return runCatching {
            NihonlishBackendClient.getOmikujiRack(forceRefresh)
        }.getOrDefault(OmikujiRackRemoteResponse())
    }

    suspend fun tieToCommunityRack(
        context: Context,
        record: OmikujiDailyRecord
    ): Result<OmikujiRackRemoteResponse> {
        markTodayTied(context)
        if (runCatching { FirebaseAuth.getInstance().currentUser }.getOrNull() == null) {
            return Result.failure(IllegalStateException("Bạn cần đăng nhập để gửi quẻ lên giá gỗ."))
        }
        return runCatching {
            NihonlishBackendClient.tieOmikujiToRack(record.dateKey, record.entry.id)
        }
    }

    suspend fun redrawTodayWithTicket(context: Context): Result<OmikujiDailyRecord> {
        val all = getAllEntries(context)
        if (all.isEmpty()) {
            return Result.failure(IllegalStateException("Dữ liệu Omikuji trống."))
        }
        val currentId = getTodayRecord(context)?.entry?.id
        val collected = getCollectedIds(context)
        val rolledFortune = rollWeightedFortune()
        val tierPool = all.filter { it.fortune == rolledFortune }.ifEmpty { all }
        val nonRepeatPool = tierPool.filter { it.id != currentId }.ifEmpty { tierPool }
        val uncollectedInTier = nonRepeatPool.filter { it.id !in collected }
        val picked = (if (uncollectedInTier.isNotEmpty()) uncollectedInTier else nonRepeatPool).random()

        val (kanjiPool, colorPool) = getLuckyPool(context)
        val randomKanji = kanjiPool.random()
        val randomColor = colorPool.random()
        val today = todayDateKey()

        val apiResult = NihonlishBackendClient.useOmikujiTicket(
            date = today,
            entryId = picked.id,
            luckyKanji = randomKanji,
            luckyColorVi = randomColor
        )
        return apiResult.map { res ->
            writeLocalState(context, res.state)
            NihonlishShopState.updateOmikujiTickets(context, res.remainingTickets)
            OmikujiDailyRecord(
                dateKey = today,
                entry = picked,
                isTied = false,
                luckyKanji = randomKanji,
                luckyColorVi = randomColor
            )
        }
    }
}
