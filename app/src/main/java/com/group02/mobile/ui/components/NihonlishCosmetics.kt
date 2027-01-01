package com.group02.mobile.ui.components

import android.content.Context
import android.graphics.BitmapFactory
import androidx.annotation.DrawableRes
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.ImageShader
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.addOutline
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.group02.mobile.R
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

data class ProfileBannerItem(
    val id: String,
    val titleVi: String,
    val jpLabel: String,
    val priceGold: Int,
    @param:DrawableRes val drawableRes: Int
)

data class AvatarFrameItem(
    val id: String,
    val titleVi: String,
    val jpLabel: String,
    val priceGold: Int,
    val accent: Color,
    @param:DrawableRes val textureRes: Int,
    @param:DrawableRes val ornamentRes: Int,
    val outerRimColor: Color,
    val innerRimColor: Color,
    val circleAnchorCount: Int = 4,
    val boxAnchorCount: Int = 4,
    val rotateToTangent: Boolean = true,
    val ornamentScale: Float = 0.25f
)

data class ProfileTitleItem(
    val id: String,
    val titleVi: String,
    val titleJp: String,
    val priceGold: Int,
    val accent: Color
)

data class OmikujiSlipSkinItem(
    val id: String,
    val titleVi: String,
    val jpLabel: String,
    val subtitleVi: String,
    val priceGold: Int
)

val PROFILE_BANNERS: List<ProfileBannerItem> = listOf(
    ProfileBannerItem("banner_sakura_river", "Đường Hoa Anh Đào", "桜並木", 800, R.drawable.profile_banner_sakura_river),
    ProfileBannerItem("banner_fireworks", "Đêm Lễ Hội Pháo Hoa", "花火大会", 1000, R.drawable.profile_banner_fireworks),
    ProfileBannerItem("banner_red_fuji", "Phú Sĩ Hoàng Hôn", "赤富士", 1000, R.drawable.profile_banner_red_fuji),
    ProfileBannerItem("banner_torii_path", "Nghìn Cổng Torii", "千本鳥居", 1300, R.drawable.profile_banner_torii_path)
)

val AVATAR_FRAMES: List<AvatarFrameItem> = listOf(
    AvatarFrameItem(
        id = "frame_sakura_ring",
        titleVi = "Vòng Hoa Anh Đào",
        jpLabel = "桜環",
        priceGold = 700,
        accent = Color(0xFFE06D94),
        textureRes = R.drawable.frame_tex_sakura,
        ornamentRes = R.drawable.frame_orn_sakura,
        outerRimColor = Color(0xFFB43F6A),
        innerRimColor = Color(0xFFFFE6EF),
        circleAnchorCount = 5,
        boxAnchorCount = 4,
        rotateToTangent = true,
        ornamentScale = 0.27f
    ),
    AvatarFrameItem(
        id = "frame_golden_wave",
        titleVi = "Vòng Sóng Vàng",
        jpLabel = "金波",
        priceGold = 900,
        accent = Color(0xFFD4A024),
        textureRes = R.drawable.frame_tex_kinpaku,
        ornamentRes = R.drawable.frame_orn_kinpaku,
        outerRimColor = Color(0xFF7D5008),
        innerRimColor = Color(0xFFFFF3C4),
        circleAnchorCount = 4,
        boxAnchorCount = 4,
        rotateToTangent = true,
        ornamentScale = 0.24f
    ),
    AvatarFrameItem(
        id = "frame_kitsune_flame",
        titleVi = "Vòng Lửa Hồ Ly",
        jpLabel = "狐火",
        priceGold = 1200,
        accent = Color(0xFFDD4B25),
        textureRes = R.drawable.frame_tex_kitsune,
        ornamentRes = R.drawable.frame_orn_kitsune,
        outerRimColor = Color(0xFF7A1510),
        innerRimColor = Color(0xFFFFE082),
        circleAnchorCount = 3,
        boxAnchorCount = 4,
        rotateToTangent = false,
        ornamentScale = 0.28f
    ),
    AvatarFrameItem(
        id = "frame_kyoto_moon",
        titleVi = "Vòng Trăng Đêm Kyoto",
        jpLabel = "月夜",
        priceGold = 1400,
        accent = Color(0xFF7CA4DB),
        textureRes = R.drawable.frame_tex_kyoto_moon,
        ornamentRes = R.drawable.frame_orn_kyoto_moon,
        outerRimColor = Color(0xFF1A2844),
        innerRimColor = Color(0xFFDCEBFF),
        circleAnchorCount = 4,
        boxAnchorCount = 4,
        rotateToTangent = false,
        ornamentScale = 0.28f
    )
)

