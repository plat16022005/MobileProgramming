package com.group02.mobile.ui.screens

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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.group02.mobile.ui.components.*
import com.group02.mobile.ui.theme.*
import com.group02.mobile.utils.SoundEffectManager
import com.group02.mobile.utils.TtsManager
import com.group02.mobile.viewmodel.ReviewViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReviewScreen(
    viewModel: ReviewViewModel,
    onNavigateBack: () -> Unit
) {
    val wordsToReview by viewModel.wordsToReview.collectAsState()
    val masteredCount by viewModel.masteredCount.collectAsState()
    var initialTotal by remember { mutableIntStateOf(0) }
    var reviewedCount by remember { mutableIntStateOf(0) }
    var isFlipped by remember { mutableStateOf(false) }

    val context = LocalContext.current

    LaunchedEffect(Unit) {
        SoundEffectManager.init(context)
        TtsManager.init(context)
        viewModel.fetchDailyPlan()
    }

    LaunchedEffect(wordsToReview.size) {
        if (initialTotal == 0 && wordsToReview.isNotEmpty()) {
            initialTotal = wordsToReview.size
        }
    }

    val totalForBar = initialTotal.coerceAtLeast(wordsToReview.size + reviewedCount).coerceAtLeast(1)
    val progress = (reviewedCount.toFloat() / totalForBar.toFloat()).coerceIn(0f, 1f)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(InkBlack)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding()
        ) {
            CenterAlignedTopAppBar(
                title = {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "Ôn tập hàng ngày",
                            fontFamily = NotoSansJP,
                            fontWeight = FontWeight.Bold,
                            color = TextPrimary,
                            fontSize = 19.sp
                        )
                        if (wordsToReview.isNotEmpty()) {
                            Text(
                                text = "Còn ${wordsToReview.size} từ • Thuộc lòng: $masteredCount",
                                color = GoldAccent,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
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
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = InkDark
                )
            )

            if (wordsToReview.isNotEmpty()) {
                NihonStyleProgressBar(
                    progress = progress,
                    color = GoldAccent,
                    trackColor = InkLight,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            if (wordsToReview.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    NihonStyleCard(
                        large = true,
                        borderColor = SuccessGreen.copy(alpha = 0.5f),
                        accentStripeColor = SuccessGreen
                    ) {
                        Column(
                            modifier = Modifier.padding(28.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text("🎉", fontSize = 44.sp)
                            Text(
                                text = "Hoàn thành mục tiêu ôn tập!",
                                color = TextPrimary,
                                fontSize = 19.sp,
                                fontWeight = FontWeight.ExtraBold,
                                textAlign = TextAlign.Center,
                                fontFamily = NotoSansJP
                            )
                            Text(
                                text = "Bạn đã thuộc lòng tổng cộng $masteredCount từ vựng. Hãy quay lại sau nhé!",
                                color = TextSecondary,
                                fontSize = 13.sp,
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            NihonStyleButton(
                                onClick = onNavigateBack,
                                containerColor = NihonRedLight,
                                contentColor = OnAccentLight
                            ) {
                                Text("Quay lại", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            } else {
                val currentWord = wordsToReview.first()
                val frontText = currentWord.word.ifEmpty { currentWord.hiragana }

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 20.dp, vertical = 18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Spacer(modifier = Modifier.weight(0.5f))

                    val rotationY by animateFloatAsState(
                        targetValue = if (isFlipped) 180f else 0f,
                        animationSpec = tween(durationMillis = 380),
                        label = "flipAnimation"
                    )

                    val cardBorder = if (rotationY <= 90f) GoldAccent.copy(alpha = 0.55f) else SakuraPink.copy(alpha = 0.55f)
                    NihonStyleCard(
                        large = true,
                        borderColor = cardBorder,
                        accentStripeColor = if (rotationY <= 90f) GoldAccent else SakuraPink,
                        onClick = {
                            isFlipped = !isFlipped
                            SoundEffectManager.playCardFlipSound()
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(340.dp)
                            .graphicsLayer {
                                this.rotationY = rotationY
                                cameraDistance = 12f * density
                            }
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(18.dp)
                        ) {
                            if (rotationY <= 90f) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .align(Alignment.TopCenter),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    if (currentWord.level.isNotBlank()) {
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = GoldAccent.copy(alpha = 0.14f)
                                        ) {
                                            Text(
                                                text = currentWord.level,
                                                color = GoldAccent,
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Bold,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                            )
                                        }
                                    } else {
                                        Spacer(modifier = Modifier.width(1.dp))
                                    }

                                    IconButton(
                                        onClick = { TtsManager.speak(context, frontText, currentWord.romaji) },
                                        modifier = Modifier
                                            .size(38.dp)
                                            .clip(CircleShape)
                                            .background(GoldAccent.copy(alpha = 0.14f))
                                    ) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                                            contentDescription = "Nghe phát âm",
                                            tint = GoldAccent,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }

                                Text(
                                    text = frontText,
                                    fontSize = if (frontText.length > 5) 36.sp else 54.sp,
                                    color = SakuraPink,
                                    fontFamily = NotoSansJP,
                                    fontWeight = FontWeight.ExtraBold,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.align(Alignment.Center)
                                )

                                Text(
                                    text = "Chạm vào thẻ để xem đáp án",
                                    color = TextHint,
                                    fontSize = 12.sp,
                                    fontFamily = NotoSansJP,
                                    modifier = Modifier.align(Alignment.BottomCenter)
                                )
                            } else {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .graphicsLayer { this.rotationY = 180f }
                                ) {
                                    IconButton(
                                        onClick = { TtsManager.speak(context, frontText, currentWord.romaji) },
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .size(38.dp)
                                            .clip(CircleShape)
                                            .background(SakuraPink.copy(alpha = 0.14f))
                                    ) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                                            contentDescription = "Nghe phát âm",
                                            tint = SakuraPink,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }

                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(8.dp),
                                        modifier = Modifier
                                            .align(Alignment.Center)
                                            .padding(horizontal = 12.dp)
                                    ) {
                                        Text(
                                            text = frontText,
                                            fontSize = 24.sp,
                                            color = TextSecondary,
                                            fontWeight = FontWeight.Bold,
                                            fontFamily = NotoSansJP
                                        )
                                        if (currentWord.word.isNotEmpty() && currentWord.hiragana != currentWord.word) {
                                            Text(
                                                text = currentWord.hiragana,
                                                fontSize = 20.sp,
                                                color = GoldAccent,
                                                fontWeight = FontWeight.SemiBold,
                                                fontFamily = NotoSansJP
                                            )
                                        }
                                        if (currentWord.romaji.isNotBlank()) {
                                            Text(
                                                text = currentWord.romaji,
                                                fontSize = 15.sp,
                                                color = TextHint,
                                                fontFamily = NotoSansJP
                                            )
                                        }
                                        HorizontalDivider(
                                            color = CardBorder,
                                            thickness = 0.8.dp,
                                            modifier = Modifier
                                                .fillMaxWidth(0.55f)
                                                .padding(vertical = 6.dp)
                                        )
                                        Text(
                                            text = currentWord.meanings,
                                            fontSize = 22.sp,
                                            color = TextPrimary,
                                            fontFamily = NotoSansJP,
                                            fontWeight = FontWeight.ExtraBold,
                                            textAlign = TextAlign.Center
                                        )
                                    }
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.weight(1f))

                    if (isFlipped) {
                        NihonStyleButton(
                            onClick = {
                                SoundEffectManager.playCollectSound()
                                viewModel.markAsMastered(currentWord)
                                reviewedCount++
                                isFlipped = false
                            },
                            modifier = Modifier.fillMaxWidth(),
                            containerColor = GoldAccent,
                            contentColor = OnAccent,
                            contentPadding = PaddingValues(vertical = 12.dp)
                        ) {
                            Text("⭐ Thuộc lòng rồi — Không nhắc nữa", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            NihonStyleButton(
                                onClick = {
                                    SoundEffectManager.playIncorrectSound()
                                    viewModel.processReview(currentWord, 0)
                                    reviewedCount++
                                    isFlipped = false
                                },
                                modifier = Modifier.weight(1f),
                                containerColor = ErrorRed,
                                contentColor = OnAccentLight,
                                contentPadding = PaddingValues(horizontal = 4.dp, vertical = 12.dp)
                            ) {
                                Text("Quên", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            }
                            NihonStyleButton(
                                onClick = {
                                    SoundEffectManager.playButtonClickSound()
                                    viewModel.processReview(currentWord, 3)
                                    reviewedCount++
                                    isFlipped = false
                                },
                                modifier = Modifier.weight(1f),
                                containerColor = WarningOrange,
                                contentColor = OnAccent,
                                contentPadding = PaddingValues(horizontal = 4.dp, vertical = 12.dp)
                            ) {
                                Text("Khó", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            }
                            NihonStyleButton(
                                onClick = {
                                    SoundEffectManager.playCorrectSound()
                                    viewModel.processReview(currentWord, 4)
                                    reviewedCount++
                                    isFlipped = false
                                },
                                modifier = Modifier.weight(1f),
                                containerColor = SuccessGreen,
                                contentColor = OnAccent,
                                contentPadding = PaddingValues(horizontal = 4.dp, vertical = 12.dp)
                            ) {
                                Text("Tốt", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            }
                            NihonStyleButton(
                                onClick = {
                                    SoundEffectManager.playCorrectSound()
                                    viewModel.processReview(currentWord, 5)
                                    reviewedCount++
                                    isFlipped = false
                                },
                                modifier = Modifier.weight(1f),
                                containerColor = SakuraPink,
                                contentColor = OnAccent,
                                contentPadding = PaddingValues(horizontal = 4.dp, vertical = 12.dp)
                            ) {
                                Text("Dễ", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            }
                        }
                    } else {
                        NihonStyleButton(
                            onClick = {
                                isFlipped = true
                                SoundEffectManager.playCardFlipSound()
                            },
                            modifier = Modifier.fillMaxWidth(),
                            containerColor = NihonRedLight,
                            contentColor = OnAccentLight,
                            contentPadding = PaddingValues(vertical = 14.dp)
                        ) {
                            Text("Lật thẻ xem đáp án", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                        }
                    }
                }
            }
        }
    }
}
