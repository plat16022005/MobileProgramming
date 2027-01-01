package com.group02.mobile.ui.screens

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.MailOutline
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.PersonRemove
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import com.group02.mobile.data.remote.PublicBadgeRemote
import com.group02.mobile.data.remote.PublicProfileRemote
import com.group02.mobile.ui.components.*
import com.group02.mobile.ui.theme.*
import com.group02.mobile.utils.SoundEffectManager
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private fun resolvePublicRank(points: Int): Pair<String, String> = when {
    points < 200 -> "初心者" to "Tân binh"
    points < 600 -> "見習い" to "Tập sự"
    points < 1500 -> "学習者" to "Học giả"
    points < 3000 -> "漢字使い" to "Cao thủ Kanji"
    points < 6000 -> "侍" to "Kiếm sĩ tiếng Nhật"
    else -> "達人" to "Bậc thầy Nihonlish"
}

private fun publicTierColor(tier: String): Color = if (NihonlishThemeState.isDarkMode) {
    when (tier) {
        "platinum" -> Color(0xFF80DEEA)
        "gold" -> Color(0xFFFFD54F)
        "silver" -> Color(0xFFCBD5E1)
        else -> Color(0xFFE09145)
    }
} else {
    when (tier) {
        "platinum" -> Color(0xFF0E7490)
        "gold" -> Color(0xFFB68210)
        "silver" -> Color(0xFF64748B)
        else -> Color(0xFFA65E2E)
    }
}

private fun publicTierLabel(tier: String): String = when (tier) {
    "platinum" -> "Bạch Kim"
    "gold" -> "Vàng"
    "silver" -> "Bạc"
    else -> "Đồng"
}

private data class PublicGameMeta(
    val gameId: String,
    val imageRes: Int,
    val title: String,
    val accent: Color
)

