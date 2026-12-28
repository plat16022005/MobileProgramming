package com.group02.mobile.ui.screens.reference

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.group02.mobile.ui.components.JlptBadge
import com.group02.mobile.ui.theme.*
import com.group02.mobile.utils.TtsManager
import com.group02.mobile.viewmodel.ReferenceViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExpressionsScreen(
    viewModel: ReferenceViewModel,
    onNavigateBack: () -> Unit
) {
    val context = LocalContext.current
    val expressions by viewModel.expressions.collectAsState()
    val level by viewModel.expressionLevel.collectAsState()
    val query by viewModel.expressionQuery.collectAsState()
    val isLoading by viewModel.isExpressionsLoading.collectAsState()
    val isEndReached by viewModel.isExpressionsEndReached.collectAsState()

    LaunchedEffect(Unit) {
        TtsManager.init(context)
        if (expressions.isEmpty()) viewModel.loadExpressions(reset = true)
    }

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    Text("13.220 Thành ngữ & Cụm từ", fontFamily = NotoSansJP, fontWeight = FontWeight.Bold, color = TextPrimary, fontSize = 19.sp)
                },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Quay lại", tint = TextPrimary)
                    }
                },
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(containerColor = InkDark)
            )
        },
        containerColor = InkBlack
    ) { innerPadding ->
        Column(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
            OutlinedTextField(
                value = query,
                onValueChange = { viewModel.onExpressionQueryChange(it) },
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                placeholder = { Text("Tìm thành ngữ, cụm nói tiếng Nhật hoặc nghĩa Việt...", color = TextHint, fontSize = 14.sp) },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = SakuraPink) },
                trailingIcon = {
                    if (query.isNotEmpty()) {
                        IconButton(onClick = { viewModel.onExpressionQueryChange("") }) {
                            Icon(Icons.Default.Close, contentDescription = "Xóa", tint = TextSecondary)
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = TextPrimary,
                    unfocusedTextColor = TextPrimary,
                    focusedBorderColor = SakuraPink,
                    unfocusedBorderColor = CardBorder,
                    focusedContainerColor = InkDark,
                    unfocusedContainerColor = InkDark
                )
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf("ALL", "N5", "N4", "N3", "N2", "N1").forEach { lvl ->
                    val selected = level == lvl
                    FilterChip(
                        selected = selected,
                        onClick = { viewModel.setExpressionLevel(lvl) },
                        label = { Text(if (lvl == "ALL") "Tất cả" else lvl, fontWeight = FontWeight.Bold) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = NihonRedLight,
                            selectedLabelColor = TextPrimary,
                            containerColor = InkDark,
                            labelColor = TextSecondary
                        )
                    )
                }
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                itemsIndexed(expressions, key = { i, item -> "${item.id}_$i" }) { index, ex ->
                    if (index == expressions.lastIndex && !isLoading && !isEndReached) {
                        LaunchedEffect(index) {
                            viewModel.loadExpressions(reset = false)
                        }
                    }
                    Card(
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(containerColor = InkDark),
                        border = BorderStroke(1.dp, CardBorder),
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
                                    Text(ex.text, fontSize = 18.sp, fontWeight = FontWeight.Bold, color = TextPrimary, fontFamily = NotoSansJP)
                                    ex.jlpt?.let { JlptBadge(it) }
                                }
                                if (ex.reading.isNotEmpty() && ex.reading != ex.text) {
                                    Text(ex.reading, color = SakuraPink, fontSize = 13.sp, fontFamily = NotoSansJP)
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(ex.meaningsVi, color = TextSecondary, fontSize = 14.sp, lineHeight = 20.sp)
                            }
                            IconButton(onClick = { TtsManager.speak(context, ex.reading.ifEmpty { ex.text }, "") }) {
                                Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = "Nghe", tint = SakuraPink)
                            }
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