val PROFILE_TITLES: List<ProfileTitleItem> = listOf(
    ProfileTitleItem("title_kyoto_traveler", "Du khách Kyoto", "京都の旅人", 500, Color(0xFF5D8AA8)),
    ProfileTitleItem("title_kitsune_seeker", "Linh Hồ Tầm Đạo", "霊狐の道", 700, Color(0xFFD46A4E)),
    ProfileTitleItem("title_kanji_swordsman", "Kiếm khách Kanji", "漢字の剣士", 900, Color(0xFF8B5E83)),
    ProfileTitleItem("title_tea_master", "Bậc thầy Trà đạo", "茶道の達人", 1100, Color(0xFF4A8B6F)),
    ProfileTitleItem("title_eternal_flame", "Ngọn lửa Bất diệt", "不滅の炎", 1300, Color(0xFFD98218))
)

val OMIKUJI_SLIP_SKINS: List<OmikujiSlipSkinItem> = listOf(
    OmikujiSlipSkinItem("slip_sakura_washi", "Giấy Washi Anh Đào", "桜和紙", "Hồng phấn dịu & cánh hoa rơi", 600),
    OmikujiSlipSkinItem("slip_kinpaku_gold", "Giấy Dát Vàng Kinpaku", "金箔和紙", "Kem cổ điển điểm vảy vàng lá", 900),
    OmikujiSlipSkinItem("slip_aizome_indigo", "Giấy Nhuộm Chàm Aizome", "藍染和紙", "Chàm truyền thống & sóng bạc", 900),
    OmikujiSlipSkinItem("slip_shrine_ofuda", "Bùa Đỏ Đền Thần", "神札・朱印", "Viền đôi đỏ son kiểu bùa Shinto", 1200),
    OmikujiSlipSkinItem("slip_moon_firefly", "Giấy Trăng Đêm Đom Đóm", "月夜和紙", "Xanh đêm, trăng khuyết & đom đóm", 1400)
)

fun profileBannerById(id: String): ProfileBannerItem? =
    PROFILE_BANNERS.firstOrNull { it.id == id }

fun avatarFrameById(id: String): AvatarFrameItem? =
    AVATAR_FRAMES.firstOrNull { it.id == id }

fun profileTitleById(id: String): ProfileTitleItem? =
    PROFILE_TITLES.firstOrNull { it.id == id }

fun omikujiSlipSkinById(id: String): OmikujiSlipSkinItem? =
    OMIKUJI_SLIP_SKINS.firstOrNull { it.id == id }

private data class CachedFrameImage(
    val bitmap: ImageBitmap,
    val shaderBrush: ShaderBrush
)

private object AvatarFrameAssetCache {
    private val cache = ConcurrentHashMap<Int, CachedFrameImage>()

    fun getOrLoad(context: Context, @DrawableRes resId: Int): CachedFrameImage? {
        cache[resId]?.let { return it }
        val decoded = BitmapFactory.decodeResource(context.applicationContext.resources, resId)
            ?.asImageBitmap()
            ?: return null
        val entry = CachedFrameImage(
            bitmap = decoded,
            shaderBrush = ShaderBrush(ImageShader(decoded, TileMode.Repeated, TileMode.Repeated))
        )
        cache[resId] = entry
        return entry
    }
}

private data class FrameAnchor(
    val position: Offset,
    val tangentDeg: Float
)

private data class FrameGeometry(
    val inset: Float,
    val strokeW: Float,
    val outline: Outline,
    val anchors: List<FrameAnchor>
)

