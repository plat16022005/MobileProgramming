package com.group02.mobile.ui.screens.curriculum

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.group02.mobile.data.model.content.CurriculumLesson
import com.group02.mobile.data.model.content.CurriculumUnit
import com.group02.mobile.ui.theme.*
import com.group02.mobile.viewmodel.CurriculumViewModel
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CurriculumScreen(
    viewModel: CurriculumViewModel,
    onNavigateBack: () -> Unit,
    onLessonClick: (String) -> Unit,
    onUnitTestClick: (String) -> Unit = {}
) {
    val units by viewModel.units.collectAsState()
    val completedIds by viewModel.completedLessonIds.collectAsState()
    val completedUnitIds by viewModel.completedUnitIds.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    val totalLessons = remember(units) { units.sumOf { it.lessons.size } }
    val completedCount = remember(units, completedIds) {
        units.sumOf { u -> u.lessons.count { it.id in completedIds } }
    }

    fun isUnitUnlocked(unit: CurriculumUnit): Boolean {
        if (unit.unitOrder <= 1) return true
        val prev = units.firstOrNull { it.unitOrder == unit.unitOrder - 1 } ?: return true
        return prev.id in completedUnitIds
    }

    // Default expand highest unlocked unfinished unit
    var expandedUnitId by remember(units, completedUnitIds) {
        mutableStateOf(
            units.firstOrNull { u -> isUnitUnlocked(u) && u.id !in completedUnitIds }?.id
                ?: units.firstOrNull()?.id
        )
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    Text(
                        text = "Lộ trình học N5",
                        fontFamily = NotoSansJP,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary,
                        fontSize = 20.sp
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Quay lại", tint = TextPrimary)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = InkDark)
            )
        },
        containerColor = InkBlack
    ) { innerPadding ->
        if (isLoading && units.isEmpty()) {
            Box(
                modifier = Modifier.fillMaxSize().padding(innerPadding),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(color = GoldAccent)
            }
            return@Scaffold
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = InkDark),
                    border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.6f))
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Giáo trình N5 theo lộ trình",
                                    color = GoldAccent,
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = NotoSansJP
                                )
                                Text(
                                    text = "${units.size} chủ đề · $totalLessons bài · Đạt ≥70% bài kiểm tra tổng để mở Chương kế tiếp",
                                    color = TextSecondary,
                                    fontSize = 12.sp
                                )
                            }
                            Text(
                                text = "${completedUnitIds.size}/${units.size} Chương",
                                color = TextPrimary,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        val progress = if (totalLessons == 0) 0f else completedCount.toFloat() / totalLessons
                        LinearProgressIndicator(
                            progress = { progress },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(RoundedCornerShape(4.dp)),
                            color = GoldAccent,
                            trackColor = InkLight
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Đã hoàn thành $completedCount / $totalLessons bài học",
                            color = TextSecondary,
                            fontSize = 12.sp
                        )
                    }
                }
            }

            items(units, key = { it.id }) { unit ->
                val unlocked = isUnitUnlocked(unit)
                val unitPassed = unit.id in completedUnitIds
                UnitCard(
                    unit = unit,
                    completedIds = completedIds,
                    isUnlocked = unlocked,
                    isUnitPassed = unitPassed,
                    expanded = unlocked && expandedUnitId == unit.id,
                    onToggle = {
                        if (!unlocked) {
                            scope.launch {
                                snackbarHostState.showSnackbar(
                                    "Hoàn thành bài kiểm tra tổng Chương ${unit.unitOrder - 1} (≥70%) để mở khóa Chương này!"
                                )
                            }
                        } else {
                            expandedUnitId = if (expandedUnitId == unit.id) null else unit.id
                        }
                    },
                    onLessonClick = onLessonClick,
                    onUnitTestClick = {
                        val allLessonsDone = unit.lessons.isNotEmpty() && unit.lessons.all { it.id in completedIds }
                        if (allLessonsDone || unitPassed) {
                            onUnitTestClick(unit.id)
                        } else {
                            scope.launch {
                                snackbarHostState.showSnackbar(
                                    "Hãy hoàn thành tất cả ${unit.lessons.size} bài trong Chương này trước khi thi kiểm tra tổng!"
                                )
                            }
                        }
                    }
                )
            }
        }
    }
}

