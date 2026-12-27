package com.group02.mobile.ui.screens.alphabet

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Brush
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.group02.mobile.data.model.alphabet.KanjiDetail
import com.group02.mobile.data.model.alphabet.KanjiFilterType
import com.group02.mobile.data.model.alphabet.KanjiPracticeMode
import com.group02.mobile.data.model.alphabet.KanjiSrsState
import com.group02.mobile.ui.theme.*
import com.group02.mobile.viewmodel.KanjiViewModel
import java.text.Normalizer

private fun stripAccents(input: String): String {
    val normalized = Normalizer.normalize(input, Normalizer.Form.NFD)
    return normalized.replace("\\p{Mn}+".toRegex(), "").replace("đ", "d").replace("Đ", "D")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun KanjiListScreen(
    jlptLevel: String? = null,
    viewModel: KanjiViewModel,
    onNavigateBack: () -> Unit,
    onKanjiClick: (String) -> Unit,
    onNavigateToPractice: (level: String?, mode: KanjiPracticeMode) -> Unit,
    onNavigateToWriting: (level: String?) -> Unit
) {
    val kanjiDetails by viewModel.kanjiDetails.collectAsState()
    val learnedMap by viewModel.learnedKanjiMap.collectAsState()
    val filterType by viewModel.filterType.collectAsState()
    val selectedLevel by viewModel.selectedLevel.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()
    val error by viewModel.error.collectAsState()

    var searchQuery by remember { mutableStateOf("") }
    var activeLevel by remember(jlptLevel) {
        mutableStateOf(
            if (jlptLevel.isNullOrBlank()) "ALL" else jlptLevel.uppercase().let {
                when {
                    it.contains("1") -> "N1"
                    it.contains("2") -> "N2"
                    it.contains("3") -> "N3"
                    it.contains("4") -> "N4"
                    else -> "N5"
                }
            }
        )
    }

    LaunchedEffect(activeLevel) {
        viewModel.fetchAllKanji(if (activeLevel == "ALL") null else activeLevel)
    }

    val now = System.currentTimeMillis()
    val learnedCount = remember(kanjiDetails, learnedMap) {
        kanjiDetails.count { learnedMap.containsKey(it.kanji) }
    }
    val masteredCount = remember(kanjiDetails, learnedMap) {
        kanjiDetails.count { learnedMap[it.kanji]?.isMastered == true }
    }
    val dueCount = remember(kanjiDetails, learnedMap) {
        kanjiDetails.count {
            val s = learnedMap[it.kanji]
            s != null && !s.isMastered && s.nextReviewTime <= now
        }
    }

    val filteredList = remember(kanjiDetails, learnedMap, filterType, searchQuery) {
        val q = searchQuery.trim()
        val qFold = stripAccents(q).lowercase()
        kanjiDetails.filter { detail ->
            val state = learnedMap[detail.kanji]
            val passFilter = when (filterType) {
                KanjiFilterType.ALL -> true
                KanjiFilterType.NOT_LEARNED -> state == null
                KanjiFilterType.DUE_REVIEW -> state != null && !state.isMastered && state.nextReviewTime <= now
                KanjiFilterType.LEARNED -> state != null
                KanjiFilterType.MASTERED -> state?.isMastered == true
            }
            if (!passFilter) return@filter false
            if (q.isEmpty()) return@filter true

            detail.kanji.contains(q, ignoreCase = true) ||
                stripAccents(detail.hanViet).lowercase().contains(qFold) ||
                detail.meanings.any { stripAccents(it).lowercase().contains(qFold) } ||
                detail.kunReadings.any { it.contains(q, ignoreCase = true) } ||
                detail.onReadings.any { it.contains(q, ignoreCase = true) }
        }
    }

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    Text(
                        text = if (activeLevel == "ALL") "Học Kanji (N5–N1)" else "Học Kanji $activeLevel",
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
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = InkDark
                )
            )
        },
        containerColor = InkBlack
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            val levels = listOf("N5", "N4", "N3", "N2", "N1", "ALL")
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                levels.forEach { lvl ->
                    val selected = activeLevel == lvl
                    FilterChip(
                        selected = selected,
                        onClick = { activeLevel = lvl },
                        label = {
                            Text(
                                text = if (lvl == "ALL") "Tất cả" else lvl,
                                fontFamily = NotoSansJP,
                                fontWeight = FontWeight.Bold
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = NihonRedLight,
                            selectedLabelColor = TextPrimary,
                            containerColor = InkDark,
                            labelColor = TextSecondary
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = selected,
                            borderColor = CardBorder,
                            selectedBorderColor = NihonRedLight
                        )
                    )
                }
            }

            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = InkDark),
                border = BorderStroke(1.dp, CardBorder)
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Tiến độ ${if (selectedLevel == "ALL") "toàn bộ" else selectedLevel}",
                            color = SakuraPink,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = NotoSansJP
                        )
                        Text(
                            text = "$learnedCount / ${kanjiDetails.size} chữ",
                            color = TextPrimary,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = NotoSansJP
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                    val progress = if (kanjiDetails.isEmpty()) 0f else learnedCount.toFloat() / kanjiDetails.size
                    LinearProgressIndicator(
                        progress = { progress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(3.dp)),
                        color = GoldAccent,
                        trackColor = InkLight
                    )

                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Cần ôn: $dueCount",
                            color = if (dueCount > 0) NihonRedLight else TextSecondary,
                            fontSize = 12.sp,
                            fontFamily = NotoSansJP,
                            fontWeight = FontWeight.Medium
                        )
                        Text(
                            text = "Thuộc lòng: $masteredCount",
                            color = GoldAccent,
                            fontSize = 12.sp,
                            fontFamily = NotoSansJP,
                            fontWeight = FontWeight.Medium
                        )
                        Text(
                            text = "Hán–Việt • Chiết tự • SRS",
                            color = TextHint,
                            fontSize = 11.sp,
                            fontFamily = NotoSansJP
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = {
                                onNavigateToPractice(
                                    if (activeLevel == "ALL") null else activeLevel,
                                    KanjiPracticeMode.SRS_FLASHCARD
                                )
                            },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 8.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = NihonRedLight,
                                contentColor = TextPrimary
                            )
                        ) {
                            Icon(Icons.Default.School, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = if (dueCount > 0) "Ôn SRS ($dueCount)" else "Ôn SRS",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1
                            )
                        }
                        Button(
                            onClick = {
                                onNavigateToPractice(
                                    if (activeLevel == "ALL") null else activeLevel,
                                    KanjiPracticeMode.MEANING_QUIZ
                                )
                            },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 8.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = GoldAccent,
                                contentColor = InkDark
                            )
                        ) {
                            Icon(Icons.Default.Quiz, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Luyện tập", fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                        }
                        Button(
                            onClick = {
                                onNavigateToWriting(if (activeLevel == "ALL") null else activeLevel)
                            },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 8.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = InkLight,
                                contentColor = SakuraPink
                            )
                        ) {
                            Icon(Icons.Default.Brush, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Luyện viết", fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                        }
                    }
                }
            }

            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                placeholder = {
                    Text("Tìm Kanji, âm Hán–Việt, nghĩa, âm đọc...", color = TextHint, fontSize = 14.sp)
                },
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = TextPrimary,
                    unfocusedTextColor = TextPrimary,
                    focusedBorderColor = SakuraPink,
                    unfocusedBorderColor = CardBorder,
                    cursorColor = SakuraPink
                ),
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Default.Search,
                        contentDescription = "Tìm kiếm",
                        tint = TextSecondary
                    )
                }
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                KanjiFilterType.entries.forEach { ft ->
                    val selected = filterType == ft
                    FilterChip(
                        selected = selected,
                        onClick = { viewModel.setFilterType(ft) },
                        label = { Text(ft.label, fontSize = 12.sp, fontFamily = NotoSansJP) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = SakuraPink.copy(alpha = 0.22f),
                            selectedLabelColor = SakuraPink,
                            containerColor = InkDark,
                            labelColor = TextSecondary
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = selected,
                            borderColor = CardBorder,
                            selectedBorderColor = SakuraPink
                        )
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            when {
                isLoading -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = NihonRedLight)
                    }
                }
                error != null -> {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(text = "Lỗi: $error", color = NihonRedLight, textAlign = TextAlign.Center)
                    }
                }
                filteredList.isEmpty() -> {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Không có chữ Kanji nào khớp bộ lọc hiện tại.",
                            color = TextSecondary,
                            textAlign = TextAlign.Center,
                            fontFamily = NotoSansJP
                        )
                    }
                }
                else -> {
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(3),
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 24.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        items(filteredList, key = { it.kanji }) { detail ->
                            KanjiStudyTile(
                                detail = detail,
                                srs = learnedMap[detail.kanji],
                                nowMillis = now,
                                onClick = { onKanjiClick(detail.kanji) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun KanjiStudyTile(
    detail: KanjiDetail,
    srs: KanjiSrsState?,
    nowMillis: Long,
    onClick: () -> Unit
) {
    val dotColor: Color? = when {
        srs == null -> null
        srs.isMastered -> GoldAccent
        srs.nextReviewTime <= nowMillis -> NihonRedLight
        else -> SuccessGreen
    }
    val borderColor = when {
        srs?.isMastered == true -> GoldAccent.copy(alpha = 0.6f)
        srs != null && srs.nextReviewTime <= nowMillis -> NihonRedLight.copy(alpha = 0.6f)
        srs != null -> SuccessGreen.copy(alpha = 0.45f)
        else -> CardBorder
    }

    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = InkDark),
        border = BorderStroke(1.dp, borderColor),
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 10.dp)
        ) {
            if (dotColor != null) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .align(Alignment.TopEnd)
                        .background(dotColor, CircleShape)
                )
            }
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = detail.kanji,
                    fontSize = 34.sp,
                    color = TextPrimary,
                    fontFamily = NotoSansJP,
                    fontWeight = FontWeight.Bold
                )
                if (detail.hanViet.isNotBlank()) {
                    Text(
                        text = detail.hanViet,
                        fontSize = 12.sp,
                        color = GoldAccent,
                        fontWeight = FontWeight.Bold,
                        fontFamily = NotoSansJP,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                val primaryMeaning = detail.meanings.firstOrNull() ?: ""
                if (primaryMeaning.isNotBlank()) {
                    Text(
                        text = primaryMeaning,
                        fontSize = 11.sp,
                        color = TextSecondary,
                        fontFamily = NotoSansJP,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }
}
