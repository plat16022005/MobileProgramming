package com.group02.mobile.ui.screens.alphabet

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.LibraryBooks
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.group02.mobile.ui.components.JlptBadge
import com.group02.mobile.ui.components.NihonStyleCard
import com.group02.mobile.ui.components.NihonStyleFilterChip
import com.group02.mobile.ui.components.NihonStyleSearchField
import com.group02.mobile.ui.components.NihonStyleTopBar
import com.group02.mobile.ui.components.nihonStyleShape
import com.group02.mobile.ui.theme.*
import com.group02.mobile.viewmodel.DictionaryViewModel
import com.group02.mobile.viewmodel.FilterType
import com.group02.mobile.viewmodel.WordCategoryFilter
import com.group02.mobile.utils.TtsManager

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DictionaryScreen(
    viewModel: DictionaryViewModel,
    onNavigateBack: () -> Unit,
    onNavigateToMyVocabulary: () -> Unit,
    onWordClick: (String) -> Unit = {}
) {
    val words by viewModel.words.collectAsState()
    val currentLevel by viewModel.currentLevel.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()
    val error by viewModel.error.collectAsState()
    val isEndReached by viewModel.isEndReached.collectAsState()
    val searchQuery by viewModel.searchQuery.collectAsState()
    val isSearching by viewModel.isSearching.collectAsState()
    val filterType by viewModel.filterType.collectAsState()
    val categoryFilter by viewModel.categoryFilter.collectAsState()
    val context = LocalContext.current
    val listState = rememberLazyListState()

    var expanded by remember { mutableStateOf(false) }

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
                title = if (searchQuery.isEmpty()) {
                    val lvlLabel = if (currentLevel == "ALL") "Tất cả" else currentLevel
                    "Từ Điển ($lvlLabel)"
                } else "Tìm kiếm",
                jpCaption = "辞",
                onNavigateBack = onNavigateBack,
                actions = {
                    NihonStyleFilterChip(
                        selected = false,
                        onClick = onNavigateToMyVocabulary,
                        label = "Của tôi",
                        accent = SakuraPink,
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Default.LibraryBooks,
                                contentDescription = "Từ của tôi",
                                tint = SakuraPink,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    )
                    if (searchQuery.isEmpty()) {
                        Box {
                            NihonStyleFilterChip(
                                selected = true,
                                onClick = { expanded = true },
                                label = currentLevel,
                                accent = SakuraPink
                            )
                            DropdownMenu(
                                expanded = expanded,
                                onDismissRequest = { expanded = false },
                                shape = nihonStyleShape(false),
                                containerColor = InkDarkSolid
                            ) {
                                viewModel.levels.forEach { level ->
                                    DropdownMenuItem(
                                        text = { Text(if (level == "ALL") "Tất cả (23k)" else level, color = TextPrimary) },
                                        onClick = {
                                            viewModel.setLevel(level)
                                            expanded = false
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            )

            // Search Bar
            NihonStyleSearchField(
                value = searchQuery,
                onValueChange = { viewModel.onSearchQueryChange(it) },
                onSearch = { viewModel.performSearch() },
                placeholder = "Tìm kiếm Kanji, Hiragana, Romaji, Nghĩa...",
                accent = SakuraPink,
                isLoading = isSearching,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
            )

            // Filters
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                NihonStyleFilterChip(
                    selected = filterType == FilterType.ALL,
                    onClick = { viewModel.setFilterType(FilterType.ALL) },
                    label = "Tất cả",
                    accent = SakuraPink
                )
                NihonStyleFilterChip(
                    selected = filterType == FilterType.LEARNED,
                    onClick = { viewModel.setFilterType(FilterType.LEARNED) },
                    label = "Đã thuộc",
                    accent = SuccessGreen
                )
                NihonStyleFilterChip(
                    selected = filterType == FilterType.NOT_LEARNED,
                    onClick = { viewModel.setFilterType(FilterType.NOT_LEARNED) },
                    label = "Chưa thuộc",
                    accent = NihonRedLight
                )
            }

            // Category Filters (from word POS / common / ateji)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                WordCategoryFilter.entries.forEach { cat ->
                    val selected = categoryFilter == cat
                    NihonStyleFilterChip(
                        selected = selected,
                        onClick = { viewModel.setCategoryFilter(cat) },
                        label = cat.label,
                        accent = GoldAccent
                    )
                }
            }

            if (error != null && words.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(text = "Lỗi: $error", color = NihonRedLight)
                }
            } else if (words.isEmpty() && !isLoading) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    val emptyMessage = when (filterType) {
                        FilterType.ALL -> if (searchQuery.isEmpty()) "Không có dữ liệu" else "Không tìm thấy kết quả phù hợp"
                        FilterType.LEARNED -> "Bạn chưa thuộc từ nào trong danh sách này"
                        FilterType.NOT_LEARNED -> "Tất cả các từ hiện tại bạn đều đã thuộc!"
                    }
                    Text(text = emptyMessage, color = TextSecondary)
                }
            } else {
                LazyColumn(
                    state = listState,
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    itemsIndexed(words) { index, wordItem ->
                        // Request load more when near end (only if not searching)
                        if (
                            index == words.lastIndex &&
                            !isLoading &&
                            !isEndReached &&
                            searchQuery.isEmpty() &&
                            filterType != FilterType.LEARNED
                        ) {
                            LaunchedEffect(index) {
                                viewModel.loadMoreWords()
                            }
                        }

                        NihonStyleCard(
                            borderColor = if (wordItem.isLearned) SuccessGreen.copy(alpha = 0.55f) else CardBorder,
                            accentStripeColor = if (wordItem.isLearned) SuccessGreen else SakuraPink,
                            onClick = {
                                if (wordItem.vocabId.isNotEmpty()) onWordClick(wordItem.vocabId)
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            val displayWord = if (wordItem.word.isNotEmpty()) wordItem.word else wordItem.hiragana
                                            Text(
                                                text = displayWord,
                                                fontSize = 26.sp,
                                                color = TextPrimary,
                                                fontFamily = NotoSansJP,
                                                fontWeight = FontWeight.Bold
                                            )
                                            wordItem.jlpt?.let { JlptBadge(it) }
                                            if (wordItem.isAteji) {
                                                Surface(
                                                    shape = RoundedCornerShape(6.dp),
                                                    color = NihonRedLight.copy(alpha = 0.18f)
                                                ) {
                                                    Text(
                                                        text = "Ateji",
                                                        color = NihonRedLight,
                                                        fontSize = 10.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                                                    )
                                                }
                                            }
                                            wordItem.pitch?.badgeText()?.takeIf { it.isNotEmpty() }?.let { badge ->
                                                Surface(
                                                    shape = RoundedCornerShape(6.dp),
                                                    color = GoldAccent.copy(alpha = 0.16f)
                                                ) {
                                                    Text(
                                                        text = badge,
                                                        color = GoldAccent,
                                                        fontSize = 11.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                    )
                                                }
                                            }
                                        }
                                        if (wordItem.hiragana.isNotEmpty() && wordItem.hiragana != wordItem.word) {
                                            Text(
                                                text = wordItem.hiragana,
                                                fontSize = 16.sp,
                                                color = SakuraPink,
                                                fontFamily = NotoSansJP
                                            )
                                        }
                                        if (wordItem.romaji.isNotEmpty()) {
                                            Text(
                                                text = wordItem.romaji,
                                                fontSize = 14.sp,
                                                color = TextSecondary,
                                                fontFamily = NotoSansJP
                                            )
                                        }
                                    }
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        IconButton(
                                            onClick = { viewModel.toggleLearned(wordItem) },
                                            modifier = Modifier
                                                .padding(end = 8.dp)
                                                .background(
                                                    if (wordItem.isLearned) SuccessGreen.copy(alpha = 0.2f) else InkBlack,
                                                    RoundedCornerShape(50)
                                                )
                                        ) {
                                            Icon(
                                                imageVector = if (wordItem.isLearned) Icons.Default.CheckCircle else Icons.Outlined.CheckCircle,
                                                contentDescription = "Đã thuộc",
                                                tint = if (wordItem.isLearned) SuccessGreen else TextHint
                                            )
                                        }
                                        IconButton(
                                            onClick = {
                                                val speakText = if (wordItem.hiragana.isNotEmpty()) wordItem.hiragana else wordItem.word
                                                TtsManager.speak(context, speakText, "")
                                            },
                                            modifier = Modifier
                                                .background(InkBlack, RoundedCornerShape(50))
                                                .padding(4.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                                                contentDescription = "Phát âm",
                                                tint = SakuraPink
                                            )
                                        }
                                    }
                                }
                                
                                Spacer(modifier = Modifier.height(12.dp))
                                HorizontalDivider(color = CardBorder)
                                Spacer(modifier = Modifier.height(12.dp))
                                
                                Text(
                                    text = wordItem.meanings,
                                    fontSize = 15.sp,
                                    color = TextSecondary,
                                    fontFamily = NotoSansJP,
                                    maxLines = 3
                                )
                            }
                        }
                    }
                    
                    if (isLoading) {
                        item {
                            Box(modifier = Modifier.fillMaxWidth().padding(16.dp), contentAlignment = Alignment.Center) {
                                CircularProgressIndicator(color = SakuraPink)
                            }
                        }
                    }
                }
            }
        }
    }
}
