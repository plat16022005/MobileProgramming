package com.group02.mobile.ui.screens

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
import androidx.compose.material.icons.automirrored.filled.Reply
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.MailOutline
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.group02.mobile.R
import com.group02.mobile.data.remote.NihonlishBackendClient
import com.group02.mobile.data.remote.SocialOverviewRemote
import com.group02.mobile.data.remote.SocialPostcardRemote
import com.group02.mobile.data.remote.SocialSearchItemRemote
import com.group02.mobile.ui.components.*
import com.group02.mobile.ui.theme.*
import com.group02.mobile.utils.SoundEffectManager
import com.group02.mobile.utils.TtsManager
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
internal fun SocialAvatar(
    avatarUrl: String,
    photoUrl: String,
    frameId: String,
    size: Dp = 48.dp
) {
    val avatarShape = nihonStyleAvatarShape()
    val innerSize = size - 6.dp
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier.size(size)
    ) {
        Box(
            modifier = Modifier
                .size(innerSize)
                .clip(avatarShape)
                .background(InkMedium)
                .border(
                    width = if (frameId.isBlank()) 1.2.dp else 0.dp,
                    color = if (frameId.isBlank()) GoldAccent.copy(alpha = 0.6f) else Color.Transparent,
                    shape = avatarShape
                ),
            contentAlignment = Alignment.Center
        ) {
            when {
                avatarUrl.isNotEmpty() -> {
                    AsyncImage(
                        model = avatarUrl,
                        contentDescription = "Ảnh đại diện",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }
                photoUrl.isBlank() || photoUrl == "👤" -> {
                    Image(
                        painter = painterResource(id = R.drawable.avatar_default_nihonlish),
                        contentDescription = "Ảnh đại diện mặc định",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }
                else -> {
                    Text(
                        text = photoUrl,
                        fontSize = (innerSize.value * 0.5f).sp,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
        if (frameId.isNotBlank()) {
            AvatarFrameRing(frameId = frameId, size = size, shape = avatarShape)
        }
    }
}

private fun formatRelativePostcardTime(tsMs: Long): String {
    if (tsMs <= 0L) return ""
    val diffSec = ((System.currentTimeMillis() - tsMs) / 1000L).coerceAtLeast(0L)
    return when {
        diffSec < 60L -> "Vừa xong"
        diffSec < 3600L -> "${diffSec / 60L} phút trước"
        diffSec < 86_400L -> "${diffSec / 3600L} giờ trước"
        else -> SimpleDateFormat("dd/MM HH:mm", Locale.getDefault()).format(Date(tsMs))
    }
}

private fun relationshipLabelVi(rel: String): String = when (rel) {
    "friend" -> "Bạn bè"
    "incoming" -> "Đã gửi cho bạn"
    "outgoing" -> "Đã gửi lời mời"
    "blocked" -> "Đã chặn"
    else -> "Kết bạn"
}

@Composable
fun FriendsScreen(
    initialTab: Int = 0,
    onNavigateBack: () -> Unit,
    onNavigateToPublicProfile: (String) -> Unit
) {
    val context = LocalContext.current
    @Suppress("DEPRECATION")
    val clipboard = LocalClipboardManager.current
    val scope = rememberCoroutineScope()

    var selectedTab by remember { mutableIntStateOf(initialTab.coerceIn(0, 2)) }
    var overview by remember { mutableStateOf<SocialOverviewRemote?>(null) }
    var isLoadingOverview by remember { mutableStateOf(true) }
    var isBusy by remember { mutableStateOf(false) }

    var searchMode by remember { mutableStateOf("code") } // "code" | "name"
    var searchQuery by remember { mutableStateOf("") }
    var isSearching by remember { mutableStateOf(false) }
    var searchPerformed by remember { mutableStateOf(false) }
    var searchResults by remember { mutableStateOf<List<SocialSearchItemRemote>>(emptyList()) }

    var inboxItems by remember { mutableStateOf<List<SocialPostcardRemote>>(emptyList()) }
    var isLoadingInbox by remember { mutableStateOf(false) }

    var postcardTarget by remember { mutableStateOf<Triple<String, String, String>?>(null) } // uid, name, initialCategory

    fun loadOverview(forceRefresh: Boolean = true) {
        scope.launch {
            isLoadingOverview = true
            overview = NihonlishBackendClient.getSocialOverview(forceRefresh)
            isLoadingOverview = false
        }
    }

    fun loadInboxAndMarkRead() {
        scope.launch {
            isLoadingInbox = true
            val res = NihonlishBackendClient.getSocialInbox()
            isLoadingInbox = false
            res.onSuccess { inbox ->
                inboxItems = inbox.items
                if (inbox.unreadCount > 0) {
                    NihonlishBackendClient.markSocialInboxRead()
                    overview = overview?.copy(unreadInboxCount = 0)
                }
            }.onFailure { err ->
                Toast.makeText(context, err.message ?: "Không thể tải hộp thư.", Toast.LENGTH_SHORT).show()
            }
        }
    }

    fun runSearch() {
        val q = searchQuery.trim()
        if (searchMode == "code") {
            val cleaned = q.replace("-", "").replace(" ", "")
            if (cleaned.length < 6) {
                Toast.makeText(context, "Nhập đủ mã kết bạn (VD: NH-7K4M92).", Toast.LENGTH_SHORT).show()
                return
            }
        } else if (q.length < 2) {
            Toast.makeText(context, "Vui lòng nhập ít nhất 2 ký tự tên hiển thị.", Toast.LENGTH_SHORT).show()
            return
        }
        scope.launch {
            isSearching = true
            searchPerformed = true
            val res = NihonlishBackendClient.searchSocialUsers(q, mode = searchMode)
            isSearching = false
            res.onSuccess { list ->
                searchResults = list
            }.onFailure { err ->
                searchResults = emptyList()
                Toast.makeText(context, err.message ?: "Không thể tìm kiếm lúc này.", Toast.LENGTH_SHORT).show()
            }
        }
    }

    LaunchedEffect(Unit) {
        TtsManager.init(context)
        SoundEffectManager.init(context)
        loadOverview(forceRefresh = true)
        if (selectedTab == 2) loadInboxAndMarkRead()
    }

    LaunchedEffect(selectedTab) {
        if (selectedTab == 2 && inboxItems.isEmpty() && !isLoadingInbox) {
            loadInboxAndMarkRead()
        }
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
                title = "Bạn bè & Hộp thư",
                jpCaption = "仲間",
                onNavigateBack = onNavigateBack,
                actions = {
                    NihonStyleIconButton(
                        onClick = {
                            loadOverview(forceRefresh = true)
                            if (selectedTab == 2) loadInboxAndMarkRead()
                        },
                        size = 36.dp
                    ) {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = "Làm mới",
                            tint = GoldAccent,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }
            )

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // ── Friend Code + Search Card ───────────────────────────
                NihonStyleCard(
                    borderColor = GoldAccent.copy(alpha = 0.55f),
                    accentStripeColor = GoldAccent,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Mã kết bạn của bạn",
                                    color = TextSecondary,
                                    fontSize = 11.5.sp
                                )
                                Text(
                                    text = overview?.myFriendCode?.ifBlank { "Đang tạo..." } ?: "Đang tải...",
                                    color = GoldAccent,
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontFamily = NotoSansJP
                                )
                            }
                            val code = overview?.myFriendCode.orEmpty()
                            if (code.isNotBlank()) {
                                NihonStyleOutlinedButton(
                                    onClick = {
                                        clipboard.setText(AnnotatedString(code))
                                        SoundEffectManager.playButtonClickSound()
                                        Toast.makeText(context, "Đã sao chép mã kết bạn $code!", Toast.LENGTH_SHORT).show()
                                    },
                                    borderColor = GoldAccent.copy(alpha = 0.72f),
                                    contentColor = GoldAccent
                                ) {
                                    Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(14.dp))
                                    Spacer(modifier = Modifier.width(5.dp))
                                    Text("Sao chép", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }

                        HorizontalDivider(color = CardBorder, thickness = 0.7.dp)

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            NihonStyleFilterChip(
                                selected = searchMode == "code",
                                onClick = {
                                    if (searchMode != "code") {
                                        searchMode = "code"
                                        searchQuery = ""
                                        searchPerformed = false
                                        searchResults = emptyList()
                                    }
                                    SoundEffectManager.playButtonClickSound()
                                },
                                label = "Tìm theo mã",
                                accent = GoldAccent,
                                modifier = Modifier.weight(1f)
                            )
                            NihonStyleFilterChip(
                                selected = searchMode == "name",
                                onClick = {
                                    if (searchMode != "name") {
                                        searchMode = "name"
                                        searchQuery = ""
                                        searchPerformed = false
                                        searchResults = emptyList()
                                    }
                                    SoundEffectManager.playButtonClickSound()
                                },
                                label = "Tìm theo tên",
                                accent = SakuraPink,
                                modifier = Modifier.weight(1f)
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            NihonStyleSearchField(
                                value = searchQuery,
                                onValueChange = {
                                    searchQuery = it
                                    if (it.isBlank()) {
                                        searchPerformed = false
                                        searchResults = emptyList()
                                    }
                                },
                                placeholder = if (searchMode == "code") {
                                    "Nhập mã kết bạn (VD: NH-7K4M92)"
                                } else {
                                    "Nhập tên hiển thị (có hoặc không dấu)"
                                },
                                onSearch = { runSearch() },
                                modifier = Modifier.weight(1f)
                            )
                            NihonStyleButton(
                                onClick = { runSearch() },
                                containerColor = NihonRedLight,
                                contentColor = Color.White,
                                enabled = !isSearching
                            ) {
                                if (isSearching) {
                                    CircularProgressIndicator(
                                        color = Color.White,
                                        strokeWidth = 2.dp,
                                        modifier = Modifier.size(15.dp)
                                    )
                                } else {
                                    Icon(Icons.Default.Search, contentDescription = "Tìm", modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Tìm", fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }

                        if (searchPerformed && !isSearching) {
                            if (searchResults.isEmpty()) {
                                Text(
                                    text = if (searchMode == "code") {
                                        "Không tìm thấy mã kết bạn này. Hãy kiểm tra đúng 6 ký tự sau NH- nhé."
                                    } else {
                                        "Không tìm thấy người học có tên này. Hãy thử gõ ngắn hơn hoặc không dấu."
                                    },
                                    color = TextSecondary,
                                    fontSize = 12.sp,
                                    modifier = Modifier.padding(top = 2.dp)
                                )
                            } else {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    searchResults.forEach { item ->
                                        Surface(
                                            shape = RoundedCornerShape(nihonStyleCornerRadius(false)),
                                            color = InkMedium,
                                            border = BorderStroke(0.9.dp, CardBorder),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clickable { onNavigateToPublicProfile(item.uid) }
                                        ) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(horizontal = 10.dp, vertical = 9.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                                            ) {
                                                SocialAvatar(
                                                    avatarUrl = item.avatarUrl,
                                                    photoUrl = item.photoUrl,
                                                    frameId = item.equippedFrameId,
                                                    size = 44.dp
                                                )
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(
                                                        text = item.displayName,
                                                        color = TextPrimary,
                                                        fontSize = 13.5.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                    Text(
                                                        text = if (item.friendCode.isNotBlank()) {
                                                            "${item.studyLevel} · ${item.friendCode}"
                                                        } else {
                                                            item.studyLevel
                                                        },
                                                        color = TextSecondary,
                                                        fontSize = 11.sp
                                                    )
                                                }
                                                if (item.relationship == "none") {
                                                    NihonStyleButton(
                                                        onClick = {
                                                            if (isBusy) return@NihonStyleButton
                                                            scope.launch {
                                                                isBusy = true
                                                                val res = NihonlishBackendClient.sendFriendRequest(item.uid)
                                                                isBusy = false
                                                                res.onSuccess { updated ->
                                                                    overview = updated
                                                                    searchResults = searchResults.map {
                                                                        if (it.uid == item.uid) it.copy(relationship = "outgoing") else it
                                                                    }
                                                                    SoundEffectManager.playCollectSound()
                                                                    Toast.makeText(context, "Đã gửi lời mời kết bạn!", Toast.LENGTH_SHORT).show()
                                                                }.onFailure { err ->
                                                                    Toast.makeText(context, err.message ?: "Không thể gửi lời mời.", Toast.LENGTH_SHORT).show()
                                                                }
                                                            }
                                                        },
                                                        containerColor = NihonRedLight,
                                                        contentColor = Color.White,
                                                        enabled = !isBusy
                                                    ) {
                                                        Icon(Icons.Default.PersonAdd, contentDescription = null, modifier = Modifier.size(14.dp))
                                                        Spacer(modifier = Modifier.width(4.dp))
                                                        Text("Kết bạn", fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                                                    }
                                                } else {
                                                    NihonStyleBadge(
                                                        text = relationshipLabelVi(item.relationship),
                                                        accent = if (item.relationship == "friend") SuccessGreen else GoldAccent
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

                // ── 3 Tabs: Bạn bè · Lời mời · Hộp thư ──────────────────
                val friendsCount = overview?.friends?.size ?: 0
                val incomingCount = overview?.incomingRequests?.size ?: 0
                val unreadCount = overview?.unreadInboxCount ?: 0

                NihonStyleTabBar(
                    tabs = listOf(
                        NihonTabItem(label = "Bạn bè", badge = friendsCount.takeIf { it > 0 }?.toString()),
                        NihonTabItem(label = "Lời mời", badge = incomingCount.takeIf { it > 0 }?.toString()),
                        NihonTabItem(label = "Hộp thư", badge = unreadCount.takeIf { it > 0 }?.toString())
                    ),
                    selectedIndex = selectedTab,
                    onSelectTab = {
                        selectedTab = it
                        SoundEffectManager.playButtonClickSound()
                    },
                    modifier = Modifier.fillMaxWidth()
                )

                if (isLoadingOverview && overview == null) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 32.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(color = GoldAccent)
                    }
                } else {
                    when (selectedTab) {
                        // ── Tab 0: Bạn bè ───────────────────────────────────
                        0 -> {
                            val friends = overview?.friends.orEmpty()
                            if (friends.isEmpty()) {
                                NihonStyleCard(modifier = Modifier.fillMaxWidth()) {
                                    Text(
                                        text = "Bạn chưa có bạn học nào.\nHãy chia sẻ mã kết bạn hoặc tìm bạn bằng tên ở ô phía trên, hoặc chạm vào người chơi khác trên Giá buộc quẻ Omikuji!",
                                        color = TextSecondary,
                                        fontSize = 12.5.sp,
                                        textAlign = TextAlign.Center,
                                        lineHeight = 19.sp,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(20.dp)
                                    )
                                }
                            } else {
                                friends.forEach { friend ->
                                    val titleItem = profileTitleById(friend.equippedTitleId)
                                    NihonStyleCard(
                                        borderColor = CardBorder,
                                        onClick = { onNavigateToPublicProfile(friend.uid) },
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 12.dp, vertical = 10.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            SocialAvatar(
                                                avatarUrl = friend.avatarUrl,
                                                photoUrl = friend.photoUrl,
                                                frameId = friend.equippedFrameId,
                                                size = 50.dp
                                            )
                                            Column(
                                                modifier = Modifier.weight(1f),
                                                verticalArrangement = Arrangement.spacedBy(2.dp)
                                            ) {
                                                Text(
                                                    text = friend.displayName,
                                                    color = TextPrimary,
                                                    fontSize = 14.5.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                if (titleItem != null) {
                                                    Text(
                                                        text = "${titleItem.titleJp} · ${titleItem.titleVi}",
                                                        color = titleItem.accent,
                                                        fontSize = 11.sp,
                                                        fontWeight = FontWeight.SemiBold,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }
                                                Text(
                                                    text = "${friend.studyLevel} · Chuỗi ${friend.streak} ngày · ${friend.totalPoints} đ",
                                                    color = TextSecondary,
                                                    fontSize = 11.5.sp
                                                )
                                            }
                                            NihonStyleIconButton(
                                                onClick = {
                                                    postcardTarget = Triple(friend.uid, friend.displayName, "cheer")
                                                },
                                                size = 38.dp
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.MailOutline,
                                                    contentDescription = "Gửi thiệp tiếng Nhật",
                                                    tint = SakuraPink,
                                                    modifier = Modifier.size(19.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // ── Tab 1: Lời mời ──────────────────────────────────
                        1 -> {
                            val incoming = overview?.incomingRequests.orEmpty()
                            val outgoing = overview?.outgoingRequests.orEmpty()
                            if (incoming.isEmpty() && outgoing.isEmpty()) {
                                NihonStyleCard(modifier = Modifier.fillMaxWidth()) {
                                    Text(
                                        text = "Hiện không có lời mời kết bạn nào đang chờ.",
                                        color = TextSecondary,
                                        fontSize = 12.5.sp,
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(20.dp)
                                    )
                                }
                            } else {
                                if (incoming.isNotEmpty()) {
                                    NihonStyleSectionHeader(title = "Lời mời nhận được", jpCaption = "受信")
                                    incoming.forEach { req ->
                                        NihonStyleCard(
                                            borderColor = SakuraPink.copy(alpha = 0.55f),
                                            onClick = { onNavigateToPublicProfile(req.uid) },
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Column(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(12.dp),
                                                verticalArrangement = Arrangement.spacedBy(10.dp)
                                            ) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                                ) {
                                                    SocialAvatar(
                                                        avatarUrl = req.avatarUrl,
                                                        photoUrl = req.photoUrl,
                                                        frameId = req.equippedFrameId,
                                                        size = 46.dp
                                                    )
                                                    Column(modifier = Modifier.weight(1f)) {
                                                        Text(
                                                            text = req.displayName,
                                                            color = TextPrimary,
                                                            fontSize = 14.sp,
                                                            fontWeight = FontWeight.Bold,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis
                                                        )
                                                        Text(
                                                            text = "${req.studyLevel} · ${req.friendCode}",
                                                            color = TextSecondary,
                                                            fontSize = 11.5.sp
                                                        )
                                                    }
                                                }
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                                ) {
                                                    NihonStyleButton(
                                                        onClick = {
                                                            if (isBusy) return@NihonStyleButton
                                                            scope.launch {
                                                                isBusy = true
                                                                val res = NihonlishBackendClient.respondFriendRequest(req.uid, true)
                                                                isBusy = false
                                                                res.onSuccess { updated ->
                                                                    overview = updated
                                                                    SoundEffectManager.playCollectSound()
                                                                    Toast.makeText(context, "Đã kết bạn với ${req.displayName}!", Toast.LENGTH_SHORT).show()
                                                                }.onFailure { err ->
                                                                    Toast.makeText(context, err.message ?: "Lỗi xử lý lời mời.", Toast.LENGTH_SHORT).show()
                                                                }
                                                            }
                                                        },
                                                        containerColor = SuccessGreen,
                                                        contentColor = Color.White,
                                                        enabled = !isBusy,
                                                        modifier = Modifier.weight(1f)
                                                    ) {
                                                        Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(15.dp))
                                                        Spacer(modifier = Modifier.width(5.dp))
                                                        Text("Chấp nhận", fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
                                                    }
                                                    NihonStyleOutlinedButton(
                                                        onClick = {
                                                            if (isBusy) return@NihonStyleOutlinedButton
                                                            scope.launch {
                                                                isBusy = true
                                                                val res = NihonlishBackendClient.respondFriendRequest(req.uid, false)
                                                                isBusy = false
                                                                res.onSuccess { overview = it }
                                                            }
                                                        },
                                                        borderColor = CardBorder,
                                                        contentColor = TextSecondary,
                                                        enabled = !isBusy,
                                                        modifier = Modifier.weight(1f)
                                                    ) {
                                                        Icon(Icons.Default.Close, contentDescription = null, modifier = Modifier.size(15.dp))
                                                        Spacer(modifier = Modifier.width(5.dp))
                                                        Text("Từ chối", fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }

                                if (outgoing.isNotEmpty()) {
                                    NihonStyleSectionHeader(title = "Đã gửi lời mời", jpCaption = "送信")
                                    outgoing.forEach { req ->
                                        NihonStyleCard(
                                            onClick = { onNavigateToPublicProfile(req.uid) },
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                                            ) {
                                                SocialAvatar(
                                                    avatarUrl = req.avatarUrl,
                                                    photoUrl = req.photoUrl,
                                                    frameId = req.equippedFrameId,
                                                    size = 44.dp
                                                )
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(
                                                        text = req.displayName,
                                                        color = TextPrimary,
                                                        fontSize = 14.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                    Text(
                                                        text = "${req.studyLevel} · ${req.friendCode}",
                                                        color = TextSecondary,
                                                        fontSize = 11.sp
                                                    )
                                                }
                                                NihonStyleOutlinedButton(
                                                    onClick = {
                                                        if (isBusy) return@NihonStyleOutlinedButton
                                                        scope.launch {
                                                            isBusy = true
                                                            val res = NihonlishBackendClient.cancelFriendRequest(req.uid)
                                                            isBusy = false
                                                            res.onSuccess {
                                                                overview = it
                                                                Toast.makeText(context, "Đã hủy lời mời.", Toast.LENGTH_SHORT).show()
                                                            }
                                                        }
                                                    },
                                                    borderColor = CardBorder,
                                                    contentColor = TextSecondary,
                                                    enabled = !isBusy
                                                ) {
                                                    Text("Hủy", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // ── Tab 2: Hộp thư bưu thiếp tiếng Nhật ────────────
                        2 -> {
                            if (isLoadingInbox) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 28.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    CircularProgressIndicator(color = GoldAccent)
                                }
                            } else if (inboxItems.isEmpty()) {
                                NihonStyleCard(modifier = Modifier.fillMaxWidth()) {
                                    Text(
                                        text = "ポスト · Hộp thư đang trống.\nHãy gửi một tấm thiệp cổ vũ tiếng Nhật cho bạn bè nhé!",
                                        color = TextSecondary,
                                        fontSize = 12.5.sp,
                                        textAlign = TextAlign.Center,
                                        lineHeight = 19.sp,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(20.dp)
                                    )
                                }
                            } else {
                                inboxItems.forEach { card ->
                                    NihonStyleCard(
                                        borderColor = if (!card.read) SakuraPink.copy(alpha = 0.7f) else CardBorder,
                                        accentStripeColor = if (!card.read) SakuraPink else GoldAccent,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(12.dp),
                                            verticalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clickable { onNavigateToPublicProfile(card.fromUid) },
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                                            ) {
                                                SocialAvatar(
                                                    avatarUrl = card.fromAvatarUrl,
                                                    photoUrl = card.fromPhotoUrl,
                                                    frameId = card.fromFrameId,
                                                    size = 42.dp
                                                )
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(
                                                        text = card.fromDisplayName,
                                                        color = TextPrimary,
                                                        fontSize = 13.5.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                    Text(
                                                        text = formatRelativePostcardTime(card.sentAt),
                                                        color = TextSecondary,
                                                        fontSize = 11.sp
                                                    )
                                                }
                                                if (!card.read) {
                                                    NihonStyleBadge(text = "Mới", accent = SakuraPink)
                                                }
                                            }

                                            Surface(
                                                shape = RoundedCornerShape(8.dp),
                                                color = InkMedium,
                                                border = BorderStroke(0.8.dp, GoldAccent.copy(alpha = 0.38f)),
                                                modifier = Modifier.fillMaxWidth()
                                            ) {
                                                Column(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .padding(10.dp),
                                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                                ) {
                                                    Text(
                                                        text = card.jp,
                                                        color = TextPrimary,
                                                        fontSize = 15.sp,
                                                        fontWeight = FontWeight.ExtraBold,
                                                        fontFamily = NotoSansJP
                                                    )
                                                    if (card.kana.isNotBlank() && card.kana != card.jp) {
                                                        Text(
                                                            text = card.kana,
                                                            color = SakuraPink,
                                                            fontSize = 11.5.sp,
                                                            fontFamily = NotoSansJP
                                                        )
                                                    }
                                                    Text(
                                                        text = card.vi,
                                                        color = TextSecondary,
                                                        fontSize = 12.sp
                                                    )
                                                }
                                            }

                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                NihonStyleIconButton(
                                                    onClick = { TtsManager.speak(context, card.jp, card.kana, 1.0f) },
                                                    size = 34.dp
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                                                        contentDescription = "Nghe phát âm",
                                                        tint = GoldAccent,
                                                        modifier = Modifier.size(17.dp)
                                                    )
                                                }
                                                NihonStyleOutlinedButton(
                                                    onClick = {
                                                        postcardTarget = Triple(card.fromUid, card.fromDisplayName, "reply")
                                                    },
                                                    borderColor = SakuraPink.copy(alpha = 0.72f),
                                                    contentColor = SakuraPink
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.AutoMirrored.Filled.Reply,
                                                        contentDescription = null,
                                                        modifier = Modifier.size(14.dp)
                                                    )
                                                    Spacer(modifier = Modifier.width(5.dp))
                                                    Text("Đáp lại nhanh", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
            }
        }
    }

    postcardTarget?.let { (uid, name, cat) ->
        SocialPostcardDialog(
            targetUid = uid,
            targetName = name,
            initialCategory = cat,
            onDismiss = { postcardTarget = null }
        )
    }
}
