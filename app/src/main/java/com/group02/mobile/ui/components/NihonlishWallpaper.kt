package com.group02.mobile.ui.components

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.DrawableRes
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.group02.mobile.R
import com.group02.mobile.ui.theme.*
import com.group02.mobile.utils.SoundEffectManager
import java.io.File

@DrawableRes
fun wallpaperDrawableRes(preset: NihonlishWallpaper): Int? = when (preset) {
    NihonlishWallpaper.SAKURA_MIST -> R.drawable.wallpaper_sakura_mist
    NihonlishWallpaper.FUJI_DAWN -> R.drawable.wallpaper_fuji_dawn
    NihonlishWallpaper.BAMBOO_ZEN -> R.drawable.wallpaper_bamboo_zen
    NihonlishWallpaper.KYOTO_LANTERN -> R.drawable.wallpaper_kyoto_lantern
    NihonlishWallpaper.ART_FUJI_MIST -> R.drawable.wallpaper_art_fuji_mist
    NihonlishWallpaper.ART_KYOTO_RAIN -> R.drawable.wallpaper_art_kyoto_rain
    NihonlishWallpaper.ART_AUTUMN_MAPLE -> R.drawable.wallpaper_art_autumn_maple
    NihonlishWallpaper.ART_TORII_MOON -> R.drawable.wallpaper_art_torii_moon
    else -> null
}

/**
 * Full-screen root wallpaper backdrop placed behind AuthNavGraph in MainActivity.
 * Renders wallpapers cleanly at full fidelity; UI cards/headers handle their own contrast.
 */