private fun normalizeAngleDeltaDeg(a: Float, b: Float): Float {
    var diff = (b - a) % 360f
    if (diff > 180f) diff -= 360f
    if (diff < -180f) diff += 360f
    return abs(diff)
}

private fun computeFrameGeometry(
    shape: Shape,
    sizePx: Float,
    layoutDirection: LayoutDirection,
    density: Density,
    spec: AvatarFrameItem
): FrameGeometry {
    val strokeW = (sizePx * 0.088f).coerceIn(2.6f, 8.5f)
    val inset = strokeW / 2f + with(density) { 1.5.dp.toPx() }
    val innerSide = (sizePx - inset * 2f).coerceAtLeast(1f)
    val innerSize = Size(innerSide, innerSide)
    val outline = shape.createOutline(innerSize, layoutDirection, density)

    val path = Path().apply { addOutline(outline) }
    val pm = PathMeasure()
    pm.setPath(path, forceClosed = true)
    val totalLen = pm.length
    if (totalLen <= 0f) {
        return FrameGeometry(inset, strokeW, outline, emptyList())
    }

    fun anchorAt(rawDist: Float): FrameAnchor {
        val d = ((rawDist % totalLen) + totalLen) % totalLen
        val pos = pm.getPosition(d)
        val tan = pm.getTangent(d)
        val angleDeg = (atan2(tan.y, tan.x) * (180.0 / PI)).toFloat()
        return FrameAnchor(pos, angleDeg)
    }

    // Locate the top-most perimeter point (tie-breaking closest to horizontal center)
    val centerX = innerSide / 2f
    val probeSteps = 120
    var topDist = 0f
    var bestY = Float.MAX_VALUE
    var bestDx = Float.MAX_VALUE
    for (i in 0 until probeSteps) {
        val d = (i.toFloat() / probeSteps) * totalLen
        val pos = pm.getPosition(d)
        val dx = abs(pos.x - centerX)
        if (pos.y < bestY - 0.5f || (abs(pos.y - bestY) <= 0.5f && dx < bestDx)) {
            bestY = pos.y
            bestDx = dx
            topDist = d
        }
    }

    val anchors: List<FrameAnchor> = when {
        shape == CircleShape -> {
            val count = spec.circleAnchorCount.coerceAtLeast(1)
            List(count) { i -> anchorAt(topDist + (i.toFloat() / count) * totalLen) }
        }
        outline is Outline.Generic -> {
            // Detect true polygon vertices (Triangle, Hexagon, Star, etc.) via tangent turn angle
            val sampleCount = 180
            val delta = (totalLen * 0.015f).coerceAtLeast(1f)
            val turnAngles = FloatArray(sampleCount)
            for (i in 0 until sampleCount) {
                val d = (i.toFloat() / sampleCount) * totalLen
                val prevTan = pm.getTangent(((d - delta) % totalLen + totalLen) % totalLen)
                val nextTan = pm.getTangent((d + delta) % totalLen)
                val a1 = (atan2(prevTan.y, prevTan.x) * (180.0 / PI)).toFloat()
                val a2 = (atan2(nextTan.y, nextTan.x) * (180.0 / PI)).toFloat()
                turnAngles[i] = normalizeAngleDeltaDeg(a1, a2)
            }
            val minSpacingIdx = (sampleCount / 10).coerceAtLeast(4)
            val candidates = mutableListOf<Pair<Int, Float>>()
            for (i in 0 until sampleCount) {
                val prev = turnAngles[(i - 1 + sampleCount) % sampleCount]
                val curr = turnAngles[i]
                val next = turnAngles[(i + 1) % sampleCount]
                if (curr > 28f && curr >= prev && curr >= next) {
                    candidates.add(i to curr)
                }
            }
            val selectedIndices = mutableListOf<Int>()
            for ((idx, _) in candidates.sortedByDescending { it.second }) {
                val tooClose = selectedIndices.any { other ->
                    val diff = abs(idx - other)
                    minOf(diff, sampleCount - diff) < minSpacingIdx
                }
                if (!tooClose) {
                    selectedIndices.add(idx)
                    if (selectedIndices.size >= 6) break
                }
            }
            if (selectedIndices.size >= 3) {
                selectedIndices
                    .map { idx ->
                        val d = (idx.toFloat() / sampleCount) * totalLen
                        val rel = ((d - topDist) % totalLen + totalLen) % totalLen
                        rel to anchorAt(d)
                    }
                    .sortedBy { it.first }
                    .map { it.second }
            } else {
                val count = spec.boxAnchorCount.coerceAtLeast(1)
                List(count) { i -> anchorAt(topDist + ((0.5f + i) / count) * totalLen) }
            }
        }
        else -> {
            // Flat-top rectangle, rounded square, or cut-corner octagon:
            // topDist sits at top-center, so (0.5 + i)/count lands on all 4 corners / chamfers.
            val count = spec.boxAnchorCount.coerceAtLeast(1)
            List(count) { i -> anchorAt(topDist + ((0.5f + i) / count) * totalLen) }
        }
    }

    return FrameGeometry(
        inset = inset,
        strokeW = strokeW,
        outline = outline,
        anchors = anchors
    )
}

