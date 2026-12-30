package com.group02.mobile.ui.screens.alphabet

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.SlowMotionVideo
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.group02.mobile.data.model.alphabet.KanaType
import com.group02.mobile.data.model.content.KanaDbInfo
import com.group02.mobile.data.repository.ContentRepository
import com.group02.mobile.data.repository.KanaRepository
import com.group02.mobile.ui.theme.*
import com.group02.mobile.utils.TtsManager
import com.group02.mobile.viewmodel.KanaViewModel
import com.group02.mobile.viewmodel.SharedPracticeViewModel

@Composable
fun KanaStudyRoute(
    rowId: String,
    kanaType: KanaType,
    viewModel: KanaViewModel,
    onNavigateBack: () -> Unit
) {
    val row = KanaRepository.getRowById(rowId) ?: return
    var currentIndex by remember { mutableIntStateOf(0) }
    val char = row.characters.getOrNull(currentIndex) ?: return

    val context = LocalContext.current
    val oppositeType = if (kanaType == KanaType.HIRAGANA) KanaType.KATAKANA else KanaType.HIRAGANA
    val accent = if (kanaType == KanaType.HIRAGANA) SakuraPink else GoldAccent

    var kanaDbMap by remember { mutableStateOf<Map<String, KanaDbInfo>>(emptyMap()) }
    LaunchedEffect(Unit) {
        TtsManager.init(context)
        kanaDbMap = runCatching { ContentRepository(context).getKanaInfoMap() }.getOrDefault(emptyMap())
    }

    val mainText = KanaRepository.getCharacterDisplay(char, kanaType)
    val counterpartText = KanaRepository.getCharacterDisplay(char, oppositeType)
    val subText = char.romaji
    val hintInfo = remember(mainText, kanaType) { KanaLearningHints.getHint(char, kanaType) }
    val strokeCount = kanaDbMap[mainText]?.strokeCount

    LaunchedEffect(mainText) {
        KanaProgressStore.markPracticed(context, mainText)
    }

    val exampleWord = if (kanaType == KanaType.KATAKANA && char.exampleWordKatakana.isNotEmpty()) char.exampleWordKatakana else char.exampleWord
    val exampleRomaji = if (kanaType == KanaType.KATAKANA && char.exampleWordKatakana.isNotEmpty()) char.exampleWordKatakanaRomaji else char.exampleWordRomaji
    val exampleMeaning = if (kanaType == KanaType.KATAKANA && char.exampleWordKatakana.isNotEmpty()) char.exampleWordKatakanaMeaning else char.exampleWordMeaning

    val rowChars = remember(row, kanaType) {
        row.characters.map { KanaRepository.getCharacterDisplay(it, kanaType) }
    }

    StudyContent(
        title = "Học Từ — ${row.rowNameDisplay}",
        mainText = mainText,
        subText = subText,
        exampleWord = exampleWord,
        exampleRomaji = exampleRomaji,
        exampleMeaning = exampleMeaning,
        currentIndex = currentIndex,
        totalItems = row.characters.size,
        onPrev = { if (currentIndex > 0) currentIndex-- },
        onNext = { if (currentIndex < row.characters.size - 1) currentIndex++ },
        onPlayMainAudio = { TtsManager.speak(context, mainText, subText, 1.0f) },
        onPlayExampleAudio = { TtsManager.speak(context, exampleWord, exampleRomaji) },
        onNavigateBack = onNavigateBack,
        accent = accent,
        counterpartText = counterpartText,
        strokeCount = strokeCount,
        mnemonic = hintInfo.mnemonic,
        pronunciationTip = hintInfo.pronunciationTip,
        rowChars = rowChars,
        onSelectIndex = { idx -> currentIndex = idx },
        onPlaySlowAudio = { TtsManager.speak(context, mainText, subText, 0.65f) }
    )
}

