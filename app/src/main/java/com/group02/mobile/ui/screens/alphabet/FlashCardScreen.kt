package com.group02.mobile.ui.screens.alphabet

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.group02.mobile.data.model.alphabet.KanaType
import com.group02.mobile.data.repository.KanaRepository
import com.group02.mobile.ui.theme.*
import com.group02.mobile.utils.SoundEffectManager
import com.group02.mobile.utils.TtsManager
import com.group02.mobile.viewmodel.KanaViewModel
import com.group02.mobile.viewmodel.SharedPracticeViewModel

@Composable
fun KanaFlashCardRoute(
    rowId: String,
    kanaType: KanaType,
    viewModel: KanaViewModel,
    onNavigateBack: () -> Unit
) {
    val context = LocalContext.current
    val row = KanaRepository.getRowById(rowId) ?: return
    val currentIndex by viewModel.currentCardIndex.collectAsState()
    val isFlipped by viewModel.isCardFlipped.collectAsState()
    val char = row.characters.getOrNull(currentIndex) ?: return

    val oppositeType = if (kanaType == KanaType.HIRAGANA) KanaType.KATAKANA else KanaType.HIRAGANA
    val frontText = KanaRepository.getCharacterDisplay(char, kanaType)
    val counterpartText = KanaRepository.getCharacterDisplay(char, oppositeType)
    val backText = char.romaji
    val accent = if (kanaType == KanaType.HIRAGANA) SakuraPink else GoldAccent

    val exampleWord = if (kanaType == KanaType.KATAKANA && char.exampleWordKatakana.isNotEmpty()) char.exampleWordKatakana else char.exampleWord
    val exampleMeaning = if (kanaType == KanaType.KATAKANA && char.exampleWordKatakana.isNotEmpty()) char.exampleWordKatakanaMeaning else char.exampleWordMeaning

    LaunchedEffect(Unit) {
        TtsManager.init(context)
    }

    LaunchedEffect(isFlipped) {
        if (isFlipped) {
            KanaProgressStore.markPracticed(context, frontText)
        }
    }

    FlashCardContent(
        title = "Flash Card — ${row.rowNameDisplay}",
        frontText = frontText,
        backText = backText,
        exampleWord = exampleWord,
        exampleMeaning = exampleMeaning,
        currentIndex = currentIndex,
        totalCards = row.characters.size,
        isFlipped = isFlipped,
        onFlip = { viewModel.flipCard() },
        onNext = { viewModel.nextCard(row.characters.size) },
        onPrev = { viewModel.prevCard() },
        onNavigateBack = {
            viewModel.resetCards()
            onNavigateBack()
        },
        accent = accent,
        counterpartHint = "$frontText ↔ $counterpartText",
        onSpeak = { TtsManager.speak(context, frontText, backText) }
    )
}

