package com.group02.mobile.ui.screens.reference

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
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
fun ExpressionsScreen(
    viewModel: ReferenceViewModel,
    onNavigateBack: () -> Unit
) {
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current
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
            NihonStyleTopBar(
                title = "13.220 Thành ngữ & Cụm từ",
                jpCaption = "句",
                onNavigateBack = onNavigateBack
            )
        },
        containerColor = InkBlack
    ) { innerPadding ->
        Column(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
            NihonStyleSearchField(
                value = query,
                onValueChange = { viewModel.onExpressionQueryChange(it) },
                onSearch = {
                    focusManager.clearFocus()
                    viewModel.performExpressionSearch()
                },
                placeholder = "Tìm thành ngữ (nhấn Enter)...",
                accent = SakuraPink,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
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
                    NihonStyleFilterChip(
                        selected = selected,
                        onClick = { viewModel.setExpressionLevel(lvl) },
                        label = if (lvl == "ALL") "Tất cả" else lvl,
                        accent = NihonRedLight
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
                    NihonStyleCard(
                        accentStripeColor = SuccessGreen,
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
