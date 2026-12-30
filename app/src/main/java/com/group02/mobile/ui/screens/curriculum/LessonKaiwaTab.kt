package com.group02.mobile.ui.screens.curriculum

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.group02.mobile.data.model.content.KaiwaLine
import com.group02.mobile.data.model.content.LessonKaiwaDialogue
import com.group02.mobile.ui.theme.CardBorder
import com.group02.mobile.ui.theme.GoldAccent
import com.group02.mobile.ui.theme.HeroGradientStart
import com.group02.mobile.ui.theme.InkBlack
import com.group02.mobile.ui.theme.InkDark
import com.group02.mobile.ui.theme.InkMedium
import com.group02.mobile.ui.theme.NihonRed
import com.group02.mobile.ui.theme.OnAccent
import com.group02.mobile.ui.theme.OnAccentLight
import com.group02.mobile.ui.theme.NihonRedLight
import com.group02.mobile.ui.theme.NotoSansJP
import com.group02.mobile.ui.theme.SakuraPink
import com.group02.mobile.ui.theme.TextHint
import com.group02.mobile.ui.theme.TextPrimary
import com.group02.mobile.ui.theme.TextSecondary
import com.group02.mobile.utils.TtsManager
import com.group02.mobile.utils.TtsVoicePreset
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun LessonKaiwaTab(
    dialogues: List<LessonKaiwaDialogue>,
    kaiwaExerciseCount: Int = 0,
    isPracticed: Boolean = false,
    onStartKaiwaExercises: (() -> Unit)? = null,
    resumeLabel: String? = null,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var showKana by remember { mutableStateOf(true) }
    var showRomaji by remember { mutableStateOf(true) }
    var showTranslation by remember { mutableStateOf(true) }
    var slowMode by remember { mutableStateOf(false) }

    var playingDialogueId by remember { mutableStateOf<String?>(null) }
    var activeLineIndex by remember { mutableIntStateOf(-1) }
    var playbackJob by remember { mutableStateOf<Job?>(null) }

    fun stopPlayback() {
        playbackJob?.cancel()
        playbackJob = null
        playingDialogueId = null
        activeLineIndex = -1
        TtsManager.stop()
    }

    fun playDialogue(dialogue: LessonKaiwaDialogue) {
        if (playingDialogueId == dialogue.id) {
            stopPlayback()
            return
        }
        stopPlayback()
        playingDialogueId = dialogue.id
        playbackJob = scope.launch {
            val rate = if (slowMode) 0.72f else 0.95f
            for (idx in dialogue.lines.indices) {
                activeLineIndex = idx
                val line = dialogue.lines[idx]
                val spoken = line.kana.ifBlank { line.jp }
                val lineVoice = resolveDialogueVoice(dialogue, idx)
                TtsManager.speak(context, spoken, line.romaji, speechRate = rate, voicePreset = lineVoice)
                val baseMs = (spoken.length * if (slowMode) 225L else 160L).coerceIn(1900L, 6200L)
                delay(baseMs + 350L)
            }
            playingDialogueId = null
            activeLineIndex = -1
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            stopPlayback()
        }
    }

    if (dialogues.isEmpty()) {
        Box(
            modifier = modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "Bài học này chưa có mẫu hội thoại giao tiếp.",
                color = TextSecondary,
                fontFamily = NotoSansJP
            )
        }
        return
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Optional Kaiwa practice CTA (counts toward streak, never blocks lesson completion)
        if (kaiwaExerciseCount > 0 && onStartKaiwaExercises != null) {
            item {
                Button(
                    onClick = {
                        onStartKaiwaExercises()
                    },
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = GoldAccent,
                        contentColor = OnAccent
                    ),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(
                        imageVector = if (isPracticed) Icons.Default.CheckCircle else Icons.Default.Quiz,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Column(
                        horizontalAlignment = Alignment.Start,
                        modifier = Modifier.weight(1f)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = when {
                                    resumeLabel != null -> resumeLabel
                                    isPracticed -> "Đã luyện thêm Hội thoại"
                                    else -> "Luyện thêm bài tập Hội thoại"
                                },
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp,
                                fontFamily = NotoSansJP,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = InkBlack.copy(alpha = 0.14f)
                            ) {
                                Text(
                                    text = "KHÔNG BẮT BUỘC",
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = InkBlack,
                                    maxLines = 1,
                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                                )
                            }
                        }
                        Text(
                            text = "Không bắt buộc để hoàn thành bài · Vẫn tính chuỗi học",
                            fontSize = 11.sp,
                            color = InkBlack.copy(alpha = 0.8f),
                            fontFamily = NotoSansJP
                        )
                    }
                }
            }
        }

        // Display preference toggle strip
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                KaiwaToggleChip(
                    label = "Cách đọc",
                    selected = showKana,
                    onClick = { showKana = !showKana }
                )
                KaiwaToggleChip(
                    label = "Phiên âm",
                    selected = showRomaji,
                    onClick = { showRomaji = !showRomaji }
                )
                KaiwaToggleChip(
                    label = "Dịch Việt",
                    selected = showTranslation,
                    onClick = { showTranslation = !showTranslation }
                )
                KaiwaToggleChip(
                    label = "Đọc chậm",
                    selected = slowMode,
                    activeColor = GoldAccent,
                    onClick = { slowMode = !slowMode }
                )
            }
        }

        items(dialogues, key = { it.id }) { dialogue ->
            val isPlaying = playingDialogueId == dialogue.id
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = InkDark),
                border = BorderStroke(
                    width = if (isPlaying) 1.5.dp else 1.dp,
                    color = if (isPlaying) GoldAccent.copy(alpha = 0.85f) else CardBorder
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Header + Play All button
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = SakuraPink.copy(alpha = 0.14f),
                                border = BorderStroke(1.dp, SakuraPink.copy(alpha = 0.45f))
                            ) {
                                Text(
                                    text = "Hội thoại ${dialogue.order}",
                                    color = SakuraPink,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = NotoSansJP,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                                )
                            }
                            Text(
                                text = dialogue.titleVi,
                                color = TextPrimary,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = NotoSansJP
                            )
                            Text(
                                text = dialogue.situationVi,
                                color = TextSecondary,
                                fontSize = 12.sp,
                                lineHeight = 17.sp,
                                fontFamily = NotoSansJP
                            )
                        }

                        Button(
                            onClick = {
                                playDialogue(dialogue)
                            },
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (isPlaying) NihonRedLight else GoldAccent,
                                contentColor = if (isPlaying) OnAccentLight else OnAccent
                            ),
                            modifier = Modifier.height(38.dp)
                        ) {
                            Icon(
                                imageVector = if (isPlaying) Icons.Default.Stop else Icons.Default.PlayArrow,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = if (isPlaying) "Dừng" else "Nghe",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1
                            )
                        }
                    }

                    HorizontalDivider(color = CardBorder.copy(alpha = 0.7f))

                    // Dialogue chat bubbles
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        dialogue.lines.forEachIndexed { idx, line ->
                            val isActiveLine = isPlaying && activeLineIndex == idx
                            val isSpeakerA = line.speaker.equals("A", ignoreCase = true)
                            val lineVoice = resolveDialogueVoice(dialogue, idx)
                            KaiwaSpeechBubble(
                                line = line,
                                isLeft = isSpeakerA,
                                isActive = isActiveLine,
                                voiceLabel = lineVoice.labelVi,
                                showKana = showKana,
                                showRomaji = showRomaji,
                                showTranslation = showTranslation,
                                onSpeak = {
                                    stopPlayback()
                                    val rate = if (slowMode) 0.72f else 0.95f
                                    TtsManager.speak(
                                        context,
                                        line.kana.ifBlank { line.jp },
                                        line.romaji,
                                        speechRate = rate,
                                        voicePreset = lineVoice
                                    )
                                }
                            )
                        }
                    }

                    // Key communication phrases section
                    if (dialogue.keyPhrases.isNotEmpty()) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = InkMedium.copy(alpha = 0.75f),
                            border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.28f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "Mẫu câu giao tiếp cần nhớ",
                                    color = GoldAccent,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = NotoSansJP
                                )
                                dialogue.keyPhrases.forEach { kp ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(InkDark.copy(alpha = 0.85f))
                                            .clickable {
                                                stopPlayback()
                                                val rate = if (slowMode) 0.72f else 0.95f
                                                TtsManager.speak(
                                                    context,
                                                    kp.kana.ifBlank { kp.jp },
                                                    "",
                                                    speechRate = rate
                                                )
                                            }
                                            .padding(horizontal = 10.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(
                                            modifier = Modifier.weight(1f),
                                            verticalArrangement = Arrangement.spacedBy(2.dp)
                                        ) {
                                            Text(
                                                text = kp.jp,
                                                color = TextPrimary,
                                                fontSize = 14.sp,
                                                fontWeight = FontWeight.Bold,
                                                fontFamily = NotoSansJP
                                            )
                                            if (showKana && kp.kana != kp.jp) {
                                                Text(
                                                    text = kp.kana,
                                                    color = SakuraPink,
                                                    fontSize = 12.sp,
                                                    fontFamily = NotoSansJP
                                                )
                                            }
                                            Text(
                                                text = kp.vi,
                                                color = TextSecondary,
                                                fontSize = 12.sp,
                                                fontFamily = NotoSansJP
                                            )
                                        }
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                                            contentDescription = "Nghe mẫu câu",
                                            tint = GoldAccent,
                                            modifier = Modifier.size(20.dp)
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

@Composable
private fun KaiwaToggleChip(
    label: String,
    selected: Boolean,
    activeColor: Color = SakuraPink,
    onClick: () -> Unit
) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = {
            Text(
                text = label,
                fontSize = 12.sp,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                fontFamily = NotoSansJP
            )
        },
        colors = FilterChipDefaults.filterChipColors(
            selectedContainerColor = activeColor.copy(alpha = 0.18f),
            selectedLabelColor = activeColor,
            containerColor = InkDark,
            labelColor = TextSecondary
        ),
        border = FilterChipDefaults.filterChipBorder(
            enabled = true,
            selected = selected,
            borderColor = CardBorder,
            selectedBorderColor = activeColor.copy(alpha = 0.7f)
        )
    )
}

