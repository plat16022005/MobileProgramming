package com.group02.mobile.ui.screens.reference

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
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
fun CounterWordsScreen(
    viewModel: ReferenceViewModel,
    onNavigateBack: () -> Unit,
    onWordClick: (String) -> Unit
) {
    val context = LocalContext.current
    val items by viewModel.counterWords.collectAsState()
    val isLoading by viewModel.isCountersLoading.collectAsState()
    var query by remember { mutableStateOf("") }

    LaunchedEffect(Unit) {
        TtsManager.init(context)
        viewModel.loadCounterWords("")
    }

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    Text("125 Lượng từ tiếng Nhật", fontFamily = NotoSansJP, fontWeight = FontWeight.Bold, color = TextPrimary, fontSize = 20.sp)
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
                onValueChange = {
                    query = it
                    viewModel.loadCounterWords(it)
                },
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
                placeholder = { Text("Tìm lượng từ (vd: tháng, người, 本, 匹...)", color = TextHint, fontSize = 14.sp) },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = SakuraPink) },
                trailingIcon = {
                    if (query.isNotEmpty()) {
                        IconButton(onClick = {
                            query = ""
                            viewModel.loadCounterWords("")
                        }) {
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

            if (isLoading && items.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = GoldAccent)
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(items, key = { "${it.wordId}_${it.text}" }) { cw ->
                        Card(
                            shape = RoundedCornerShape(12.dp),
                            colors = CardDefaults.cardColors(containerColor = InkDark),
                            border = BorderStroke(1.dp, CardBorder),
                            modifier = Modifier.fillMaxWidth().clickable {
                                if (cw.wordId.isNotBlank()) onWordClick(cw.wordId)
                            }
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
                                        Text(cw.text, fontSize = 22.sp, fontWeight = FontWeight.Bold, color = GoldAccent, fontFamily = NotoSansJP)
                                        Text(cw.reading, fontSize = 14.sp, color = SakuraPink, fontFamily = NotoSansJP)
                                        cw.jlpt?.let { JlptBadge(it) }
                                    }
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(cw.meaningsVi, color = TextPrimary, fontSize = 14.sp)
                                }
                                IconButton(onClick = { TtsManager.speak(context, cw.reading.ifEmpty { cw.text }, "") }) {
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
