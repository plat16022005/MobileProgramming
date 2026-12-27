package com.group02.mobile.ui.screens.alphabet

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.CompareArrows
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Brush
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.group02.mobile.data.model.alphabet.KanjiCompound
import com.group02.mobile.data.model.alphabet.KanjiDetail
import com.group02.mobile.ui.theme.*
import com.group02.mobile.utils.TtsManager
import com.group02.mobile.viewmodel.KanjiViewModel

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun KanjiDetailScreen(
    kanji: String,
    viewModel: KanjiViewModel,
    onNavigateBack: () -> Unit,
    onNavigateToKanji: (String) -> Unit,
    onNavigateToWriting: (kanji: String, level: String?) -> Unit,
    onNavigateToConfusableDrill: (focusKanji: String, level: String?) -> Unit
) {
    val context = LocalContext.current
    val kanjiDetail by viewModel.kanjiDetail.collectAsState()
    val confusableDetails by viewModel.confusableDetails.collectAsState()
    val learnedMap by viewModel.learnedKanjiMap.collectAsState()
    val isLoading by viewModel.isDetailLoading.collectAsState()
    val error by viewModel.detailError.collectAsState()

    LaunchedEffect(kanji) {
        TtsManager.init(context)
        viewModel.fetchKanjiDetail(kanji)
    }

    val srsState = learnedMap[kanji]
    val isLearned = srsState != null
    val isMastered = srsState?.isMastered == true

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    Text(
                        text = "Chi tiết Kanji",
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
        when {
            isLoading -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = NihonRedLight)
                }
            }
            error != null -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(text = "Lỗi: $error", color = NihonRedLight, textAlign = TextAlign.Center)
                }
            }
            kanjiDetail != null -> {
                val detail = kanjiDetail!!
                val levelStr = detail.jlpt?.let { "N$it" }
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Card(
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = InkDark),
                        border = BorderStroke(1.dp, if (isMastered) GoldAccent else CardBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    detail.jlpt?.let {
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = NihonRedLight.copy(alpha = 0.2f),
                                            border = BorderStroke(1.dp, NihonRedLight)
                                        ) {
                                            Text(
                                                text = "N$it",
                                                color = TextPrimary,
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.Bold,
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                            )
                                        }
                                    }
                                    detail.strokeCount?.let {
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = InkLight
                                        ) {
                                            Text(
                                                text = "$it nét",
                                                color = TextSecondary,
                                                fontSize = 12.sp,
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                            )
                                        }
                                    }
                                }
                                IconButton(
                                    onClick = {
                                        val speakTarget = detail.compounds.firstOrNull()?.word
                                            ?: detail.kunReadings.firstOrNull()?.replace(".", "")?.replace("-", "")
                                            ?: detail.kanji
                                        TtsManager.speak(context, speakTarget, "")
                                    }
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                                        contentDescription = "Nghe phát âm",
                                        tint = SakuraPink
                                    )
                                }
                            }

                            Text(
                                text = detail.kanji,
                                fontSize = 104.sp,
                                fontFamily = NotoSansJP,
                                color = TextPrimary,
                                fontWeight = FontWeight.Bold
                            )

                            if (detail.hanViet.isNotBlank()) {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = GoldAccent.copy(alpha = 0.18f),
                                    border = BorderStroke(1.dp, GoldAccent)
                                ) {
                                    Text(
                                        text = "Âm Hán–Việt: ${detail.hanViet}",
                                        color = GoldAccent,
                                        fontSize = 18.sp,
                                        fontWeight = FontWeight.Bold,
                                        fontFamily = NotoSansJP,
                                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.height(10.dp))
                            }

                            if (detail.meanings.isNotEmpty()) {
                                Text(
                                    text = detail.meanings.joinToString(" • "),
                                    color = TextPrimary,
                                    fontSize = 16.sp,
                                    fontFamily = NotoSansJP,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = {
                                if (isLearned) viewModel.unmarkKanjiLearned(detail.kanji)
                                else viewModel.markKanjiLearned(detail)
                            },
                            modifier = Modifier.weight(1.2f),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (isLearned) SuccessGreen.copy(alpha = 0.2f) else GoldAccent,
                                contentColor = if (isLearned) SuccessGreen else InkDark
                            ),
                            border = if (isLearned) BorderStroke(1.dp, SuccessGreen) else null
                        ) {
                            Icon(
                                imageVector = if (isMastered) Icons.Default.Star else if (isLearned) Icons.Default.CheckCircle else Icons.Default.RadioButtonUnchecked,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = when {
                                    isMastered -> "Thuộc lòng"
                                    isLearned -> "Đã học"
                                    else -> "Đánh dấu học"
                                },
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1
                            )
                        }

                        Button(
                            onClick = { onNavigateToWriting(detail.kanji, levelStr) },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = InkDark,
                                contentColor = SakuraPink
                            ),
                            border = BorderStroke(1.dp, CardBorder)
                        ) {
                            Icon(Icons.Default.Brush, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Luyện viết", fontSize = 13.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    if (detail.radicals.isNotEmpty() || detail.mnemonic.isNotBlank()) {
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = InkDark),
                            border = BorderStroke(1.dp, CardBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Default.AutoAwesome,
                                        contentDescription = null,
                                        tint = SakuraPink,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "Bộ thủ & Chiết tự ghi nhớ",
                                        color = SakuraPink,
                                        fontSize = 16.sp,
                                        fontWeight = FontWeight.Bold,
                                        fontFamily = NotoSansJP
                                    )
                                }

                                if (detail.radicals.isNotEmpty()) {
                                    Spacer(modifier = Modifier.height(10.dp))
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        detail.radicals.forEach { rad ->
                                            Surface(
                                                shape = RoundedCornerShape(10.dp),
                                                color = SakuraPink.copy(alpha = 0.14f),
                                                border = BorderStroke(1.dp, SakuraPink.copy(alpha = 0.5f))
                                            ) {
                                                Text(
                                                    text = rad,
                                                    color = TextPrimary,
                                                    fontSize = 13.sp,
                                                    fontFamily = NotoSansJP,
                                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                                )
                                            }
                                        }
                                    }
                                }

                                if (detail.mnemonic.isNotBlank()) {
                                    Spacer(modifier = Modifier.height(12.dp))
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = InkMedium,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(
                                            text = detail.mnemonic,
                                            color = TextPrimary,
                                            fontSize = 15.sp,
                                            fontFamily = NotoSansJP,
                                            lineHeight = 22.sp,
                                            modifier = Modifier.padding(12.dp)
                                        )
                                    }
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(14.dp))
                    }

                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = InkDark),
                        border = BorderStroke(1.dp, CardBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text(
                                text = "Từ ghép thực tế (chạm để nghe)",
                                color = GoldAccent,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = NotoSansJP
                            )
                            Spacer(modifier = Modifier.height(10.dp))

                            if (detail.compounds.isNotEmpty()) {
                                detail.compounds.forEachIndexed { idx, comp ->
                                    CompoundWordRow(
                                        compound = comp,
                                        onPlay = { TtsManager.speak(context, comp.word, comp.reading) }
                                    )
                                    if (idx < detail.compounds.lastIndex) {
                                        Spacer(modifier = Modifier.height(8.dp))
                                    }
                                }
                                Spacer(modifier = Modifier.height(12.dp))
                            }

                            KanjiReadingChipsRow(title = "Âm Kun", readings = detail.kunReadings)
                            if (detail.kunReadings.isNotEmpty() && detail.onReadings.isNotEmpty()) {
                                Spacer(modifier = Modifier.height(8.dp))
                            }
                            KanjiReadingChipsRow(title = "Âm On", readings = detail.onReadings)
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    if (detail.confusables.isNotEmpty()) {
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = InkDark),
                            border = BorderStroke(1.dp, CardBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Filled.CompareArrows,
                                            contentDescription = null,
                                            tint = NihonRedLight,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = "Phân biệt chữ dễ nhầm",
                                            color = NihonRedLight,
                                            fontSize = 16.sp,
                                            fontWeight = FontWeight.Bold,
                                            fontFamily = NotoSansJP
                                        )
                                    }
                                    TextButton(
                                        onClick = { onNavigateToConfusableDrill(detail.kanji, levelStr) }
                                    ) {
                                        Text("Luyện ngay", color = GoldAccent, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                    }
                                }

                                Spacer(modifier = Modifier.height(8.dp))
                                val displayList: List<KanjiDetail> = if (confusableDetails.isNotEmpty()) {
                                    confusableDetails
                                } else {
                                    detail.confusables.map { ch ->
                                        viewModel.getCachedDetail(ch) ?: KanjiDetail(
                                            kanji = ch,
                                            grade = null,
                                            strokeCount = null,
                                            meanings = emptyList(),
                                            kunReadings = emptyList(),
                                            onReadings = emptyList(),
                                            jlpt = null,
                                            unicode = null,
                                            heisigEn = null
                                        )
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    displayList.take(3).forEach { twin ->
                                        Surface(
                                            shape = RoundedCornerShape(12.dp),
                                            color = InkMedium,
                                            border = BorderStroke(1.dp, CardBorder),
                                            modifier = Modifier
                                                .weight(1f)
                                                .clickable { onNavigateToKanji(twin.kanji) }
                                        ) {
                                            Column(
                                                modifier = Modifier.padding(10.dp),
                                                horizontalAlignment = Alignment.CenterHorizontally
                                            ) {
                                                Text(
                                                    text = twin.kanji,
                                                    fontSize = 32.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    fontFamily = NotoSansJP,
                                                    color = TextPrimary
                                                )
                                                if (twin.hanViet.isNotBlank()) {
                                                    Text(
                                                        text = twin.hanViet,
                                                        fontSize = 12.sp,
                                                        color = GoldAccent,
                                                        fontWeight = FontWeight.Bold,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }
                                                val twinMeaning = twin.meanings.firstOrNull() ?: ""
                                                if (twinMeaning.isNotBlank()) {
                                                    Text(
                                                        text = twinMeaning,
                                                        fontSize = 11.sp,
                                                        color = TextSecondary,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis,
                                                        textAlign = TextAlign.Center
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(24.dp))
                }
            }
        }
    }
}

@Composable
private fun CompoundWordRow(
    compound: KanjiCompound,
    onPlay: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = InkMedium,
        border = BorderStroke(1.dp, CardBorder),
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onPlay() }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = compound.word,
                        color = TextPrimary,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = NotoSansJP
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = compound.reading,
                        color = SakuraPink,
                        fontSize = 14.sp,
                        fontFamily = NotoSansJP
                    )
                }
                Text(
                    text = compound.meaning,
                    color = TextSecondary,
                    fontSize = 13.sp,
                    fontFamily = NotoSansJP
                )
            }
            Icon(
                imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                contentDescription = "Nghe từ ghép",
                tint = GoldAccent,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun KanjiReadingChipsRow(title: String, readings: List<String>) {
    if (readings.isEmpty()) return
    Column {
        Text(
            text = title,
            color = TextSecondary,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = NotoSansJP
        )
        Spacer(modifier = Modifier.height(6.dp))
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            readings.forEach { reading ->
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = InkLight
                ) {
                    Text(
                        text = reading,
                        color = TextPrimary,
                        fontSize = 14.sp,
                        fontFamily = NotoSansJP,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }
        }
    }
}
