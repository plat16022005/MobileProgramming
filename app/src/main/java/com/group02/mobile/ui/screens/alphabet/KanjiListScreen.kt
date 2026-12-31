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
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Sort
import androidx.compose.material.icons.filled.Brush
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.group02.mobile.data.model.alphabet.KanjiDetail
import com.group02.mobile.data.model.alphabet.KanjiFilterType
import com.group02.mobile.data.model.alphabet.KanjiPracticeMode
import com.group02.mobile.data.model.alphabet.KanjiSortMode
import com.group02.mobile.data.model.alphabet.KanjiSrsState
import com.group02.mobile.ui.components.*
import com.group02.mobile.ui.theme.*
import com.group02.mobile.viewmodel.KanjiViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.text.Normalizer

private val ACCENT_MARKS_REGEX = Regex("\\p{Mn}+")

private fun stripAccents(input: String): String {
    val normalized = Normalizer.normalize(input, Normalizer.Form.NFD)
    return ACCENT_MARKS_REGEX.replace(normalized, "").replace("đ", "d").replace("Đ", "D")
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
    val sortMode by viewModel.sortMode.collectAsState()
    val searchResults by viewModel.searchResults.collectAsState()
    val selectedLevel by viewModel.selectedLevel.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()
    val error by viewModel.error.collectAsState()
    val focusManager = LocalFocusManager.current

    var searchInput by remember { mutableStateOf("") }
    var appliedQuery by remember { mutableStateOf("") }
    val submitSearch: () -> Unit = {
        val q = searchInput.trim()
        appliedQuery = q
        focusManager.clearFocus()
        viewModel.searchAllKanji(q)
    }
    val clearSearch: () -> Unit = {
        searchInput = ""
        appliedQuery = ""
        viewModel.searchAllKanji("")
    }
    var activeLevel by remember(jlptLevel) {
        mutableStateOf(
            if (jlptLevel.isNullOrBlank()) "ALL" else jlptLevel.uppercase().let {
                when {
                    it == "JOYO" -> "JOYO"
                    it == "JINMEIYO" -> "JINMEIYO"
                    it == "ALL" -> "ALL"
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

    val filteredList by produceState(
        initialValue = kanjiDetails,
        kanjiDetails, searchResults, learnedMap, filterType, sortMode, appliedQuery
    ) {
        value = withContext(Dispatchers.Default) {
            val q = appliedQuery
            val qFold = stripAccents(q).lowercase()

            val baseList = if (q.isNotEmpty()) {
                val localMatches = kanjiDetails.filter { detail ->
                    detail.kanji.contains(q, ignoreCase = true) ||
                        stripAccents(detail.hanViet).lowercase().contains(qFold) ||
                        detail.meanings.any { stripAccents(it).lowercase().contains(qFold) } ||
                        detail.kunReadings.any { it.contains(q, ignoreCase = true) } ||
                        detail.onReadings.any { it.contains(q, ignoreCase = true) }
                }
                val merged = LinkedHashMap<String, KanjiDetail>()
                localMatches.forEach { merged[it.kanji] = it }
                searchResults?.forEach { merged.putIfAbsent(it.kanji, it) }
                merged.values.toList()
            } else {
                kanjiDetails
            }

            val filtered = baseList.filter { detail ->
                val state = learnedMap[detail.kanji]
                when (filterType) {
                    KanjiFilterType.ALL -> true
                    KanjiFilterType.NOT_LEARNED -> state == null
                    KanjiFilterType.DUE_REVIEW -> state != null && !state.isMastered && state.nextReviewTime <= now
                    KanjiFilterType.LEARNED -> state != null
                    KanjiFilterType.MASTERED -> state?.isMastered == true
                }
            }

            when (sortMode) {
                KanjiSortMode.FREQUENCY -> filtered.sortedWith(
                    compareBy({ it.frequency ?: Int.MAX_VALUE }, { it.strokeCount ?: 99 }, { it.kanji })
                )
                KanjiSortMode.GRADE -> filtered.sortedWith(
                    compareBy({ it.grade ?: 99 }, { it.strokeCount ?: 99 }, { it.kanji })
                )
                KanjiSortMode.STROKE_COUNT -> filtered.sortedWith(
                    compareBy({ it.strokeCount ?: 99 }, { it.frequency ?: Int.MAX_VALUE }, { it.kanji })
                )
                KanjiSortMode.RADICAL -> filtered.sortedWith(
                    compareBy({ it.radicalChar.ifEmpty { "\uFFFF" } }, { it.strokeCount ?: 99 }, { it.kanji })
                )
            }
        }
    }

    Scaffold(
        topBar = {
            NihonStyleTopBar(
                title = when (activeLevel) {
                    "ALL" -> "Học Kanji (N5–N1)"
                    "JOYO" -> "Kanji Thường dùng (Jōyō)"
                    "JINMEIYO" -> "Kanji Tên riêng (Jinmeiyō)"
                    else -> "Học Kanji $activeLevel"
                },
                jpCaption = "漢",
                onNavigateBack = onNavigateBack
            )
        },
        containerColor = InkBlack
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            val levels = listOf("N5", "N4", "N3", "N2", "N1", "JOYO", "JINMEIYO", "ALL")
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                levels.forEach { lvl ->
                    val selected = activeLevel == lvl
                    NihonStyleFilterChip(
                        selected = selected,
                        onClick = { activeLevel = lvl },
                        label = when (lvl) {
                            "ALL" -> "Tất cả"
                            "JOYO" -> "Jōyō"
                            "JINMEIYO" -> "Jinmeiyō"
                            else -> lvl
                        },
                        accent = NihonRedLight
                    )
                }
            }

            NihonStyleCard(
                accentStripeColor = SakuraPink,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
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
                    NihonStyleProgressBar(
                        progress = progress,
                        color = GoldAccent,
                        trackColor = InkLight
                    )

                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Cần ôn: $dueCount",
                            color = if (dueCount > 0) NihonRedLight else TextSecondary,
                            fontSize = 12.sp,
                            fontFamily = NotoSansJP,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "Thuộc lòng: $masteredCount",
                            color = GoldAccent,
                            fontSize = 12.sp,
                            fontFamily = NotoSansJP,
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        NihonStyleButton(
                            onClick = {
                                onNavigateToPractice(
                                    if (activeLevel == "ALL") null else activeLevel,
                                    KanjiPracticeMode.SRS_FLASHCARD
                                )
                            },
                            modifier = Modifier.weight(1f),
                            containerColor = NihonRedLight,
                            contentColor = OnAccentLight,
                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 9.dp)
                        ) {
                            Icon(Icons.Default.School, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = if (dueCount > 0) "Ôn ($dueCount)" else "Ôn tập",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1
                            )
                        }
                        NihonStyleButton(
                            onClick = {
                                onNavigateToPractice(
                                    if (activeLevel == "ALL") null else activeLevel,
                                    KanjiPracticeMode.MEANING_QUIZ
                                )
                            },
                            modifier = Modifier.weight(1f),
                            containerColor = GoldAccent,
                            contentColor = OnAccent,
                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 9.dp)
                        ) {
                            Icon(Icons.Default.Quiz, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Luyện tập", fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                        }
                        NihonStyleButton(
                            onClick = {
                                onNavigateToWriting(if (activeLevel == "ALL") null else activeLevel)
                            },
                            modifier = Modifier.weight(1f),
                            containerColor = InkLight,
                            contentColor = SakuraPink,
                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 9.dp)
                        ) {
                            Icon(Icons.Default.Brush, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Luyện viết", fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                        }
                    }
                }
            }

            NihonStyleSearchField(
                value = searchInput,
                onValueChange = { if (it.isEmpty()) clearSearch() else searchInput = it },
                onSearch = submitSearch,
                placeholder = "Tìm trong 13.108 Kanji (nhấn Enter)...",
                accent = SakuraPink,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                KanjiFilterType.entries.forEach { ft ->
                    val selected = filterType == ft
                    NihonStyleFilterChip(
                        selected = selected,
                        onClick = { viewModel.setFilterType(ft) },
                        label = ft.label,
                        accent = SakuraPink
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = nihonStyleIconShape(),
                    color = InkDarkSolid,
                    border = BorderStroke(0.9.dp, CardBorder)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Sort,
                        contentDescription = "Sắp xếp",
                        tint = GoldAccent,
                        modifier = Modifier
                            .padding(6.dp)
                            .size(16.dp)
                    )
                }
                KanjiSortMode.entries.forEach { sm ->
                    val selected = sortMode == sm
                    NihonStyleFilterChip(
                        selected = selected,
                        onClick = { viewModel.setSortMode(sm) },
                        label = sm.label,
                        accent = GoldAccent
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
                                sortMode = sortMode,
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
    sortMode: KanjiSortMode,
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

    val uiStyle = NihonlishThemeState.uiStyle
    NihonStyleCard(
        borderColor = borderColor,
        accentStripeColor = dotColor ?: CardBorder,
        onClick = onClick,
        modifier = Modifier.fillMaxWidth()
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
                val sortTag = when (sortMode) {
                    KanjiSortMode.FREQUENCY -> detail.frequency?.let { "#$it" }
                    KanjiSortMode.GRADE -> detail.grade?.let { if (it <= 6) "Lớp $it" else "Jōyō" }
                    KanjiSortMode.STROKE_COUNT -> detail.strokeCount?.let { "$it nét" }
                    KanjiSortMode.RADICAL -> detail.radicalChar.takeIf { it.isNotBlank() }?.let { "Bộ $it" }
                }
                if (!sortTag.isNullOrBlank()) {
                    Text(
                        text = sortTag,
                        fontSize = 10.sp,
                        color = TextHint,
                        fontFamily = NotoSansJP,
                        maxLines = 1
                    )
                }
            }
        }
    }
}
