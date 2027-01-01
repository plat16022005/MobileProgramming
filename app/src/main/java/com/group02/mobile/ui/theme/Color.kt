package com.group02.mobile.ui.theme

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import java.io.File
import java.io.FileOutputStream

/**
 * Structural UI styles (shape, 3D depth/press physics, bottom bar geometry, layout).
 * Free styles appear first in exact order; remaining styles unlock in the Shop.
 * All styles work seamlessly in both Warm Washi Light and Kyoto Night Dark.
 */
enum class NihonlishUiStyle(
    val key: String,
    val titleVi: String,
    val subtitleVi: String,
    val shopItemId: String? = null,
    val priceGold: Int = 0
) {
    CLASSIC(
        key = "classic",
        titleVi = "Cổ điển",
        subtitleVi = "Cân bằng · Bo góc nhẹ · Thanh đáy truyền thống"
    ),
    ZEN_MINIMAL(
        key = "zen_minimal",
        titleVi = "Trà đạo Zen",
        subtitleVi = "Thoáng mắt · Đường mảnh · Chấm đỏ son tối giản"
    ),
    WASHI_EDITORIAL(
        key = "washi_editorial",
        titleVi = "Sách Nhật",
        subtitleVi = "Góc sắc nét · Dấu ấn Hanko · Bố cục mục lục"
    ),
    PLAYFUL_3D(
        key = "playful_3d",
        titleVi = "Nổi khối 3D",
        subtitleVi = "Nút lún 3D · Thẻ viền dày · Thanh đáy đảo nổi",
        shopItemId = "style_playful_3d",
        priceGold = 1200
    ),
    WAGASHI_SOFT(
        key = "wagashi_soft",
        titleVi = "Kẹo Nhật",
        subtitleVi = "Bo tròn mềm · Viền kép dịu · Dễ thương nhẹ nhàng",
        shopItemId = "style_wagashi_soft",
        priceGold = 1500
    ),
    SHOJI_GLASS(
        key = "shoji_glass",
        titleVi = "Cửa Shoji",
        subtitleVi = "Khung gỗ tuyết tùng · Nan cửa Kumiko · Ánh sáng giấy mờ",
        shopItemId = "style_shoji_glass",
        priceGold = 1800
    ),
    MANGA_INK(
        key = "manga_ink",
        titleVi = "Manga Nhật",
        subtitleVi = "Viền mực đậm · Bóng cứng lệch góc · Đậm chất truyện tranh",
        shopItemId = "style_manga_ink",
        priceGold = 2200
    ),
    SHIBUYA_NEON(
        key = "shibuya_neon",
        titleVi = "Phố đêm Tokyo",
        subtitleVi = "Góc vát hiện đại · Viền phát sáng · Cá tính nổi bật",
        shopItemId = "style_shibuya_neon",
        priceGold = 2800
    );

    val isFree: Boolean get() = shopItemId == null
}

/**
 * Selectable app-wide wallpapers (vector patterns, curated Japanese art, Shop exclusives, or user gallery photo).
 */
enum class NihonlishWallpaper(
    val key: String,
    val titleVi: String,
    val shopItemId: String? = null,
    val priceGold: Int = 0
) {
    NONE("none", "Mặc định"),
    SEIGAIHA("seigaiha", "Sóng Nhật"),
    ASANOHA("asanoha", "Lá Gai"),
    SAKURA_MIST("sakura_mist", "Anh Đào"),
    FUJI_DAWN("fuji_dawn", "Phú Sĩ"),
    BAMBOO_ZEN("bamboo_zen", "Rừng Trúc"),
    KYOTO_LANTERN("kyoto_lantern", "Đèn Lồng"),
    ART_FUJI_MIST("art_fuji_mist", "Phú Sĩ Sương Mù", "wp_art_fuji_mist", 800),
    ART_KYOTO_RAIN("art_kyoto_rain", "Phố Cổ Mưa Hoa", "wp_art_kyoto_rain", 950),
    ART_AUTUMN_MAPLE("art_autumn_maple", "Rừng Phong Đỏ", "wp_art_autumn_maple", 950),
    ART_TORII_MOON("art_torii_moon", "Trăng Cổng Torii", "wp_art_torii_moon", 1200),
    CUSTOM("custom", "Ảnh từ máy");

    val isFree: Boolean get() = shopItemId == null
}

/**
 * Global live theme, UI style & wallpaper state:
 * - isDarkMode: false = Giấy Washi (Sáng ấm), true = Đêm Kyoto (Tối sang)
 * - uiStyle: CLASSIC / PLAYFUL_3D / WASHI_EDITORIAL
 * - wallpaper: NONE / vector patterns / built-in artworks / CUSTOM
 */