private fun resolveDialogueVoice(
    dialogue: LessonKaiwaDialogue,
    lineIndex: Int
): TtsVoicePreset {
    val line = dialogue.lines.getOrNull(lineIndex) ?: return TtsVoicePreset.FEMALE_1
    val speakerA = line.speaker.equals("A", ignoreCase = true)
    val odd = dialogue.order % 2 == 1

    fun inferGender(role: String): Boolean? { // true = female, false = male
        val lower = role.lowercase()
        val maleNames = listOf("bố", "cha", "ông", "anh", "chú", "minh", "ken", "nam", "tom", "satou", "tanaka", "bác sĩ", "cảnh sát", "tài xế")
        val femaleNames = listOf("mẹ", "bà", "chị", "cô", "em gái", "lan", "yuki", "hana", "mai", "mimi", "saki", "lễ tân", "giáo viên")
        return when {
            maleNames.any { lower.contains(it) } -> false
            femaleNames.any { lower.contains(it) } -> true
            else -> null
        }
    }

    val roleA = dialogue.lines.firstOrNull { it.speaker.equals("A", ignoreCase = true) }?.roleVi.orEmpty()
    val roleB = dialogue.lines.firstOrNull { !it.speaker.equals("A", ignoreCase = true) }?.roleVi.orEmpty()
    val genderA = inferGender(roleA) ?: odd
    val genderB = inferGender(roleB) ?: !genderA

    val voiceA = if (genderA) {
        if (odd) TtsVoicePreset.FEMALE_1 else TtsVoicePreset.FEMALE_2
    } else {
        if (odd) TtsVoicePreset.MALE_1 else TtsVoicePreset.MALE_2
    }
    val voiceB = if (genderB == genderA) {
        // Always ensure Speaker B sounds distinct from Speaker A
        when (voiceA) {
            TtsVoicePreset.FEMALE_1 -> TtsVoicePreset.FEMALE_2
            TtsVoicePreset.FEMALE_2 -> TtsVoicePreset.FEMALE_1
            TtsVoicePreset.MALE_1 -> TtsVoicePreset.MALE_2
            TtsVoicePreset.MALE_2 -> TtsVoicePreset.MALE_1
        }
    } else {
        if (genderB) {
            if (odd) TtsVoicePreset.FEMALE_2 else TtsVoicePreset.FEMALE_1
        } else {
            if (odd) TtsVoicePreset.MALE_1 else TtsVoicePreset.MALE_2
        }
    }
    return if (speakerA) voiceA else voiceB
}