@Composable
fun CustomFlashCardRoute(
    viewModel: SharedPracticeViewModel,
    onNavigateBack: () -> Unit
) {
    val context = LocalContext.current
    val currentIndex by viewModel.currentCardIndex.collectAsState()
    val isFlipped by viewModel.isCardFlipped.collectAsState()
    val vocabularies by viewModel.vocabularies.collectAsState()

    if (vocabularies.isEmpty()) {
        Box(modifier = Modifier.fillMaxSize().background(InkBlack), contentAlignment = Alignment.Center) {
            Text("Không có từ vựng nào.", color = TextPrimary)
        }
        return
    }

    val vocab = vocabularies.getOrNull(currentIndex) ?: return

    val frontText = if (vocab.kanji.isNotEmpty()) vocab.kanji else vocab.hiragana
    val backText = vocab.meaning
    val exampleWord = if (vocab.kanji.isNotEmpty()) vocab.hiragana else ""
    val exampleMeaning = vocab.romaji

    LaunchedEffect(Unit) {
        TtsManager.init(context)
    }

    FlashCardContent(
        title = "Flash Card Cá Nhân",
        frontText = frontText,
        backText = backText,
        exampleWord = exampleWord,
        exampleMeaning = exampleMeaning,
        currentIndex = currentIndex,
        totalCards = vocabularies.size,
        isFlipped = isFlipped,
        onFlip = { viewModel.flipCard() },
        onNext = { viewModel.nextCard() },
        onPrev = { viewModel.prevCard() },
        onNavigateBack = {
            viewModel.resetCards()
            onNavigateBack()
        },
        onSpeak = { TtsManager.speak(context, frontText, vocab.romaji) }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FlashCardContent(
    title: String,
    frontText: String,
    backText: String,
    exampleWord: String,
    exampleMeaning: String,
    currentIndex: Int,
    totalCards: Int,
    isFlipped: Boolean,
    onFlip: () -> Unit,
    onNext: () -> Unit,
    onPrev: () -> Unit,
    onNavigateBack: () -> Unit,
    accent: Color = SakuraPink,
    counterpartHint: String? = null,
    onSpeak: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val progress = if (totalCards > 0) ((currentIndex + 1).toFloat() / totalCards.toFloat()).coerceIn(0f, 1f) else 0f

    LaunchedEffect(Unit) {
        SoundEffectManager.init(context)
    }

    LaunchedEffect(isFlipped) {
        if (isFlipped) {
            SoundEffectManager.playCardFlipSound()
        }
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
                    .fillMaxWidth()
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                val rotationY by animateFloatAsState(
                    targetValue = if (isFlipped) 180f else 0f,
                    animationSpec = tween(durationMillis = 400),
                    label = "flipAnimation"
                )

                Card(
                    modifier = Modifier
                        .fillMaxWidth(0.88f)
                        .aspectRatio(3f / 4f)
                        .clickable { onFlip() }
                        .graphicsLayer {
                            this.rotationY = rotationY
                            cameraDistance = 12f * density
                        }
                        .border(
                            width = 1.6.dp,
                            color = if (rotationY <= 90f) accent.copy(alpha = 0.55f) else GoldAccent.copy(alpha = 0.55f),
                            shape = RoundedCornerShape(24.dp)
                        ),
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(containerColor = InkDark)
                ) {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        if (rotationY <= 90f) {
                            KanaCrosshairGrid(
                                modifier = Modifier.fillMaxSize(),
                                color = CardBorder.copy(alpha = 0.32f)
                            )
                            if (onSpeak != null) {
                                IconButton(
                                    onClick = onSpeak,
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(12.dp)
                                        .size(40.dp)
                                        .clip(CircleShape)
                                        .background(accent.copy(alpha = 0.16f))
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                                        contentDescription = "Nghe phát âm",
                                        tint = accent,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                            Text(
                                text = frontText,
                                fontSize = if (frontText.length > 2) 70.sp else 120.sp,
                                color = accent,
                                fontFamily = NotoSansJP,
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.Center
                            )
                        } else {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .graphicsLayer { this.rotationY = 180f }
                                    .padding(20.dp)
                            ) {
                                if (onSpeak != null) {
                                    IconButton(
                                        onClick = onSpeak,
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .size(40.dp)
                                            .clip(CircleShape)
                                            .background(GoldAccent.copy(alpha = 0.16f))
                                    ) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                                            contentDescription = "Nghe phát âm",
                                            tint = GoldAccent,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                                Column(
                                    modifier = Modifier.align(Alignment.Center),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    if (!counterpartHint.isNullOrBlank()) {
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = InkMedium,
                                            border = BorderStroke(0.8.dp, CardBorder)
                                        ) {
                                            Text(
                                                text = counterpartHint,
                                                color = GoldAccent,
                                                fontSize = 14.sp,
                                                fontWeight = FontWeight.Bold,
                                                fontFamily = NotoSansJP,
                                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                                            )
                                        }
                                    }
                                    Text(
                                        text = backText,
                                        fontSize = if (backText.length > 10) 34.sp else 52.sp,
                                        color = TextPrimary,
                                        fontFamily = NotoSansJP,
                                        fontWeight = FontWeight.Bold,
                                        textAlign = TextAlign.Center
                                    )

                                    if (exampleWord.isNotEmpty()) {
                                        Spacer(modifier = Modifier.height(8.dp))
                                        Text(
                                            text = exampleWord,
                                            fontSize = 24.sp,
                                            color = TextSecondary,
                                            fontFamily = NotoSansJP,
                                            textAlign = TextAlign.Center
                                        )
                                        if (exampleMeaning.isNotEmpty()) {
                                            Text(
                                                text = exampleMeaning,
                                                fontSize = 16.sp,
                                                color = NihonRedLight,
                                                fontWeight = FontWeight.Medium,
                                                fontFamily = NotoSansJP,
                                                textAlign = TextAlign.Center
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))

                Text(
                    text = "Chạm vào thẻ để lật • Nhấn loa để nghe phát âm",
                    fontSize = 12.sp,
                    color = TextHint,
                    fontFamily = NotoSansJP
                )
            }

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
                        text = "${currentIndex + 1} / $totalCards",
                        color = TextSecondary,
                        fontWeight = FontWeight.Bold,
                        fontFamily = NotoSansJP
                    )

                    Button(
                        onClick = onNext,
                        enabled = currentIndex < totalCards - 1,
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