/**
 * Data-driven image-based Japanese decorative frame that automatically conforms
 * and scales to any Compose Shape (circle, rounded square, sharp square, octagon,
 * hexagon, or triangle) using ImageShader + PathMeasure.
 * Adding a new frame only requires dropping 2 small PNGs + adding 1 entry in AVATAR_FRAMES.
 */
@Composable
fun AvatarFrameRing(
    frameId: String,
    size: Dp,
    shape: Shape = nihonStyleAvatarShape(),
    modifier: Modifier = Modifier
) {
    val spec = avatarFrameById(frameId) ?: return
    val context = LocalContext.current
    val density = LocalDensity.current
    val layoutDirection = LocalLayoutDirection.current

    val textureAsset = remember(spec.textureRes, context) {
        AvatarFrameAssetCache.getOrLoad(context, spec.textureRes)
    }
    val ornamentAsset = remember(spec.ornamentRes, context) {
        AvatarFrameAssetCache.getOrLoad(context, spec.ornamentRes)
    }
    val sizePx = with(density) { size.toPx() }
    val geometry = remember(spec.id, shape, sizePx, layoutDirection, density.density) {
        computeFrameGeometry(shape, sizePx, layoutDirection, density, spec)
    }

    Canvas(modifier = modifier.size(size)) {
        val inset = geometry.inset
        val strokeW = geometry.strokeW
        val outline = geometry.outline

        // Layer 1: Crisp outer rim, tiled seamless PNG ImageShader stroke, and delicate inner bevel
        translate(left = inset, top = inset) {
            drawOutline(
                outline = outline,
                color = spec.outerRimColor,
                style = Stroke(width = strokeW + 2.2f, join = StrokeJoin.Round, cap = StrokeCap.Round)
            )
            if (textureAsset != null) {
                drawOutline(
                    outline = outline,
                    brush = textureAsset.shaderBrush,
                    style = Stroke(width = strokeW, join = StrokeJoin.Round, cap = StrokeCap.Round)
                )
            } else {
                drawOutline(
                    outline = outline,
                    color = spec.accent,
                    style = Stroke(width = strokeW, join = StrokeJoin.Round, cap = StrokeCap.Round)
                )
            }
            drawOutline(
                outline = outline,
                color = spec.innerRimColor.copy(alpha = 0.85f),
                style = Stroke(
                    width = (strokeW * 0.16f).coerceIn(0.9f, 1.8f),
                    join = StrokeJoin.Round,
                    cap = StrokeCap.Round
                )
            )

            // Layer 2: Transparent ornament PNG anchored cleanly along PathMeasure vertices/perimeter
            val ornBitmap = ornamentAsset?.bitmap
            if (ornBitmap != null) {
                val ornPx = (sizePx * spec.ornamentScale).roundToInt().coerceIn(10, 44)
                val halfOrn = ornPx / 2
                val dstSize = IntSize(ornPx, ornPx)
                geometry.anchors.forEach { anchor ->
                    withTransform({
                        translate(left = anchor.position.x, top = anchor.position.y)
                        if (spec.rotateToTangent) {
                            rotate(degrees = anchor.tangentDeg, pivot = Offset.Zero)
                        }
                    }) {
                        drawImage(
                            image = ornBitmap,
                            dstOffset = IntOffset(-halfOrn, -halfOrn),
                            dstSize = dstSize
                        )
                    }
                }
            }
        }
    }
}