object NihonlishThemeState {
    private const val PREFS_NAME = "nihonlish_theme_prefs"
    private const val KEY_DARK_MODE = "dark_mode"
    private const val KEY_UI_STYLE = "ui_style"
    private const val KEY_WALLPAPER = "wallpaper_preset"
    private const val KEY_WALLPAPER_INTENSITY = "wallpaper_intensity"
    private const val KEY_GLASS_CARDS = "wallpaper_glass_cards"
    private const val KEY_CUSTOM_WALLPAPER_PATH = "custom_wallpaper_path"
    private const val CUSTOM_WALLPAPER_FILENAME = "nihonlish_custom_wallpaper.jpg"

    var isDarkMode by mutableStateOf(false)
        private set

    var uiStyle by mutableStateOf(NihonlishUiStyle.CLASSIC)
        private set

    var wallpaper by mutableStateOf(NihonlishWallpaper.NONE)
        private set

    var wallpaperIntensity by mutableFloatStateOf(0.60f)
        private set

    var glassCards by mutableStateOf(true)
        private set

    var customWallpaperPath by mutableStateOf<String?>(null)
        private set

    var customWallpaperVersion by mutableIntStateOf(0)
        private set

    val hasActiveWallpaper: Boolean
        get() = wallpaper != NihonlishWallpaper.NONE &&
            (wallpaper != NihonlishWallpaper.CUSTOM || !customWallpaperPath.isNullOrBlank())

    fun init(context: Context) {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        isDarkMode = prefs.getBoolean(KEY_DARK_MODE, false)
        val savedStyle = prefs.getString(KEY_UI_STYLE, NihonlishUiStyle.CLASSIC.key)
        uiStyle = NihonlishUiStyle.entries.firstOrNull { it.key == savedStyle } ?: NihonlishUiStyle.CLASSIC

        val savedPath = prefs.getString(KEY_CUSTOM_WALLPAPER_PATH, null)
        customWallpaperPath = savedPath?.takeIf { File(it).exists() }

        val savedWallpaper = prefs.getString(KEY_WALLPAPER, NihonlishWallpaper.NONE.key)
        val resolved = NihonlishWallpaper.entries.firstOrNull { it.key == savedWallpaper } ?: NihonlishWallpaper.NONE
        wallpaper = if (resolved == NihonlishWallpaper.CUSTOM && customWallpaperPath == null) {
            NihonlishWallpaper.NONE
        } else {
            resolved
        }
        wallpaperIntensity = prefs.getFloat(KEY_WALLPAPER_INTENSITY, 0.60f).coerceIn(0.15f, 0.90f)
        glassCards = prefs.getBoolean(KEY_GLASS_CARDS, true)
    }

    fun setDarkMode(context: Context, enabled: Boolean) {
        isDarkMode = enabled
        context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_DARK_MODE, enabled)
            .apply()
    }

    fun setUiStyle(context: Context, style: NihonlishUiStyle) {
        uiStyle = style
        context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_UI_STYLE, style.key)
            .apply()
    }

    fun setWallpaper(context: Context, preset: NihonlishWallpaper) {
        wallpaper = preset
        context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_WALLPAPER, preset.key)
            .apply()
    }

    fun setWallpaperIntensity(context: Context, value: Float) {
        val clamped = value.coerceIn(0.15f, 0.90f)
        wallpaperIntensity = clamped
        context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putFloat(KEY_WALLPAPER_INTENSITY, clamped)
            .apply()
    }

    fun setGlassCards(context: Context, enabled: Boolean) {
        glassCards = enabled
        context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_GLASS_CARDS, enabled)
            .apply()
    }

    fun saveCustomWallpaper(context: Context, uri: Uri): Boolean {
        return runCatching {
            val appCtx = context.applicationContext
            val outFile = File(appCtx.filesDir, CUSTOM_WALLPAPER_FILENAME)

            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            appCtx.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, bounds)
            }
            var sampleSize = 1
            val maxDim = 1440
            while (bounds.outWidth / sampleSize > maxDim || bounds.outHeight / sampleSize > maxDim) {
                sampleSize *= 2
            }
            val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            val bitmap = appCtx.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, decodeOpts)
            } ?: return false

            FileOutputStream(outFile).use { fos ->
                bitmap.compress(Bitmap.CompressFormat.JPEG, 88, fos)
            }
            bitmap.recycle()

            customWallpaperPath = outFile.absolutePath
            customWallpaperVersion++
            wallpaper = NihonlishWallpaper.CUSTOM

            appCtx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .putString(KEY_CUSTOM_WALLPAPER_PATH, outFile.absolutePath)
                .putString(KEY_WALLPAPER, NihonlishWallpaper.CUSTOM.key)
                .apply()
            true
        }.getOrDefault(false)
    }
}

