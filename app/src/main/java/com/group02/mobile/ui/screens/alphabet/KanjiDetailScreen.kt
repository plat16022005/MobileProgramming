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
import com.group02.mobile.data.model.content.KanjiStrokeData
import com.group02.mobile.ui.components.JlptBadge
import com.group02.mobile.ui.components.NihonStyleCard
import com.group02.mobile.ui.components.SentenceWithVocabCard
import com.group02.mobile.ui.components.StrokeOrderPlayer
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
    onNavigateToConfusableDrill: (focusKanji: String, level: String?) -> Unit,
    onNavigateToWord: (String) -> Unit = {}
) {
    val context = LocalContext.current
    val kanjiDetail by viewModel.kanjiDetail.collectAsState()
    val confusableDetails by viewModel.confusableDetails.collectAsState()
    val learnedMap by viewModel.learnedKanjiMap.collectAsState()
    val togglingKanji by viewModel.togglingKanji.collectAsState()
    val isLoading by viewModel.isDetailLoading.collectAsState()
    val error by viewModel.detailError.collectAsState()

    LaunchedEffect(kanji) {
        TtsManager.init(context)
        viewModel.fetchKanjiDetail(kanji)
    }

    val srsState = learnedMap[kanji] ?: kanjiDetail?.let { learnedMap[it.kanji] }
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
                    NihonStyleCard(
                        large = true,
                        borderColor = if (isMastered) GoldAccent else CardBorder,
                        accentStripeColor = if (isMastered) GoldAccent else NihonRedLight,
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
                                    detail.kanjiSet?.let { kSet ->
                                        val setLabel = when (kSet) {
                                            "joyo" -> "Jōyō"
                                            "jinmeiyo" -> "Jinmeiyō"
                                            else -> null
                                        }
                                        if (setLabel != null) {
                                            Surface(
                                                shape = RoundedCornerShape(8.dp),
                                                color = GoldAccent.copy(alpha = 0.16f),
                                                border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.5f))
                                            ) {
                                                Text(
                                                    text = setLabel,
                                                    color = GoldAccent,
                                                    fontSize = 12.sp,
                                                    fontWeight = FontWeight.Medium,
                                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                                )
                                            }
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
                            enabled = togglingKanji != detail.kanji,
                            modifier = Modifier.weight(1.2f),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (isLearned) SuccessGreen.copy(alpha = 0.2f) else GoldAccent,
                                contentColor = if (isLearned) SuccessGreen else InkDark
                            ),
                            border = if (isLearned) BorderStroke(1.dp, SuccessGreen) else null
                        ) {
                            Icon(
                                imageVector = if (isLearned) Icons.Default.CheckCircle else Icons.Default.RadioButtonUnchecked,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (isLearned) "Đã học" else "Đánh dấu học",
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

                    Spacer(modifier = Modifier.height(8.dp))

                    Button(
                        onClick = {
                            if (isMastered) viewModel.unmarkKanjiMastered(detail)
                            else viewModel.markKanjiMastered(detail)
                        },
                        enabled = togglingKanji != detail.kanji,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isMastered) GoldAccent.copy(alpha = 0.22f) else InkDark,
                            contentColor = GoldAccent
                        ),
                        border = BorderStroke(
                            1.dp,
                            if (isMastered) GoldAccent else GoldAccent.copy(alpha = 0.65f)
                        )
                    ) {
                        Icon(
                            imageVector = Icons.Default.Star,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (isMastered) "Đã thuộc lòng (nhấn để bỏ)" else "Đánh dấu thuộc lòng Kanji",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    if (detail.onReadings.isNotEmpty() || detail.kunReadings.isNotEmpty() || detail.nanori.isNotEmpty()) {
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = InkDark),
                            border = BorderStroke(1.dp, CardBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Text(
                                    text = "Âm đọc (On / Kun)",
                                    color = GoldAccent,
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = NotoSansJP
                                )
                                if (detail.onReadings.isNotEmpty()) {
                                    Spacer(modifier = Modifier.height(10.dp))
                                    KanjiReadingChipsRow(
                                        title = "Âm On (Onyomi)",
                                        readings = detail.onReadings,
                                        accentColor = NihonRedLight,
                                        onClickReading = { reading ->
                                            TtsManager.speak(context, reading.replace(".", "").replace("-", ""), "")
                                        }
                                    )
                                }
                                if (detail.kunReadings.isNotEmpty()) {
                                    Spacer(modifier = Modifier.height(10.dp))
                                    KanjiReadingChipsRow(
                                        title = "Âm Kun (Kunyomi)",
                                        readings = detail.kunReadings,
                                        accentColor = SakuraPink,
                                        onClickReading = { reading ->
                                            TtsManager.speak(context, reading.replace(".", "").replace("-", ""), "")
                                        }
                                    )
                                }
                                if (detail.nanori.isNotEmpty()) {
                                    Spacer(modifier = Modifier.height(10.dp))
                                    KanjiReadingChipsRow(
                                        title = "Âm tên riêng (Nanori)",
                                        readings = detail.nanori.take(8),
                                        accentColor = null,
                                        onClickReading = { reading ->
                                            TtsManager.speak(context, reading.replace(".", "").replace("-", ""), "")
                                        }
                                    )
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(14.dp))
                    }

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

                    if (detail.strokePaths.isNotEmpty()) {
                        StrokeOrderPlayer(
                            strokeData = KanjiStrokeData(
                                character = detail.kanji,
                                strokeCount = detail.strokePaths.size,
                                paths = detail.strokePaths
                            )
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                    }

                    if (detail.compounds.isNotEmpty()) {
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

                                detail.compounds.forEachIndexed { idx, comp ->
                                    CompoundWordRow(
                                        compound = comp,
                                        onPlay = { TtsManager.speak(context, comp.word, comp.reading) },
                                        onOpenWord = if (comp.wordId.isNotBlank()) {
                                            { onNavigateToWord(comp.wordId) }
                                        } else null
                                    )
                                    if (idx < detail.compounds.lastIndex) {
                                        Spacer(modifier = Modifier.height(8.dp))
                                    }
                                }
                            }
                        }
                    }

                    if (detail.sentences.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(14.dp))
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = InkDark),
                            border = BorderStroke(1.dp, CardBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text(
                                    text = "Câu ví dụ chứa ${detail.kanji} (${detail.sentences.size})",
                                    color = SakuraPink,
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = NotoSansJP
                                )
                                detail.sentences.forEach { s ->
                                    SentenceWithVocabCard(
                                        sentence = s,
                                        onSpeak = { TtsManager.speak(context, s.japanese, "") },
                                        onWordClick = onNavigateToWord
                                    )
                                }
                            }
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
    onPlay: () -> Unit,
    onOpenWord: (() -> Unit)? = null
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = InkMedium,
        border = BorderStroke(1.dp, CardBorder),
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onOpenWord?.invoke() ?: onPlay() }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = compound.word,
                        color = TextPrimary,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = NotoSansJP
                    )
                    Text(
                        text = compound.reading,
                        color = SakuraPink,
                        fontSize = 14.sp,
                        fontFamily = NotoSansJP
                    )
                    compound.jlpt?.let { JlptBadge(it) }
                }
                Text(
                    text = compound.meaning,
                    color = TextSecondary,
                    fontSize = 13.sp,
                    fontFamily = NotoSansJP
                )
            }
            IconButton(onClick = onPlay) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                    contentDescription = "Nghe từ ghép",
                    tint = GoldAccent,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun KanjiReadingChipsRow(
    title: String,
    readings: List<String>,
    accentColor: androidx.compose.ui.graphics.Color? = null,
    onClickReading: ((String) -> Unit)? = null
) {
    if (readings.isEmpty()) return
    Column {
        Text(
            text = title,
            color = accentColor ?: TextSecondary,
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
                    color = accentColor?.copy(alpha = 0.14f) ?: InkLight,
                    border = accentColor?.let { BorderStroke(1.dp, it.copy(alpha = 0.45f)) },
                    modifier = if (onClickReading != null) {
                        Modifier.clickable { onClickReading(reading) }
                    } else Modifier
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
