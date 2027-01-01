package com.group02.mobile.ui.components

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import coil.compose.AsyncImage
import com.group02.mobile.R
import com.group02.mobile.data.remote.NihonlishBackendClient
import com.group02.mobile.ui.theme.*
import com.group02.mobile.utils.SoundEffectManager
import kotlinx.coroutines.launch

@Composable
fun CosmeticWardrobeDialog(
    initialTab: Int = 0,
    avatarUrl: String = "",
    photoUrl: String = "",
    onNavigateToShop: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var selectedTab by remember { mutableIntStateOf(initialTab.coerceIn(0, 3)) }
    var isEquipping by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        NihonlishShopState.loadLocal(context)
    }

    fun equip(slot: String, itemId: String, label: String) {
        if (isEquipping) return
        scope.launch {
            isEquipping = true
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
                val msg = if (itemId.isBlank()) "Đã chuyển $label về mặc định." else "Đã trang bị $label!"
                Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
            }.onFailure { err ->
                SoundEffectManager.playIncorrectSound()
                Toast.makeText(
                    context,
                    err.message ?: "Không thể đổi trang trí lúc này.",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        NihonStyleCard(
            large = true,
            containerColor = InkDarkSolid,
            borderColor = GoldAccent.copy(alpha = 0.65f),
            accentStripeColor = GoldAccent,
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .heightIn(max = 580.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Tủ đồ & Trang trí",
                            color = TextPrimary,
                            fontSize = 17.sp,
                            fontWeight = FontWeight.ExtraBold,
                            fontFamily = NotoSansJP
                        )
                        Text(
                            text = "衣装 · Đổi vật phẩm đã sở hữu mọi lúc",
                            color = TextSecondary,
                            fontSize = 11.5.sp,
                            fontFamily = NotoSansJP
                        )
                    }
                    if (isEquipping) {
                        CircularProgressIndicator(
                            color = GoldAccent,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    NihonStyleIconButton(onClick = onDismiss, size = 34.dp) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Đóng",
                            tint = TextSecondary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                // 4 Scrollable Tabs
                NihonStyleTabBar(
                    tabs = listOf(
                        NihonTabItem(label = "Ảnh bìa"),
                        NihonTabItem(label = "Khung"),
                        NihonTabItem(label = "Danh hiệu"),
                        NihonTabItem(label = "Giấy quẻ")
                    ),
                    selectedIndex = selectedTab,
                    scrollable = true,
                    onSelectTab = {
                        selectedTab = it
                        SoundEffectManager.playButtonClickSound()
                    },
                    modifier = Modifier.fillMaxWidth()
                )

                // Scrollable Body
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    when (selectedTab) {
                        // ── Tab 0: Profile Banners ──────────────────────────────
                        0 -> {
                            val isDefaultEquipped = NihonlishShopState.equippedBannerId.isBlank()
                            WardrobeBannerCard(
                                drawableRes = R.drawable.profile_passport_banner,
                                jpLabel = "既定",
                                titleVi = "Hộ chiếu Mặc định",
                                isOwned = true,
                                isEquipped = isDefaultEquipped,
                                priceGold = 0,
                                onClick = {
                                    if (!isDefaultEquipped) equip("banner", "", "ảnh bìa")
                                }
                            )
                            val sortedBanners = remember(NihonlishShopState.ownedIds.size) {
                                PROFILE_BANNERS.sortedByDescending { NihonlishShopState.isItemOwned(it.id) }
                            }
                            sortedBanners.forEach { banner ->
                                val owned = NihonlishShopState.isItemOwned(banner.id)
                                val equipped = NihonlishShopState.equippedBannerId == banner.id
                                WardrobeBannerCard(
                                    drawableRes = banner.drawableRes,
                                    jpLabel = banner.jpLabel,
                                    titleVi = banner.titleVi,
                                    isOwned = owned,
                                    isEquipped = equipped,
                                    priceGold = banner.priceGold,
                                    onClick = {
                                        if (owned) {
                                            if (!equipped) equip("banner", banner.id, "ảnh bìa ${banner.titleVi}")
                                        } else {
                                            onDismiss()
                                            onNavigateToShop()
                                        }
                                    }
                                )
                            }
                        }

                        // ── Tab 1: Avatar Frames ────────────────────────────────
                        1 -> {
                            val avatarShape = nihonStyleAvatarShape()
                            val entries: List<AvatarFrameItem?> = remember(NihonlishShopState.ownedIds.size) {
                                listOf<AvatarFrameItem?>(null) +
                                    AVATAR_FRAMES.sortedByDescending { NihonlishShopState.isItemOwned(it.id) }
                            }
                            entries.chunked(2).forEach { pair ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    pair.forEach { frame ->
                                        val isDefault = frame == null
                                        val owned = isDefault || NihonlishShopState.isItemOwned(frame.id)
                                        val equipped = if (isDefault) {
                                            NihonlishShopState.equippedFrameId.isBlank()
                                        } else {
                                            NihonlishShopState.equippedFrameId == frame.id
                                        }
                                        NihonStyleCard(
                                            containerColor = InkMedium,
                                            borderColor = when {
                                                equipped -> SuccessGreen.copy(alpha = 0.8f)
                                                owned -> GoldAccent.copy(alpha = 0.48f)
                                                else -> CardBorder
                                            },
                                            onClick = {
                                                if (isDefault) {
                                                    if (!equipped) equip("frame", "", "khung avatar")
                                                } else if (owned) {
                                                    if (!equipped) equip("frame", frame.id, "khung ${frame.titleVi}")
                                                } else {
                                                    onDismiss()
                                                    onNavigateToShop()
                                                }
                                            },
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Column(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(10.dp),
                                                horizontalAlignment = Alignment.CenterHorizontally,
                                                verticalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                Box(
                                                    contentAlignment = Alignment.Center,
                                                    modifier = Modifier.size(70.dp)
                                                ) {
                                                    Box(
                                                        modifier = Modifier
                                                            .size(62.dp)
                                                            .clip(avatarShape)
                                                            .border(
                                                                width = if (isDefault) 1.5.dp else 0.dp,
                                                                color = if (isDefault) GoldAccent.copy(alpha = 0.55f) else Color.Transparent,
                                                                shape = avatarShape
                                                            ),
                                                        contentAlignment = Alignment.Center
                                                    ) {
                                                        when {
                                                            avatarUrl.isNotEmpty() -> {
                                                                AsyncImage(
                                                                    model = avatarUrl,
                                                                    contentDescription = null,
                                                                    contentScale = ContentScale.Crop,
                                                                    modifier = Modifier.fillMaxSize()
                                                                )
                                                            }
                                                            photoUrl.isBlank() || photoUrl == "👤" -> {
                                                                Image(
                                                                    painter = painterResource(R.drawable.avatar_default_nihonlish),
                                                                    contentDescription = null,
                                                                    contentScale = ContentScale.Crop,
                                                                    modifier = Modifier.fillMaxSize()
                                                                )
                                                            }
                                                            else -> {
                                                                Box(
                                                                    modifier = Modifier
                                                                        .fillMaxSize()
                                                                        .background(InkDarkSolid),
                                                                    contentAlignment = Alignment.Center
                                                                ) {
                                                                    Text(text = photoUrl, fontSize = 28.sp)
                                                                }
                                                            }
                                                        }
                                                    }
                                                    if (frame != null) {
                                                        AvatarFrameRing(
                                                            frameId = frame.id,
                                                            size = 68.dp,
                                                            shape = avatarShape
                                                        )
                                                    }
                                                }
                                                Text(
                                                    text = frame?.titleVi ?: "Không khung",
                                                    color = TextPrimary,
                                                    fontSize = 12.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    textAlign = TextAlign.Center
                                                )
                                                WardrobeStatusPill(
                                                    isOwned = owned,
                                                    isEquipped = equipped,
                                                    priceGold = frame?.priceGold ?: 0
                                                )
                                            }
                                        }
                                    }
                                    if (pair.size == 1) {
                                        Spacer(modifier = Modifier.weight(1f))
                                    }
                                }
                            }
                        }

                        // ── Tab 2: Profile Titles ───────────────────────────────
                        2 -> {
                            val isDefaultEquipped = NihonlishShopState.equippedTitleId.isBlank()
                            NihonStyleCard(
                                containerColor = InkMedium,
                                borderColor = if (isDefaultEquipped) SuccessGreen.copy(alpha = 0.8f) else GoldAccent.copy(alpha = 0.4f),
                                onClick = {
                                    if (!isDefaultEquipped) equip("title", "", "danh hiệu")
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "Ẩn danh hiệu",
                                        color = TextPrimary,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                    WardrobeStatusPill(
                                        isOwned = true,
                                        isEquipped = isDefaultEquipped,
                                        priceGold = 0
                                    )
                                }
                            }
                            val sortedTitles = remember(NihonlishShopState.ownedIds.size) {
                                PROFILE_TITLES.sortedByDescending { NihonlishShopState.isItemOwned(it.id) }
                            }
                            sortedTitles.forEach { title ->
                                val owned = NihonlishShopState.isItemOwned(title.id)
                                val equipped = NihonlishShopState.equippedTitleId == title.id
                                NihonStyleCard(
                                    containerColor = InkMedium,
                                    borderColor = when {
                                        equipped -> SuccessGreen.copy(alpha = 0.8f)
                                        owned -> title.accent.copy(alpha = 0.55f)
                                        else -> CardBorder
                                    },
                                    onClick = {
                                        if (owned) {
                                            if (!equipped) equip("title", title.id, "danh hiệu ${title.titleVi}")
                                        } else {
                                            onDismiss()
                                            onNavigateToShop()
                                        }
                                    },
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 12.dp, vertical = 11.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Box(modifier = Modifier.weight(1f)) {
                                            NihonStyleBadge(
                                                text = "${title.titleJp} · ${title.titleVi}",
                                                accent = title.accent
                                            )
                                        }
                                        WardrobeStatusPill(
                                            isOwned = owned,
                                            isEquipped = equipped,
                                            priceGold = title.priceGold
                                        )
                                    }
                                }
                            }
                        }

                        // ── Tab 3: Omikuji Slip Skins ───────────────────────────
                        3 -> {
                            val entries: List<OmikujiSlipSkinItem?> = remember(NihonlishShopState.ownedIds.size) {
                                listOf<OmikujiSlipSkinItem?>(null) +
                                    OMIKUJI_SLIP_SKINS.sortedByDescending { NihonlishShopState.isItemOwned(it.id) }
                            }
                            entries.forEach { skin ->
                                val isDefault = skin == null
                                val owned = isDefault || NihonlishShopState.isItemOwned(skin.id)
                                val equipped = if (isDefault) {
                                    NihonlishShopState.equippedSlipStyleId.isBlank()
                                } else {
                                    NihonlishShopState.equippedSlipStyleId == skin.id
                                }
                                val skinId = skin?.id.orEmpty()
                                val visual = resolveOmikujiSlipVisual(skinId, isDarkFallback = false)
                                val sealColor = visual.sealColorOverride ?: NihonRedLight
                                NihonStyleCard(
                                    containerColor = InkMedium,
                                    borderColor = when {
                                        equipped -> SuccessGreen.copy(alpha = 0.8f)
                                        owned -> GoldAccent.copy(alpha = 0.48f)
                                        else -> CardBorder
                                    },
                                    onClick = {
                                        if (isDefault) {
                                            if (!equipped) equip("slip", "", "giấy quẻ")
                                        } else if (owned) {
                                            if (!equipped) equip("slip", skin.id, "giấy quẻ ${skin.titleVi}")
                                        } else {
                                            onDismiss()
                                            onNavigateToShop()
                                        }
                                    },
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 12.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        // Mini Omikuji Slip Preview
                                        Surface(
                                            shape = RoundedCornerShape(6.dp),
                                            color = visual.paperBg,
                                            border = BorderStroke(1.3.dp, visual.borderColor),
                                            modifier = Modifier
                                                .width(44.dp)
                                                .height(60.dp)
                                        ) {
                                            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                                if (!isDefault) {
                                                    OmikujiSlipPatternOverlay(
                                                        slipStyleId = skinId,
                                                        modifier = Modifier.matchParentSize()
                                                    )
                                                }
                                                Text(
                                                    text = "大吉",
                                                    color = sealColor,
                                                    fontSize = 14.sp,
                                                    fontWeight = FontWeight.ExtraBold,
                                                    fontFamily = NotoSansJP
                                                )
                                            }
                                        }
                                        Column(
                                            modifier = Modifier.weight(1f),
                                            verticalArrangement = Arrangement.spacedBy(2.dp)
                                        ) {
                                            Text(
                                                text = skin?.titleVi ?: "Giấy Washi gốc",
                                                color = TextPrimary,
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.Bold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = skin?.subtitleVi ?: "Giấy quẻ truyền thống mặc định",
                                                color = TextSecondary,
                                                fontSize = 11.sp,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        WardrobeStatusPill(
                                            isOwned = owned,
                                            isEquipped = equipped,
                                            priceGold = skin?.priceGold ?: 0
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                HorizontalDivider(color = CardBorder, thickness = 0.8.dp)

                // Footer button to Shop
                NihonStyleOutlinedButton(
                    onClick = {
                        onDismiss()
                        onNavigateToShop()
                    },
                    borderColor = GoldAccent.copy(alpha = 0.78f),
                    contentColor = GoldAccent,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(
                        imageVector = Icons.Default.Storefront,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Mua thêm tại Cửa hàng ·",
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Bold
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
                        text = "${NihonlishShopState.gold}",
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
private fun WardrobeBannerCard(
    drawableRes: Int,
    jpLabel: String,
    titleVi: String,
    isOwned: Boolean,
    isEquipped: Boolean,
    priceGold: Int,
    onClick: () -> Unit
) {
    val corner = nihonStyleCornerRadius(false)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(92.dp)
            .clip(RoundedCornerShape(corner))
            .border(
                width = if (isEquipped) 2.dp else 1.dp,
                color = when {
                    isEquipped -> SuccessGreen
                    isOwned -> GoldAccent.copy(alpha = 0.5f)
                    else -> CardBorder
                },
                shape = RoundedCornerShape(corner)
            )
            .clickable(onClick = onClick)
    ) {
        Image(
            painter = painterResource(id = drawableRes),
            contentDescription = titleVi,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
        // Subtle bottom-only caption feather (keeps upper artwork crisp & vivid)
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .height(44.dp)
                .background(
                    Brush.verticalGradient(
                        listOf(Color.Transparent, Color.Black.copy(alpha = 0.68f))
                    )
                )
        )
        Row(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = jpLabel,
                    color = Color(0xFFFFE082),
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = NotoSansJP
                )
                Text(
                    text = titleVi,
                    color = Color.White,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            WardrobeStatusPill(
                isOwned = isOwned,
                isEquipped = isEquipped,
                priceGold = priceGold
            )
        }
    }
}

@Composable
private fun WardrobeStatusPill(
    isOwned: Boolean,
    isEquipped: Boolean,
    priceGold: Int
) {
    when {
        isEquipped -> {
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = SuccessGreen
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Check,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(11.dp)
                    )
                    Text(
                        text = "Đang dùng",
                        color = Color.White,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
        isOwned -> {
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = Color(0xCC1C1917),
                border = BorderStroke(0.8.dp, GoldAccent.copy(alpha = 0.72f))
            ) {
                Text(
                    text = "Trang bị",
                    color = GoldAccent,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                )
            }
        }
        else -> {
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = Color(0xCC1C1917),
                border = BorderStroke(0.8.dp, Color.White.copy(alpha = 0.35f))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Lock,
                        contentDescription = null,
                        tint = Color(0xFFE5E7EB),
                        modifier = Modifier.size(10.dp)
                    )
                    Image(
                        painter = painterResource(id = R.drawable.ic_game_coin),
                        contentDescription = "Xu",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.size(11.dp)
                    )
                    Text(
                        text = "$priceGold",
                        color = Color(0xFFFFE082),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}
