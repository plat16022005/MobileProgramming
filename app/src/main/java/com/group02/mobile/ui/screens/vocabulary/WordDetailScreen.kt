package com.group02.mobile.ui.screens.vocabulary

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.outlined.CheckCircle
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
import com.group02.mobile.data.model.content.ConjugationLabels
import com.group02.mobile.data.model.content.PosLabels
import com.group02.mobile.ui.components.FuriganaText
import com.group02.mobile.ui.components.JlptBadge
import com.group02.mobile.ui.components.NihonStyleCard
import com.group02.mobile.ui.components.PitchAccentVisualizer
import com.group02.mobile.ui.components.SentenceWithVocabCard
import com.group02.mobile.ui.theme.*
import com.group02.mobile.utils.LearnedWordMapper
import com.group02.mobile.utils.TtsManager
import com.group02.mobile.viewmodel.DictionaryViewModel

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun WordDetailScreen(
    wordId: String,
    viewModel: DictionaryViewModel,
    onNavigateBack: () -> Unit,
    onNavigateToKanji: (String) -> Unit,
    onNavigateToWord: (String) -> Unit = {},
    onNavigateToGrammar: (String) -> Unit = {}
) {
    val context = LocalContext.current
    val detail by viewModel.selectedWordDetail.collectAsState()
    val isLoading by viewModel.isDetailLoading.collectAsState()
    val learnedWords by viewModel.allLearnedWords.collectAsState()
    val togglingWordId by viewModel.togglingWordId.collectAsState()
    var conjugationExpanded by remember { mutableStateOf(false) }

    LaunchedEffect(wordId) {
        TtsManager.init(context)
        viewModel.loadWordDetail(wordId)
    }

    val isLearned = remember(detail, learnedWords) {
        val d = detail ?: return@remember false
        learnedWords.any { learned ->
            LearnedWordMapper.isLearnedMatch(d.id, d.kanji, d.kana, learned)
        }
    }

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    Text(
                        text = "Chi tiết từ vựng",
                        fontFamily = NotoSansJP,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary,
                        fontSize = 20.sp
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Quay lại", tint = TextPrimary)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = InkDark)
            )
        },
        containerColor = InkBlack
    ) { innerPadding ->
        when {
            isLoading -> {
                Box(
                    modifier = Modifier.fillMaxSize().padding(innerPadding),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = SakuraPink)
                }
            }
            detail == null -> {
                Box(
                    modifier = Modifier.fillMaxSize().padding(innerPadding),
                    contentAlignment = Alignment.Center
                ) {
                    Text("Không tìm thấy thông tin từ vựng.", color = TextSecondary, fontFamily = NotoSansJP)
                }
            }
            else -> {
                val w = detail!!
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // ── Hero Card ───────────────────────────────────────────
                    NihonStyleCard(
                        large = true,
                        borderColor = if (isLearned) SuccessGreen else CardBorder,
                        accentStripeColor = if (isLearned) SuccessGreen else SakuraPink,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    w.jlpt?.let { JlptBadge(it) }
                                    if (w.isCommon) {
                                        Surface(
                                            shape = RoundedCornerShape(6.dp),
                                            color = GoldAccent.copy(alpha = 0.16f)
                                        ) {
                                            Text(
                                                "Phổ biến",
                                                color = GoldAccent,
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Bold,
                                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                    if (w.isAteji) {
                                        Surface(
                                            shape = RoundedCornerShape(6.dp),
                                            color = NihonRedLight.copy(alpha = 0.18f),
                                            border = BorderStroke(1.dp, NihonRedLight.copy(alpha = 0.6f))
                                        ) {
                                            Text(
                                                "Ateji",
                                                color = NihonRedLight,
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Bold,
                                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                    w.freqRank?.let {
                                        Surface(
                                            shape = RoundedCornerShape(6.dp),
                                            color = InkLight
                                        ) {
                                            Text(
                                                "#$it",
                                                color = TextSecondary,
                                                fontSize = 11.sp,
                                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                }
                                IconButton(
                                    onClick = { TtsManager.speak(context, w.kana.ifEmpty { w.kanji }, "") }
                                ) {
                                    Icon(
                                        Icons.AutoMirrored.Filled.VolumeUp,
                                        contentDescription = "Nghe phát âm",
                                        tint = SakuraPink
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(10.dp))

                            FuriganaText(
                                segments = w.furigana,
                                fallbackText = w.displayWord,
                                fontSize = 38.sp,
                                rubyFontSize = 14.sp
                            )

                            if (w.kanji.isNotEmpty() && w.kana.isNotEmpty() && w.furigana.isEmpty()) {
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(w.kana, color = SakuraPink, fontSize = 18.sp, fontFamily = NotoSansJP)
                            }

                            if (w.allKanji.size > 1) {
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = "Cách viết khác: ${w.allKanji.drop(1).joinToString(" · ")}",
                                    color = TextHint,
                                    fontSize = 12.sp,
                                    fontFamily = NotoSansJP,
                                    textAlign = TextAlign.Center
                                )
                            }

                            Spacer(modifier = Modifier.height(14.dp))

                            Button(
                                onClick = { viewModel.toggleLearnedRich(w) },
                                enabled = togglingWordId != w.id,
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (isLearned) SuccessGreen.copy(alpha = 0.2f) else GoldAccent,
                                    contentColor = if (isLearned) SuccessGreen else InkDark
                                ),
                                border = if (isLearned) BorderStroke(1.dp, SuccessGreen) else null
                            ) {
                                Icon(
                                    imageVector = if (isLearned) Icons.Filled.CheckCircle else Icons.Outlined.CheckCircle,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = if (isLearned) "Đã thuộc từ này" else "Đánh dấu đã thuộc",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp
                                )
                            }
                        }
                    }

                    // ── Pitch Accent Card ───────────────────────────────────
                    val pitch = w.pitch
                    val pitchKana = w.kana
                    if (pitch != null && pitchKana.isNotEmpty()) {
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = InkDark),
                            border = BorderStroke(1.dp, CardBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Box(modifier = Modifier.padding(16.dp)) {
                                PitchAccentVisualizer(kana = pitchKana, pitch = pitch)
                            }
                        }
                    }

                    // ── Multi-Sense Meanings ────────────────────────────────
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = InkDark),
                        border = BorderStroke(1.dp, CardBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Text(
                                text = "Nghĩa & cách dùng",
                                color = SakuraPink,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = NotoSansJP
                            )
                            val senses = if (w.senses.isNotEmpty()) w.senses else listOf(
                                com.group02.mobile.data.model.content.WordSense(listOf(w.meaningsVi))
                            )
                            senses.forEachIndexed { idx, sense ->
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    if (sense.pos.isNotEmpty()) {
                                        FlowRow(
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            verticalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            sense.pos.take(4).forEach { code ->
                                                Surface(
                                                    shape = RoundedCornerShape(6.dp),
                                                    color = InkLight
                                                ) {
                                                    Text(
                                                        text = PosLabels.labelVi(code),
                                                        color = SakuraPinkLight,
                                                        fontSize = 11.sp,
                                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                    Text(
                                        text = "${idx + 1}. ${sense.glosses.joinToString("; ")}",
                                        color = TextPrimary,
                                        fontSize = 16.sp,
                                        lineHeight = 23.sp,
                                        fontFamily = NotoSansJP
                                    )
                                    sense.info.forEach { note ->
                                        Text(
                                            text = "• $note",
                                            color = TextSecondary,
                                            fontSize = 13.sp,
                                            lineHeight = 19.sp,
                                            fontFamily = NotoSansJP
                                        )
                                    }
                                }
                                if (idx < senses.lastIndex) {
                                    HorizontalDivider(color = CardBorder.copy(alpha = 0.6f))
                                }
                            }
                        }
                    }

                    // ── Kanji Breakdown Chips ───────────────────────────────
                    if (w.kanjiChars.isNotEmpty()) {
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = InkDark),
                            border = BorderStroke(1.dp, CardBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text(
                                    text = "Chữ Hán trong từ (chạm để xem nét viết)",
                                    color = SakuraPink,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = NotoSansJP
                                )
                                w.kanjiChars.forEach { k ->
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = InkMedium,
                                        border = BorderStroke(1.dp, CardBorder),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable { onNavigateToKanji(k.character) }
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(12.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = k.character,
                                                fontSize = 30.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = GoldAccent,
                                                fontFamily = NotoSansJP
                                            )
                                            Spacer(modifier = Modifier.width(12.dp))
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = k.meaningsVi,
                                                    color = TextPrimary,
                                                    fontSize = 14.sp,
                                                    fontFamily = NotoSansJP,
                                                    maxLines = 2
                                                )
                                                k.strokeCount?.let {
                                                    Text("$it nét", color = TextHint, fontSize = 12.sp)
                                                }
                                            }
                                            k.jlpt?.let { JlptBadge(it) }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // ── Expandable Conjugation Table ────────────────────────
                    val conj = w.conjugation
                    if (conj != null && conj.displayForms.isNotEmpty()) {
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = InkDark),
                            border = BorderStroke(1.dp, CardBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { conjugationExpanded = !conjugationExpanded },
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Text(
                                            text = "Bảng chia thể",
                                            color = SakuraPink,
                                            fontSize = 16.sp,
                                            fontWeight = FontWeight.Bold,
                                            fontFamily = NotoSansJP
                                        )
                                        Text(
                                            text = conj.classLabelVi(),
                                            color = TextSecondary,
                                            fontSize = 12.sp
                                        )
                                    }
                                    Icon(
                                        imageVector = if (conjugationExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                        contentDescription = null,
                                        tint = SakuraPink
                                    )
                                }
                                AnimatedVisibility(visible = conjugationExpanded) {
                                    Column(
                                        modifier = Modifier.padding(top = 12.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        ConjugationLabels.orderedKeys.forEach { (key, labelVi) ->
                                            val formText = conj.displayForms[key] ?: return@forEach
                                            val speakText = conj.readingForms[key] ?: formText
                                            Surface(
                                                shape = RoundedCornerShape(10.dp),
                                                color = InkMedium,
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clickable { TtsManager.speak(context, speakText, "") }
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Column(modifier = Modifier.weight(1f)) {
                                                        Text(labelVi, color = TextSecondary, fontSize = 12.sp)
                                                        Text(
                                                            formText,
                                                            color = TextPrimary,
                                                            fontSize = 16.sp,
                                                            fontWeight = FontWeight.Bold,
                                                            fontFamily = NotoSansJP
                                                        )
                                                    }
                                                    Icon(
                                                        Icons.AutoMirrored.Filled.VolumeUp,
                                                        contentDescription = "Nghe",
                                                        tint = SakuraPink,
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // ── Related Words & Antonyms ────────────────────────────
                    if (w.relatedWords.isNotEmpty()) {
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = InkDark),
                            border = BorderStroke(1.dp, CardBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text(
                                    text = "Từ trái nghĩa & Từ liên quan",
                                    color = GoldAccent,
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = NotoSansJP
                                )
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    w.relatedWords.forEach { rel ->
                                        val isAntonym = rel.relation == "antonym"
                                        val accent = if (isAntonym) NihonRedLight else SakuraPink
                                        val shortMeaning = rel.meaningsVi.substringBefore(";").trim()
                                        Surface(
                                            shape = RoundedCornerShape(10.dp),
                                            color = accent.copy(alpha = 0.12f),
                                            border = BorderStroke(1.dp, accent.copy(alpha = 0.5f)),
                                            modifier = Modifier.clickable {
                                                if (rel.targetId.isNotBlank()) onNavigateToWord(rel.targetId)
                                            }
                                        ) {
                                            Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                                ) {
                                                    Text(
                                                        text = if (isAntonym) "Trái nghĩa" else "Liên quan",
                                                        color = accent,
                                                        fontSize = 10.sp,
                                                        fontWeight = FontWeight.Bold
                                                    )
                                                    rel.jlpt?.let { JlptBadge(it) }
                                                }
                                                Text(
                                                    text = rel.text,
                                                    color = TextPrimary,
                                                    fontSize = 15.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    fontFamily = NotoSansJP
                                                )
                                                if (shortMeaning.isNotBlank()) {
                                                    Text(
                                                        text = shortMeaning,
                                                        color = TextSecondary,
                                                        fontSize = 11.sp,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis,
                                                        modifier = Modifier.widthIn(max = 150.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // ── Related Grammar ─────────────────────────────────────
                    if (w.relatedGrammar.isNotEmpty()) {
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = InkDark),
                            border = BorderStroke(1.dp, CardBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text(
                                    text = "Ngữ pháp liên quan (${w.relatedGrammar.size})",
                                    color = SakuraPink,
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = NotoSansJP
                                )
                                w.relatedGrammar.forEach { g ->
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = InkMedium,
                                        border = BorderStroke(1.dp, CardBorder),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable { onNavigateToGrammar(g.id) }
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            if (g.level.isNotBlank()) JlptBadge(g.level)
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = g.pattern,
                                                    color = SakuraPinkLight,
                                                    fontSize = 15.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    fontFamily = NotoSansJP
                                                )
                                                Text(
                                                    text = g.meaningVi,
                                                    color = TextSecondary,
                                                    fontSize = 13.sp,
                                                    maxLines = 2,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // ── Example Sentences ───────────────────────────────────
                    if (w.sentences.isNotEmpty()) {
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = InkDark),
                            border = BorderStroke(1.dp, CardBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text(
                                    text = "Câu ví dụ (${w.sentences.size})",
                                    color = SakuraPink,
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = NotoSansJP
                                )
                                w.sentences.forEach { s ->
                                    SentenceWithVocabCard(
                                        sentence = s,
                                        onSpeak = { TtsManager.speak(context, s.japanese, "") },
                                        onWordClick = onNavigateToWord
                                    )
                                }
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                }
            }
        }
    }
}
