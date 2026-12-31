package com.group02.mobile.ui.screens.curriculum

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.group02.mobile.R
import com.group02.mobile.ui.components.*
import com.group02.mobile.ui.theme.*
import kotlin.math.ceil
import kotlin.math.roundToInt

/**
 * Reusable Boss Dossier & 7-Boss Compendium modal ("Hồ sơ Boss").
 * Shown both from the N5 Journey Map (browse all 7 Bosses) and mid-battle
 * (with live HP, player Shield, and active skill progress).
 */
@Composable
fun BossInfoDialog(
    initialBoss: ChapterBossMeta,
    allowBrowseAll: Boolean = true,
    liveSkillState: BossSkillState? = null,
    liveCombo: Int = 0,
    liveQuestionIndex: Int = 0,
    liveWindRemainingMs: Long = 0L,
    liveTotalQuestions: Int = 20,
    primaryActionLabel: String? = null,
    onPrimaryAction: (() -> Unit)? = null,
    onDismiss: () -> Unit
) {
    val allBosses = remember { CurriculumJourneyMeta.allBosses() }
    var selectedBoss by remember(initialBoss.skillId) { mutableStateOf(initialBoss) }
    val scrollState = rememberScrollState()
    LaunchedEffect(selectedBoss.skillId) {
        scrollState.scrollTo(0)
    }

    val accentColor = bossAccentColor(selectedBoss.skillId)
    val isViewingLiveBoss = liveSkillState != null && selectedBoss.skillId == initialBoss.skillId
    val showPrimaryAction = primaryActionLabel != null &&
        onPrimaryAction != null &&
        selectedBoss.skillId == initialBoss.skillId

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        val bossAvatarShape = nihonStyleAvatarShape()
        NihonStyleCard(
            containerColor = InkDarkSolid,
            borderColor = GoldAccent.copy(alpha = 0.72f),
            accentStripeColor = accentColor,
            large = true,
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .heightIn(max = 680.dp)
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                // 1. Optional 7-Boss Compendium Switcher
                if (allowBrowseAll) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(InkBlack.copy(alpha = 0.65f))
                            .padding(top = 12.dp, bottom = 10.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Hồ sơ Boss · ${allBosses.size} Boss Chương",
                                color = GoldAccent,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.ExtraBold,
                                fontFamily = NotoSansJP
                            )
                            NihonStyleIconButton(
                                onClick = onDismiss,
                                size = 30.dp
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "Đóng",
                                    tint = TextSecondary,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState())
                                .padding(horizontal = 14.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            allBosses.forEach { b ->
                                val isSel = b.skillId == selectedBoss.skillId
                                val shortName = b.nameVi.substringBefore(" ")
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(4.dp),
                                    modifier = Modifier
                                        .clip(nihonStyleShape(false))
                                        .clickable { selectedBoss = b }
                                        .padding(horizontal = 2.dp, vertical = 2.dp)
                                ) {
                                    Image(
                                        painter = painterResource(id = b.drawableRes),
                                        contentDescription = b.nameVi,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .size(42.dp)
                                            .clip(bossAvatarShape)
                                            .border(
                                                width = if (isSel) 2.2.dp else 1.dp,
                                                color = if (isSel) GoldAccent else CardBorder,
                                                shape = bossAvatarShape
                                            )
                                    )
                                    Text(
                                        text = shortName,
                                        color = if (isSel) GoldAccent else TextSecondary,
                                        fontSize = 10.sp,
                                        fontWeight = if (isSel) FontWeight.ExtraBold else FontWeight.Medium,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                }

                // 2. Themed Arena Hero Banner
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(148.dp)
                ) {
                    Image(
                        painter = painterResource(id = selectedBoss.arenaBgRes),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.matchParentSize()
                    )
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .background(
                                Brush.verticalGradient(
                                    listOf(
                                        InkBlack.copy(alpha = 0.45f),
                                        InkDark.copy(alpha = 0.88f),
                                        InkDark
                                    )
                                )
                            )
                    )
                    if (!allowBrowseAll) {
                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(6.dp)
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = InkBlack.copy(alpha = 0.65f)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "Đóng",
                                    tint = TextPrimary,
                                    modifier = Modifier
                                        .padding(6.dp)
                                        .size(18.dp)
                                )
                            }
                        }
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Image(
                            painter = painterResource(id = selectedBoss.drawableRes),
                            contentDescription = selectedBoss.nameVi,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(82.dp)
                                .clip(bossAvatarShape)
                                .border(2.dp, GoldAccent.copy(alpha = 0.9f), bossAvatarShape)
                        )
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Text(
                                text = selectedBoss.nameVi,
                                color = GoldAccent,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.ExtraBold,
                                fontFamily = NotoSansJP,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = selectedBoss.titleJp,
                                color = TextSecondary,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                fontFamily = NotoSansJP
                            )
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = accentColor.copy(alpha = 0.22f),
                                    border = BorderStroke(0.8.dp, accentColor.copy(alpha = 0.65f))
                                ) {
                                    Text(
                                        text = selectedBoss.archetypeVi,
                                        color = accentColor,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = InkBlack.copy(alpha = 0.72f),
                                    border = BorderStroke(0.8.dp, GoldAccent.copy(alpha = 0.55f))
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(3.dp),
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                                    ) {
                                        Image(
                                            painter = painterResource(id = R.drawable.ic_game_coin),
                                            contentDescription = null,
                                            modifier = Modifier.size(12.dp)
                                        )
                                        Text(
                                            text = "+50 Xu",
                                            color = GoldAccent,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.ExtraBold
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // 3. Scrollable Dossier Body
                Column(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .fillMaxWidth()
                        .verticalScroll(scrollState)
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Live Battle Status Card (only when inspecting the active Boss mid-battle)
                    if (isViewingLiveBoss && liveSkillState != null) {
                        val bossPct = if (liveSkillState.maxHp <= 0f) 0 else {
                            ((liveSkillState.currentHp / liveSkillState.maxHp) * 100f).roundToInt().coerceIn(0, 100)
                        }
                        val statusLabel = when {
                            liveSkillState.currentHp <= 0.001f -> "Đã hạ gục"
                            bossPct <= 30 -> "Bị thương (≤30%)"
                            else -> "Bình thường"
                        }
                        val statusColor = when {
                            liveSkillState.currentHp <= 0.001f -> GoldAccent
                            bossPct <= 30 -> ErrorRed
                            else -> SuccessGreen
                        }
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = InkMedium,
                            border = BorderStroke(1.dp, accentColor.copy(alpha = 0.55f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Tình hình trận đấu hiện tại",
                                        color = GoldAccent,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                    Text(
                                        text = statusLabel,
                                        color = statusColor,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                LinearProgressIndicator(
                                    progress = { (bossPct / 100f).coerceIn(0f, 1f) },
                                    color = if (bossPct <= 30) ErrorRed else NihonRedLight,
                                    trackColor = InkLight,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(8.dp)
                                        .clip(RoundedCornerShape(4.dp))
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "Máu Boss: $bossPct%",
                                        color = TextPrimary,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        text = if (liveSkillState.playerShield > 0) {
                                            "Bạn: ${liveSkillState.playerHp}/${liveSkillState.playerMaxHp} HP · +${liveSkillState.playerShield} Giáp"
                                        } else {
                                            "Bạn: ${liveSkillState.playerHp}/${liveSkillState.playerMaxHp} HP"
                                        },
                                        color = if (liveSkillState.playerShield > 0) Color(0xFF4FC3F7) else TextSecondary,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                                Text(
                                    text = liveSkillStatusLine(
                                        boss = selectedBoss,
                                        state = liveSkillState,
                                        combo = liveCombo,
                                        questionIndex = liveQuestionIndex,
                                        windRemainingMs = liveWindRemainingMs
                                    ),
                                    color = accentColor,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }

                    // Lore & Intro Quote
                    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        Text(
                            text = "Giới thiệu Boss",
                            color = TextPrimary,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            text = selectedBoss.loreVi,
                            color = TextSecondary,
                            fontSize = 12.sp,
                            lineHeight = 18.sp,
                            fontFamily = NotoSansJP
                        )
                        Text(
                            text = "“${selectedBoss.introLine}”",
                            color = GoldAccent.copy(alpha = 0.88f),
                            fontSize = 12.sp,
                            fontStyle = FontStyle.Italic,
                            lineHeight = 17.sp,
                            fontFamily = NotoSansJP
                        )
                    }

                    // 3 Compact Battle Stats Cards
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        BossStatMiniCard(
                            label = "Thể lực Boss",
                            value = "${selectedBoss.maxHpPoints.toInt()} HP",
                            sub = "Bị thương ≤30%",
                            valueColor = NihonRedLight,
                            modifier = Modifier.weight(1f)
                        )
                        BossStatMiniCard(
                            label = "Đòn thường",
                            value = "-${BossSkillEngine.baseMissDamage(liveTotalQuestions)} HP",
                            sub = "Khi trả lời sai",
                            valueColor = ErrorRed,
                            modifier = Modifier.weight(1f)
                        )
                        BossStatMiniCard(
                            label = "Điều kiện thắng",
                            value = "Boss ≤30%",
                            sub = "Và còn HP",
                            valueColor = SuccessGreen,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    // Passive Skill & Mechanics Card
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = InkMedium,
                        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.45f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(CircleShape)
                                        .background(accentColor.copy(alpha = 0.16f))
                                        .border(1.2.dp, accentColor.copy(alpha = 0.65f), CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Image(
                                        painter = painterResource(id = selectedBoss.skillIconRes),
                                        contentDescription = selectedBoss.skillNameVi,
                                        modifier = Modifier.size(32.dp)
                                    )
                                }
                                Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                                    Text(
                                        text = "Kỹ năng nội tại",
                                        color = TextSecondary,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        text = selectedBoss.skillNameVi,
                                        color = accentColor,
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontFamily = NotoSansJP
                                    )
                                }
                            }

                            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Text(
                                    text = "Cơ chế kỹ năng",
                                    color = TextPrimary,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = selectedBoss.skillMechanicVi,
                                    color = TextSecondary,
                                    fontSize = 12.sp,
                                    lineHeight = 18.sp,
                                    fontFamily = NotoSansJP
                                )
                            }

                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = ErrorRed.copy(alpha = 0.12f),
                                border = BorderStroke(0.8.dp, ErrorRed.copy(alpha = 0.45f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(10.dp),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Text(
                                        text = "Đòn đặc biệt của Boss",
                                        color = NihonRedLight,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                    Text(
                                        text = selectedBoss.specialAttackVi,
                                        color = TextPrimary,
                                        fontSize = 12.sp,
                                        lineHeight = 17.sp,
                                        fontFamily = NotoSansJP
                                    )
                                }
                            }

                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = SuccessGreen.copy(alpha = 0.11f),
                                border = BorderStroke(0.8.dp, SuccessGreen.copy(alpha = 0.45f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(10.dp),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Text(
                                        text = "Mẹo khắc chế",
                                        color = SuccessGreen,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                    Text(
                                        text = selectedBoss.counterTipVi,
                                        color = TextPrimary,
                                        fontSize = 12.sp,
                                        lineHeight = 17.sp,
                                        fontFamily = NotoSansJP
                                    )
                                }
                            }

                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = GoldAccent.copy(alpha = 0.11f),
                                border = BorderStroke(0.8.dp, GoldAccent.copy(alpha = 0.45f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(10.dp),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Text(
                                        text = "Cơ chế Phản Đòn",
                                        color = GoldAccent,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                    Text(
                                        text = "Khi Boss tung chiêu đặc biệt, bạn có thể vẽ Kanji hoặc đọc câu hội thoại trong Chương trước khi hết giờ. Đúng không gợi ý: chặn 100% chiêu và phản công thường (không tích nội tại). Dùng gợi ý: giảm 50% sát thương chiêu. Sát thương trả lời sai cơ bản vẫn tính.",
                                        color = TextPrimary,
                                        fontSize = 12.sp,
                                        lineHeight = 17.sp,
                                        fontFamily = NotoSansJP
                                    )
                                }
                            }
                        }
                    }
                }

                // 4. Footer Action Row
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(InkBlack.copy(alpha = 0.45f))
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, CardBorder),
                        modifier = Modifier
                            .weight(1f)
                            .height(44.dp)
                    ) {
                        Text("Đóng", color = TextPrimary, fontWeight = FontWeight.Bold)
                    }
                    if (showPrimaryAction) {
                        Button(
                            onClick = {
                                onDismiss()
                                onPrimaryAction?.invoke()
                            },
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = GoldAccent,
                                contentColor = OnAccent
                            ),
                            modifier = Modifier
                                .weight(1.25f)
                                .height(44.dp)
                        ) {
                            Text(
                                text = primaryActionLabel ?: "Vào đấu Boss",
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BossStatMiniCard(
    label: String,
    value: String,
    sub: String,
    valueColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = InkMedium,
        border = BorderStroke(0.8.dp, CardBorder),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 9.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = label,
                color = TextSecondary,
                fontSize = 10.sp,
                maxLines = 1,
                textAlign = TextAlign.Center
            )
            Text(
                text = value,
                color = valueColor,
                fontSize = 13.sp,
                fontWeight = FontWeight.ExtraBold,
                maxLines = 1,
                textAlign = TextAlign.Center
            )
            Text(
                text = sub,
                color = TextHint,
                fontSize = 9.sp,
                maxLines = 1,
                textAlign = TextAlign.Center
            )
        }
    }
}

private fun bossAccentColor(skillId: BossSkillId): Color = when (skillId) {
    BossSkillId.KITSUNE_FOXFIRE -> Color(0xFFFF7043)
    BossSkillId.TANUKI_LEAF_GUARD -> SuccessGreen
    BossSkillId.SHIBA_COMBO_BLADE -> Color(0xFF4FC3F7)
    BossSkillId.MANEKI_LUCKY_POT -> GoldAccent
    BossSkillId.TENGU_WIND_PRESSURE -> Color(0xFF64B5F6)
    BossSkillId.DARUMA_UNYIELDING -> Color(0xFFFFB74D)
    BossSkillId.KAPPA_TIDE_CYCLE -> Color(0xFF4FC3F7)
}

private fun liveSkillStatusLine(
    boss: ChapterBossMeta,
    state: BossSkillState,
    combo: Int,
    questionIndex: Int,
    windRemainingMs: Long
): String = when (boss.skillId) {
    BossSkillId.KITSUNE_FOXFIRE ->
        "Hồ Hỏa hiện tại: ${state.foxFireStacks}/3 tầng"
    BossSkillId.TANUKI_LEAF_GUARD -> {
        val active = BossSkillEngine.isTanukiLeafTurn(questionIndex)
        val wait = BossSkillEngine.turnsUntilTanukiLeaf(questionIndex)
        if (active) "Trạng thái: Lá Phép đang bật!" else "Trạng thái: Lá Phép bật sau $wait câu"
    }
    BossSkillId.SHIBA_COMBO_BLADE -> {
        val nextPct = (BossSkillEngine.shibaMultiplier(combo + 1) * 100f).roundToInt()
        "Chuỗi $combo · Đòn tiếp gây $nextPct% ST · Đã cấp ${state.shibaShieldsGranted}/2 lần giáp"
    }
    BossSkillId.MANEKI_LUCKY_POT ->
        "Hũ Vàng: ${state.manekiCoins}/4 đồng · Đã hồi máu ${state.manekiHealsUsed}/2 lần"
    BossSkillId.TENGU_WIND_PRESSURE -> {
        val sec = ceil(windRemainingMs / 1000.0).toInt().coerceAtLeast(0)
        if (windRemainingMs > 0L) "Thanh gió còn ${sec}s (Thuận Phong · 122% ST)" else "Đã hết gió (Ngược Gió · 94% ST)"
    }
    BossSkillId.DARUMA_UNYIELDING -> when (state.darumaPhase) {
        1 -> "Giai đoạn 1 · Giảm sát thương (88%), dưới 70% sẽ bật khiên"
        2 -> "Giai đoạn 2 · Đang bật Khiên Bất Khuất ${state.darumaShieldStacks}/3 tầng"
        else -> "Giai đoạn 3 · Phá Thế (gây 140% sát thương)"
    }
    BossSkillId.KAPPA_TIDE_CYCLE -> {
        val high = BossSkillEngine.isKappaHighTide(questionIndex)
        if (high) "Nhịp hiện tại: Nước Lên (85% ST) · Đã hồi ${state.kappaHealsUsed}/2 lần"
        else "Nhịp hiện tại: Nước Rút (145% ST) · Đã hồi ${state.kappaHealsUsed}/2 lần"
    }
}
