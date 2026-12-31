package com.group02.mobile.ui.screens.reference

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.group02.mobile.ui.components.JlptBadge
import com.group02.mobile.ui.components.NihonStyleCard
import com.group02.mobile.ui.components.*
import com.group02.mobile.ui.theme.*
import com.group02.mobile.utils.TtsManager
import com.group02.mobile.viewmodel.ReferenceViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AtejiScreen(
    viewModel: ReferenceViewModel,
    onNavigateBack: () -> Unit,
    onWordClick: (String) -> Unit
) {
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current
    val items by viewModel.atejiWords.collectAsState()
    val level by viewModel.atejiLevel.collectAsState()
    val query by viewModel.atejiQuery.collectAsState()
    val isLoading by viewModel.isAtejiLoading.collectAsState()

    LaunchedEffect(Unit) {
        TtsManager.init(context)
        viewModel.loadAtejiWords()
    }

    Scaffold(
        topBar = {
            NihonStyleTopBar(
                title = "239 Từ Ateji (Mượn âm)",
                jpCaption = "当",
                onNavigateBack = onNavigateBack
            )
        },
        containerColor = InkBlack
    ) { innerPadding ->
        Column(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
            NihonStyleCard(
                accentStripeColor = NihonRedLight,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp)
            ) {
                Text(
                    text = "Ateji (当て字) là những từ dùng chữ Kanji ghép theo âm đọc hoặc nghĩa ước lệ (như 寿司, 珈琲, お目出度い...). Chạm để xem chi tiết từ.",
                    color = TextSecondary,
                    fontSize = 13.sp,
                    lineHeight = 19.sp,
                    modifier = Modifier.padding(12.dp)
                )
            }

            NihonStyleSearchField(
                value = query,
                onValueChange = { viewModel.onAtejiQueryChange(it) },
                onSearch = {
                    focusManager.clearFocus()
                    viewModel.performAtejiSearch()
                },
                placeholder = "Tìm từ Ateji (nhấn Enter)...",
                accent = SakuraPink,
                modifier = Modifier.padding(horizontal = 16.dp)
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf("ALL", "N5", "N4", "N3", "N2", "N1").forEach { lvl ->
                    val selected = level == lvl
                    NihonStyleFilterChip(
                        selected = selected,
                        onClick = { viewModel.setAtejiLevel(lvl) },
                        label = if (lvl == "ALL") "Tất cả" else lvl,
                        accent = NihonRedLight
                    )
                }
            }

            if (isLoading && items.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = GoldAccent)
                }
            } else if (items.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                    Text("Không tìm thấy từ Ateji phù hợp.", color = TextSecondary, fontFamily = NotoSansJP)
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(items, key = { "${it.wordId}_${it.text}" }) { item ->
                        NihonStyleCard(
                            accentStripeColor = NihonRedLight,
                            onClick = {
                                if (item.wordId.isNotBlank()) onWordClick(item.wordId)
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Text(
                                            text = item.text,
                                            fontSize = 22.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = GoldAccent,
                                            fontFamily = NotoSansJP
                                        )
                                        Text(
                                            text = item.reading,
                                            fontSize = 14.sp,
                                            color = SakuraPink,
                                            fontFamily = NotoSansJP
                                        )
                                        item.jlpt?.let { JlptBadge(it) }
                                    }
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(item.meaningsVi, color = TextPrimary, fontSize = 14.sp)
                                }
                                IconButton(onClick = { TtsManager.speak(context, item.reading.ifEmpty { item.text }, "") }) {
                                    Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = "Nghe", tint = SakuraPink)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
