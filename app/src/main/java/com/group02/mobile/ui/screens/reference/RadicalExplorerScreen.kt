package com.group02.mobile.ui.screens.reference

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.group02.mobile.ui.components.JlptBadge
import com.group02.mobile.ui.theme.*
import com.group02.mobile.viewmodel.ReferenceViewModel

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun RadicalExplorerScreen(
    viewModel: ReferenceViewModel,
    onNavigateBack: () -> Unit,
    onKanjiClick: (String) -> Unit
) {
    val radicals by viewModel.radicals.collectAsState()
    val selectedRadical by viewModel.selectedRadical.collectAsState()
    val radicalKanji by viewModel.radicalKanji.collectAsState()
    val isLoading by viewModel.isRadicalsLoading.collectAsState()
    var query by remember { mutableStateOf("") }

    LaunchedEffect(Unit) {
        viewModel.loadRadicals()
    }

    val grouped = remember(radicals, query) {
        val q = query.trim().lowercase()
        val filtered = if (q.isEmpty()) radicals else radicals.filter {
            it.radical.contains(q) || it.meaningsVi.lowercase().contains(q)
        }
        filtered.groupBy { it.strokeCount }.toSortedMap()
    }

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    Text("253 Bộ thủ Kanji", fontFamily = NotoSansJP, fontWeight = FontWeight.Bold, color = TextPrimary, fontSize = 20.sp)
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
                onValueChange = { query = it },
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
                placeholder = { Text("Tìm bộ thủ hoặc nghĩa tiếng Việt...", color = TextHint, fontSize = 14.sp) },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = SakuraPink) },
                trailingIcon = {
                    if (query.isNotEmpty()) {
                        IconButton(onClick = { query = "" }) {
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

            if (isLoading && radicals.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = SakuraPink)
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    grouped.forEach { (strokes, list) ->
                        item(key = "stroke_$strokes") {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    text = "$strokes nét (${list.size} bộ)",
                                    color = GoldAccent,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    list.forEach { r ->
                                        Surface(
                                            shape = RoundedCornerShape(10.dp),
                                            color = InkDark,
                                            border = BorderStroke(1.dp, CardBorder),
                                            modifier = Modifier.width(82.dp).clickable { viewModel.selectRadical(r) }
                                        ) {
                                            Column(
                                                modifier = Modifier.padding(8.dp),
                                                horizontalAlignment = Alignment.CenterHorizontally
                                            ) {
                                                Text(r.radical, fontSize = 26.sp, color = TextPrimary, fontFamily = NotoSansJP, fontWeight = FontWeight.Bold)
                                                Text(
                                                    r.meaningsVi,
                                                    fontSize = 10.sp,
                                                    color = TextSecondary,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    textAlign = TextAlign.Center
                                                )
                                                Text(
                                                    "${r.kanjiList.size} chữ",
                                                    fontSize = 9.sp,
                                                    color = SakuraPink
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    val sel = selectedRadical
    if (sel != null) {
        ModalBottomSheet(
            onDismissRequest = { viewModel.clearSelectedRadical() },
            containerColor = InkDark
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .padding(bottom = 24.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(sel.radical, fontSize = 44.sp, color = GoldAccent, fontFamily = NotoSansJP, fontWeight = FontWeight.Bold)
                    Column {
                        Text(sel.meaningsVi, color = TextPrimary, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                        Text("${sel.strokeCount} nét · ${sel.kanjiList.size} Kanji chứa bộ này", color = TextSecondary, fontSize = 13.sp)
                    }
                }
                Spacer(modifier = Modifier.height(14.dp))
                if (radicalKanji.isEmpty()) {
                    Box(modifier = Modifier.fillMaxWidth().height(120.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = SakuraPink)
                    }
                } else {
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(4),
                        modifier = Modifier.fillMaxWidth().heightIn(max = 380.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(radicalKanji, key = { it.character }) { k ->
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = InkMedium,
                                border = BorderStroke(1.dp, CardBorder),
                                modifier = Modifier.clickable {
                                    viewModel.clearSelectedRadical()
                                    onKanjiClick(k.character)
                                }
                            ) {
                                Column(
                                    modifier = Modifier.padding(8.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(k.character, fontSize = 26.sp, color = TextPrimary, fontFamily = NotoSansJP, fontWeight = FontWeight.Bold)
                                    Text(
                                        k.meaningsVi.substringBefore(";"),
                                        fontSize = 10.sp,
                                        color = TextSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        textAlign = TextAlign.Center
                                    )
                                    k.jlpt?.let {
                                        Spacer(modifier = Modifier.height(2.dp))
                                        JlptBadge(it)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
