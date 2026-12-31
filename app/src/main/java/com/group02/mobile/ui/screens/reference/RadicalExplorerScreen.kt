package com.group02.mobile.ui.screens.reference

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.group02.mobile.ui.components.JlptBadge
import com.group02.mobile.ui.components.NihonStyleCard
import com.group02.mobile.ui.components.NihonStyleSectionHeader
import com.group02.mobile.ui.components.*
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
    val focusManager = LocalFocusManager.current
    var searchInput by remember { mutableStateOf("") }
    var appliedQuery by remember { mutableStateOf("") }

    val submitSearch: () -> Unit = {
        appliedQuery = searchInput.trim()
        focusManager.clearFocus()
    }

    LaunchedEffect(Unit) {
        viewModel.loadRadicals()
    }

    val grouped = remember(radicals, appliedQuery) {
        val q = appliedQuery.lowercase()
        val filtered = if (q.isEmpty()) radicals else radicals.filter {
            it.radical.contains(q) || it.meaningsVi.lowercase().contains(q)
        }
        filtered.groupBy { it.strokeCount }.toSortedMap()
    }

    Scaffold(
        topBar = {
            NihonStyleTopBar(
                title = "253 Bộ thủ Kanji",
                jpCaption = "部",
                onNavigateBack = onNavigateBack
            )
        },
        containerColor = InkBlack
    ) { innerPadding ->
        Column(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
            NihonStyleSearchField(
                value = searchInput,
                onValueChange = {
                    searchInput = it
                    if (it.isEmpty()) appliedQuery = ""
                },
                onSearch = submitSearch,
                placeholder = "Tìm bộ thủ hoặc nghĩa tiếng Việt...",
                accent = SakuraPink,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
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
                                NihonStyleSectionHeader(
                                    title = "$strokes nét (${list.size} bộ)",
                                    jpCaption = "画"
                                )
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    list.chunked(4).forEach { rowItems ->
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            rowItems.forEach { r ->
                                                NihonStyleCard(
                                                    accentStripeColor = SakuraPink,
                                                    onClick = { viewModel.selectRadical(r) },
                                                    modifier = Modifier.weight(1f)
                                                ) {
                                                    Column(
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .padding(horizontal = 4.dp, vertical = 8.dp),
                                                        horizontalAlignment = Alignment.CenterHorizontally
                                                    ) {
                                                        Text(r.radical, fontSize = 24.sp, color = TextPrimary, fontFamily = NotoSansJP, fontWeight = FontWeight.Bold)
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
                                            repeat(4 - rowItems.size) {
                                                Spacer(modifier = Modifier.weight(1f))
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