@Composable
fun CustomStudyRoute(
    viewModel: SharedPracticeViewModel,
    onNavigateBack: () -> Unit
) {
    val vocabularies by viewModel.vocabularies.collectAsState()
    var currentIndex by remember { mutableIntStateOf(0) }
    val context = LocalContext.current

    if (vocabularies.isEmpty()) {
        Box(modifier = Modifier.fillMaxSize().background(InkBlack), contentAlignment = Alignment.Center) {
            Text("Không có từ vựng nào.", color = TextPrimary)
        }
        return
    }

    val vocab = vocabularies.getOrNull(currentIndex) ?: return

    val mainText = if (vocab.kanji.isNotEmpty()) vocab.kanji else vocab.hiragana
    val subText = if (vocab.kanji.isNotEmpty()) vocab.hiragana else vocab.romaji

    val exampleWord = ""
    val exampleRomaji = vocab.romaji
    val exampleMeaning = vocab.meaning

    StudyContent(
        title = "Học Từ Cá Nhân",
        mainText = mainText,
        subText = subText,
        exampleWord = exampleWord,
        exampleRomaji = exampleRomaji,
        exampleMeaning = exampleMeaning,
        currentIndex = currentIndex,
        totalItems = vocabularies.size,
        onPrev = { if (currentIndex > 0) currentIndex-- },
        onNext = { if (currentIndex < vocabularies.size - 1) currentIndex++ },
        onPlayMainAudio = { TtsManager.speak(context, mainText, vocab.romaji) },
        onPlayExampleAudio = {},
        onNavigateBack = onNavigateBack
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StudyContent(
    title: String,
    mainText: String,
    subText: String,
    exampleWord: String,
    exampleRomaji: String,
    exampleMeaning: String,
    currentIndex: Int,
    totalItems: Int,
    onPrev: () -> Unit,
    onNext: () -> Unit,
    onPlayMainAudio: () -> Unit,
    onPlayExampleAudio: () -> Unit,
    onNavigateBack: () -> Unit,
    accent: Color = SakuraPink,
    counterpartText: String? = null,
    strokeCount: Int? = null,
    mnemonic: String? = null,
    pronunciationTip: String? = null,
    rowChars: List<String> = emptyList(),
    onSelectIndex: ((Int) -> Unit)? = null,
    onPlaySlowAudio: (() -> Unit)? = null
) {
    val progress = if (totalItems > 0) ((currentIndex + 1).toFloat() / totalItems.toFloat()).coerceIn(0f, 1f) else 0f

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(InkBlack)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            CenterAlignedTopAppBar(
                title = {
                    Text(
                        text = title,
                        fontFamily = NotoSansJP,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary,
                        fontSize = 19.sp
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
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                    containerColor = InkDark
                )
            )

            LinearProgressIndicator(
                progress = { progress },
                color = accent,
                trackColor = InkDark,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(4.dp),
                gapSize = 0.dp,
                drawStopIndicator = {}
            )

            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                if (rowChars.isNotEmpty() && onSelectIndex != null) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)
                    ) {
                        rowChars.forEachIndexed { idx, glyph ->
                            val selected = idx == currentIndex
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = if (selected) accent else InkDark,
                                border = BorderStroke(1.dp, if (selected) accent else CardBorder),
                                modifier = Modifier.clickable { onSelectIndex(idx) }
                            ) {
                                Text(
                                    text = glyph,
                                    color = if (selected) InkBlack else TextSecondary,
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = NotoSansJP,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }
                }

                // Framed Calligraphy Character Card
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = InkDark,
                    border = BorderStroke(1.2.dp, accent.copy(alpha = 0.55f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        if (!counterpartText.isNullOrBlank() || (strokeCount != null && strokeCount > 0)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (!counterpartText.isNullOrBlank()) {
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = InkMedium,
                                        border = BorderStroke(0.8.dp, CardBorder)
                                    ) {
                                        Text(
                                            text = "Đối chiếu: $counterpartText",
                                            color = TextSecondary,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold,
                                            fontFamily = NotoSansJP,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                        )
                                    }
                                } else {
                                    Spacer(modifier = Modifier.width(1.dp))
                                }

                                if (strokeCount != null && strokeCount > 0) {
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = GoldAccent.copy(alpha = 0.16f),
                                        border = BorderStroke(0.8.dp, GoldAccent.copy(alpha = 0.5f))
                                    ) {
                                        Text(
                                            text = "$strokeCount nét",
                                            color = GoldAccent,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                            }
                        }

                        Box(
                            modifier = Modifier
                                .size(190.dp)
                                .background(InkBlack, RoundedCornerShape(20.dp))
                                .border(1.dp, CardBorder, RoundedCornerShape(20.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            KanaCrosshairGrid(modifier = Modifier.fillMaxSize(), color = CardBorder.copy(alpha = 0.55f))
                            Text(
                                text = mainText,
                                fontSize = if (mainText.length > 2) 60.sp else 108.sp,
                                color = accent,
                                fontFamily = NotoSansJP,
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.Center
                            )
                        }

                        Text(
                            text = subText,
                            fontSize = 30.sp,
                            color = TextPrimary,
                            fontFamily = NotoSansJP,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center
                        )

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Button(
                                onClick = onPlayMainAudio,
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = InkBlack)
                            ) {
                                Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Nghe chuẩn", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            }
                            if (onPlaySlowAudio != null) {
                                OutlinedButton(
                                    onClick = onPlaySlowAudio,
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(1.dp, accent.copy(alpha = 0.65f)),
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = accent)
                                ) {
                                    Icon(Icons.Default.SlowMotionVideo, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("0.65x", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                }
                            }
                        }
                    }
                }

                // Mnemonic & Pronunciation Card
                if (!mnemonic.isNullOrBlank()) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = InkDark,
                        border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.35f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Lightbulb,
                                    contentDescription = null,
                                    tint = GoldAccent,
                                    modifier = Modifier.size(17.dp)
                                )
                                Text(
                                    text = "Mẹo ghi nhớ & Phát âm",
                                    color = GoldAccent,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Text(
                                text = mnemonic,
                                color = TextPrimary,
                                fontSize = 13.sp,
                                lineHeight = 19.sp,
                                fontFamily = NotoSansJP
                            )
                            if (!pronunciationTip.isNullOrBlank()) {
                                Text(
                                    text = "Lưu ý: $pronunciationTip",
                                    color = TextSecondary,
                                    fontSize = 12.sp,
                                    lineHeight = 17.sp
                                )
                            }
                        }
                    }
                }

                // Example Word Card
                if (exampleWord.isNotEmpty() || exampleMeaning.isNotEmpty()) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = InkDark,
                        border = BorderStroke(1.dp, CardBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = if (exampleWord.isNotEmpty()) "Từ ví dụ" else "Nghĩa",
                                    fontSize = 11.sp,
                                    color = TextHint,
                                    fontFamily = NotoSansJP
                                )
                                if (exampleWord.isNotEmpty()) {
                                    Text(
                                        text = exampleWord,
                                        fontSize = 26.sp,
                                        color = TextPrimary,
                                        fontFamily = NotoSansJP,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                if (exampleRomaji.isNotEmpty()) {
                                    Text(
                                        text = exampleRomaji,
                                        fontSize = 13.sp,
                                        color = TextSecondary,
                                        fontFamily = NotoSansJP
                                    )
                                }
                                if (exampleMeaning.isNotEmpty()) {
                                    Text(
                                        text = exampleMeaning,
                                        fontSize = 15.sp,
                                        color = NihonRedLight,
                                        fontWeight = FontWeight.Bold,
                                        fontFamily = NotoSansJP
                                    )
                                }
                            }
                            if (exampleWord.isNotEmpty()) {
                                IconButton(
                                    onClick = onPlayExampleAudio,
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(CircleShape)
                                        .background(accent.copy(alpha = 0.16f))
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                                        contentDescription = "Phát âm ví dụ",
                                        tint = accent
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Bottom Navigation Bar
            Surface(color = InkDark, modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(
                        onClick = onPrev,
                        enabled = currentIndex > 0,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, CardBorder),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = TextPrimary)
                    ) {
                        Text("◀ Trước", fontWeight = FontWeight.Bold)
                    }

                    Text(
                        text = "${currentIndex + 1} / $totalItems",
                        color = TextSecondary,
                        fontWeight = FontWeight.Bold,
                        fontFamily = NotoSansJP
                    )

                    Button(
                        onClick = onNext,
                        enabled = currentIndex < totalItems - 1,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = NihonRedLight, contentColor = TextPrimary)
                    ) {
                        Text("Tiếp ▶", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}