data class OmikujiSlipVisual(
    val paperBg: Color,
    val paperInk: Color,
    val paperSub: Color,
    val borderColor: Color,
    val sealColorOverride: Color?,
    val knotTopColor: Color,
    val knotBottomColor: Color,
    val isDarkPaper: Boolean
)

fun resolveOmikujiSlipVisual(
    slipStyleId: String,
    isDarkFallback: Boolean
): OmikujiSlipVisual = when (slipStyleId) {
    "slip_sakura_washi" -> OmikujiSlipVisual(
        paperBg = Color(0xFFFFF1F5),
        paperInk = Color(0xFF4A2030),
        paperSub = Color(0xFF8B5468),
        borderColor = Color(0xFFE07A9B),
        sealColorOverride = Color(0xFFC23664),
        knotTopColor = Color(0xFFF6C1D2),
        knotBottomColor = Color(0xFFD87898),
        isDarkPaper = false
    )
    "slip_kinpaku_gold" -> OmikujiSlipVisual(
        paperBg = Color(0xFFFFF7E2),
        paperInk = Color(0xFF3E2B14),
        paperSub = Color(0xFF7B5D32),
        borderColor = Color(0xFFD4A024),
        sealColorOverride = Color(0xFFA66E0E),
        knotTopColor = Color(0xFFFFE082),
        knotBottomColor = Color(0xFFB88318),
        isDarkPaper = false
    )
    "slip_aizome_indigo" -> OmikujiSlipVisual(
        paperBg = Color(0xFF1F3350),
        paperInk = Color(0xFFF2F6FC),
        paperSub = Color(0xFFB5C7DF),
        borderColor = Color(0xFFC8D7EA),
        sealColorOverride = Color(0xFFFFDA7B),
        knotTopColor = Color(0xFF6B8BB8),
        knotBottomColor = Color(0xFF162438),
        isDarkPaper = true
    )
    "slip_shrine_ofuda" -> OmikujiSlipVisual(
        paperBg = Color(0xFFFFF6EB),
        paperInk = Color(0xFF3A1A16),
        paperSub = Color(0xFF80463E),
        borderColor = Color(0xFFB92B27),
        sealColorOverride = Color(0xFFB91C1C),
        knotTopColor = Color(0xFFE57373),
        knotBottomColor = Color(0xFF991B1B),
        isDarkPaper = false
    )
    "slip_moon_firefly" -> OmikujiSlipVisual(
        paperBg = Color(0xFF1E223D),
        paperInk = Color(0xFFF5F1E6),
        paperSub = Color(0xFFB9BDD9),
        borderColor = Color(0xFFFFD875),
        sealColorOverride = Color(0xFFFFDC78),
        knotTopColor = Color(0xFF6E6DA3),
        knotBottomColor = Color(0xFF15182C),
        isDarkPaper = true
    )
    else -> OmikujiSlipVisual(
        paperBg = if (isDarkFallback) Color(0xFF26201D) else Color(0xFFFFFAF0),
        paperInk = if (isDarkFallback) Color(0xFFF6EFE2) else Color(0xFF231D18),
        paperSub = if (isDarkFallback) Color(0xFFCBBFA9) else Color(0xFF66584A),
        borderColor = Color(0xFFC8A670),
        sealColorOverride = null,
        knotTopColor = Color(0xFFEEDCC2),
        knotBottomColor = Color(0xFFDDC5A2),
        isDarkPaper = isDarkFallback
    )
}

/**
 * Subtle decorative motif drawn inside an Omikuji slip or hanging rack card.
 */