@Composable
private fun KaiwaSpeechBubble(
    line: KaiwaLine,
    isLeft: Boolean,
    isActive: Boolean,
    voiceLabel: String,
    showKana: Boolean,
    showRomaji: Boolean,
    showTranslation: Boolean,
    onSpeak: () -> Unit
) {
    val accent = if (isLeft) SakuraPink else GoldAccent
    val bgColor = if (isLeft) HeroGradientStart else InkMedium
    val borderColor = when {
        isActive -> accent
        isLeft -> NihonRed.copy(alpha = 0.45f)
        else -> GoldAccent.copy(alpha = 0.35f)
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (isLeft) Arrangement.Start else Arrangement.End
    ) {
        if (!isLeft) {
            Spacer(modifier = Modifier.width(20.dp))
        }
        Surface(
            shape = RoundedCornerShape(
                topStart = if (isLeft) 6.dp else 16.dp,
                topEnd = if (isLeft) 16.dp else 6.dp,
                bottomStart = 16.dp,
                bottomEnd = 16.dp
            ),
            color = if (isActive) bgColor.copy(alpha = 1f) else bgColor,
            border = BorderStroke(if (isActive) 1.6.dp else 1.dp, borderColor),
            modifier = Modifier
                .weight(1f, fill = false)
                .clickable(onClick = onSpeak)
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(22.dp)
                            .clip(CircleShape)
                            .background(accent.copy(alpha = 0.2f))
                    ) {
                        Text(
                            text = line.speaker.take(1).uppercase(),
                            color = accent,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Text(
                        text = "${line.roleVi} · $voiceLabel",
                        color = accent,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    if (line.highlight.isNotBlank()) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = accent.copy(alpha = 0.14f)
                        ) {
                            Text(
                                text = line.highlight,
                                color = accent,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = NotoSansJP,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                    IconButton(
                        onClick = onSpeak,
                        modifier = Modifier.size(26.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                            contentDescription = "Nghe câu",
                            tint = if (isActive) accent else TextSecondary,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }

                Text(
                    text = line.jp,
                    color = TextPrimary,
                    fontSize = 16.sp,
                    lineHeight = 23.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = NotoSansJP
                )

                if (showKana && line.kana != line.jp) {
                    Text(
                        text = line.kana,
                        color = SakuraPink.copy(alpha = 0.92f),
                        fontSize = 12.sp,
                        lineHeight = 17.sp,
                        fontFamily = NotoSansJP
                    )
                }

                if (showRomaji && line.romaji.isNotBlank()) {
                    Text(
                        text = line.romaji,
                        color = TextHint,
                        fontSize = 11.sp,
                        lineHeight = 15.sp,
                        fontFamily = NotoSansJP
                    )
                }

                if (showTranslation && line.vi.isNotBlank()) {
                    Text(
                        text = line.vi,
                        color = TextSecondary,
                        fontSize = 13.sp,
                        lineHeight = 18.sp,
                        fontFamily = NotoSansJP
                    )
                }
            }
        }
        if (isLeft) {
            Spacer(modifier = Modifier.width(20.dp))
        }
    }
}