private fun publicGameCards(): List<PublicGameMeta> = listOf(
    PublicGameMeta("collect_letter", R.drawable.game_kana_dash, "Kana Dash", GoldAccent),
    PublicGameMeta("merge_number", R.drawable.game_mochi_merge, "Mochi Hợp Số", SakuraPink),
    PublicGameMeta("karuta_match", R.drawable.game_karuta_match, "Đấu Bài Karuta", SuccessGreen),
    PublicGameMeta("kaiten_sushi", R.drawable.game_kaiten_sushi, "Kaiten Sushi", NihonRedLight)
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PublicProfileScreen(
    targetUid: String,
    onNavigateBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var profile by remember { mutableStateOf<PublicProfileRemote?>(null) }
    var isLoading by remember { mutableStateOf(true) }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var isBusy by remember { mutableStateOf(false) }

    var showPostcardDialog by remember { mutableStateOf(false) }
    var showUnfriendConfirm by remember { mutableStateOf(false) }
    var showBlockConfirm by remember { mutableStateOf(false) }
    var selectedBadge by remember { mutableStateOf<PublicBadgeRemote?>(null) }

    fun loadProfile() {
        scope.launch {
            isLoading = true
            errorMsg = null
            val res = NihonlishBackendClient.getPublicProfile(targetUid)
            isLoading = false
            res.onSuccess { profile = it }
                .onFailure { errorMsg = it.message ?: "Không thể tải hồ sơ người dùng này." }
        }
    }

    LaunchedEffect(targetUid) {
        SoundEffectManager.init(context)
        loadProfile()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(InkBlack)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding()
        ) {
            NihonStyleTopBar(
                title = "Hồ sơ bạn học",
                jpCaption = "名刺",
                onNavigateBack = onNavigateBack
            )

            when {
                isLoading -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = GoldAccent)
                    }
                }
                errorMsg != null || profile == null -> {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        NihonStyleCard(modifier = Modifier.fillMaxWidth()) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(18.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(
                                    text = errorMsg ?: "Không tìm thấy hồ sơ.",
                                    color = TextSecondary,
                                    fontSize = 13.5.sp,
                                    textAlign = TextAlign.Center
                                )
                                NihonStyleButton(
                                    onClick = onNavigateBack,
                                    containerColor = NihonRedLight,
                                    contentColor = Color.White
                                ) {
                                    Text("Quay lại", fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
                else -> {
                    val p = profile!!
                    val (rankJp, rankVi) = resolvePublicRank(p.totalPoints)
                    val equippedBanner = profileBannerById(p.equippedBannerId)
                    val equippedBannerRes = equippedBanner?.drawableRes ?: R.drawable.profile_passport_banner
                    val equippedTitle = profileTitleById(p.equippedTitleId)
                    val avatarShape = nihonStyleAvatarShape()
                    val joinedText = remember(p.joinedAt) {
                        if (p.joinedAt > 0L) {
                            SimpleDateFormat("MM/yyyy", Locale.getDefault()).format(Date(p.joinedAt))
                        } else ""
                    }

                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        // ── 1. Crisp Hero Banner Card ───────────────────────────
                        NihonStyleCard(
                            borderColor = GoldAccent.copy(alpha = 0.55f),
                            accentStripeColor = GoldAccent,
                            large = true,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Box(modifier = Modifier.fillMaxWidth()) {
                                Column(modifier = Modifier.fillMaxWidth()) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(148.dp)
                                    ) {
                                        Image(
                                            painter = painterResource(equippedBannerRes),
                                            contentDescription = null,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                        Box(
                                            modifier = Modifier
                                                .align(Alignment.BottomCenter)
                                                .fillMaxWidth()
                                                .height(36.dp)
                                                .background(
                                                    Brush.verticalGradient(
                                                        listOf(Color.Transparent, InkDarkSolid.copy(alpha = 0.72f))
                                                    )
                                                )
                                        )
                                        if (equippedBanner != null) {
                                            Surface(
                                                shape = RoundedCornerShape(6.dp),
                                                color = Color(0x9916141A),
                                                border = BorderStroke(0.6.dp, Color(0xFFFFE082).copy(alpha = 0.55f)),
                                                modifier = Modifier
                                                    .align(Alignment.BottomEnd)
                                                    .padding(10.dp)
                                            ) {
                                                Text(
                                                    text = equippedBanner.jpLabel,
                                                    color = Color(0xFFFFE082),
                                                    fontSize = 10.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    fontFamily = NotoSansJP,
                                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                                )
                                            }
                                        }
                                    }

                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .background(InkDarkSolid)
                                            .padding(start = 18.dp, end = 18.dp, top = 10.dp, bottom = 16.dp),
                                        verticalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Spacer(modifier = Modifier.width(104.dp))
                                            Column(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .heightIn(min = 46.dp),
                                                verticalArrangement = Arrangement.Center
                                            ) {
                                                Text(
                                                    text = p.displayName,
                                                    fontSize = 20.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = TextPrimary,
                                                    fontFamily = NotoSansJP,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Spacer(modifier = Modifier.height(2.dp))
                                                Text(
                                                    text = "$rankJp · $rankVi",
                                                    fontSize = 12.5.sp,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = GoldAccent,
                                                    fontFamily = NotoSansJP,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }

                                        FlowRow(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            verticalArrangement = Arrangement.spacedBy(6.dp),
                                            itemVerticalAlignment = Alignment.CenterVertically
                                        ) {
                                            if (equippedTitle != null) {
                                                NihonStyleBadge(
                                                    text = "${equippedTitle.titleJp} · ${equippedTitle.titleVi}",
                                                    accent = equippedTitle.accent
                                                )
                                            }
                                            Surface(
                                                shape = RoundedCornerShape(20.dp),
                                                color = NihonRed.copy(alpha = 0.28f),
                                                border = BorderStroke(1.dp, NihonRedLight.copy(alpha = 0.8f))
                                            ) {
                                                Text(
                                                    text = "Mục tiêu: ${p.studyLevel}",
                                                    color = SakuraPink,
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                                                )
                                            }
                                            if (p.friendCode.isNotBlank()) {
                                                Text(
                                                    text = "#${p.friendCode}",
                                                    color = TextSecondary,
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.SemiBold
                                                )
                                            }
                                            if (joinedText.isNotBlank()) {
                                                Text(
                                                    text = "Từ $joinedText",
                                                    color = TextSecondary,
                                                    fontSize = 11.sp
                                                )
                                            }
                                        }

                                        HorizontalDivider(color = CardBorder.copy(alpha = 0.7f), thickness = 0.8.dp)

                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceEvenly
                                        ) {
                                            PublicMetric("Chuỗi học", "${p.streak} ngày", SakuraPink)
                                            PublicMetric("Tổng điểm", "${p.totalPoints}", GoldAccent)
                                            PublicMetric(
                                                "Huy hiệu",
                                                if (p.showAchievements) "${p.unlockedBadgesCount}" else "Ẩn",
                                                SuccessGreen
                                            )
                                        }
                                    }
                                }

                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .padding(start = 18.dp, top = 100.dp)
                                        .size(94.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(90.dp)
                                            .clip(avatarShape)
                                            .background(InkDarkSolid)
                                    )
                                    Box(
                                        modifier = Modifier
                                            .size(86.dp)
                                            .clip(avatarShape)
                                            .border(
                                                width = if (p.equippedFrameId.isBlank()) 2.dp else 0.dp,
                                                color = if (p.equippedFrameId.isBlank()) GoldAccent else Color.Transparent,
                                                shape = avatarShape
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        when {
                                            p.avatarUrl.isNotEmpty() -> {
                                                AsyncImage(
                                                    model = p.avatarUrl,
                                                    contentDescription = "Ảnh đại diện",
                                                    contentScale = ContentScale.Crop,
                                                    modifier = Modifier.fillMaxSize()
                                                )
                                            }
                                            p.photoUrl.isBlank() || p.photoUrl == "👤" -> {
                                                Image(
                                                    painter = painterResource(R.drawable.avatar_default_nihonlish),
                                                    contentDescription = "Ảnh đại diện mặc định",
                                                    contentScale = ContentScale.Crop,
                                                    modifier = Modifier.fillMaxSize()
                                                )
                                            }
                                            else -> {
                                                Text(text = p.photoUrl, fontSize = 40.sp)
                                            }
                                        }
                                    }
                                    AvatarFrameRing(
                                        frameId = p.equippedFrameId,
                                        size = 94.dp,
                                        shape = avatarShape
                                    )
                                }
                            }
                        }

                        // ── 2. Relationship Action Bar ──────────────────────────
                        if (p.relationship != "self") {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                when (p.relationship) {
                                    "friend" -> {
                                        NihonStyleButton(
                                            onClick = { showPostcardDialog = true },
                                            containerColor = NihonRedLight,
                                            contentColor = Color.White,
                                            enabled = !isBusy,
                                            modifier = Modifier.weight(1.3f)
                                        ) {
                                            Icon(Icons.Default.MailOutline, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text("Gửi thiệp / Cổ vũ", fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
                                        }
                                        NihonStyleOutlinedButton(
                                            onClick = { showUnfriendConfirm = true },
                                            borderColor = CardBorder,
                                            contentColor = TextSecondary,
                                            enabled = !isBusy,
                                            modifier = Modifier.weight(0.9f)
                                        ) {
                                            Icon(Icons.Default.PersonRemove, contentDescription = null, modifier = Modifier.size(15.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("Hủy bạn", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                        }
                                        NihonStyleIconButton(
                                            onClick = { showBlockConfirm = true },
                                            size = 40.dp
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Block,
                                                contentDescription = "Chặn",
                                                tint = ErrorRed,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                    "incoming" -> {
                                        NihonStyleButton(
                                            onClick = {
                                                scope.launch {
                                                    isBusy = true
                                                    val res = NihonlishBackendClient.respondFriendRequest(p.uid, true)
                                                    isBusy = false
                                                    res.onSuccess {
                                                        SoundEffectManager.playCollectSound()
                                                        profile = p.copy(relationship = "friend", canSendPostcard = true)
                                                        Toast.makeText(context, "Đã trở thành bạn bè!", Toast.LENGTH_SHORT).show()
                                                    }.onFailure { err ->
                                                        Toast.makeText(context, err.message ?: "Lỗi xử lý.", Toast.LENGTH_SHORT).show()
                                                    }
                                                }
                                            },
                                            containerColor = SuccessGreen,
                                            contentColor = Color.White,
                                            enabled = !isBusy,
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(5.dp))
                                            Text("Chấp nhận", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                        }
                                        NihonStyleOutlinedButton(
                                            onClick = {
                                                scope.launch {
                                                    isBusy = true
                                                    val res = NihonlishBackendClient.respondFriendRequest(p.uid, false)
                                                    isBusy = false
                                                    res.onSuccess {
                                                        profile = p.copy(relationship = "none", canSendPostcard = false)
                                                    }
                                                }
                                            },
                                            borderColor = CardBorder,
                                            contentColor = TextSecondary,
                                            enabled = !isBusy,
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Icon(Icons.Default.Close, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(5.dp))
                                            Text("Từ chối", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                    "outgoing" -> {
                                        NihonStyleOutlinedButton(
                                            onClick = {
                                                scope.launch {
                                                    isBusy = true
                                                    val res = NihonlishBackendClient.cancelFriendRequest(p.uid)
                                                    isBusy = false
                                                    res.onSuccess {
                                                        profile = p.copy(relationship = "none", canSendPostcard = false)
                                                        Toast.makeText(context, "Đã hủy lời mời kết bạn.", Toast.LENGTH_SHORT).show()
                                                    }
                                                }
                                            },
                                            borderColor = GoldAccent.copy(alpha = 0.7f),
                                            contentColor = GoldAccent,
                                            enabled = !isBusy,
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Text("Đã gửi lời mời · Chạm để hủy", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                    "blocked" -> {
                                        NihonStyleOutlinedButton(
                                            onClick = {
                                                scope.launch {
                                                    isBusy = true
                                                    val res = NihonlishBackendClient.unblockSocialUser(p.uid)
                                                    isBusy = false
                                                    res.onSuccess {
                                                        profile = p.copy(relationship = "none")
                                                        Toast.makeText(context, "Đã bỏ chặn.", Toast.LENGTH_SHORT).show()
                                                    }
                                                }
                                            },
                                            borderColor = GoldAccent.copy(alpha = 0.7f),
                                            contentColor = GoldAccent,
                                            enabled = !isBusy,
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Text("Bỏ chặn người dùng này", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                    else -> {
                                        NihonStyleButton(
                                            onClick = {
                                                scope.launch {
                                                    isBusy = true
                                                    val res = NihonlishBackendClient.sendFriendRequest(p.uid)
                                                    isBusy = false
                                                    res.onSuccess { updated ->
                                                        SoundEffectManager.playCollectSound()
                                                        val newRel = if (updated.friends.any { it.uid == p.uid }) "friend" else "outgoing"
                                                        profile = p.copy(relationship = newRel, canSendPostcard = newRel == "friend")
                                                        Toast.makeText(
                                                            context,
                                                            if (newRel == "friend") "Đã kết bạn thành công!" else "Đã gửi lời mời kết bạn!",
                                                            Toast.LENGTH_SHORT
                                                        ).show()
                                                    }.onFailure { err ->
                                                        Toast.makeText(context, err.message ?: "Không thể gửi lời mời.", Toast.LENGTH_SHORT).show()
                                                    }
                                                }
                                            },
                                            containerColor = NihonRedLight,
                                            contentColor = Color.White,
                                            enabled = !isBusy,
                                            modifier = Modifier.weight(1.4f)
                                        ) {
                                            Icon(Icons.Default.PersonAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text("Kết bạn", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                        }
                                        NihonStyleOutlinedButton(
                                            onClick = { showBlockConfirm = true },
                                            borderColor = ErrorRed.copy(alpha = 0.55f),
                                            contentColor = ErrorRed,
                                            enabled = !isBusy,
                                            modifier = Modifier.weight(0.75f)
                                        ) {
                                            Icon(Icons.Default.Block, contentDescription = null, modifier = Modifier.size(15.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("Chặn", fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                            }
                        }

                        // ── 3. Thành tích học tập (2×2 Grid) ────────────────────
                        val studyStats = p.studyStats
                        if (p.showStudyStats && studyStats != null) {
                            NihonStyleSectionHeader(title = "Thành tích học tập", jpCaption = "記録")
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    PublicStatTile(
                                        monogram = "語",
                                        title = "Từ vựng đã học",
                                        value = "${studyStats.learnedWordsCount}",
                                        subtitle = "Tích lũy trong sổ tay",
                                        accent = SakuraPink,
                                        modifier = Modifier.weight(1f)
                                    )
                                    PublicStatTile(
                                        monogram = "漢",
                                        title = "Kanji đã nhớ",
                                        value = "${studyStats.learnedKanjiCount}",
                                        subtitle = "Thuộc lòng: ${studyStats.masteredKanjiCount}",
                                        accent = GoldAccent,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    PublicStatTile(
                                        monogram = "道",
                                        title = "Lộ trình bài học",
                                        value = "${studyStats.completedLessonsCount}/79",
                                        subtitle = "Xong ${studyStats.completedUnitsCount}/22 chương",
                                        accent = SuccessGreen,
                                        modifier = Modifier.weight(1f)
                                    )
                                    PublicStatTile(
                                        monogram = "的",
                                        title = "Độ chính xác",
                                        value = "${studyStats.accuracyPercent}%",
                                        subtitle = "${studyStats.totalReviews} lượt ôn tập",
                                        accent = NihonRedLight,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }

                        // ── 4. Huy hiệu thành tựu ───────────────────────────────
                        if (p.showAchievements) {
                            NihonStyleSectionHeader(
                                title = "Huy hiệu thành tựu (${p.unlockedBadgesCount})",
                                jpCaption = "勲章"
                            )
                            val badges = p.unlockedBadges
                            if (badges.isNotEmpty()) {
                                LazyRow(
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    contentPadding = PaddingValues(end = 4.dp)
                                ) {
                                    items(badges, key = { it.id }) { badge ->
                                        val accent = publicTierColor(badge.tier)
                                        val dateText = badge.unlockedAt?.let {
                                            SimpleDateFormat("dd/MM", Locale.getDefault()).format(Date(it))
                                        }
                                        Surface(
                                            shape = RoundedCornerShape(16.dp),
                                            color = InkDark,
                                            border = BorderStroke(1.dp, accent.copy(alpha = 0.52f)),
                                            modifier = Modifier
                                                .width(124.dp)
                                                .clickable {
                                                    SoundEffectManager.playButtonClickSound()
                                                    selectedBadge = badge
                                                }
                                        ) {
                                            Column(
                                                modifier = Modifier.padding(vertical = 12.dp, horizontal = 8.dp),
                                                horizontalAlignment = Alignment.CenterHorizontally,
                                                verticalArrangement = Arrangement.spacedBy(5.dp)
                                            ) {
                                                Box(
                                                    modifier = Modifier.size(60.dp),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Box(
                                                        modifier = Modifier
                                                            .fillMaxSize()
                                                            .background(
                                                                Brush.radialGradient(
                                                                    listOf(accent.copy(alpha = 0.25f), Color.Transparent)
                                                                )
                                                            )
                                                    )
                                                    Image(
                                                        painter = painterResource(achievementDrawableRes(badge.id)),
                                                        contentDescription = badge.title,
                                                        contentScale = ContentScale.Fit,
                                                        modifier = Modifier.size(56.dp)
                                                    )
                                                }
                                                Surface(
                                                    shape = RoundedCornerShape(6.dp),
                                                    color = accent.copy(alpha = 0.18f)
                                                ) {
                                                    Text(
                                                        text = publicTierLabel(badge.tier),
                                                        color = accent,
                                                        fontSize = 9.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                                                    )
                                                }
                                                Text(
                                                    text = badge.title,
                                                    color = TextPrimary,
                                                    fontSize = 11.5.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    textAlign = TextAlign.Center,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                if (dateText != null) {
                                                    Text(
                                                        text = "Đạt $dateText",
                                                        color = TextSecondary,
                                                        fontSize = 9.5.sp
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            } else {
                                NihonStyleCard(modifier = Modifier.fillMaxWidth()) {
                                    Text(
                                        text = "Chưa mở khóa huy hiệu thành tựu nào.",
                                        color = TextSecondary,
                                        fontSize = 12.sp,
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(14.dp)
                                    )
                                }
                            }
                        }

                        // ── 5. Kỷ lục giải trí (4 Unity Games) ──────────────────
                        val games = p.gameStats
                        if (p.showGameRecords && games != null) {
                            NihonStyleSectionHeader(title = "Kỷ lục giải trí", jpCaption = "遊戯")
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                publicGameCards().chunked(2).forEach { pair ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        pair.forEach { meta ->
                                            val stat = games[meta.gameId]
                                            val highScore = stat?.highScore ?: 0
                                            val played = stat?.gamesPlayed ?: 0
                                            NihonStyleCard(
                                                accentStripeColor = meta.accent,
                                                modifier = Modifier.weight(1f)
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(12.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                                ) {
                                                    Image(
                                                        painter = painterResource(meta.imageRes),
                                                        contentDescription = meta.title,
                                                        contentScale = ContentScale.Crop,
                                                        modifier = Modifier
                                                            .size(44.dp)
                                                            .clip(RoundedCornerShape(10.dp))
                                                            .border(0.8.dp, CardBorder, RoundedCornerShape(10.dp))
                                                    )
                                                    Column(
                                                        modifier = Modifier.weight(1f),
                                                        verticalArrangement = Arrangement.spacedBy(2.dp)
                                                    ) {
                                                        Text(
                                                            text = meta.title,
                                                            color = TextPrimary,
                                                            fontSize = 12.sp,
                                                            fontWeight = FontWeight.Bold,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis
                                                        )
                                                        Text(
                                                            text = if (played > 0) "$highScore điểm" else "Chưa chơi",
                                                            color = if (played > 0) meta.accent else TextHint,
                                                            fontSize = 13.5.sp,
                                                            fontWeight = FontWeight.ExtraBold,
                                                            fontFamily = NotoSansJP,
                                                            maxLines = 1
                                                        )
                                                        Text(
                                                            text = if (played > 0) "$played ván" else "Chưa có dữ liệu",
                                                            color = TextSecondary,
                                                            fontSize = 10.sp,
                                                            maxLines = 1
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // ── 6. Thông tin cá nhân (Chỉ hiện mục user cho phép) ──
                        val pi = p.personalInfo
                        if (pi != null && pi.hasAnyValue()) {
                            NihonStyleCard(
                                accentStripeColor = AizomeIndigo,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    NihonStyleSectionHeader(title = "Thông tin cá nhân", jpCaption = "情報")
                                    val rows = buildList {
                                        if (pi.gender.isNotBlank()) add("Giới tính" to pi.gender)
                                        if (pi.birthDate.isNotBlank()) add("Ngày sinh" to pi.birthDate)
                                        if (pi.address.isNotBlank()) add("Địa chỉ" to pi.address)
                                        if (pi.phoneNumber.isNotBlank()) add("Số điện thoại" to pi.phoneNumber)
                                        if (pi.email.isNotBlank()) add("Email" to pi.email)
                                    }
                                    rows.forEachIndexed { idx, (label, value) ->
                                        if (idx > 0) {
                                            HorizontalDivider(color = CardBorder, thickness = 0.6.dp)
                                        }
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(text = label, color = TextSecondary, fontSize = 12.5.sp)
                                            Text(
                                                text = value,
                                                color = TextPrimary,
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                textAlign = TextAlign.End,
                                                modifier = Modifier.padding(start = 12.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))
                    }
                }
            }
        }
    }

    selectedBadge?.let { badge ->
        val accent = publicTierColor(badge.tier)
        val dateText = badge.unlockedAt?.let {
            SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()).format(Date(it))
        }
        Dialog(
            onDismissRequest = { selectedBadge = null },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            NihonStyleCard(
                large = true,
                containerColor = InkDarkSolid,
                borderColor = accent.copy(alpha = 0.72f),
                accentStripeColor = accent,
                modifier = Modifier.fillMaxWidth(0.86f)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Image(
                        painter = painterResource(achievementDrawableRes(badge.id)),
                        contentDescription = badge.title,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.size(96.dp)
                    )
                    NihonStyleBadge(text = "Hạng ${publicTierLabel(badge.tier)}", accent = accent)
                    Text(
                        text = badge.title,
                        color = TextPrimary,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.ExtraBold,
                        textAlign = TextAlign.Center
                    )
                    if (badge.hint.isNotBlank()) {
                        Text(
                            text = badge.hint,
                            color = TextSecondary,
                            fontSize = 12.5.sp,
                            textAlign = TextAlign.Center
                        )
                    }
                    if (dateText != null) {
                        Text(
                            text = "Đã mở khóa ngày $dateText",
                            color = SuccessGreen,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    NihonStyleButton(
                        onClick = { selectedBadge = null },
                        containerColor = accent,
                        contentColor = Color.White,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Đóng", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }

    val p = profile
    if (showPostcardDialog && p != null) {
        SocialPostcardDialog(
            targetUid = p.uid,
            targetName = p.displayName,
            initialCategory = "cheer",
            onDismiss = { showPostcardDialog = false }
        )
    }

    if (showUnfriendConfirm && p != null) {
        AlertDialog(
            onDismissRequest = { showUnfriendConfirm = false },
            containerColor = InkDarkSolid,
            title = { Text("Hủy kết bạn", color = TextPrimary, fontWeight = FontWeight.Bold) },
            text = { Text("Bạn chắc chắn muốn hủy kết bạn với ${p.displayName}?", color = TextSecondary) },
            confirmButton = {
                Button(
                    onClick = {
                        showUnfriendConfirm = false
                        scope.launch {
                            isBusy = true
                            val res = NihonlishBackendClient.removeFriend(p.uid)
                            isBusy = false
                            res.onSuccess {
                                profile = p.copy(relationship = "none", canSendPostcard = false)
                                Toast.makeText(context, "Đã hủy kết bạn.", Toast.LENGTH_SHORT).show()
                            }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ErrorRed, contentColor = Color.White)
                ) { Text("Hủy kết bạn", fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { showUnfriendConfirm = false }) { Text("Đóng", color = TextSecondary) }
            }
        )
    }

    if (showBlockConfirm && p != null) {
        AlertDialog(
            onDismissRequest = { showBlockConfirm = false },
            containerColor = InkDarkSolid,
            title = { Text("Chặn người dùng", color = TextPrimary, fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    "Chặn ${p.displayName} sẽ hủy kết bạn và ngăn họ gửi lời mời hoặc thiệp cho bạn.",
                    color = TextSecondary
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showBlockConfirm = false
                        scope.launch {
                            isBusy = true
                            val res = NihonlishBackendClient.blockSocialUser(p.uid)
                            isBusy = false
                            res.onSuccess {
                                profile = p.copy(relationship = "blocked", canSendPostcard = false)
                                Toast.makeText(context, "Đã chặn ${p.displayName}.", Toast.LENGTH_SHORT).show()
                            }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ErrorRed, contentColor = Color.White)
                ) { Text("Chặn", fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { showBlockConfirm = false }) { Text("Đóng", color = TextSecondary) }
            }
        )
    }
}

@Composable
private fun PublicMetric(label: String, value: String, accent: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value,
            color = accent,
            fontSize = 16.sp,
            fontWeight = FontWeight.ExtraBold,
            fontFamily = NotoSansJP
        )
        Text(
            text = label,
            color = TextSecondary,
            fontSize = 11.sp
        )
    }
}

@Composable
private fun PublicStatTile(
    monogram: String,
    title: String,
    value: String,
    subtitle: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    NihonStyleCard(
        accentStripeColor = accent,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(RoundedCornerShape(9.dp))
                        .background(accent.copy(alpha = 0.16f))
                        .border(0.8.dp, accent.copy(alpha = 0.45f), RoundedCornerShape(9.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = monogram,
                        color = accent,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = NotoSansJP
                    )
                }
                Text(
                    text = title,
                    color = TextSecondary,
                    fontSize = 11.5.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
            }
            Text(
                text = value,
                color = accent,
                fontSize = 21.sp,
                fontWeight = FontWeight.ExtraBold,
                fontFamily = NotoSansJP
            )
            Text(
                text = subtitle,
                color = TextHint,
                fontSize = 10.5.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