@Composable
fun OmikujiSlipPatternOverlay(
    slipStyleId: String,
    modifier: Modifier = Modifier
) {
    if (slipStyleId.isBlank()) return
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        when (slipStyleId) {
            "slip_sakura_washi" -> {
                val petal = Color(0xFFF48FB1).copy(alpha = 0.42f)
                val centers = listOf(
                    Offset(w * 0.16f, h * 0.14f),
                    Offset(w * 0.84f, h * 0.24f),
                    Offset(w * 0.14f, h * 0.82f),
                    Offset(w * 0.82f, h * 0.88f)
                )
                centers.forEach { pt ->
                    drawCircle(petal, radius = (w.coerceAtMost(h) * 0.06f).coerceIn(3f, 8f), center = pt)
                }
            }
            "slip_kinpaku_gold" -> {
                val gold = Color(0xFFD4A024).copy(alpha = 0.36f)
                val flakes = listOf(
                    Offset(w * 0.12f, h * 0.12f),
                    Offset(w * 0.80f, h * 0.16f),
                    Offset(w * 0.20f, h * 0.44f),
                    Offset(w * 0.86f, h * 0.62f),
                    Offset(w * 0.15f, h * 0.84f),
                    Offset(w * 0.72f, h * 0.88f)
                )
                flakes.forEach { pt ->
                    val s = (w.coerceAtMost(h) * 0.05f).coerceIn(3f, 9f)
                    drawRoundRect(gold, topLeft = pt, size = Size(s, s * 0.75f), cornerRadius = CornerRadius(1.5f))
                }
            }
            "slip_aizome_indigo" -> {
                val wave = Color(0xFFB5CCE8).copy(alpha = 0.24f)
                val rad = (w * 0.24f).coerceIn(10f, 34f)
                for (c in 0..4) {
                    drawCircle(
                        color = wave,
                        radius = rad,
                        center = Offset(c * (w / 3f), h * 0.96f),
                        style = Stroke(width = 1.3.dp.toPx())
                    )
                    drawCircle(
                        color = wave,
                        radius = rad * 0.6f,
                        center = Offset(c * (w / 3f), h * 0.96f),
                        style = Stroke(width = 1.dp.toPx())
                    )
                }
            }
            "slip_shrine_ofuda" -> {
                val inset = 3.5.dp.toPx()
                drawRoundRect(
                    color = Color(0xFFB91C1C).copy(alpha = 0.55f),
                    topLeft = Offset(inset, inset),
                    size = Size((w - inset * 2).coerceAtLeast(0f), (h - inset * 2).coerceAtLeast(0f)),
                    cornerRadius = CornerRadius(4.dp.toPx()),
                    style = Stroke(width = 1.1.dp.toPx())
                )
                // Red temple corner accents
                val corner = (w.coerceAtMost(h) * 0.08f).coerceIn(4f, 10f)
                val path = Path().apply {
                    moveTo(inset, inset + corner)
                    lineTo(inset, inset)
                    lineTo(inset + corner, inset)
                }
                drawPath(path, Color(0xFFB91C1C), style = Stroke(width = 2.dp.toPx()))
            }
            "slip_moon_firefly" -> {
                val mx = w * 0.80f
                val my = h * 0.16f
                val mr = (w.coerceAtMost(h) * 0.09f).coerceIn(4f, 14f)
                drawCircle(Color(0xFFFFF3C4).copy(alpha = 0.85f), radius = mr, center = Offset(mx, my))
                drawCircle(Color(0xFF1E223D), radius = mr * 0.78f, center = Offset(mx + mr * 0.36f, my - mr * 0.2f))
                val glow = Color(0xFFFFE082)
                listOf(
                    Offset(w * 0.18f, h * 0.26f),
                    Offset(w * 0.24f, h * 0.78f),
                    Offset(w * 0.82f, h * 0.72f)
                ).forEach { pt ->
                    val fr = (w.coerceAtMost(h) * 0.03f).coerceIn(1.8f, 4f)
                    drawCircle(glow.copy(alpha = 0.32f), radius = fr * 2.2f, center = pt)
                    drawCircle(glow, radius = fr, center = pt)
                }
            }
        }
    }
}