@Composable
private fun UnitCard(
    unit: CurriculumUnit,
    completedIds: Set<String>,
    isUnlocked: Boolean,
    isUnitPassed: Boolean,
    expanded: Boolean,
    onToggle: () -> Unit,
    onLessonClick: (String) -> Unit,
    onUnitTestClick: () -> Unit
) {
    val doneInUnit = unit.lessons.count { it.id in completedIds }
    val allLessonsDone = unit.lessons.isNotEmpty() && doneInUnit == unit.lessons.size

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .alpha(if (isUnlocked) 1f else 0.6f),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = InkDark),
        border = BorderStroke(
            1.dp,
            when {
                isUnitPassed -> SuccessGreen.copy(alpha = 0.75f)
                !isUnlocked -> CardBorder.copy(alpha = 0.5f)
                else -> CardBorder
            }
        )
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onToggle() }
                    .padding(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(
                            when {
                                isUnitPassed -> SuccessGreen.copy(alpha = 0.2f)
                                !isUnlocked -> InkLight
                                else -> NihonRedLight.copy(alpha = 0.16f)
                            }
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    if (!isUnlocked) {
                        Icon(
                            imageVector = Icons.Default.Lock,
                            contentDescription = "Đã khóa",
                            tint = TextHint,
                            modifier = Modifier.size(20.dp)
                        )
                    } else {
                        Text(
                            text = "${unit.unitOrder}",
                            color = if (isUnitPassed) SuccessGreen else NihonRedLight,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 16.sp
                        )
                    }
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = unit.titleVi,
                        color = if (isUnlocked) TextPrimary else TextSecondary,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = NotoSansJP
                    )
                    Text(
                        text = unit.titleJp,
                        color = if (isUnlocked) SakuraPink else TextHint,
                        fontSize = 12.sp,
                        fontFamily = NotoSansJP
                    )
                    Text(
                        text = when {
                            !isUnlocked -> "Hoàn thành kiểm tra tổng Chương ${unit.unitOrder - 1} để mở khóa"
                            isUnitPassed -> "Đã vượt qua kiểm tra tổng · $doneInUnit/${unit.lessons.size} bài"
                            else -> "$doneInUnit/${unit.lessons.size} bài hoàn thành"
                        },
                        color = when {
                            isUnitPassed -> SuccessGreen
                            !isUnlocked -> TextHint
                            else -> TextSecondary
                        },
                        fontSize = 12.sp
                    )
                }
                Icon(
                    imageVector = when {
                        !isUnlocked -> Icons.Default.Lock
                        expanded -> Icons.Default.ExpandLess
                        else -> Icons.Default.ExpandMore
                    },
                    contentDescription = null,
                    tint = if (isUnlocked) TextSecondary else TextHint,
                    modifier = Modifier.size(if (isUnlocked) 24.dp else 18.dp)
                )
            }

            AnimatedVisibility(visible = expanded) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 14.dp, end = 14.dp, bottom = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (unit.descriptionVi.isNotBlank()) {
                        Text(
                            text = unit.descriptionVi,
                            color = TextSecondary,
                            fontSize = 13.sp,
                            lineHeight = 18.sp
                        )
                    }
                    unit.lessons.forEach { lesson ->
                        LessonRow(
                            lesson = lesson,
                            isCompleted = lesson.id in completedIds,
                            onClick = { onLessonClick(lesson.id) }
                        )
                    }

                    // Unit Mastery Test Card
                    val testReady = allLessonsDone || isUnitPassed
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onUnitTestClick() },
                        shape = RoundedCornerShape(12.dp),
                        color = when {
                            isUnitPassed -> SuccessGreen.copy(alpha = 0.16f)
                            allLessonsDone -> GoldAccent.copy(alpha = 0.18f)
                            else -> InkMedium
                        },
                        border = BorderStroke(
                            1.2.dp,
                            when {
                                isUnitPassed -> SuccessGreen
                                allLessonsDone -> GoldAccent
                                else -> CardBorder
                            }
                        )
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = when {
                                    isUnitPassed -> Icons.Default.CheckCircle
                                    allLessonsDone -> Icons.Default.Quiz
                                    else -> Icons.Default.Lock
                                },
                                contentDescription = null,
                                tint = when {
                                    isUnitPassed -> SuccessGreen
                                    allLessonsDone -> GoldAccent
                                    else -> TextHint
                                },
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Bài kiểm tra tổng kết Chương ${unit.unitOrder}",
                                    color = when {
                                        isUnitPassed -> SuccessGreen
                                        allLessonsDone -> GoldAccent
                                        else -> TextSecondary
                                    },
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = NotoSansJP
                                )
                                Text(
                                    text = when {
                                        isUnitPassed -> "Đã đạt yêu cầu · Chạm để thi lại"
                                        allLessonsDone -> "Sẵn sàng thi (15 câu · đạt ≥70% để mở Chương ${unit.unitOrder + 1})"
                                        else -> "Hoàn thành $doneInUnit/${unit.lessons.size} bài để mở khóa"
                                    },
                                    color = TextSecondary,
                                    fontSize = 12.sp
                                )
                            }
                            if (testReady) {
                                Icon(
                                    imageVector = Icons.Default.PlayArrow,
                                    contentDescription = "Bắt đầu thi",
                                    tint = if (isUnitPassed) SuccessGreen else GoldAccent,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LessonRow(
    lesson: CurriculumLesson,
    isCompleted: Boolean,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() },
        shape = RoundedCornerShape(12.dp),
        color = InkMedium,
        border = BorderStroke(1.dp, if (isCompleted) SuccessGreen.copy(alpha = 0.5f) else CardBorder)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = if (isCompleted) Icons.Default.CheckCircle else Icons.Outlined.RadioButtonUnchecked,
                contentDescription = null,
                tint = if (isCompleted) SuccessGreen else TextHint,
                modifier = Modifier.size(22.dp)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = lesson.titleVi,
                    color = TextPrimary,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = NotoSansJP,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = lesson.summaryVi,
                    color = TextSecondary,
                    fontSize = 12.sp,
                    fontFamily = NotoSansJP,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Icon(
                imageVector = Icons.Default.PlayArrow,
                contentDescription = "Học",
                tint = GoldAccent,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}