fun darkenFor3DLedge(color: Color, factor: Float = 0.72f): Color = Color(
    red = (color.red * factor).coerceIn(0f, 1f),
    green = (color.green * factor).coerceIn(0f, 1f),
    blue = (color.blue * factor).coerceIn(0f, 1f),
    alpha = color.alpha
)

// === Warm Washi Light Palette (Giấy Dó Sáng Ấm) ===
private val LightNihonRed = Color(0xFFB91C1C)
private val LightNihonRedLight = Color(0xFFC8322E)
private val LightNihonRedDark = Color(0xFF8C1D18)
private val LightSakuraPink = Color(0xFFB83B5E)
private val LightSakuraPinkLight = Color(0xFFFCE7EE)
private val LightSakuraPinkDark = Color(0xFF932847)
private val LightAizomeIndigo = Color(0xFF2B5B84)
private val LightInkBlack = Color(0xFFF6F1E7)
private val LightInkDark = Color(0xFFFFFDF9)
private val LightInkMedium = Color(0xFFEFE8DA)
private val LightInkLight = Color(0xFFE4DAC8)
private val LightCardBorder = Color(0xFFDDD3C0)
private val LightGoldAccent = Color(0xFFB68210)
private val LightGoldLight = Color(0xFFD49E24)
private val LightTextPrimary = Color(0xFF1E1B18)
private val LightTextSecondary = Color(0xFF5D544A)
private val LightTextHint = Color(0xFF8C8174)
private val LightSuccessGreen = Color(0xFF2E7D5B)
private val LightErrorRed = Color(0xFFC62828)
private val LightWarningOrange = Color(0xFFD97706)
private val LightGradientStart = Color(0xFFFAF5EA)
private val LightGradientMid = Color(0xFFF3E8D8)
private val LightGradientEnd = Color(0xFFEEE0CE)
private val LightHeroGradientStart = Color(0xFFFDF3E7)
private val LightHeroGradientMid = Color(0xFFFAE8DF)
private val LightSplashGlowCenter = Color(0xFFFFFCF6)
private val LightSplashGlowMid = Color(0xFFF7EFE1)
private val LightGoogleWhite = Color(0xFFFFFFFF)
private val LightGoogleBorder = Color(0xFFD5CBB8)

// === Kyoto Night Dark Palette (Đêm Kyoto Tối Sang) ===
private val DarkNihonRed = Color(0xFFC62828)
private val DarkNihonRedLight = Color(0xFFE5484D)
private val DarkNihonRedDark = Color(0xFF8C1D18)
private val DarkSakuraPink = Color(0xFFFFB7C5)
private val DarkSakuraPinkLight = Color(0xFF3B1F29)
private val DarkSakuraPinkDark = Color(0xFFF48FB1)
private val DarkAizomeIndigo = Color(0xFF6CB4EE)
private val DarkInkBlack = Color(0xFF111318)
private val DarkInkDark = Color(0xFF1A1D24)
private val DarkInkMedium = Color(0xFF232833)
private val DarkInkLight = Color(0xFF2F3544)
private val DarkCardBorder = Color(0xFF303746)
private val DarkGoldAccent = Color(0xFFE3B341)
private val DarkGoldLight = Color(0xFFF7CE68)
private val DarkTextPrimary = Color(0xFFF5F2EB)
private val DarkTextSecondary = Color(0xFFB8B2A6)
private val DarkTextHint = Color(0xFF7E7970)
private val DarkSuccessGreen = Color(0xFF4CC38A)
private val DarkErrorRed = Color(0xFFF06262)
private val DarkWarningOrange = Color(0xFFF59E0B)
private val DarkGradientStart = Color(0xFF18141B)
private val DarkGradientMid = Color(0xFF14161E)
private val DarkGradientEnd = Color(0xFF111318)
private val DarkHeroGradientStart = Color(0xFF2D1820)
private val DarkHeroGradientMid = Color(0xFF211924)
private val DarkSplashGlowCenter = Color(0xFF361219)
private val DarkSplashGlowMid = Color(0xFF1C1219)
private val DarkGoogleWhite = Color(0xFF232833)
private val DarkGoogleBorder = Color(0xFF3B4254)

// Always crisp ivory text on saturated filled buttons (both themes)
val OnAccentLight = Color(0xFFFFFDF9)
// Crisp text on GoldAccent / SakuraPink / SuccessGreen buttons (dark ink in dark mode, ivory in light mode)
val OnAccent: Color get() = if (NihonlishThemeState.isDarkMode) Color(0xFF1A1614) else Color(0xFFFFFDF9)

// Solid opaque base tones (use for root wallpaper backing, modals, search fields, or dialogs)
val InkBlackSolid: Color get() = if (NihonlishThemeState.isDarkMode) DarkInkBlack else LightInkBlack
val InkDarkSolid: Color get() = if (NihonlishThemeState.isDarkMode) DarkInkDark else LightInkDark

