package com.group02.mobile.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.group02.mobile.R
import com.group02.mobile.ui.components.*
import com.group02.mobile.ui.theme.*
import com.group02.mobile.utils.SoundEffectManager
import com.group02.mobile.utils.TtsManager
import com.group02.mobile.utils.TtsVoicePreset
import kotlin.math.abs

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    hasPasswordProvider: Boolean,
    onNavigateBack: () -> Unit,
    onNavigateToEditProfile: () -> Unit,
    onNavigateToChangePassword: () -> Unit,
    onSignOut: () -> Unit,
    onNavigateToShop: () -> Unit = {}
) {
    val context = LocalContext.current
    var sfxEnabled by remember { mutableStateOf(true) }
    var speechRate by remember { mutableFloatStateOf(1.0f) }
    var voicePreset by remember { mutableStateOf(TtsVoicePreset.FEMALE_1) }
    var showSignOutDialog by remember { mutableStateOf(false) }
    var showWardrobeDialog by remember { mutableStateOf(false) }
    var showPrivacyDialog by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        SoundEffectManager.init(context)
        TtsManager.init(context)
        sfxEnabled = SoundEffectManager.isSoundEnabled
        speechRate = TtsManager.defaultSpeechRate
        voicePreset = TtsManager.defaultVoicePreset
    }

    Scaffold(
        topBar = {
            NihonStyleTopBar(
                title = "Cài đặt",
                jpCaption = "設定",
                onNavigateBack = onNavigateBack
            )
        },
        containerColor = InkBlack
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // ── 1. Giao diện & Hiển thị ─────────────────────────────────
            NihonStyleCard(
                borderColor = GoldAccent.copy(alpha = 0.55f),
                accentStripeColor = NihonRedLight,
                large = true,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    NihonStyleSectionHeader(
                        title = "Giao diện & Hiển thị",
                        jpCaption = "様式"
                    )

                    Text(
                        text = "Chế độ màu",
                        color = TextPrimary,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        fontFamily = NotoSansJP
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        val isDark = NihonlishThemeState.isDarkMode
                        Surface(
                            shape = RoundedCornerShape(nihonStyleCornerRadius(false)),
                            color = if (!isDark) GoldAccent.copy(alpha = 0.18f) else InkMedium,
                            border = BorderStroke(
                                width = if (!isDark) 1.6.dp else 0.9.dp,
                                color = if (!isDark) GoldAccent else CardBorder
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(nihonStyleCornerRadius(false)))
                                .clickable {
                                    NihonlishThemeState.setDarkMode(context, false)
                                    SoundEffectManager.playButtonClickSound()
                                }
                        ) {
                            Column(
                                modifier = Modifier.padding(vertical = 12.dp, horizontal = 10.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.LightMode,
                                    contentDescription = "Chế độ sáng",
                                    tint = if (!isDark) GoldAccent else TextSecondary,
                                    modifier = Modifier.size(22.dp)
                                )
                                Text(
                                    text = "Giấy Washi",
                                    color = if (!isDark) GoldAccent else TextPrimary,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = NotoSansJP
                                )
                                Text(
                                    text = "Sáng ấm",
                                    color = TextSecondary,
                                    fontSize = 11.sp
                                )
                            }
                        }

                        Surface(
                            shape = RoundedCornerShape(nihonStyleCornerRadius(false)),
                            color = if (isDark) GoldAccent.copy(alpha = 0.18f) else InkMedium,
                            border = BorderStroke(
                                width = if (isDark) 1.6.dp else 0.9.dp,
                                color = if (isDark) GoldAccent else CardBorder
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(nihonStyleCornerRadius(false)))
                                .clickable {
                                    NihonlishThemeState.setDarkMode(context, true)
                                    SoundEffectManager.playButtonClickSound()
                                }
                        ) {
                            Column(
                                modifier = Modifier.padding(vertical = 12.dp, horizontal = 10.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.DarkMode,
                                    contentDescription = "Chế độ tối",
                                    tint = if (isDark) GoldAccent else TextSecondary,
                                    modifier = Modifier.size(22.dp)
                                )
                                Text(
                                    text = "Đêm Kyoto",
                                    color = if (isDark) GoldAccent else TextPrimary,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = NotoSansJP
                                )
                                Text(
                                    text = "Tối dịu mắt",
                                    color = TextSecondary,
                                    fontSize = 11.sp
                                )
                            }
                        }
                    }

                    HorizontalDivider(color = CardBorder, thickness = 0.7.dp)

                    Text(
                        text = "Phong cách giao diện",
                        color = TextPrimary,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        fontFamily = NotoSansJP
                    )

                    UiStylePickerSection(
                        selectedStyle = NihonlishThemeState.uiStyle,
                        onSelectStyle = { style ->
                            NihonlishThemeState.setUiStyle(context, style)
                            SoundEffectManager.playButtonClickSound()
                        },
                        onOpenShop = onNavigateToShop
                    )

                    HorizontalDivider(color = CardBorder, thickness = 0.7.dp)

                    Text(
                        text = "Hình nền ứng dụng",
                        color = TextPrimary,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        fontFamily = NotoSansJP
                    )

                    WallpaperPickerSection(onOpenShop = onNavigateToShop)

                    NihonStyleOutlinedButton(
                        onClick = {
                            SoundEffectManager.playButtonClickSound()
                            showWardrobeDialog = true
                        },
                        borderColor = SakuraPink.copy(alpha = 0.72f),
                        contentColor = TextPrimary,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(
                            imageVector = Icons.Default.Palette,
                            contentDescription = null,
                            tint = SakuraPink,
                            modifier = Modifier.size(17.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Tủ đồ Hồ sơ & Giấy quẻ",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    NihonStyleOutlinedButton(
                        onClick = onNavigateToShop,
                        borderColor = GoldAccent.copy(alpha = 0.78f),
                        contentColor = GoldAccent,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(
                            imageVector = Icons.Default.Storefront,
                            contentDescription = null,
                            modifier = Modifier.size(17.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Mở Cửa hàng ·",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Image(
                            painter = painterResource(id = R.drawable.ic_game_coin),
                            contentDescription = "Xu",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "${NihonlishShopState.gold}",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            // ── 2. Âm thanh & Giọng đọc ─────────────────────────────────
            NihonStyleCard(
                accentStripeColor = SakuraPink,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    NihonStyleSectionHeader(
                        title = "Âm thanh & Giọng đọc",
                        jpCaption = "音声"
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Âm thanh hiệu ứng",
                                color = TextPrimary,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Medium
                            )
                            Text(
                                text = if (sfxEnabled) "Đang bật tiếng đúng, sai, lật thẻ" else "Đang tắt hiệu ứng âm thanh",
                                color = TextSecondary,
                                fontSize = 11.sp
                            )
                        }
                        NihonStyleSwitch(
                            checked = sfxEnabled,
                            onCheckedChange = { checked ->
                                sfxEnabled = checked
                                SoundEffectManager.setSoundEnabled(context, checked)
                                if (checked) SoundEffectManager.playButtonClickSound()
                            },
                            checkedColor = GoldAccent
                        )
                    }

                    HorizontalDivider(color = CardBorder, thickness = 0.7.dp)

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Tốc độ giọng đọc",
                            color = TextPrimary,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Medium
                        )
                        TextButton(
                            onClick = {
                                TtsManager.speak(
                                    context,
                                    "こんにちは、一緒に頑張りましょう！",
                                    "Konnichiwa",
                                    speechRate,
                                    voicePreset = voicePreset
                                )
                            },
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                        ) {
                            Text("Nghe thử", color = GoldAccent, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(
                            0.75f to "0.75x Chậm",
                            1.0f to "1.0x Chuẩn",
                            1.25f to "1.25x Nhanh"
                        ).forEach { (rate, label) ->
                            val selected = abs(speechRate - rate) < 0.05f
                            NihonStyleFilterChip(
                                selected = selected,
                                onClick = {
                                    speechRate = rate
                                    TtsManager.setDefaultSpeechRate(context, rate)
                                    SoundEffectManager.playButtonClickSound()
                                },
                                label = label,
                                accent = GoldAccent,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(2.dp))

                    Text(
                        text = "Giọng đọc tiếng Nhật",
                        color = TextPrimary,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        TtsVoicePreset.entries.forEach { preset ->
                            val selected = voicePreset == preset
                            val accent = if (preset == TtsVoicePreset.FEMALE_1 || preset == TtsVoicePreset.FEMALE_2) {
                                SakuraPink
                            } else {
                                GoldAccent
                            }
                            NihonStyleFilterChip(
                                selected = selected,
                                onClick = {
                                    voicePreset = preset
                                    TtsManager.setDefaultVoicePreset(context, preset)
                                    SoundEffectManager.playButtonClickSound()
                                    TtsManager.speak(
                                        context,
                                        "こんにちは、よろしくおねがいします。",
                                        "Konnichiwa, yoroshiku onegaishimasu.",
                                        speechRate,
                                        voicePreset = preset
                                    )
                                },
                                label = preset.labelVi,
                                accent = accent,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            // ── 3. Tài khoản & Bảo mật ──────────────────────────────────
            NihonStyleCard(
                accentStripeColor = AizomeIndigo,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    NihonStyleSectionHeader(
                        title = "Tài khoản & Bảo mật",
                        jpCaption = "口座"
                    )

                    SettingsActionRow(
                        title = "Chỉnh sửa hồ sơ cá nhân",
                        subtitle = "Tên hiển thị, ảnh đại diện, thông tin cá nhân",
                        onClick = onNavigateToEditProfile
                    )
                    HorizontalDivider(color = CardBorder, thickness = 0.7.dp)
                    SettingsActionRow(
                        title = "Quyền riêng tư hồ sơ công khai",
                        subtitle = "Ẩn/hiện thông tin cá nhân, thành tích, huy hiệu & kỷ lục game",
                        onClick = { showPrivacyDialog = true }
                    )
                    if (hasPasswordProvider) {
                        HorizontalDivider(color = CardBorder, thickness = 0.7.dp)
                        SettingsActionRow(
                            title = "Đổi mật khẩu",
                            subtitle = "Cập nhật mật khẩu đăng nhập tài khoản",
                            onClick = onNavigateToChangePassword
                        )
                    }
                }
            }

            NihonStyleOutlinedButton(
                onClick = { showSignOutDialog = true },
                modifier = Modifier.fillMaxWidth(),
                contentColor = ErrorRed,
                borderColor = ErrorRed.copy(alpha = 0.7f)
            ) {
                Text(
                    text = "Đăng xuất",
                    fontFamily = NotoSansJP,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp
                )
            }

            Spacer(modifier = Modifier.height(10.dp))
        }
    }

    if (showSignOutDialog) {
        AlertDialog(
            onDismissRequest = { showSignOutDialog = false },
            containerColor = InkDark,
            title = {
                Text(
                    text = "Đăng xuất tài khoản?",
                    color = TextPrimary,
                    fontWeight = FontWeight.Bold,
                    fontFamily = NotoSansJP
                )
            },
            text = {
                Text(
                    text = "Tiến độ học tập của bạn đã được lưu an toàn. Bạn có thể đăng nhập lại bất cứ lúc nào.",
                    color = TextSecondary,
                    fontSize = 14.sp
                )
            },
            confirmButton = {
                NihonStyleButton(
                    onClick = {
                        showSignOutDialog = false
                        onSignOut()
                    },
                    containerColor = ErrorRed,
                    contentColor = OnAccentLight,
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp)
                ) {
                    Text("Đăng xuất", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showSignOutDialog = false }) {
                    Text("Hủy", color = SakuraPink)
                }
            }
        )
    }

    if (showWardrobeDialog) {
        CosmeticWardrobeDialog(
            initialTab = 0,
            onNavigateToShop = {
                showWardrobeDialog = false
                onNavigateToShop()
            },
            onDismiss = { showWardrobeDialog = false }
        )
    }

    if (showPrivacyDialog) {
        ProfilePrivacyDialog(onDismiss = { showPrivacyDialog = false })
    }
}

@Composable
private fun SettingsActionRow(
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                color = TextPrimary,
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium
            )
            Text(
                text = subtitle,
                color = TextSecondary,
                fontSize = 11.sp
            )
        }
        Icon(
            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = null,
            tint = TextHint
        )
    }
}
