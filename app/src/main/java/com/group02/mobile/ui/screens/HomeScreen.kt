package com.group02.mobile.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Assistant
import androidx.compose.material.icons.filled.ExitToApp
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Book
import androidx.compose.material.icons.filled.Leaderboard
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import coil.compose.AsyncImage
import com.group02.mobile.R
import com.group02.mobile.ui.theme.*
import com.group02.mobile.viewmodel.AuthViewModel
import com.group02.mobile.viewmodel.ReviewViewModel

@Composable
fun HomeScreen(
    viewModel: AuthViewModel,
    reviewViewModel: ReviewViewModel,
    onNavigateToSetupProfile: () -> Unit,
    onNavigateToProfile: () -> Unit,
    onNavigateToAlphabet: () -> Unit,
    onNavigateToKanjiList: (String?) -> Unit,
    onNavigateToDictionary: (String?) -> Unit,
    onNavigateToNotificationSetting: () -> Unit,
    onNavigateToReview: () -> Unit,
    onNavigateToDailyLesson: () -> Unit,
    onNavigateToGrammarList: () -> Unit,
    onNavigateToGrammarLevel: (String) -> Unit,
    onNavigateToAiChat: () -> Unit,
    onNavigateToReadingPractice: () -> Unit,
    onNavigateToDashboard: () -> Unit,
    onNavigateToTranslation: () -> Unit,
    onNavigateToObjectScan: () -> Unit,
    onNavigateToPractice: () -> Unit,
    onSignOut: () -> Unit,
    completedLessonsCount: Int = 0,
    totalLessonsCount: Int = 79,
    onNavigateToCurriculum: () -> Unit = {}
) {
    val reviewViewModel: com.group02.mobile.viewmodel.ReviewViewModel = androidx.lifecycle.viewmodel.compose.viewModel()
    val dashboardViewModel: com.group02.mobile.viewmodel.DashboardViewModel = androidx.lifecycle.viewmodel.compose.viewModel()
    val wordsToReview by reviewViewModel.wordsToReview.collectAsState()
    val newWordsToday by reviewViewModel.newWordsToday.collectAsState()
    val dailyNewWords by reviewViewModel.dailyNewWords.collectAsState()
    val learnedDailyWordIds by reviewViewModel.learnedDailyWordIds.collectAsState()
    
    val userProgress by dashboardViewModel.userProgress.collectAsState()
    val learnedWordsCount by dashboardViewModel.learnedWordsCount.collectAsState()
    
    val uiState by viewModel.uiState.collectAsState()
    val userAccount = uiState.userAccount
    val userProfile = uiState.userProfile
    var menuExpanded by remember { mutableStateOf(false) }

    // Fetch user profile when entering home
    LaunchedEffect(Unit) {
        viewModel.fetchUserProfile()
        reviewViewModel.startLearnedWordsSync()
        reviewViewModel.fetchDailyPlan()
        reviewViewModel.fetchDailyNewWords()
        dashboardViewModel.loadStats()
    }

    LaunchedEffect(userProfile?.studyLevel) {
        if (userProfile != null) {
            reviewViewModel.fetchDailyNewWords()
        }
    }

    // Check if profile is completed (profileCompleted lives in UserAccount)
    LaunchedEffect(userAccount) {
        if (userAccount != null && !userAccount.profileCompleted) {
            onNavigateToSetupProfile()
        }
    }

    if (uiState.isLoading || userAccount == null || userProfile == null || !userAccount.profileCompleted) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(InkBlack),
            contentAlignment = Alignment.Center
        ) {
            CircularProgressIndicator(color = NihonRedLight)
        }
    } else {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(InkBlack)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
            ) {
                // --- TOP BAR WITH AVATAR ---
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding() // Apply padding directly to the row to be more precise
                        .padding(horizontal = 20.dp, vertical = 8.dp), // Reduced vertical padding from 16.dp to 8.dp
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Nihonlish",
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary,
                        fontFamily = NotoSansJP,
                        letterSpacing = 1.sp
                    )

                    // Circular Avatar Button
                    Box(modifier = Modifier.wrapContentSize()) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(InkDark)
                                .border(1.5.dp, NihonRedLight, CircleShape)
                                .clickable { menuExpanded = true },
                            contentAlignment = Alignment.Center
                        ) {
                            if (userProfile.avatarUrl.isNotEmpty()) {
                                AsyncImage(
                                    model = userProfile.avatarUrl,
                                    contentDescription = "Avatar",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize().clip(CircleShape)
                                )
                            } else {
                                Text(
                                    text = safeAvatar(userProfile.photoUrl),
                                    fontSize = 24.sp
                                )
                            }
                        }

                        // Dropdown Combo
                        DropdownMenu(
                            expanded = menuExpanded,
                            onDismissRequest = { menuExpanded = false },
                            modifier = Modifier
                                .background(InkDark)
                                .border(1.dp, CardBorder, RoundedCornerShape(8.dp))
                        ) {
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = "Xem thông tin",
                                        color = TextPrimary,
                                        fontFamily = NotoSansJP
                                    )
                                },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Default.Person,
                                        contentDescription = null,
                                        tint = SakuraPink
                                    )
                                },
                                onClick = {
                                    menuExpanded = false
                                    onNavigateToProfile()
                                }
                            )
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = "Tiến trình học tập",
                                        color = TextPrimary,
                                        fontFamily = NotoSansJP
                                    )
                                },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Default.Leaderboard,
                                        contentDescription = null,
                                        tint = SakuraPink
                                    )
                                },
                                onClick = {
                                    menuExpanded = false
                                    onNavigateToDashboard()
                                }
                            )
                            /* Temporarily hide AI Assistant button
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = "Trợ lý AI",
                                        color = TextPrimary,
                                        fontFamily = NotoSansJP
                                    )
                                },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Default.Assistant,
                                        contentDescription = null,
                                        tint = SakuraPink
                                    )
                                },
                                onClick = {
                                    menuExpanded = false
                                    onNavigateToAiChat()
                                }
                            )
                            */
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = "Nhắc nhở học tập",
                                        color = NihonRedLight,
                                        fontFamily = NotoSansJP
                                    )
                                },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Default.Notifications,
                                        contentDescription = null,
                                        tint = SakuraPink
                                    )
                                },
                                onClick = {
                                    menuExpanded = false
                                    onNavigateToNotificationSetting()
                                }
                            )
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = "Đăng xuất",
                                        color = NihonRedLight,
                                        fontFamily = NotoSansJP
                                    )
                                },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Default.ExitToApp,
                                        contentDescription = null,
                                        tint = NihonRedLight
                                    )
                                },
                                onClick = {
                                    menuExpanded = false
                                    onSignOut()
                                }
                            )
                        }
                    }
                }

                // --- MAIN CONTENT ---
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .padding(horizontal = 24.dp)
                            .verticalScroll(rememberScrollState())
                    ) {
                        Text(
                            text = "日",
                            fontSize = 84.sp,
                            color = NihonRedLight,
                            fontFamily = NotoSansJP,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            text = "Chào mừng, ${userAccount.displayName}!",
                            fontSize = 24.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextPrimary,
                            fontFamily = NotoSansJP,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "Mục tiêu của bạn: ${userProfile.studyLevel.ifBlank { "Chưa xác định" }}",
                            fontSize = 16.sp,
                            color = SakuraPink,
                            fontFamily = NotoSansJP,
                            fontWeight = FontWeight.Medium
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            text = "日本語を楽しく学ぼう",
                            fontSize = 14.sp,
                            color = TextSecondary,
                            fontFamily = NotoSansJP,
                            letterSpacing = 2.sp
                        )
                        Spacer(modifier = Modifier.height(16.dp))

                        // --- QUICK STATS CARD ---
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onNavigateToDashboard() },
                            shape = RoundedCornerShape(12.dp),
                            colors = CardDefaults.cardColors(containerColor = InkDark),
                            border = BorderStroke(1.dp, CardBorder)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Image(
                                        painter = painterResource(id = R.drawable.streak_flame_hero),
                                        contentDescription = null,
                                        contentScale = ContentScale.Fit,
                                        modifier = Modifier.size(26.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "Chuỗi học: ",
                                        color = TextSecondary,
                                        fontSize = 14.sp,
                                        fontFamily = NotoSansJP,
                                        fontWeight = FontWeight.Medium
                                    )
                                    Text(
                                        text = "${userProgress?.streak ?: 0} ngày",
                                        color = TextPrimary,
                                        fontSize = 14.sp,
                                        fontFamily = NotoSansJP,
                                        fontWeight = FontWeight.Bold
                                    )
                                }

                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Default.Book,
                                        contentDescription = null,
                                        tint = GoldAccent,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "Đã học: ",
                                        color = TextSecondary,
                                        fontSize = 14.sp,
                                        fontFamily = NotoSansJP,
                                        fontWeight = FontWeight.Medium
                                    )
                                    Text(
                                        text = "$learnedWordsCount từ",
                                        color = TextPrimary,
                                        fontSize = 14.sp,
                                        fontFamily = NotoSansJP,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(16.dp))
                        
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            colors = CardDefaults.cardColors(containerColor = InkDark),
                            border = BorderStroke(1.dp, CardBorder)
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp)
                            ) {
                                Text(
                                    text = "Kế hoạch học tập hôm nay",
                                    color = SakuraPink,
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = NotoSansJP
                                )
                                Spacer(modifier = Modifier.height(12.dp))
                                // Row 1: stats
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceEvenly
                                ) {
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        val remainingCount = (dailyNewWords.size - learnedDailyWordIds.size).coerceAtLeast(0)
                                        Text(
                                            text = "$remainingCount",
                                            color = GoldAccent,
                                            fontSize = 24.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = "Từ cần học hôm nay",
                                            color = TextSecondary,
                                            fontSize = 12.sp,
                                            textAlign = TextAlign.Center
                                        )
                                    }
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Text(
                                            text = "$newWordsToday",
                                            color = TextPrimary,
                                            fontSize = 24.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = "Đã học hôm nay",
                                            color = TextSecondary,
                                            fontSize = 12.sp
                                        )
                                    }
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Text(
                                            text = "${wordsToReview.size}",
                                            color = NihonRedLight,
                                            fontSize = 24.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = "Cần ôn",
                                            color = TextSecondary,
                                            fontSize = 12.sp
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.height(12.dp))
                                // Row 2: action buttons
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Button(
                                        onClick = onNavigateToDailyLesson,
                                        enabled = dailyNewWords.isNotEmpty(),
                                        modifier = Modifier.weight(1f),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = GoldAccent,
                                            contentColor = InkDark,
                                            disabledContainerColor = InkLight,
                                            disabledContentColor = TextSecondary
                                        ),
                                        shape = RoundedCornerShape(8.dp)
                                    ) {
                                        Text("Học từ mới", fontWeight = FontWeight.Bold)
                                    }
                                    Button(
                                        onClick = onNavigateToReview,
                                        enabled = wordsToReview.isNotEmpty(),
                                        modifier = Modifier.weight(1f),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = NihonRedLight,
                                            contentColor = TextPrimary,
                                            disabledContainerColor = InkLight,
                                            disabledContentColor = TextSecondary
                                        ),
                                        shape = RoundedCornerShape(8.dp)
                                    ) {
                                        Text("Ôn tập", fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                        
                        Spacer(modifier = Modifier.height(24.dp))

                        // --- N5 STRUCTURED CURRICULUM HERO CARD ---
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onNavigateToCurriculum() },
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = InkDark),
                            border = BorderStroke(1.5.dp, GoldAccent.copy(alpha = 0.7f))
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        modifier = Modifier.weight(1f),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(48.dp)
                                                .clip(RoundedCornerShape(12.dp))
                                                .background(GoldAccent.copy(alpha = 0.16f)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = "道",
                                                fontSize = 24.sp,
                                                color = GoldAccent,
                                                fontWeight = FontWeight.Bold,
                                                fontFamily = NotoSansJP
                                            )
                                        }
                                        Spacer(modifier = Modifier.width(12.dp))
                                        Column {
                                            Text(
                                                text = "Lộ trình học N5",
                                                color = GoldAccent,
                                                fontSize = 18.sp,
                                                fontWeight = FontWeight.Bold,
                                                fontFamily = NotoSansJP
                                            )
                                            Text(
                                                text = "22 chủ đề · $totalLessonsCount bài học từ cơ bản đến N5",
                                                color = TextSecondary,
                                                fontSize = 12.sp,
                                                fontFamily = NotoSansJP
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Text(
                                        text = "$completedLessonsCount/$totalLessonsCount",
                                        color = TextPrimary,
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                                Spacer(modifier = Modifier.height(10.dp))
                                val currProgress = if (totalLessonsCount <= 0) 0f else (completedLessonsCount.toFloat() / totalLessonsCount).coerceIn(0f, 1f)
                                LinearProgressIndicator(
                                    progress = { currProgress },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(6.dp)
                                        .clip(RoundedCornerShape(3.dp)),
                                    color = GoldAccent,
                                    trackColor = InkLight,
                                    gapSize = 0.dp,
                                    drawStopIndicator = {}
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(24.dp))

                        // --- MY LESSONS SECTION ---
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.Start
                        ) {
                            Text(
                                text = "Bài học của tôi",
                                fontSize = 20.sp,
                                fontWeight = FontWeight.Bold,
                                color = TextPrimary,
                                fontFamily = NotoSansJP,
                                modifier = Modifier.padding(bottom = 16.dp)
                            )

                            val jlptLevel = extractJlptLevel(userProfile.studyLevel)

                            // Alphabet Card (Only for N5)
                            if (jlptLevel == "N5") {
                                LessonCard(
                                    title = "Bảng chữ cái",
                                    subtitle = "Hiragana & Katakana",
                                    jpText = "文字",
                                    color = SakuraPink,
                                    onClick = onNavigateToAlphabet
                                )
                                Spacer(modifier = Modifier.height(12.dp))
                            }

                            // Vocabulary Card
                            LessonCard(
                                title = "Từ vựng $jlptLevel",
                                subtitle = "Danh sách từ vựng $jlptLevel",
                                jpText = "語彙",
                                color = GoldAccent,
                                onClick = { onNavigateToDictionary(jlptLevel) }
                            )
                            Spacer(modifier = Modifier.height(12.dp))

                            // Kanji Card
                            LessonCard(
                                title = "Hán tự $jlptLevel",
                                subtitle = "Các chữ Hán $jlptLevel",
                                jpText = "漢字",
                                color = NihonRedLight,
                                onClick = { onNavigateToKanjiList(jlptLevel) }
                            )
                            Spacer(modifier = Modifier.height(12.dp))

                            // Grammar Card
                            LessonCard(
                                title = "Ngữ pháp $jlptLevel",
                                subtitle = "Cấu trúc ngữ pháp $jlptLevel",
                                jpText = "文法",
                                color = Color(0xFF64B5F6),
                                onClick = {
                                    onNavigateToGrammarLevel(jlptLevel)
                                }
                            )
                        }
                        
                        Spacer(modifier = Modifier.height(32.dp))

                        // --- PRACTICE SECTION ---
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.Start
                        ) {
                            Text(
                                text = "Luyện tập",
                                fontSize = 20.sp,
                                fontWeight = FontWeight.Bold,
                                color = TextPrimary,
                                fontFamily = NotoSansJP,
                                modifier = Modifier.padding(bottom = 16.dp)
                            )

                            LessonCard(
                                title = "Luyện tập",
                                subtitle = "Luyện tập từ vựng & đọc hiểu",
                                jpText = "練習",
                                color = Color(0xFF81C784), // Light green color
                                onClick = onNavigateToPractice
                            )
                        }

                        Spacer(modifier = Modifier.height(32.dp))
                    }
                }
            }
        }
    }
}

@Composable
fun LessonCard(
    title: String,
    subtitle: String,
    jpText: String,
    color: Color,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() },
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = InkDark),
        border = BorderStroke(1.dp, CardBorder)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(color.copy(alpha = 0.15f)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = jpText,
                    fontSize = 24.sp,
                    color = color,
                    fontWeight = FontWeight.Bold
                )
            }
            
            Spacer(modifier = Modifier.width(16.dp))
            
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    color = TextPrimary,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = NotoSansJP
                )
                Text(
                    text = subtitle,
                    color = TextSecondary,
                    fontSize = 14.sp,
                    fontFamily = NotoSansJP
                )
            }
            
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                contentDescription = null,
                tint = TextHint,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

fun extractJlptLevel(studyLevel: String): String {
    return when {
        studyLevel.contains("N1") -> "N1"
        studyLevel.contains("N2") -> "N2"
        studyLevel.contains("N3") -> "N3"
        studyLevel.contains("N4") -> "N4"
        else -> "N5"
    }
}