@Composable
fun NihonWallpaperBackdrop(
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val wallpaper = NihonlishThemeState.wallpaper
    val customPath = NihonlishThemeState.customWallpaperPath
    val customVersion = NihonlishThemeState.customWallpaperVersion
    val baseColor = InkBlackSolid

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(baseColor)
    ) {
        when (wallpaper) {
            NihonlishWallpaper.NONE -> { /* solid base color */ }

            NihonlishWallpaper.SEIGAIHA -> {
                SeigaihaPatternCanvas(
                    lineColor = if (NihonlishThemeState.isDarkMode) {
                        GoldAccent.copy(alpha = 0.24f)
                    } else {
                        AizomeIndigo.copy(alpha = 0.22f)
                    },
                    accentColor = if (NihonlishThemeState.isDarkMode) {
                        AizomeIndigo.copy(alpha = 0.14f)
                    } else {
                        GoldAccent.copy(alpha = 0.12f)
                    },
                    modifier = Modifier.fillMaxSize()
                )
            }

            NihonlishWallpaper.ASANOHA -> {
                AsanohaPatternCanvas(
                    lineColor = if (NihonlishThemeState.isDarkMode) {
                        SakuraPink.copy(alpha = 0.20f)
                    } else {
                        SakuraPink.copy(alpha = 0.18f)
                    },
                    modifier = Modifier.fillMaxSize()
                )
            }

            NihonlishWallpaper.SAKURA_MIST,
            NihonlishWallpaper.FUJI_DAWN,
            NihonlishWallpaper.BAMBOO_ZEN,
            NihonlishWallpaper.KYOTO_LANTERN,
            NihonlishWallpaper.ART_FUJI_MIST,
            NihonlishWallpaper.ART_KYOTO_RAIN,
            NihonlishWallpaper.ART_AUTUMN_MAPLE,
            NihonlishWallpaper.ART_TORII_MOON -> {
                val res = wallpaperDrawableRes(wallpaper)
                if (res != null) {
                    Image(
                        painter = painterResource(id = res),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }

            NihonlishWallpaper.CUSTOM -> {
                if (!customPath.isNullOrBlank()) {
                    AsyncImage(
                        model = ImageRequest.Builder(context)
                            .data(File(customPath))
                            .memoryCacheKey("custom_wp_$customVersion")
                            .diskCacheKey("custom_wp_$customVersion")
                            .crossfade(true)
                            .build(),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }
        }
    }
}

@Composable
private fun SeigaihaPatternCanvas(
    lineColor: Color,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val radius = 44.dp.toPx()
        val diameter = radius * 2f
        val rowHeight = radius * 0.56f
        val stroke = Stroke(width = 1.4.dp.toPx())
        val rows = (size.height / rowHeight).toInt() + 3
        val cols = (size.width / diameter).toInt() + 3

        for (r in rows downTo -1) {
            val offsetX = if (r % 2 == 0) 0f else radius
            val cy = r * rowHeight
            for (c in -1..cols) {
                val cx = c * diameter + offsetX
                listOf(1.0f, 0.72f, 0.44f).forEachIndexed { ringIdx, scale ->
                    val rad = radius * scale
                    drawArc(
                        color = if (ringIdx == 0) accentColor else lineColor,
                        startAngle = 180f,
                        sweepAngle = 180f,
                        useCenter = false,
                        topLeft = Offset(cx - rad, cy - rad),
                        size = Size(rad * 2f, rad * 2f),
                        style = stroke
                    )
                }
            }
        }
    }
}

@Composable
private fun AsanohaPatternCanvas(
    lineColor: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val step = 52.dp.toPx()
        val halfW = step / 2f
        val halfH = step / 2f
        val strokeWidth = 1.1.dp.toPx()
        val rows = (size.height / step).toInt() + 2
        val cols = (size.width / step).toInt() + 2

        for (r in -1..rows) {
            for (c in -1..cols) {
                val x = c * step
                val y = r * step
                val cx = x + halfW
                val cy = y + halfH

                drawLine(lineColor, Offset(cx, y), Offset(x + step, cy), strokeWidth)
                drawLine(lineColor, Offset(x + step, cy), Offset(cx, y + step), strokeWidth)
                drawLine(lineColor, Offset(cx, y + step), Offset(x, cy), strokeWidth)
                drawLine(lineColor, Offset(x, cy), Offset(cx, y), strokeWidth)

                drawLine(lineColor, Offset(cx, cy), Offset(cx, y), strokeWidth)
                drawLine(lineColor, Offset(cx, cy), Offset(x + step, cy), strokeWidth)
                drawLine(lineColor, Offset(cx, cy), Offset(cx, y + step), strokeWidth)
                drawLine(lineColor, Offset(cx, cy), Offset(x, cy), strokeWidth)

                drawLine(lineColor.copy(alpha = lineColor.alpha * 0.65f), Offset(cx, cy), Offset(x, y), strokeWidth)
                drawLine(lineColor.copy(alpha = lineColor.alpha * 0.65f), Offset(cx, cy), Offset(x + step, y), strokeWidth)
                drawLine(lineColor.copy(alpha = lineColor.alpha * 0.65f), Offset(cx, cy), Offset(x + step, y + step), strokeWidth)
                drawLine(lineColor.copy(alpha = lineColor.alpha * 0.65f), Offset(cx, cy), Offset(x, y + step), strokeWidth)
            }
        }
    }
}

@Composable
fun WallpaperPickerSection(
    modifier: Modifier = Modifier,
    onOpenShop: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val currentWallpaper = NihonlishThemeState.wallpaper
    val intensity = NihonlishThemeState.wallpaperIntensity
    val glassCards = NihonlishThemeState.glassCards
    val customPath = NihonlishThemeState.customWallpaperPath
    val customVersion = NihonlishThemeState.customWallpaperVersion
    val cardShape = RoundedCornerShape(nihonStyleCornerRadius(false))

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            val saved = NihonlishThemeState.saveCustomWallpaper(context, uri)
            if (saved) {
                SoundEffectManager.playCollectSound()
                Toast.makeText(context, "Đã đặt hình nền từ thư viện!", Toast.LENGTH_SHORT).show()
            } else {
                Toast.makeText(context, "Không thể tải ảnh này, thử chọn ảnh khác nhé.", Toast.LENGTH_SHORT).show()
            }
        }
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = PaddingValues(end = 4.dp)
        ) {
            items(NihonlishWallpaper.entries, key = { it.key }) { preset ->
                val isSelected = currentWallpaper == preset
                val isCustom = preset == NihonlishWallpaper.CUSTOM
                val isUnlocked = NihonlishShopState.isWallpaperUnlocked(preset)

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(5.dp),
                    modifier = Modifier.width(78.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(width = 78.dp, height = 108.dp)
                            .clip(cardShape)
                            .background(InkBlackSolid)
                            .border(
                                width = if (isSelected) 2.2.dp else 0.9.dp,
                                color = if (isSelected) NihonRedLight else if (!isUnlocked) GoldAccent.copy(alpha = 0.5f) else CardBorder,
                                shape = cardShape
                            )
                            .clickable {
                                SoundEffectManager.playButtonClickSound()
                                if (!isUnlocked) {
                                    onOpenShop?.invoke()
                                } else if (isCustom && customPath.isNullOrBlank()) {
                                    photoPickerLauncher.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                } else {
                                    NihonlishThemeState.setWallpaper(context, preset)
                                }
                            }
                    ) {
                        when (preset) {
                            NihonlishWallpaper.NONE -> {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(InkBlackSolid),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "Trơn",
                                        color = TextHint,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }

                            NihonlishWallpaper.SEIGAIHA -> {
                                SeigaihaPatternCanvas(
                                    lineColor = if (NihonlishThemeState.isDarkMode) GoldAccent.copy(alpha = 0.45f) else AizomeIndigo.copy(alpha = 0.42f),
                                    accentColor = if (NihonlishThemeState.isDarkMode) AizomeIndigo.copy(alpha = 0.25f) else GoldAccent.copy(alpha = 0.22f),
                                    modifier = Modifier.fillMaxSize()
                                )
                            }

                            NihonlishWallpaper.ASANOHA -> {
                                AsanohaPatternCanvas(
                                    lineColor = SakuraPink.copy(alpha = 0.42f),
                                    modifier = Modifier.fillMaxSize()
                                )
                            }

                            NihonlishWallpaper.CUSTOM -> {
                                if (!customPath.isNullOrBlank()) {
                                    AsyncImage(
                                        model = ImageRequest.Builder(context)
                                            .data(File(customPath))
                                            .memoryCacheKey("custom_wp_thumb_$customVersion")
                                            .diskCacheKey("custom_wp_thumb_$customVersion")
                                            .build(),
                                        contentDescription = preset.titleVi,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                } else {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .background(InkMedium),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.AddPhotoAlternate,
                                            contentDescription = "Chọn ảnh",
                                            tint = GoldAccent,
                                            modifier = Modifier.size(28.dp)
                                        )
                                    }
                                }
                            }

                            else -> {
                                val res = wallpaperDrawableRes(preset)
                                if (res != null) {
                                    Image(
                                        painter = painterResource(id = res),
                                        contentDescription = preset.titleVi,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                }
                            }
                        }

                        if (!isUnlocked) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(Color.Black.copy(alpha = 0.34f))
                            )
                            Surface(
                                shape = CircleShape,
                                color = Color.Black.copy(alpha = 0.72f),
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(5.dp)
                                    .size(20.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Default.Lock,
                                        contentDescription = "Cần mở khóa",
                                        tint = Color(0xFFFFD54F),
                                        modifier = Modifier.size(12.dp)
                                    )
                                }
                            }
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = Color.Black.copy(alpha = 0.76f),
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .padding(bottom = 5.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Image(
                                        painter = painterResource(id = R.drawable.ic_game_coin),
                                        contentDescription = "Xu",
                                        contentScale = ContentScale.Fit,
                                        modifier = Modifier.size(11.dp)
                                    )
                                    Text(
                                        text = "${preset.priceGold}",
                                        color = Color(0xFFFFD54F),
                                        fontSize = 9.5.sp,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                }
                            }
                        } else if (isSelected) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(5.dp)
                                    .size(20.dp)
                                    .clip(CircleShape)
                                    .background(NihonRedLight),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Check,
                                    contentDescription = "Đang dùng",
                                    tint = Color.White,
                                    modifier = Modifier.size(13.dp)
                                )
                            }
                        }
                    }

                    Text(
                        text = preset.titleVi,
                        color = if (isSelected) NihonRedLight else TextSecondary,
                        fontSize = 11.sp,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        fontFamily = NotoSansJP,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        if (currentWallpaper == NihonlishWallpaper.CUSTOM || !customPath.isNullOrBlank()) {
            NihonStyleOutlinedButton(
                onClick = {
                    photoPickerLauncher.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                    )
                },
                borderColor = GoldAccent.copy(alpha = 0.7f),
                contentColor = GoldAccent,
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(
                    imageVector = Icons.Default.AddPhotoAlternate,
                    contentDescription = null,
                    modifier = Modifier.size(17.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = if (customPath.isNullOrBlank()) "Chọn ảnh từ thư viện" else "Đổi ảnh nền từ máy",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        if (NihonlishThemeState.hasActiveWallpaper) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Độ rõ hình nền",
                        color = TextPrimary,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium
                    )
                    Text(
                        text = "${(intensity * 100).toInt()}%",
                        color = GoldAccent,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
                Slider(
                    value = intensity,
                    onValueChange = { NihonlishThemeState.setWallpaperIntensity(context, it) },
                    valueRange = 0.15f..0.90f,
                    colors = SliderDefaults.colors(
                        thumbColor = GoldAccent,
                        activeTrackColor = GoldAccent,
                        inactiveTrackColor = InkLight
                    )
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Thẻ trong mờ",
                        color = TextPrimary,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium
                    )
                    Text(
                        text = "Cho hình nền lộ nhẹ phía sau các thẻ nội dung",
                        color = TextSecondary,
                        fontSize = 11.sp
                    )
                }
                NihonStyleSwitch(
                    checked = glassCards,
                    onCheckedChange = { NihonlishThemeState.setGlassCards(context, it) },
                    checkedColor = GoldAccent
                )
            }
        }
    }
}
