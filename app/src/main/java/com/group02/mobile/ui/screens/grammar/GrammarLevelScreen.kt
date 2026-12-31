package com.group02.mobile.ui.screens.grammar

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Close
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.group02.mobile.data.model.grammar.Grammar
import com.group02.mobile.ui.components.*
import com.group02.mobile.ui.theme.*
import com.group02.mobile.viewmodel.GrammarViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GrammarLevelScreen(
    level: String,
    viewModel: GrammarViewModel,
    onNavigateBack: () -> Unit,
    onGrammarClick: (Grammar) -> Unit
) {
    val grammarList by viewModel.grammarList.collectAsState()
    val exerciseCounts by viewModel.grammarExerciseCounts.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()
    val focusManager = LocalFocusManager.current
    var searchInput by remember { mutableStateOf("") }
    var appliedQuery by remember { mutableStateOf("") }
    val submitSearch: () -> Unit = {
        appliedQuery = searchInput.trim()
        focusManager.clearFocus()
    }

    val accentColor = grammarLevelAccent(level)

    LaunchedEffect(level) {
        viewModel.selectLevel(level)
    }

    val filteredList = remember(grammarList, appliedQuery) {
        if (appliedQuery.isBlank()) grammarList
        else grammarList.filter { g ->
            g.title.contains(appliedQuery, ignoreCase = true) ||
                    g.shortExplanation.contains(appliedQuery, ignoreCase = true)
        }
    }

    Scaffold(
        topBar = {
            NihonStyleTopBar(
                title = "Ngữ pháp $level",
                jpCaption = level,
                onNavigateBack = onNavigateBack,
                titleContent = {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "Ngữ pháp $level",
                            fontFamily = NotoSansJP,
                            fontWeight = FontWeight.Bold,
                            color = TextPrimary,
                            fontSize = 18.sp
                        )
                        if (grammarList.isNotEmpty()) {
                            Text(
                                text = "${filteredList.size} / ${grammarList.size} mẫu câu",
                                fontSize = 11.sp,
                                color = accentColor,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            )
        },
        containerColor = InkBlack
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            // ── Always-visible sleek Search Bar ────────────────────
            NihonStyleSearchField(
                value = searchInput,
                onValueChange = {
                    searchInput = it
                    if (it.isEmpty()) appliedQuery = ""
                },
                onSearch = submitSearch,
                placeholder = "Tìm mẫu ngữ pháp (nhấn Enter)...",
                accent = accentColor,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
            )

            // ── Content ───────────────────────────────────────────
            when {
                isLoading -> {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            CircularProgressIndicator(color = accentColor)
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                text = "Đang tải ngữ pháp $level...",
                                color = TextSecondary,
                                fontSize = 14.sp
                            )
                        }
                    }
                }

                filteredList.isEmpty() -> {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        NihonStyleCard(accentStripeColor = accentColor) {
                            Column(
                                modifier = Modifier.padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(text = "🔍", fontSize = 36.sp)
                                Text(
                                    text = if (appliedQuery.isBlank()) {
                                        "Chưa có dữ liệu ngữ pháp $level"
                                    } else {
                                        "Không tìm thấy \"$appliedQuery\""
                                    },
                                    color = TextPrimary,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = NotoSansJP
                                )
                            }
                        }
                    }
                }

                else -> {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(
                            start = 16.dp, end = 16.dp,
                            top = 4.dp, bottom = 24.dp
                        ),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        itemsIndexed(filteredList) { index, grammar ->
                            GrammarLevelItem(
                                index = index + 1,
                                grammar = grammar,
                                exerciseCount = exerciseCounts[grammar.id] ?: 0,
                                accentColor = accentColor,
                                onClick = { onGrammarClick(grammar) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun GrammarLevelItem(
    index: Int,
    grammar: Grammar,
    exerciseCount: Int = 0,
    accentColor: Color,
    onClick: () -> Unit
) {
    val uiStyle = NihonlishThemeState.uiStyle
    val badgeShape = nihonStyleIconShape(uiStyle)

    NihonStyleCard(
        borderColor = if (uiStyle == NihonlishUiStyle.PLAYFUL_3D) accentColor.copy(alpha = 0.55f) else CardBorder,
        accentStripeColor = accentColor,
        onClick = onClick,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 13.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(badgeShape)
                    .background(accentColor.copy(alpha = 0.14f))
                    .border(
                        width = if (uiStyle == NihonlishUiStyle.WASHI_EDITORIAL) 1.dp else 0.8.dp,
                        color = accentColor.copy(alpha = 0.45f),
                        shape = badgeShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = index.toString().padStart(2, '0'),
                    color = accentColor,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 13.sp,
                    fontFamily = NotoSansJP
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text(
                    text = grammar.title,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary,
                    fontFamily = NotoSansJP,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = grammar.shortExplanation,
                    fontSize = 13.sp,
                    color = TextSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    lineHeight = 18.sp
                )
                if (exerciseCount > 0) {
                    Spacer(modifier = Modifier.height(3.dp))
                    NihonStyleBadge(
                        text = "Có $exerciseCount bài tập",
                        accent = GoldAccent
                    )
                }
            }

            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = TextHint,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}
