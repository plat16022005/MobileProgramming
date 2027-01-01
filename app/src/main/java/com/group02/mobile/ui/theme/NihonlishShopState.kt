package com.group02.mobile.ui.theme

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.google.firebase.auth.FirebaseAuth

/**
 * Reactive global Shop inventory state (gold, owned cosmetics, consumables).
 * Persisted locally per Firebase UID so account switches never leak unlocks across users.
 */
object NihonlishShopState {
    const val ITEM_STREAK_FREEZE = "streak_freeze"
    const val ITEM_OMIKUJI_TICKET = "omikuji_ticket"
    const val PRICE_STREAK_FREEZE = 2000
    const val PRICE_OMIKUJI_TICKET = 500
    const val MAX_STREAK_FREEZES = 3
    const val MAX_OMIKUJI_TICKETS = 5

    private const val PREFS_NAME = "nihonlish_shop_prefs"

    var gold by mutableIntStateOf(0)
        private set

    var ownedIds by mutableStateOf<Set<String>>(emptySet())
        private set

    var streakFreezes by mutableIntStateOf(0)
        private set

    var omikujiTickets by mutableIntStateOf(0)
        private set

    var equippedBannerId by mutableStateOf("")
        private set

    var equippedFrameId by mutableStateOf("")
        private set

    var equippedTitleId by mutableStateOf("")
        private set

    var equippedSlipStyleId by mutableStateOf("")
        private set

    var isSynced by mutableStateOf(false)
        private set

    private var loadedUid: String? = null

    private fun currentUid(): String =
        runCatching { FirebaseAuth.getInstance().currentUser?.uid }
            .getOrNull()
            ?.takeIf { it.isNotBlank() }
            ?: "guest"

    private fun prefix(uid: String): String = "u_${uid}_"

    fun isItemOwned(itemId: String): Boolean = itemId in ownedIds

    fun isStyleUnlocked(style: NihonlishUiStyle): Boolean =
        style.isFree || (style.shopItemId != null && style.shopItemId in ownedIds)

    fun isWallpaperUnlocked(wallpaper: NihonlishWallpaper): Boolean =
        wallpaper.isFree || (wallpaper.shopItemId != null && wallpaper.shopItemId in ownedIds)

    fun loadLocal(context: Context) {
        val uid = currentUid()
        if (loadedUid == uid && isSynced) return
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val p = prefix(uid)
        gold = prefs.getInt("${p}gold", 0).coerceAtLeast(0)
        ownedIds = prefs.getStringSet("${p}owned_ids", emptySet()).orEmpty().toSet()
        streakFreezes = prefs.getInt("${p}streak_freezes", 0).coerceIn(0, MAX_STREAK_FREEZES)
        omikujiTickets = prefs.getInt("${p}omikuji_tickets", 0).coerceIn(0, MAX_OMIKUJI_TICKETS)
        equippedBannerId = prefs.getString("${p}eq_banner", "").orEmpty()
        equippedFrameId = prefs.getString("${p}eq_frame", "").orEmpty()
        equippedTitleId = prefs.getString("${p}eq_title", "").orEmpty()
        equippedSlipStyleId = prefs.getString("${p}eq_slip", "").orEmpty()
        loadedUid = uid
        enforceUnlockedSelections(context)
    }

    fun applyRemote(
        context: Context,
        gold: Int,
        ownedIds: Set<String>,
        streakFreezes: Int,
        omikujiTickets: Int,
        equippedBannerId: String = this.equippedBannerId,
        equippedFrameId: String = this.equippedFrameId,
        equippedTitleId: String = this.equippedTitleId,
        equippedSlipStyleId: String = this.equippedSlipStyleId
    ) {
        val uid = currentUid()
        val cleanOwned = ownedIds.map { it.trim() }.filter { it.isNotEmpty() }.toSet()
        val cleanGold = gold.coerceAtLeast(0)
        val cleanFreezes = streakFreezes.coerceIn(0, MAX_STREAK_FREEZES)
        val cleanTickets = omikujiTickets.coerceIn(0, MAX_OMIKUJI_TICKETS)
        val cleanBanner = equippedBannerId.takeIf { it in cleanOwned }.orEmpty()
        val cleanFrame = equippedFrameId.takeIf { it in cleanOwned }.orEmpty()
        val cleanTitle = equippedTitleId.takeIf { it in cleanOwned }.orEmpty()
        val cleanSlip = equippedSlipStyleId.takeIf { it in cleanOwned }.orEmpty()

        this.gold = cleanGold
        this.ownedIds = cleanOwned
        this.streakFreezes = cleanFreezes
        this.omikujiTickets = cleanTickets
        this.equippedBannerId = cleanBanner
        this.equippedFrameId = cleanFrame
        this.equippedTitleId = cleanTitle
        this.equippedSlipStyleId = cleanSlip
        this.isSynced = true
        this.loadedUid = uid

        val p = prefix(uid)
        context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putInt("${p}gold", cleanGold)
            .putStringSet("${p}owned_ids", cleanOwned)
            .putInt("${p}streak_freezes", cleanFreezes)
            .putInt("${p}omikuji_tickets", cleanTickets)
            .putString("${p}eq_banner", cleanBanner)
            .putString("${p}eq_frame", cleanFrame)
            .putString("${p}eq_title", cleanTitle)
            .putString("${p}eq_slip", cleanSlip)
            .apply()

        enforceUnlockedSelections(context)
    }

    fun updateOmikujiTickets(context: Context, remaining: Int) {
        val uid = currentUid()
        val clean = remaining.coerceIn(0, MAX_OMIKUJI_TICKETS)
        omikujiTickets = clean
        val p = prefix(uid)
        context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putInt("${p}omikuji_tickets", clean)
            .apply()
    }

    fun updateStreakFreezes(context: Context, remaining: Int) {
        val uid = currentUid()
        val clean = remaining.coerceIn(0, MAX_STREAK_FREEZES)
        streakFreezes = clean
        val p = prefix(uid)
        context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putInt("${p}streak_freezes", clean)
            .apply()
    }

    fun updateGold(context: Context, newGold: Int) {
        val uid = currentUid()
        val clean = newGold.coerceAtLeast(0)
        gold = clean
        val p = prefix(uid)
        context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putInt("${p}gold", clean)
            .apply()
    }

    fun enforceUnlockedSelections(context: Context) {
        if (!isStyleUnlocked(NihonlishThemeState.uiStyle)) {
            NihonlishThemeState.setUiStyle(context, NihonlishUiStyle.CLASSIC)
        }
        if (!isWallpaperUnlocked(NihonlishThemeState.wallpaper)) {
            NihonlishThemeState.setWallpaper(context, NihonlishWallpaper.NONE)
        }
    }

    fun clearSession(context: Context? = null) {
        gold = 0
        ownedIds = emptySet()
        streakFreezes = 0
        omikujiTickets = 0
        equippedBannerId = ""
        equippedFrameId = ""
        equippedTitleId = ""
        equippedSlipStyleId = ""
        isSynced = false
        loadedUid = null
        if (context != null) {
            enforceUnlockedSelections(context)
        }
    }
}
