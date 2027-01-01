package com.group02.mobile.ui.screens

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ConfirmationNumber
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.group02.mobile.R
import com.group02.mobile.data.remote.NihonlishBackendClient
import com.group02.mobile.data.remote.StreakCelebrationBus
import com.group02.mobile.data.remote.StreakCelebrationEvent
import com.group02.mobile.ui.components.*
import com.group02.mobile.ui.theme.*
import com.group02.mobile.utils.SoundEffectManager
import kotlinx.coroutines.launch

private data class PendingShopPurchase(
    val itemId: String,
    val title: String,
    val subtitle: String,
    val priceGold: Int,
    val quantity: Int = 1
)

@Composable
fun ShopScreen(
    onNavigateBack: () -> Unit,
    initialTab: Int = 0
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var selectedTab by remember { mutableIntStateOf(initialTab.coerceIn(0, 4)) }
    var isRefreshing by remember { mutableStateOf(false) }
    var isPurchasing by remember { mutableStateOf(false) }
    var isEquipping by remember { mutableStateOf(false) }
    var pendingPurchase by remember { mutableStateOf<PendingShopPurchase?>(null) }
    var previewWallpaper by remember { mutableStateOf<NihonlishWallpaper?>(null) }
    var errorBanner by remember { mutableStateOf<String?>(null) }
    var successBanner by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        SoundEffectManager.init(context)
        NihonlishShopState.loadLocal(context)
        isRefreshing = true
        val remote = NihonlishBackendClient.getShopInventory(forceRefresh = true)
        if (remote != null) {
            NihonlishShopState.applyRemote(
                context = context,
                gold = remote.gold,
                ownedIds = remote.ownedIds,
                streakFreezes = remote.streakFreezes,
                omikujiTickets = remote.omikujiTickets,
                equippedBannerId = remote.equippedBannerId,
                equippedFrameId = remote.equippedFrameId,
                equippedTitleId = remote.equippedTitleId,
                equippedSlipStyleId = remote.equippedSlipStyleId
            )
        }
        isRefreshing = false
    }

    fun executeEquip(slot: String, itemId: String, label: String) {
        if (isEquipping) return
        scope.launch {
            isEquipping = true
            errorBanner = null
            successBanner = null
            val res = NihonlishBackendClient.equipShopItem(slot, itemId)
            isEquipping = false
            res.onSuccess { inv ->
                NihonlishShopState.applyRemote(
                    context = context,
                    gold = inv.gold,
                    ownedIds = inv.ownedIds,
                    streakFreezes = inv.streakFreezes,
                    omikujiTickets = inv.omikujiTickets,
                    equippedBannerId = inv.equippedBannerId,
                    equippedFrameId = inv.equippedFrameId,
                    equippedTitleId = inv.equippedTitleId,
                    equippedSlipStyleId = inv.equippedSlipStyleId
                )
                SoundEffectManager.playCollectSound()
                val msg = if (itemId.isBlank()) "Đã gỡ $label về mặc định." else "Đã trang bị $label!"
                successBanner = msg
                Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
            }.onFailure { err ->
                SoundEffectManager.playIncorrectSound()
                errorBanner = err.message ?: "Không thể trang bị vật phẩm lúc này."
            }
        }
    }

    fun executePurchase(req: PendingShopPurchase) {
        if (isPurchasing) return
        scope.launch {
            isPurchasing = true
            errorBanner = null
            successBanner = null
            val result = NihonlishBackendClient.buyShopItem(req.itemId, req.quantity)
            isPurchasing = false
            pendingPurchase = null
            result.onSuccess { res ->
                NihonlishShopState.applyRemote(
                    context = context,
                    gold = res.inventory.gold,
                    ownedIds = res.inventory.ownedIds,
                    streakFreezes = res.inventory.streakFreezes,
                    omikujiTickets = res.inventory.omikujiTickets,
                    equippedBannerId = res.inventory.equippedBannerId,
                    equippedFrameId = res.inventory.equippedFrameId,
                    equippedTitleId = res.inventory.equippedTitleId,
                    equippedSlipStyleId = res.inventory.equippedSlipStyleId
                )
                SoundEffectManager.playCollectSound()
                successBanner = "Đã mua thành công ${req.title}!"
                Toast.makeText(context, "Đã mua ${req.title}!", Toast.LENGTH_SHORT).show()
            }.onFailure { err ->
                SoundEffectManager.playIncorrectSound()
                errorBanner = err.message ?: "Không thể hoàn tất giao dịch. Vui lòng thử lại."
            }
        }
    }

    val gold = NihonlishShopState.gold
    val streakFreezes = NihonlishShopState.streakFreezes
    val omikujiTickets = NihonlishShopState.omikujiTickets
    val shopStyles = remember { NihonlishUiStyle.entries.filter { !it.isFree } }
    val shopWallpapers = remember { NihonlishWallpaper.entries.filter { !it.isFree } }

    Scaffold(
        topBar = {
            NihonStyleTopBar(
                title = "Cửa hàng",
                jpCaption = "商店",
                onNavigateBack = onNavigateBack,
                actions = {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = InkDark,
                        border = BorderStroke(1.2.dp, GoldAccent.copy(alpha = 0.72f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.ic_game_coin),
                                contentDescription = "Xu",
                                contentScale = ContentScale.Fit,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "$gold",
                                color = GoldAccent,
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.ExtraBold,
                                fontFamily = NotoSansJP
                            )
                        }
                    }
                }
            )
        },
        containerColor = Color.Transparent
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            NihonStyleTabBar(
                tabs = listOf(
                    NihonTabItem(label = "Tiện ích"),
                    NihonTabItem(label = "Hồ sơ"),
                    NihonTabItem(label = "Giấy quẻ"),
                    NihonTabItem(label = "Giao diện", badge = shopStyles.count { !NihonlishShopState.isStyleUnlocked(it) }.takeIf { it > 0 }?.toString()),
                    NihonTabItem(label = "Hình nền", badge = shopWallpapers.count { !NihonlishShopState.isWallpaperUnlocked(it) }.takeIf { it > 0 }?.toString())
                ),
                selectedIndex = selectedTab,
                scrollable = true,
                onSelectTab = {
                    selectedTab = it
                    errorBanner = null
                    successBanner = null
                    SoundEffectManager.playButtonClickSound()
                },
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
            )

            if (selectedTab == 1 || selectedTab == 2) {
                Text(
                    text = "Mẹo: Vật phẩm đã mua có thể đổi bất cứ lúc nào tại Hồ sơ → Trang trí hoặc màn Rút quẻ.",
                    color = TextSecondary,
                    fontSize = 11.5.sp,
                    modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 6.dp)
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (isRefreshing) {
                    NihonStyleProgressBar(
                        progress = 0.6f,
                        color = GoldAccent,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                successBanner?.let { msg ->
                    NihonStyleCard(
                        borderColor = SuccessGreen.copy(alpha = 0.65f),
                        accentStripeColor = SuccessGreen,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Default.Check, contentDescription = null, tint = SuccessGreen, modifier = Modifier.size(18.dp))
                            Text(text = msg, color = TextPrimary, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                            IconButton(onClick = { successBanner = null }, modifier = Modifier.size(24.dp)) {
                                Icon(Icons.Default.Close, contentDescription = "Đóng", tint = TextHint, modifier = Modifier.size(15.dp))
                            }
                        }
                    }
                }

                errorBanner?.let { msg ->
                    NihonStyleCard(
                        borderColor = ErrorRed.copy(alpha = 0.65f),
                        accentStripeColor = ErrorRed,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(text = msg, color = ErrorRed, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                            IconButton(onClick = { errorBanner = null }, modifier = Modifier.size(24.dp)) {
                                Icon(Icons.Default.Close, contentDescription = "Đóng", tint = TextHint, modifier = Modifier.size(15.dp))
                            }
                        }
                    }
                }

                when (selectedTab) {
                    // ── TAB 0: OMAMORI UTILITIES ────────────────────────────────
                    0 -> {
                        NihonStyleCard(
                            accentStripeColor = GoldAccent,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Surface(
                                    shape = nihonStyleIconShape(),
                                    color = GoldAccent.copy(alpha = 0.16f),
                                    modifier = Modifier.size(44.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(Icons.Default.Storefront, contentDescription = null, tint = GoldAccent, modifier = Modifier.size(22.dp))
                                    }
                                }
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        text = "Vật phẩm Omamori",
                                        color = TextPrimary,
                                        fontSize = 14.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        fontFamily = NotoSansJP
                                    )
                                    Text(
                                        text = "Kiếm Xu qua bài học, đánh Boss chương và minigame để mua bùa & mở khóa giao diện đẹp.",
                                        color = TextSecondary,
                                        fontSize = 11.5.sp,
                                        lineHeight = 16.sp
                                    )
                                }
                            }
                        }

                        // Streak Freeze
                        ShopUtilityCard(
                            icon = Icons.Default.Shield,
                            accent = AizomeIndigo,
                            title = "Bùa Bảo vệ Chuỗi học",
                            jpLabel = "連続守",
                            description = "Tự động kích hoạt khi bạn lỡ nghỉ đúng 1 ngày để giữ nguyên chuỗi học không bị về 0.",
                            ownedText = "Đang giữ: $streakFreezes/${NihonlishShopState.MAX_STREAK_FREEZES}",
                            priceGold = NihonlishShopState.PRICE_STREAK_FREEZE,
                            isFull = streakFreezes >= NihonlishShopState.MAX_STREAK_FREEZES,
                            canAfford = gold >= NihonlishShopState.PRICE_STREAK_FREEZE,
                            onBuy = {
                                pendingPurchase = PendingShopPurchase(
                                    itemId = NihonlishShopState.ITEM_STREAK_FREEZE,
                                    title = "Bùa Bảo vệ Chuỗi học",
                                    subtitle = "Tự động bảo vệ chuỗi khi nghỉ đúng 1 ngày",
                                    priceGold = NihonlishShopState.PRICE_STREAK_FREEZE
                                )
                            },
                            onPreview = {
                                SoundEffectManager.playButtonClickSound()
                                StreakCelebrationBus.emit(
                                    StreakCelebrationEvent(
                                        previousStreak = 6,
                                        newStreak = 7,
                                        weekDaysActive = listOf(true, true, true, true, true, true, true),
                                        todayDayIndex = StreakCelebrationBus.currentDayOfWeekIndex(),
                                        freezeUsed = true,
                                        remainingStreakFreezes = (streakFreezes - 1).coerceAtLeast(0),
                                        isPreview = true
                                    )
                                )
                            }
                        )

                        // Omikuji Extra Ticket
                        ShopUtilityCard(
                            icon = Icons.Default.ConfirmationNumber,
                            accent = NihonRedLight,
                            title = "Vé Rút thêm Quẻ Omikuji",
                            jpLabel = "御神籤券",
                            description = "Dùng trực tiếp tại màn Rút quẻ Omikuji để lắc ống xăm và nhận thêm một quẻ mới trong ngày.",
                            ownedText = "Đang giữ: $omikujiTickets/${NihonlishShopState.MAX_OMIKUJI_TICKETS}",
                            priceGold = NihonlishShopState.PRICE_OMIKUJI_TICKET,
                            isFull = omikujiTickets >= NihonlishShopState.MAX_OMIKUJI_TICKETS,
                            canAfford = gold >= NihonlishShopState.PRICE_OMIKUJI_TICKET,
                            onBuy = {
                                pendingPurchase = PendingShopPurchase(
                                    itemId = NihonlishShopState.ITEM_OMIKUJI_TICKET,
                                    title = "Vé Rút thêm Quẻ Omikuji",
                                    subtitle = "Cho phép rút lại quẻ mới trong hôm nay",
                                    priceGold = NihonlishShopState.PRICE_OMIKUJI_TICKET
                                )
                            }
                        )
                    }

                    // ── TAB 1: PROFILE DECORATIONS (BANNER / FRAME / TITLE) ─────
                    1 -> {
                        NihonStyleSectionHeader(title = "Ảnh bìa Hồ sơ", jpCaption = "背景")
                        PROFILE_BANNERS.forEach { banner ->
                            val isOwned = NihonlishShopState.isItemOwned(banner.id)
                            val isEquipped = NihonlishShopState.equippedBannerId == banner.id
                            val affordable = gold >= banner.priceGold
                            NihonStyleCard(
                                borderColor = when {
                                    isEquipped -> SuccessGreen.copy(alpha = 0.72f)
                                    isOwned -> GoldAccent.copy(alpha = 0.55f)
                                    else -> CardBorder
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.fillMaxWidth().padding(10.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(124.dp)
                                            .clip(RoundedCornerShape(nihonStyleCornerRadius(false)))
                                    ) {
                                        Image(
                                            painter = painterResource(id = banner.drawableRes),
                                            contentDescription = banner.titleVi,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                        // Bottom-only feather keeps upper artwork vivid & sharp
                                        Box(
                                            modifier = Modifier
                                                .align(Alignment.BottomCenter)
                                                .fillMaxWidth()
                                                .height(54.dp)
                                                .background(
                                                    Brush.verticalGradient(
                                                        listOf(Color.Transparent, Color.Black.copy(alpha = 0.62f))
                                                    )
                                                )
                                        )
                                        Column(
                                            modifier = Modifier.align(Alignment.BottomStart).padding(10.dp)
                                        ) {
                                            Text(
                                                text = banner.jpLabel,
                                                color = Color(0xFFFFE082),
                                                fontSize = 10.5.sp,
                                                fontWeight = FontWeight.Bold,
                                                fontFamily = NotoSansJP
                                            )
                                            Text(
                                                text = banner.titleVi,
                                                color = Color.White,
                                                fontSize = 14.sp,
                                                fontWeight = FontWeight.ExtraBold
                                            )
                                        }
                                        if (isEquipped) {
                                            Surface(
                                                shape = RoundedCornerShape(999.dp),
                                                color = SuccessGreen,
                                                modifier = Modifier.align(Alignment.TopEnd).padding(8.dp)
                                            ) {
                                                Text("Đang dùng", color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp))
                                            }
                                        }
                                    }
                                    CosmeticActionButton(
                                        isOwned = isOwned,
                                        isEquipped = isEquipped,
                                        affordable = affordable,
                                        priceGold = banner.priceGold,
                                        isBusy = isPurchasing || isEquipping,
                                        onBuy = {
                                            pendingPurchase = PendingShopPurchase(
                                                itemId = banner.id,
                                                title = "Ảnh bìa ${banner.titleVi}",
                                                subtitle = "Trang trí đầu trang Hồ sơ cá nhân",
                                                priceGold = banner.priceGold
                                            )
                                        },
                                        onEquip = { executeEquip("banner", banner.id, "ảnh bìa ${banner.titleVi}") },
                                        onUnequip = { executeEquip("banner", "", "ảnh bìa") }
                                    )
                                }
                            }
                        }

                        NihonStyleSectionHeader(title = "Khung Avatar", jpCaption = "枠")
                        AVATAR_FRAMES.chunked(2).forEach { pair ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                pair.forEach { frame ->
                                    val isOwned = NihonlishShopState.isItemOwned(frame.id)
                                    val isEquipped = NihonlishShopState.equippedFrameId == frame.id
                                    val affordable = gold >= frame.priceGold
                                    NihonStyleCard(
                                        borderColor = when {
                                            isEquipped -> SuccessGreen.copy(alpha = 0.72f)
                                            isOwned -> GoldAccent.copy(alpha = 0.55f)
                                            else -> CardBorder
                                        },
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Column(
                                            modifier = Modifier.fillMaxWidth().padding(12.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            val previewAvatarShape = nihonStyleAvatarShape()
                                            Box(
                                                contentAlignment = Alignment.Center,
                                                modifier = Modifier.size(72.dp)
                                            ) {
                                                Image(
                                                    painter = painterResource(id = R.drawable.avatar_default_nihonlish),
                                                    contentDescription = frame.titleVi,
                                                    contentScale = ContentScale.Crop,
                                                    modifier = Modifier.size(58.dp).clip(previewAvatarShape)
                                                )
                                                AvatarFrameRing(
                                                    frameId = frame.id,
                                                    size = 72.dp,
                                                    shape = previewAvatarShape
                                                )
                                            }
                                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                                Text(
                                                    text = frame.titleVi,
                                                    color = TextPrimary,
                                                    fontSize = 12.5.sp,
                                                    fontWeight = FontWeight.ExtraBold,
                                                    textAlign = TextAlign.Center,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Text(
                                                    text = frame.jpLabel,
                                                    color = frame.accent,
                                                    fontSize = 10.5.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    fontFamily = NotoSansJP
                                                )
                                            }
                                            CosmeticActionButton(
                                                isOwned = isOwned,
                                                isEquipped = isEquipped,
                                                affordable = affordable,
                                                priceGold = frame.priceGold,
                                                isBusy = isPurchasing || isEquipping,
                                                onBuy = {
                                                    pendingPurchase = PendingShopPurchase(
                                                        itemId = frame.id,
                                                        title = frame.titleVi,
                                                        subtitle = "Hiện ở Hồ sơ, Trang chủ & Giá buộc quẻ",
                                                        priceGold = frame.priceGold
                                                    )
                                                },
                                                onEquip = { executeEquip("frame", frame.id, frame.titleVi) },
                                                onUnequip = { executeEquip("frame", "", "khung avatar") }
                                            )
                                        }
                                    }
                                }
                                if (pair.size == 1) Spacer(modifier = Modifier.weight(1f))
                            }
                        }

                        NihonStyleSectionHeader(title = "Danh hiệu", jpCaption = "称号")
                        PROFILE_TITLES.forEach { title ->
                            val isOwned = NihonlishShopState.isItemOwned(title.id)
                            val isEquipped = NihonlishShopState.equippedTitleId == title.id
                            val affordable = gold >= title.priceGold
                            NihonStyleCard(
                                borderColor = when {
                                    isEquipped -> SuccessGreen.copy(alpha = 0.72f)
                                    isOwned -> GoldAccent.copy(alpha = 0.55f)
                                    else -> CardBorder
                                },
                                accentStripeColor = title.accent,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                            NihonStyleBadge(
                                                text = "${title.titleJp} · ${title.titleVi}",
                                                accent = title.accent
                                            )
                                            Text(
                                                text = "Hiển thị dưới tên ở Hồ sơ và Trang chủ",
                                                color = TextSecondary,
                                                fontSize = 11.sp
                                            )
                                        }
                                    }
                                    CosmeticActionButton(
                                        isOwned = isOwned,
                                        isEquipped = isEquipped,
                                        affordable = affordable,
                                        priceGold = title.priceGold,
                                        isBusy = isPurchasing || isEquipping,
                                        onBuy = {
                                            pendingPurchase = PendingShopPurchase(
                                                itemId = title.id,
                                                title = "Danh hiệu ${title.titleVi}",
                                                subtitle = "${title.titleJp} · Hiển thị dưới tên cá nhân",
                                                priceGold = title.priceGold
                                            )
                                        },
                                        onEquip = { executeEquip("title", title.id, "danh hiệu ${title.titleVi}") },
                                        onUnequip = { executeEquip("title", "", "danh hiệu") }
                                    )
                                }
                            }
                        }
                    }

                    // ── TAB 2: OMIKUJI SLIP SKINS ────────────────────────────────
                    2 -> {
                        NihonStyleCard(
                            accentStripeColor = NihonRedLight,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "Chọn mẫu giấy quẻ Omikuji riêng — hiển thị cả khi xem quẻ hằng ngày lẫn khi buộc quẻ xui lên Giá gỗ cộng đồng!",
                                color = TextSecondary,
                                fontSize = 11.5.sp,
                                lineHeight = 16.sp,
                                modifier = Modifier.padding(12.dp)
                            )
                        }

                        OMIKUJI_SLIP_SKINS.chunked(2).forEach { pair ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                pair.forEach { skin ->
                                    val isOwned = NihonlishShopState.isItemOwned(skin.id)
                                    val isEquipped = NihonlishShopState.equippedSlipStyleId == skin.id
                                    val affordable = gold >= skin.priceGold
                                    val visual = remember(skin.id) { resolveOmikujiSlipVisual(skin.id, false) }
                                    val ink = visual.sealColorOverride ?: visual.paperInk
                                    NihonStyleCard(
                                        borderColor = when {
                                            isEquipped -> SuccessGreen.copy(alpha = 0.72f)
                                            isOwned -> GoldAccent.copy(alpha = 0.55f)
                                            else -> CardBorder
                                        },
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Column(
                                            modifier = Modifier.fillMaxWidth().padding(10.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            // Live mini hanging slip preview
                                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                                Box(
                                                    modifier = Modifier
                                                        .width(26.dp)
                                                        .height(10.dp)
                                                        .clip(RoundedCornerShape(3.dp))
                                                        .background(Brush.verticalGradient(listOf(visual.knotTopColor, visual.knotBottomColor)))
                                                )
                                                Box(
                                                    modifier = Modifier
                                                        .width(78.dp)
                                                        .height(108.dp)
                                                        .clip(RoundedCornerShape(6.dp))
                                                        .background(visual.paperBg)
                                                        .border(1.6.dp, visual.borderColor, RoundedCornerShape(6.dp))
                                                ) {
                                                    OmikujiSlipPatternOverlay(
                                                        slipStyleId = skin.id,
                                                        modifier = Modifier.matchParentSize()
                                                    )
                                                    Column(
                                                        modifier = Modifier.fillMaxSize().padding(6.dp),
                                                        horizontalAlignment = Alignment.CenterHorizontally,
                                                        verticalArrangement = Arrangement.Center
                                                    ) {
                                                        Text("御神籤", color = ink.copy(alpha = 0.8f), fontSize = 9.sp, fontWeight = FontWeight.Bold, fontFamily = NotoSansJP)
                                                        Spacer(modifier = Modifier.height(4.dp))
                                                        Text("大\n吉", color = ink, fontSize = 20.sp, lineHeight = 21.sp, fontWeight = FontWeight.ExtraBold, fontFamily = NotoSansJP, textAlign = TextAlign.Center)
                                                    }
                                                }
                                            }
                                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                                Text(skin.titleVi, color = TextPrimary, fontSize = 12.5.sp, fontWeight = FontWeight.ExtraBold, textAlign = TextAlign.Center, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                                Text(skin.subtitleVi, color = TextSecondary, fontSize = 10.sp, textAlign = TextAlign.Center, maxLines = 2, lineHeight = 13.sp)
                                            }
                                            CosmeticActionButton(
                                                isOwned = isOwned,
                                                isEquipped = isEquipped,
                                                affordable = affordable,
                                                priceGold = skin.priceGold,
                                                isBusy = isPurchasing || isEquipping,
                                                onBuy = {
                                                    pendingPurchase = PendingShopPurchase(
                                                        itemId = skin.id,
                                                        title = skin.titleVi,
                                                        subtitle = skin.subtitleVi,
                                                        priceGold = skin.priceGold
                                                    )
                                                },
                                                onEquip = { executeEquip("slip", skin.id, skin.titleVi) },
                                                onUnequip = { executeEquip("slip", "", "giấy buộc quẻ") }
                                            )
                                        }
                                    }
                                }
                                if (pair.size == 1) Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }

                    // ── TAB 3: UI STYLES ────────────────────────────────────────
                    3 -> {
                        NihonStyleCard(
                            accentStripeColor = SakuraPink,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "3 phong cách miễn phí có sẵn trong Cài đặt: Cổ điển · Trà đạo Zen · Sách Nhật. Mở khóa thêm 5 phong cách đặc biệt tại đây:",
                                color = TextSecondary,
                                fontSize = 11.5.sp,
                                lineHeight = 16.sp,
                                modifier = Modifier.padding(12.dp)
                            )
                        }

                        shopStyles.forEach { style ->
                            val isOwned = NihonlishShopState.isStyleUnlocked(style)
                            val isActive = NihonlishThemeState.uiStyle == style
                            NihonStyleCard(
                                borderColor = when {
                                    isActive -> SuccessGreen.copy(alpha = 0.7f)
                                    isOwned -> GoldAccent.copy(alpha = 0.55f)
                                    else -> CardBorder
                                },
                                accentStripeColor = if (isActive) SuccessGreen else if (isOwned) GoldAccent else NihonRedLight,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    UiStyleMiniPreview(
                                        style = style,
                                        modifier = Modifier
                                            .width(96.dp)
                                            .height(66.dp)
                                    )
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Text(
                                                text = style.titleVi,
                                                color = TextPrimary,
                                                fontSize = 15.sp,
                                                fontWeight = FontWeight.ExtraBold,
                                                fontFamily = NotoSansJP
                                            )
                                            if (isActive) {
                                                NihonStyleBadge(text = "Đang dùng", accent = SuccessGreen)
                                            } else if (isOwned) {
                                                NihonStyleBadge(text = "Đã sở hữu", accent = GoldAccent)
                                            }
                                        }
                                        Text(
                                            text = style.subtitleVi,
                                            color = TextSecondary,
                                            fontSize = 11.sp,
                                            lineHeight = 15.sp,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Spacer(modifier = Modifier.height(2.dp))
                                        when {
                                            isActive -> Unit
                                            isOwned -> {
                                                NihonStyleOutlinedButton(
                                                    onClick = {
                                                        NihonlishThemeState.setUiStyle(context, style)
                                                        SoundEffectManager.playCollectSound()
                                                        Toast.makeText(context, "Đã áp dụng phong cách ${style.titleVi}!", Toast.LENGTH_SHORT).show()
                                                    },
                                                    borderColor = GoldAccent,
                                                    contentColor = GoldAccent,
                                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                                    modifier = Modifier.fillMaxWidth()
                                                ) {
                                                    Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(14.dp))
                                                    Spacer(modifier = Modifier.width(5.dp))
                                                    Text("Áp dụng ngay", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                                }
                                            }
                                            else -> {
                                                val itemId = style.shopItemId
                                                if (itemId != null) {
                                                    val affordable = gold >= style.priceGold
                                                    NihonStyleButton(
                                                        onClick = {
                                                            pendingPurchase = PendingShopPurchase(
                                                                itemId = itemId,
                                                                title = "Giao diện ${style.titleVi}",
                                                                subtitle = style.subtitleVi,
                                                                priceGold = style.priceGold
                                                            )
                                                        },
                                                        enabled = affordable && !isPurchasing,
                                                        containerColor = if (affordable) NihonRedLight else InkLight,
                                                        contentColor = if (affordable) OnAccentLight else TextHint,
                                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 7.dp),
                                                        modifier = Modifier.fillMaxWidth()
                                                    ) {
                                                        if (affordable) {
                                                            Text(
                                                                text = "Mua ·",
                                                                fontSize = 12.sp,
                                                                fontWeight = FontWeight.Bold
                                                            )
                                                            Spacer(modifier = Modifier.width(4.dp))
                                                            Image(
                                                                painter = painterResource(id = R.drawable.ic_game_coin),
                                                                contentDescription = "Xu",
                                                                contentScale = ContentScale.Fit,
                                                                modifier = Modifier.size(14.dp)
                                                            )
                                                            Spacer(modifier = Modifier.width(3.dp))
                                                            Text(
                                                                text = "${style.priceGold}",
                                                                fontSize = 12.sp,
                                                                fontWeight = FontWeight.Bold
                                                            )
                                                        } else {
                                                            Icon(
                                                                imageVector = Icons.Default.Lock,
                                                                contentDescription = null,
                                                                modifier = Modifier.size(13.dp)
                                                            )
                                                            Spacer(modifier = Modifier.width(4.dp))
                                                            Text(
                                                                text = "Cần",
                                                                fontSize = 12.sp,
                                                                fontWeight = FontWeight.Bold
                                                            )
                                                            Spacer(modifier = Modifier.width(3.dp))
                                                            Image(
                                                                painter = painterResource(id = R.drawable.ic_game_coin),
                                                                contentDescription = "Xu",
                                                                contentScale = ContentScale.Fit,
                                                                modifier = Modifier.size(14.dp)
                                                            )
                                                            Spacer(modifier = Modifier.width(3.dp))
                                                            Text(
                                                                text = "${style.priceGold}",
                                                                fontSize = 12.sp,
                                                                fontWeight = FontWeight.Bold
                                                            )
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // ── TAB 4: CURATED ART WALLPAPERS ───────────────────────────
                    4 -> {
                        NihonStyleCard(
                            accentStripeColor = AizomeIndigo,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "Bộ tranh thủy mặc Nhật Bản độc quyền — cân bằng sáng tối để đẹp hài hòa trên mọi phong cách giao diện, cả Giấy Washi (Sáng) và Đêm Kyoto (Tối).",
                                color = TextSecondary,
                                fontSize = 11.5.sp,
                                lineHeight = 16.sp,
                                modifier = Modifier.padding(12.dp)
                            )
                        }

                        shopWallpapers.chunked(2).forEach { pair ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                pair.forEach { wp ->
                                    val isOwned = NihonlishShopState.isWallpaperUnlocked(wp)
                                    val isActive = NihonlishThemeState.wallpaper == wp
                                    val res = wallpaperDrawableRes(wp)
                                    NihonStyleCard(
                                        borderColor = when {
                                            isActive -> SuccessGreen.copy(alpha = 0.7f)
                                            isOwned -> GoldAccent.copy(alpha = 0.55f)
                                            else -> CardBorder
                                        },
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(8.dp),
                                            verticalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .height(172.dp)
                                                    .clip(RoundedCornerShape(nihonStyleCornerRadius(false)))
                                                    .background(InkBlackSolid)
                                                    .clickable { previewWallpaper = wp }
                                            ) {
                                                if (res != null) {
                                                    Image(
                                                        painter = painterResource(id = res),
                                                        contentDescription = wp.titleVi,
                                                        contentScale = ContentScale.Crop,
                                                        modifier = Modifier.fillMaxSize()
                                                    )
                                                }
                                                Surface(
                                                    shape = RoundedCornerShape(999.dp),
                                                    color = Color.Black.copy(alpha = 0.62f),
                                                    modifier = Modifier
                                                        .align(Alignment.TopEnd)
                                                        .padding(6.dp)
                                                ) {
                                                    Row(
                                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                                                    ) {
                                                        Icon(Icons.Default.Visibility, contentDescription = null, tint = Color.White, modifier = Modifier.size(11.dp))
                                                        Text("Xem thử", color = Color.White, fontSize = 9.5.sp, fontWeight = FontWeight.Bold)
                                                    }
                                                }
                                                if (isActive) {
                                                    Surface(
                                                        shape = CircleShape,
                                                        color = SuccessGreen,
                                                        modifier = Modifier
                                                            .align(Alignment.TopStart)
                                                            .padding(6.dp)
                                                            .size(22.dp)
                                                    ) {
                                                        Box(contentAlignment = Alignment.Center) {
                                                            Icon(Icons.Default.Check, contentDescription = "Đang dùng", tint = Color.White, modifier = Modifier.size(13.dp))
                                                        }
                                                    }
                                                }
                                            }

                                            Text(
                                                text = wp.titleVi,
                                                color = TextPrimary,
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.ExtraBold,
                                                fontFamily = NotoSansJP,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )

                                            when {
                                                isActive -> {
                                                    Surface(
                                                        shape = RoundedCornerShape(999.dp),
                                                        color = SuccessGreen.copy(alpha = 0.16f),
                                                        modifier = Modifier.fillMaxWidth()
                                                    ) {
                                                        Text(
                                                            text = "Đang dùng",
                                                            color = SuccessGreen,
                                                            fontSize = 11.5.sp,
                                                            fontWeight = FontWeight.Bold,
                                                            textAlign = TextAlign.Center,
                                                            modifier = Modifier.padding(vertical = 7.dp)
                                                        )
                                                    }
                                                }
                                                isOwned -> {
                                                    NihonStyleOutlinedButton(
                                                        onClick = {
                                                            NihonlishThemeState.setWallpaper(context, wp)
                                                            SoundEffectManager.playCollectSound()
                                                            Toast.makeText(context, "Đã áp dụng hình nền ${wp.titleVi}!", Toast.LENGTH_SHORT).show()
                                                        },
                                                        borderColor = GoldAccent,
                                                        contentColor = GoldAccent,
                                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                                                        modifier = Modifier.fillMaxWidth()
                                                    ) {
                                                        Text("Áp dụng ngay", fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                                                    }
                                                }
                                                else -> {
                                                    val itemId = wp.shopItemId
                                                    if (itemId != null) {
                                                        val affordable = gold >= wp.priceGold
                                                        NihonStyleButton(
                                                            onClick = {
                                                                pendingPurchase = PendingShopPurchase(
                                                                    itemId = itemId,
                                                                    title = "Hình nền ${wp.titleVi}",
                                                                    subtitle = "Hợp cả chế độ sáng & tối trên mọi giao diện",
                                                                    priceGold = wp.priceGold
                                                                )
                                                            },
                                                            enabled = affordable && !isPurchasing,
                                                            containerColor = if (affordable) NihonRedLight else InkLight,
                                                            contentColor = if (affordable) OnAccentLight else TextHint,
                                                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                                                            modifier = Modifier.fillMaxWidth()
                                                        ) {
                                                            if (!affordable) {
                                                                Icon(
                                                                    imageVector = Icons.Default.Lock,
                                                                    contentDescription = null,
                                                                    modifier = Modifier.size(12.dp)
                                                                )
                                                                Spacer(modifier = Modifier.width(3.dp))
                                                            }
                                                            Image(
                                                                painter = painterResource(id = R.drawable.ic_game_coin),
                                                                contentDescription = "Xu",
                                                                contentScale = ContentScale.Fit,
                                                                modifier = Modifier.size(14.dp)
                                                            )
                                                            Spacer(modifier = Modifier.width(4.dp))
                                                            Text("${wp.priceGold}", fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                                if (pair.size == 1) {
                                    Spacer(modifier = Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }

    // ── Purchase Confirmation Dialog ────────────────────────────────────────
    pendingPurchase?.let { req ->
        AlertDialog(
            onDismissRequest = { if (!isPurchasing) pendingPurchase = null },
            containerColor = InkDark,
            title = {
                Text(
                    text = "Xác nhận mua vật phẩm",
                    color = TextPrimary,
                    fontWeight = FontWeight.ExtraBold,
                    fontFamily = NotoSansJP
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = req.title,
                        color = GoldAccent,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = req.subtitle,
                        color = TextSecondary,
                        fontSize = 12.5.sp
                    )
                    HorizontalDivider(color = CardBorder, thickness = 0.7.dp)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Giá:", color = TextSecondary, fontSize = 13.sp)
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.ic_game_coin),
                                contentDescription = "Xu",
                                contentScale = ContentScale.Fit,
                                modifier = Modifier.size(15.dp)
                            )
                            Text("${req.priceGold}", color = NihonRedLight, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold)
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Còn lại sau khi mua:", color = TextSecondary, fontSize = 13.sp)
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.ic_game_coin),
                                contentDescription = "Xu",
                                contentScale = ContentScale.Fit,
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                "${(gold - req.priceGold).coerceAtLeast(0)}",
                                color = TextPrimary,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            },
            confirmButton = {
                NihonStyleButton(
                    onClick = { executePurchase(req) },
                    enabled = !isPurchasing,
                    containerColor = NihonRedLight,
                    contentColor = OnAccentLight,
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp)
                ) {
                    if (isPurchasing) {
                        CircularProgressIndicator(color = Color.White, strokeWidth = 2.dp, modifier = Modifier.size(16.dp))
                    } else {
                        Text("Mua ngay", fontWeight = FontWeight.Bold)
                    }
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { if (!isPurchasing) pendingPurchase = null },
                    enabled = !isPurchasing
                ) {
                    Text("Để sau", color = TextSecondary)
                }
            }
        )
    }

    // ── Fullscreen Wallpaper Light/Dark Preview Dialog ──────────────────────
    previewWallpaper?.let { wp ->
        var previewDark by remember(wp) { mutableStateOf(NihonlishThemeState.isDarkMode) }
        val res = wallpaperDrawableRes(wp)
        val isOwned = NihonlishShopState.isWallpaperUnlocked(wp)
        val sampleCardBg = if (previewDark) Color(0xFF1F222A).copy(alpha = 0.88f) else Color(0xFFFFFDF8).copy(alpha = 0.88f)
        val sampleInk = if (previewDark) Color(0xFFF3EFE6) else Color(0xFF231F1A)
        val sampleSub = if (previewDark) Color(0xFFB8B2A6) else Color(0xFF665E52)
        val sampleBorder = if (previewDark) Color(0xFF454C5C) else Color(0xFFDDD3C0)

        Dialog(
            onDismissRequest = { previewWallpaper = null },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Box(modifier = Modifier.fillMaxSize().background(Color.Black)) {
                if (res != null) {
                    Image(
                        painter = painterResource(id = res),
                        contentDescription = wp.titleVi,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(Color.Black.copy(alpha = 0.25f), Color.Transparent, Color.Black.copy(alpha = 0.45f))
                            )
                        )
                )

                // Top controls
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = Color.Black.copy(alpha = 0.65f)
                    ) {
                        Text(
                            text = wp.titleVi,
                            color = Color.White,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.ExtraBold,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                        )
                    }
                    Surface(
                        shape = CircleShape,
                        color = Color.Black.copy(alpha = 0.65f),
                        modifier = Modifier
                            .size(40.dp)
                            .clickable { previewWallpaper = null }
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Default.Close, contentDescription = "Đóng", tint = Color.White)
                        }
                    }
                }

                // Sample UI card showing readability in Light or Dark mode
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = sampleCardBg,
                    border = BorderStroke(1.2.dp, sampleBorder),
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(horizontal = 24.dp)
                        .fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = if (previewDark) "Xem thử · Đêm Kyoto (Tối)" else "Xem thử · Giấy Washi (Sáng)",
                            color = GoldAccent,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            text = "一期一会 · Nhất kỳ nhất hội",
                            color = sampleInk,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.ExtraBold,
                            fontFamily = NotoSansJP
                        )
                        Text(
                            text = "Chữ nổi rõ, nền dịu mắt và hài hòa với mọi phong cách giao diện.",
                            color = sampleSub,
                            fontSize = 12.5.sp
                        )
                    }
                }

                // Bottom toggle & CTA
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = if (!previewDark) GoldAccent else Color.Black.copy(alpha = 0.65f),
                            modifier = Modifier
                                .weight(1f)
                                .clickable { previewDark = false }
                        ) {
                            Row(
                                modifier = Modifier.padding(vertical = 10.dp),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Default.LightMode, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Chế độ sáng", color = Color.White, fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = if (previewDark) GoldAccent else Color.Black.copy(alpha = 0.65f),
                            modifier = Modifier
                                .weight(1f)
                                .clickable { previewDark = true }
                        ) {
                            Row(
                                modifier = Modifier.padding(vertical = 10.dp),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Default.DarkMode, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Chế độ tối", color = Color.White, fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }

                    if (isOwned) {
                        NihonStyleButton(
                            onClick = {
                                NihonlishThemeState.setWallpaper(context, wp)
                                SoundEffectManager.playCollectSound()
                                previewWallpaper = null
                                Toast.makeText(context, "Đã áp dụng ${wp.titleVi}!", Toast.LENGTH_SHORT).show()
                            },
                            containerColor = SuccessGreen,
                            contentColor = OnAccentLight,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Áp dụng hình nền này", fontWeight = FontWeight.ExtraBold)
                        }
                    } else {
                        val itemId = wp.shopItemId
                        val affordable = gold >= wp.priceGold
                        NihonStyleButton(
                            onClick = {
                                previewWallpaper = null
                                if (itemId != null) {
                                    pendingPurchase = PendingShopPurchase(
                                        itemId = itemId,
                                        title = "Hình nền ${wp.titleVi}",
                                        subtitle = "Hợp cả chế độ sáng & tối trên mọi giao diện",
                                        priceGold = wp.priceGold
                                    )
                                }
                            },
                            enabled = affordable,
                            containerColor = if (affordable) NihonRedLight else Color.DarkGray,
                            contentColor = Color.White,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = if (affordable) "Mua ngay ·" else "Cần",
                                fontWeight = FontWeight.ExtraBold
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Image(
                                painter = painterResource(id = R.drawable.ic_game_coin),
                                contentDescription = "Xu",
                                contentScale = ContentScale.Fit,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = if (affordable) "${wp.priceGold}" else "${wp.priceGold} ($gold)",
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ShopUtilityCard(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    accent: Color,
    title: String,
    jpLabel: String,
    description: String,
    ownedText: String,
    priceGold: Int,
    isFull: Boolean,
    canAfford: Boolean,
    onBuy: () -> Unit,
    onPreview: (() -> Unit)? = null
) {
    NihonStyleCard(
        borderColor = accent.copy(alpha = 0.55f),
        accentStripeColor = accent,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    shape = nihonStyleIconShape(),
                    color = accent.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, accent.copy(alpha = 0.45f)),
                    modifier = Modifier.size(50.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(26.dp))
                    }
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = title,
                            color = TextPrimary,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.ExtraBold,
                            fontFamily = NotoSansJP
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        NihonStyleBadge(text = jpLabel, accent = accent)
                        NihonStyleBadge(text = ownedText, accent = GoldAccent)
                    }
                }
            }

            Text(
                text = description,
                color = TextSecondary,
                fontSize = 12.sp,
                lineHeight = 17.sp
            )

            NihonStyleButton(
                onClick = onBuy,
                enabled = !isFull && canAfford,
                containerColor = if (!isFull && canAfford) NihonRedLight else InkLight,
                contentColor = if (!isFull && canAfford) OnAccentLight else TextHint,
                modifier = Modifier.fillMaxWidth()
            ) {
                if (isFull) {
                    Icon(
                        imageVector = Icons.Default.Check,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Đã đạt tối đa",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                } else {
                    Text(
                        text = if (!canAfford) "Cần" else "Mua ·",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Image(
                        painter = painterResource(id = R.drawable.ic_game_coin),
                        contentDescription = "Xu",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "$priceGold",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }

            if (onPreview != null) {
                NihonStyleOutlinedButton(
                    onClick = onPreview,
                    borderColor = accent.copy(alpha = 0.6f),
                    contentColor = accent,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 7.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(
                        imageVector = Icons.Default.Visibility,
                        contentDescription = null,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Xem hiệu ứng bảo vệ chuỗi",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
private fun CosmeticActionButton(
    isOwned: Boolean,
    isEquipped: Boolean,
    affordable: Boolean,
    priceGold: Int,
    isBusy: Boolean,
    onBuy: () -> Unit,
    onEquip: () -> Unit,
    onUnequip: () -> Unit
) {
    when {
        isEquipped -> {
            NihonStyleOutlinedButton(
                onClick = onUnequip,
                enabled = !isBusy,
                borderColor = SuccessGreen.copy(alpha = 0.72f),
                contentColor = SuccessGreen,
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(13.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Đang dùng · Gỡ", fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
            }
        }
        isOwned -> {
            NihonStyleOutlinedButton(
                onClick = onEquip,
                enabled = !isBusy,
                borderColor = GoldAccent,
                contentColor = GoldAccent,
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(13.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Trang bị", fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
            }
        }
        else -> {
            NihonStyleButton(
                onClick = onBuy,
                enabled = affordable && !isBusy,
                containerColor = if (affordable) NihonRedLight else InkLight,
                contentColor = if (affordable) OnAccentLight else TextHint,
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                if (!affordable) {
                    Icon(Icons.Default.Lock, contentDescription = null, modifier = Modifier.size(12.dp))
                    Spacer(modifier = Modifier.width(3.dp))
                }
                Image(
                    painter = painterResource(id = R.drawable.ic_game_coin),
                    contentDescription = "Xu",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.size(14.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text("$priceGold", fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}