// === Reactive Theme Tokens (auto-recompose on NihonlishThemeState change) ===
val NihonRed: Color get() = if (NihonlishThemeState.isDarkMode) DarkNihonRed else LightNihonRed
val NihonRedLight: Color get() = if (NihonlishThemeState.isDarkMode) DarkNihonRedLight else LightNihonRedLight
val NihonRedDark: Color get() = if (NihonlishThemeState.isDarkMode) DarkNihonRedDark else LightNihonRedDark

val SakuraPink: Color get() = if (NihonlishThemeState.isDarkMode) DarkSakuraPink else LightSakuraPink
val SakuraPinkLight: Color get() = if (NihonlishThemeState.isDarkMode) DarkSakuraPinkLight else LightSakuraPinkLight
val SakuraPinkDark: Color get() = if (NihonlishThemeState.isDarkMode) DarkSakuraPinkDark else LightSakuraPinkDark

val AizomeIndigo: Color get() = if (NihonlishThemeState.isDarkMode) DarkAizomeIndigo else LightAizomeIndigo

val InkBlack: Color
    get() {
        val base = InkBlackSolid
        if (!NihonlishThemeState.hasActiveWallpaper) return base
        val wp = NihonlishThemeState.wallpaper
        return if (wp == NihonlishWallpaper.SEIGAIHA || wp == NihonlishWallpaper.ASANOHA) {
            base.copy(alpha = (1f - NihonlishThemeState.wallpaperIntensity * 0.55f).coerceIn(0.35f, 0.90f))
        } else {
            base.copy(alpha = (1f - NihonlishThemeState.wallpaperIntensity).coerceIn(0.08f, 0.85f))
        }
    }

val InkDark: Color
    get() {
        val base = InkDarkSolid
        if (!NihonlishThemeState.hasActiveWallpaper) return base
        return if (NihonlishThemeState.glassCards) {
            base.copy(alpha = if (NihonlishThemeState.isDarkMode) 0.86f else 0.91f)
        } else {
            base.copy(alpha = 0.98f)
        }
    }

val InkMedium: Color get() = if (NihonlishThemeState.isDarkMode) DarkInkMedium else LightInkMedium
val InkLight: Color get() = if (NihonlishThemeState.isDarkMode) DarkInkLight else LightInkLight

val CardSurface: Color get() = InkDark
val CardBorder: Color get() = if (NihonlishThemeState.isDarkMode) DarkCardBorder else LightCardBorder

val GoldAccent: Color get() = if (NihonlishThemeState.isDarkMode) DarkGoldAccent else LightGoldAccent
val GoldLight: Color get() = if (NihonlishThemeState.isDarkMode) DarkGoldLight else LightGoldLight

val TextPrimary: Color get() = if (NihonlishThemeState.isDarkMode) DarkTextPrimary else LightTextPrimary
val TextSecondary: Color get() = if (NihonlishThemeState.isDarkMode) DarkTextSecondary else LightTextSecondary
val TextHint: Color get() = if (NihonlishThemeState.isDarkMode) DarkTextHint else LightTextHint

val SuccessGreen: Color get() = if (NihonlishThemeState.isDarkMode) DarkSuccessGreen else LightSuccessGreen
val ErrorRed: Color get() = if (NihonlishThemeState.isDarkMode) DarkErrorRed else LightErrorRed
val WarningOrange: Color get() = if (NihonlishThemeState.isDarkMode) DarkWarningOrange else LightWarningOrange

val GradientStart: Color get() = if (NihonlishThemeState.isDarkMode) DarkGradientStart else LightGradientStart
val GradientMid: Color get() = if (NihonlishThemeState.isDarkMode) DarkGradientMid else LightGradientMid
val GradientEnd: Color get() = if (NihonlishThemeState.isDarkMode) DarkGradientEnd else LightGradientEnd

val HeroGradientStart: Color get() = if (NihonlishThemeState.isDarkMode) DarkHeroGradientStart else LightHeroGradientStart
val HeroGradientMid: Color get() = if (NihonlishThemeState.isDarkMode) DarkHeroGradientMid else LightHeroGradientMid
val SplashGlowCenter: Color get() = if (NihonlishThemeState.isDarkMode) DarkSplashGlowCenter else LightSplashGlowCenter
val SplashGlowMid: Color get() = if (NihonlishThemeState.isDarkMode) DarkSplashGlowMid else LightSplashGlowMid

val GoogleWhite: Color get() = if (NihonlishThemeState.isDarkMode) DarkGoogleWhite else LightGoogleWhite
val GoogleBorder: Color get() = if (NihonlishThemeState.isDarkMode) DarkGoogleBorder else LightGoogleBorder
