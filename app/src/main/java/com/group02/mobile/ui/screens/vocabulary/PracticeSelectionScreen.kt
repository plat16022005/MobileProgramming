package com.group02.mobile.ui.screens.vocabulary

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.group02.mobile.data.model.practice.SmartPracticeMode
import com.group02.mobile.ui.theme.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PracticeSelectionScreen(
    initialLevel: String = "N5",
    onNavigateBack: () -> Unit,
    onNavigateToSmartPractice: (mode: String, level: String, count: Int) -> Unit = { _, _, _ -> },
    onNavigateToCustomPractice: () -> Unit,
    onNavigateToReadingPractice: () -> Unit,
    onNavigateToKanjiPractice: () -> Unit = {}
) {
    val levels = listOf("N5", "N4", "N3", "N2", "N1", "LEARNED")
    var selectedLevel by remember(initialLevel) {
        mutableStateOf(
            when {
                initialLevel.contains("1") -> "N1"
                initialLevel.contains("2") -> "N2"
                initialLevel.contains("3") -> "N3"
                initialLevel.contains("4") -> "N4"
                else -> "N5"
            }
        )
    }
    var selectedCount by remember { mutableIntStateOf(10) }

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    Text(
                        text = "Trung tâm Luyện tập",
                        fontFamily = NotoSansJP,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary,
                        fontSize = 20.sp
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Quay lại",
                            tint = TextPrimary
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = InkDark)
            )
        },
        containerColor = InkBlack
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Level / Scope & Session length selectors
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = InkDark),
                border = BorderStroke(1.dp, CardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Phạm vi & Số câu",
                        color = SakuraPink,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = NotoSansJP
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        levels.forEach { lvl ->
                            val isSel = selectedLevel == lvl
                            FilterChip(
                                selected = isSel,
                                onClick = { selectedLevel = lvl },
                                label = {
                                    Text(
                                        text = if (lvl == "LEARNED") "Từ đã học" else lvl,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = NihonRedLight,
                                    selectedLabelColor = TextPrimary,
                                    containerColor = InkMedium,
                                    labelColor = TextSecondary
                                ),
                                border = FilterChipDefaults.filterChipBorder(
                                    enabled = true,
                                    selected = isSel,
                                    borderColor = CardBorder,
                                    selectedBorderColor = NihonRedLight
                                )
                            )
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(10, 15, 20).forEach { cnt ->
                            val isSel = selectedCount == cnt
                            FilterChip(
                                selected = isSel,
                                onClick = { selectedCount = cnt },
                                label = {
                                    Text("$cnt câu", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = GoldAccent,
                                    selectedLabelColor = InkDark,
                                    containerColor = InkMedium,
                                    labelColor = TextSecondary
                                ),
                                border = FilterChipDefaults.filterChipBorder(
                                    enabled = true,
                                    selected = isSel,
                                    borderColor = CardBorder,
                                    selectedBorderColor = GoldAccent
                                )
                            )
                        }
                    }
                }
            }

            // Hero Mode: Mixed Challenge
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                        onNavigateToSmartPractice(SmartPracticeMode.MIXED.name, selectedLevel, selectedCount)
                    },
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = InkDark),
                border = BorderStroke(1.5.dp, GoldAccent.copy(alpha = 0.75f))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(54.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(GoldAccent.copy(alpha = 0.16f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = SmartPracticeMode.MIXED.jpBadge,
                            color = GoldAccent,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = NotoSansJP
                        )
                    }
                    Spacer(modifier = Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = SmartPracticeMode.MIXED.titleVi,
                            color = GoldAccent,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = NotoSansJP
                        )
                        Spacer(modifier = Modifier.height(3.dp))
                        Text(
                            text = SmartPracticeMode.MIXED.subtitleVi,
                            color = TextSecondary,
                            fontSize = 13.sp,
                            lineHeight = 18.sp
                        )
                    }
                }
            }

            // Specialized Active-Recall Modes (2-column grid)
            Text(
                text = "Luyện tập theo kỹ năng",
                color = TextPrimary,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = NotoSansJP
            )

            val gridModes = listOf(
                SmartPracticeMode.LISTENING to SakuraPink,
                SmartPracticeMode.CONTEXT_CLOZE to Color(0xFF52B788),
                SmartPracticeMode.CONJUGATION to Color(0xFF5BA4CF),
                SmartPracticeMode.GRAMMAR to Color(0xFF9B72CF),
                SmartPracticeMode.KANJI to NihonRedLight,
                SmartPracticeMode.SPEED_MATCH to GoldAccent
            )

            gridModes.chunked(2).forEach { rowItems ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    rowItems.forEach { (mode, accent) ->
                        PracticeModeTile(
                            mode = mode,
                            accent = accent,
                            modifier = Modifier.weight(1f),
                            onClick = {
                                onNavigateToSmartPractice(mode.name, selectedLevel, selectedCount)
                            }
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            Text(
                text = "Công cụ luyện nâng cao",
                color = TextPrimary,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = NotoSansJP
            )

            PracticeCard(
                title = "Luyện đọc phát âm (Micro)",
                subtitle = "Chấm điểm phát âm câu & từ vựng qua micro",
                jpText = "読む",
                onClick = onNavigateToReadingPractice,
                accentColor = GoldAccent
            )

            PracticeCard(
                title = "Luyện viết & Ôn tập Kanji",
                subtitle = "Ôn thẻ nhớ thông minh & chữ dễ nhầm",
                jpText = "書く",
                onClick = onNavigateToKanjiPractice,
                accentColor = NihonRedLight
            )

            PracticeCard(
                title = "Luyện tập tùy chỉnh",
                subtitle = "Từ kho từ cá nhân hoặc tệp danh sách từ",
                jpText = "練習",
                onClick = onNavigateToCustomPractice,
                accentColor = SakuraPink
            )

            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}

@Composable
private fun PracticeModeTile(
    mode: SmartPracticeMode,
    accent: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Card(
        modifier = modifier
            .height(136.dp)
            .clickable { onClick() },
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = InkDark),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.45f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(14.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = accent.copy(alpha = 0.16f)
            ) {
                Text(
                    text = mode.jpBadge,
                    color = accent,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = NotoSansJP,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                )
            }
            Column {
                Text(
                    text = mode.titleVi,
                    color = TextPrimary,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = NotoSansJP,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    lineHeight = 18.sp
                )
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = mode.subtitleVi,
                    color = TextSecondary,
                    fontSize = 11.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    lineHeight = 15.sp
                )
            }
        }
    }
}

@Composable
fun PracticeCard(
    title: String,
    subtitle: String,
    jpText: String,
    onClick: () -> Unit,
    accentColor: Color = SakuraPink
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
            Text(
                text = jpText,
                fontSize = 26.sp,
                color = accentColor,
                fontWeight = FontWeight.Bold,
                fontFamily = NotoSansJP
            )
            Spacer(modifier = Modifier.width(14.dp))
            Column {
                Text(
                    text = title,
                    color = TextPrimary,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = NotoSansJP
                )
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = subtitle,
                    color = TextSecondary,
                    fontSize = 13.sp,
                    fontFamily = NotoSansJP
                )
            }
        }
    }
}
