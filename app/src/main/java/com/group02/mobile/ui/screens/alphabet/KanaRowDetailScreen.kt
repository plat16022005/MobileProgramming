package com.group02.mobile.ui.screens.alphabet

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material.icons.filled.SlowMotionVideo
import androidx.compose.material.icons.filled.Style
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.group02.mobile.data.model.alphabet.KanaType
import com.group02.mobile.data.model.content.KanaDbInfo
import com.group02.mobile.data.repository.ContentRepository
import com.group02.mobile.data.repository.KanaRepository
import com.group02.mobile.ui.theme.*
import com.group02.mobile.utils.TtsManager

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun KanaRowDetailScreen(
    rowId: String,
    kanaType: KanaType,
    onNavigateBack: () -> Unit,
    onNavigateToStudy: () -> Unit,
    onNavigateToWriting: () -> Unit,
    onNavigateToFlashCard: () -> Unit,
    onNavigateToQuiz: () -> Unit,
    onNavigateToChallenge: () -> Unit
) {
    val row = KanaRepository.getRowById(rowId) ?: return
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    val accent = if (kanaType == KanaType.HIRAGANA) SakuraPink else GoldAccent
    val oppositeType = if (kanaType == KanaType.HIRAGANA) KanaType.KATAKANA else KanaType.HIRAGANA

    var kanaDbMap by remember { mutableStateOf<Map<String, KanaDbInfo>>(emptyMap()) }
    var practicedSet by remember { mutableStateOf(KanaProgressStore.getPracticedChars(context)) }
    var bestScore by remember { mutableIntStateOf(KanaProgressStore.getRowBestScore(context, rowId, kanaType)) }
    var selectedIdx by remember(rowId) { mutableIntStateOf(0) }

    LaunchedEffect(Unit) {
        TtsManager.init(context)
        kanaDbMap = runCatching { ContentRepository(context).getKanaInfoMap() }.getOrDefault(emptyMap())
        practicedSet = KanaProgressStore.getPracticedChars(context)
        bestScore = KanaProgressStore.getRowBestScore(context, rowId, kanaType)
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                practicedSet = KanaProgressStore.getPracticedChars(context)
                bestScore = KanaProgressStore.getRowBestScore(context, rowId, kanaType)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val selectedChar = row.characters.getOrNull(selectedIdx) ?: row.characters.first()
    val displayChar = KanaRepository.getCharacterDisplay(selectedChar, kanaType)
    val counterpartChar = KanaRepository.getCharacterDisplay(selectedChar, oppositeType)
    val dbInfo = kanaDbMap[displayChar]
    val hintInfo = remember(displayChar, kanaType) { KanaLearningHints.getHint(selectedChar, kanaType) }
    val exampleWord = if (kanaType == KanaType.KATAKANA && selectedChar.exampleWordKatakana.isNotEmpty()) {
        selectedChar.exampleWordKatakana
    } else {
        selectedChar.exampleWord
    }
    val exampleRomaji = if (kanaType == KanaType.KATAKANA && selectedChar.exampleWordKatakana.isNotEmpty()) {
        selectedChar.exampleWordKatakanaRomaji
    } else {
        selectedChar.exampleWordRomaji
    }
    val exampleMeaning = if (kanaType == KanaType.KATAKANA && selectedChar.exampleWordKatakana.isNotEmpty()) {
        selectedChar.exampleWordKatakanaMeaning
    } else {
        selectedChar.exampleWordMeaning
    }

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
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = row.rowNameDisplay,
                            fontFamily = NotoSansJP,
                            fontWeight = FontWeight.Bold,
                            color = TextPrimary,
                            fontSize = 19.sp
                        )
                        Text(
                            text = if (kanaType == KanaType.HIRAGANA) "Hiragana • ${row.characters.size} chữ" else "Katakana • ${row.characters.size} chữ",
                            color = accent,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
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

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Interactive Row Character Strip
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    row.characters.forEachIndexed { idx, ch ->
                        val chDisplay = KanaRepository.getCharacterDisplay(ch, kanaType)
                        val isSelected = idx == selectedIdx
                        val isPracticed = practicedSet.contains(chDisplay)
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (isSelected) accent.copy(alpha = 0.2f) else InkDark,
                            border = BorderStroke(
                                width = if (isSelected) 1.5.dp else 1.dp,
                                color = if (isSelected) accent else if (isPracticed) GoldAccent.copy(alpha = 0.55f) else CardBorder
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .height(80.dp)
                                .clickable {
                                    selectedIdx = idx
                                    TtsManager.speak(context, chDisplay, ch.romaji)
                                }
                        ) {
                            Box(modifier = Modifier.fillMaxSize()) {
                                if (isPracticed) {
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.TopStart)
                                            .padding(6.dp)
                                            .size(6.dp)
                                            .clip(CircleShape)
                                            .background(GoldAccent)
                                    )
                                }
                                Column(
                                    modifier = Modifier.align(Alignment.Center),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(
                                        text = chDisplay,
                                        fontSize = if (chDisplay.length > 1) 20.sp else 28.sp,
                                        color = if (isSelected) accent else TextPrimary,
                                        fontFamily = NotoSansJP,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = ch.romaji,
                                        fontSize = 11.sp,
                                        color = TextSecondary,
                                        fontFamily = NotoSansJP
                                    )
                                }
                            }
                        }
                    }
                }

                // Inline Selected Character Detail Card
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = InkDark,
                    border = BorderStroke(1.dp, accent.copy(alpha = 0.42f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(86.dp)
                                    .background(InkBlack, RoundedCornerShape(14.dp))
                                    .border(1.dp, accent.copy(alpha = 0.55f), RoundedCornerShape(14.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                KanaCrosshairGrid(modifier = Modifier.fillMaxSize(), color = CardBorder.copy(alpha = 0.5f))
                                Text(
                                    text = displayChar,
                                    fontSize = if (displayChar.length > 1) 34.sp else 52.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = accent,
                                    fontFamily = NotoSansJP
                                )
                            }

                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = selectedChar.romaji,
                                    fontSize = 24.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = TextPrimary,
                                    fontFamily = NotoSansJP
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = InkMedium,
                                        border = BorderStroke(0.7.dp, CardBorder)
                                    ) {
                                        Text(
                                            text = "↔ $counterpartChar",
                                            color = TextPrimary,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            fontFamily = NotoSansJP,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                        )
                                    }
                                    val strokes = dbInfo?.strokeCount
                                    if (strokes != null && strokes > 0) {
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = GoldAccent.copy(alpha = 0.14f)
                                        ) {
                                            Text(
                                                text = "$strokes nét",
                                                color = GoldAccent,
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Bold,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                            )
                                        }
                                    }
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = accent.copy(alpha = 0.18f),
                                        modifier = Modifier.clickable {
                                            TtsManager.speak(context, displayChar, selectedChar.romaji, 1.0f)
                                        }
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = null, tint = accent, modifier = Modifier.size(14.dp))
                                            Text("Chuẩn", color = accent, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = InkMedium,
                                        border = BorderStroke(0.7.dp, CardBorder),
                                        modifier = Modifier.clickable {
                                            TtsManager.speak(context, displayChar, selectedChar.romaji, 0.65f)
                                        }
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Icon(Icons.Default.SlowMotionVideo, contentDescription = null, tint = TextSecondary, modifier = Modifier.size(14.dp))
                                            Text("Chậm", color = TextSecondary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                            }
                        }

                        Row(
                            verticalAlignment = Alignment.Top,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Lightbulb,
                                contentDescription = null,
                                tint = GoldAccent,
                                modifier = Modifier
                                    .padding(top = 2.dp)
                                    .size(16.dp)
                            )
                            Text(
                                text = hintInfo.mnemonic,
                                color = TextSecondary,
                                fontSize = 12.sp,
                                lineHeight = 17.sp,
                                fontFamily = NotoSansJP
                            )
                        }

                        if (exampleWord.isNotEmpty()) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = InkMedium,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = exampleWord,
                                            color = TextPrimary,
                                            fontSize = 16.sp,
                                            fontWeight = FontWeight.Bold,
                                            fontFamily = NotoSansJP
                                        )
                                        Text(
                                            text = "$exampleRomaji • $exampleMeaning",
                                            color = TextHint,
                                            fontSize = 11.sp
                                        )
                                    }
                                    IconButton(
                                        onClick = { TtsManager.speak(context, exampleWord, exampleRomaji) },
                                        modifier = Modifier.size(34.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                                            contentDescription = "Nghe từ ví dụ",
                                            tint = accent,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Practice Modes Section
                Text(
                    text = "Chọn chế độ luyện tập",
                    color = TextPrimary,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = NotoSansJP
                )

                // Featured primary card: Học chi tiết & Phát âm
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = InkDark,
                    border = BorderStroke(1.2.dp, NihonRedLight.copy(alpha = 0.65f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onNavigateToStudy() }
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.horizontalGradient(
                                    listOf(
                                        Color(0xFF3A1219),
                                        InkDark
                                    )
                                )
                            )
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(NihonRedLight.copy(alpha = 0.22f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.MenuBook,
                                contentDescription = null,
                                tint = SakuraPink,
                                modifier = Modifier.size(26.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Học chi tiết & Phát âm",
                                color = TextPrimary,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = NotoSansJP
                            )
                            Text(
                                text = "Mẹo nhớ, đối chiếu chữ & từ ví dụ",
                                color = TextSecondary,
                                fontSize = 12.sp
                            )
                        }
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = null,
                            tint = SakuraPink
                        )
                    }
                }

                // 2x2 Grid of remaining modes
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    ModeGridCard(
                        title = "Luyện Viết",
                        subtitle = "Khung mờ + chấm nét",
                        icon = Icons.Default.Edit,
                        accent = GoldAccent,
                        onClick = onNavigateToWriting,
                        modifier = Modifier.weight(1f)
                    )
                    ModeGridCard(
                        title = "Flash Card",
                        subtitle = "Thẻ lật 3D + nghe âm",
                        icon = Icons.Default.Style,
                        accent = SakuraPink,
                        onClick = onNavigateToFlashCard,
                        modifier = Modifier.weight(1f)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    ModeGridCard(
                        title = "Trắc Nghiệm",
                        subtitle = "Kiểm tra mặt chữ",
                        icon = Icons.Default.Quiz,
                        accent = SuccessGreen,
                        badge = if (bestScore > 0) "Cao nhất $bestScore%" else null,
                        onClick = onNavigateToQuiz,
                        modifier = Modifier.weight(1f)
                    )
                    ModeGridCard(
                        title = "Thử Thách 60s",
                        subtitle = "Phản xạ tốc độ cao",
                        icon = Icons.Default.Timer,
                        accent = WarningOrange,
                        onClick = onNavigateToChallenge,
                        modifier = Modifier.weight(1f)
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))
            }
        }
    }
}

@Composable
private fun ModeGridCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accent: Color,
    badge: String? = null,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = InkDark,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.4f)),
        modifier = modifier.clickable { onClick() }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(accent.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(22.dp)
                    )
                }
                if (badge != null) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = accent.copy(alpha = 0.16f)
                    ) {
                        Text(
                            text = badge,
                            color = accent,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
            }
            Text(
                text = title,
                color = TextPrimary,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = NotoSansJP
            )
            Text(
                text = subtitle,
                color = TextSecondary,
                fontSize = 11.sp,
                lineHeight = 14.sp
            )
        }
    }
}

@Composable
fun ModeButton(title: String, icon: ImageVector, onClick: () -> Unit) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() },
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = InkDark),
        border = BorderStroke(1.dp, CardBorder)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = SakuraPink,
                modifier = Modifier.size(24.dp)
            )
            Spacer(modifier = Modifier.width(16.dp))
            Text(
                text = title,
                fontSize = 16.sp,
                color = TextPrimary,
                fontWeight = FontWeight.Bold,
                fontFamily = NotoSansJP
            )
        }
    }
}
