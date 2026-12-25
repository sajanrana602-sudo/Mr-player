package com.sajanrana.mrplayer.theme

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.sajanrana.mrplayer.R
import com.sajanrana.mrplayer.ui.theme.LocalResolvedTheme

/**
 * Frosted Glass Snowy Winter theme — built ONLY from the 12 bundled PNGs.
 *
 * Measured source geometry (alpha-thresholded content bounds, 1024x1024 art):
 *   card_snow_icicle_bg     x[ 66,959] y[278,742]  wide 893x464  (snow cap on top)
 *   btn_pill_frosted_snow   x[128,896] y[317,690]  wide 768x373  (snow cap on top)
 *   popup_menu_frosted_glass x[319,701] y[ 62,952] TALL 382x890  (frost border all round)
 *   nav_bottom_dock_snow    x[ 37,987] y[360,660]  wide 950x300
 *   tab_indicator_cyan_glow x[ 84,940] y[204,826]  wide 856x622  (snow cap on top)
 *
 * These are NOT square-fill textures. Squashing the full 1024x1024 canvas into a
 * wide/short container is what produced the collapsed ice stripes in cards and
 * the stretched vertical column in menus. Every container drawable is therefore
 * rendered as a real 9-slice: the four corners and the decorated edges keep
 * their measured shape (fixed dp size), while only the plain centre stretches.
 */

/** Cyan accent used across the frosty theme. */
val FrostAccent: Color = Color(0xFF00E5FF)
/** Soft ice white used for text/borders. */
val FrostIce: Color = Color(0xFFE4F6FC)

/** True only for the Frosty Glass experience (theme or engine selected). */
fun ResolvedTheme.isFrostyGlass(): Boolean {
    // Frosty and Liquid are SEPARATE themes — never let one override the other.
    if (visualEngine == VisualEngine.LIQUID_GLOSS ||
        engineForDisplay == VisualEngine.LIQUID_GLOSS ||
        spec.family == ThemeFamily.LIQUID ||
        spec.id in LIQUID_THEME_IDS ||
        visualEngine == VisualEngine.LAVA_HOT ||
        engineForDisplay == VisualEngine.LAVA_HOT || spec.id == "lava_hot" ||
        visualEngine == VisualEngine.NEON_GLOW ||
        engineForDisplay == VisualEngine.NEON_GLOW ||
        spec.family == ThemeFamily.NEON ||
        spec.id in NEON_THEME_IDS ||
        visualEngine == VisualEngine.REAL_LIQUID_GLASS ||
        engineForDisplay == VisualEngine.REAL_LIQUID_GLASS ||
        spec.id == "real_liquid_glass"
    ) return false
    return visualEngine == VisualEngine.FROSTED_GLASS ||
        engineForDisplay == VisualEngine.FROSTED_GLASS ||
        spec.id == "glass_frosty_custom" ||
        spec.id == "studio_frosted_pro"
}

/** Liquid theme ids — shared guard so the two themes stay mutually exclusive. */
internal val LIQUID_THEME_IDS = setOf("watery_glass", "liquid_glass", "studio_liquid_hdr")

/** Route-aware full-screen background (all four are bundled winter art). */
fun frostyBackgroundFor(route: String?): Int = when {
    route?.startsWith("folder") == true -> R.drawable.bg_frost_pine_forest
    route == "settings" -> R.drawable.bg_frost_snow_waves
    else -> R.drawable.bg_frost_snow_mist
}

/** Edge-to-edge winter background (uniform Crop, never distorted). */
@Composable
fun FrostyGlassBackdrop(route: String? = null, modifier: Modifier = Modifier) {
    Image(
        painter = painterResource(frostyBackgroundFor(route)),
        contentDescription = null,
        contentScale = ContentScale.Crop,
        modifier = modifier.fillMaxSize()
    )
}

/** Optional blurred modal layer over the background. */
@Composable
fun FrostyGlassOverlay(modifier: Modifier = Modifier, alpha: Float = 0.5f) {
    Image(
        painter = painterResource(R.drawable.bg_frost_glass_overlay),
        contentDescription = null,
        contentScale = ContentScale.Crop,
        alpha = alpha.coerceIn(0f, 1f),
        modifier = modifier.fillMaxSize()
    )
}

// ---------------------------------------------------------------------------
// Nine-slice engine
// ---------------------------------------------------------------------------

/**
 * Source crop box plus the four corner/edge slices. [cap*] values are measured
 * in source pixels (relative to the crop box); [dst*] values are the fixed dp
 * size the slice is drawn at, so decoration never scales with container size.
 */
data class FrostSlice(
    val srcLeft: Int,
    val srcTop: Int,
    val srcRight: Int,
    val srcBottom: Int,
    val capLeft: Int,
    val capTop: Int,
    val capRight: Int,
    val capBottom: Int,
    val dstLeft: Dp,
    val dstTop: Dp,
    val dstRight: Dp,
    val dstBottom: Dp
)

/** Draws one bitmap as a true 9-slice (corners fixed, edges single-axis, centre stretched). */
internal fun DrawScope.drawNineSlice(image: ImageBitmap, s: FrostSlice) {
    val L = s.srcLeft
    val T = s.srcTop
    val R = s.srcRight
    val B = s.srcBottom
    val cl = s.capLeft.coerceIn(0, (R - L) / 2)
    val ct = s.capTop.coerceIn(0, (B - T) / 2)
    val cr = s.capRight.coerceIn(0, (R - L) / 2)
    val cb = s.capBottom.coerceIn(0, (B - T) / 2)

    val W = size.width.toInt()
    val H = size.height.toInt()
    // Integer boundaries computed once so the nine cells tile exactly — no
    // 1px seams between the stretched centre and the fixed corners/edges.
    val xL = s.dstLeft.toPx().coerceAtMost(size.width / 2f).toInt()
    val xR = (size.width - s.dstRight.toPx().coerceAtMost(size.width / 2f)).toInt()
    val yT = s.dstTop.toPx().coerceAtMost(size.height / 2f).toInt()
    val yB = (size.height - s.dstBottom.toPx().coerceAtMost(size.height / 2f)).toInt()

    fun cell(sx1: Int, sy1: Int, sx2: Int, sy2: Int, dx1: Int, dy1: Int, dx2: Int, dy2: Int) {
        val sw = sx2 - sx1
        val sh = sy2 - sy1
        val dw = dx2 - dx1
        val dh = dy2 - dy1
        if (sw <= 0 || sh <= 0 || dw <= 0 || dh <= 0) return
        drawImage(
            image,
            IntOffset(sx1, sy1), IntSize(sw, sh),
            IntOffset(dx1, dy1), IntSize(dw, dh)
        )
    }

    // top row
    cell(L, T, L + cl, T + ct, 0, 0, xL, yT)
    cell(L + cl, T, R - cr, T + ct, xL, 0, xR, yT)
    cell(R - cr, T, R, T + ct, xR, 0, W, yT)
    // middle row
    cell(L, T + ct, L + cl, B - cb, 0, yT, xL, yB)
    cell(L + cl, T + ct, R - cr, B - cb, xL, yT, xR, yB)
    cell(R - cr, T + ct, R, B - cb, xR, yT, W, yB)
    // bottom row
    cell(L, B - cb, L + cl, B, 0, yB, xL, H)
    cell(L + cl, B - cb, R - cr, B, xL, yB, xR, H)
    cell(R - cr, B - cb, R, B, xR, yB, W, H)
}

/**
 * Maps the measured content box EXACTLY onto the current bounds — no Crop
 * overshoot. Used for frame overlays so the glass rim lands on the thumbnail's
 * real edges instead of being clipped short (the old mismatch bug).
 */
internal fun DrawScope.drawFillExact(image: ImageBitmap, crop: FrostSlice) {
    val sw = crop.srcRight - crop.srcLeft
    val sh = crop.srcBottom - crop.srcTop
    if (sw <= 0 || sh <= 0 || size.width <= 0f || size.height <= 0f) return
    drawImage(
        image,
        IntOffset(crop.srcLeft, crop.srcTop), IntSize(sw, sh),
        IntOffset.Zero, IntSize(size.width.toInt(), size.height.toInt())
    )
}

/** Draws a square/known-ratio bitmap uniformly into the current bounds. */
internal fun DrawScope.drawUniform(image: ImageBitmap, crop: FrostSlice) {
    val sw = crop.srcRight - crop.srcLeft
    val sh = crop.srcBottom - crop.srcTop
    if (sw <= 0 || sh <= 0) return
    val s = maxOf(size.width / sw, size.height / sh)
    val dw = sw * s
    val dh = sh * s
    drawImage(
        image,
        IntOffset(crop.srcLeft, crop.srcTop), IntSize(sw, sh),
        IntOffset(((size.width - dw) / 2f).toInt(), ((size.height - dh) / 2f).toInt()),
        IntSize(dw.toInt(), dh.toInt())
    )
}

/** Measured slices — one per bundled decoration PNG. */
internal val SLICE_CARD = FrostSlice(
    66, 278, 959, 742,
    capLeft = 72, capTop = 170, capRight = 72, capBottom = 24,
    dstLeft = 18.dp, dstTop = 22.dp, dstRight = 18.dp, dstBottom = 10.dp
)
internal val SLICE_PILL = FrostSlice(
    128, 317, 896, 690,
    capLeft = 110, capTop = 70, capRight = 110, capBottom = 44,
    dstLeft = 18.dp, dstTop = 10.dp, dstRight = 18.dp, dstBottom = 8.dp
)
internal val SLICE_MENU = FrostSlice(
    319, 62, 701, 952,
    capLeft = 56, capTop = 56, capRight = 56, capBottom = 56,
    dstLeft = 20.dp, dstTop = 20.dp, dstRight = 20.dp, dstBottom = 20.dp
)
internal val SLICE_DOCK = FrostSlice(
    37, 360, 987, 660,
    capLeft = 90, capTop = 70, capRight = 90, capBottom = 50,
    dstLeft = 26.dp, dstTop = 12.dp, dstRight = 26.dp, dstBottom = 10.dp
)
internal val SLICE_TAB = FrostSlice(
    84, 204, 940, 826,
    capLeft = 170, capTop = 150, capRight = 170, capBottom = 150,
    dstLeft = 17.dp, dstTop = 17.dp, dstRight = 17.dp, dstBottom = 17.dp
)
/** Crop of the vertical ice capsule inside slider_thumb_frosted_ice.png. */
internal val SLICE_THUMB = FrostSlice(394, 300, 629, 720, 0, 0, 0, 0, 0.dp, 0.dp, 0.dp, 0.dp)
internal val SLICE_FRAME = FrostSlice(120, 110, 904, 890, 0, 0, 0, 0, 0.dp, 0.dp, 0.dp, 0.dp)
internal val SLICE_SNOWFLAKE = FrostSlice(110, 50, 914, 974, 0, 0, 0, 0, 0.dp, 0.dp, 0.dp, 0.dp)

/** 9-sliced frosted PNG behind content. Decoration keeps its shape at any size. */
fun Modifier.frostSurface(
    drawableRes: Int,
    shape: Shape,
    slice: FrostSlice,
    veil: Float = 0f
): Modifier = composed {
    val theme = LocalResolvedTheme.current
    val glass = theme.glassDensity.coerceIn(0f, 1f)
    val blur = theme.blurStrength.coerceIn(0f, 1f)
    val veilAlpha = (veil * (0.75f + 0.25f * glass) * (0.9f + 0.1f * blur)).coerceIn(0f, 0.45f)
    val image = ImageBitmap.imageResource(drawableRes)
    this.clip(shape).drawBehind {
        drawNineSlice(image, slice)
        if (veilAlpha > 0.01f) {
            drawRect(
                androidx.compose.ui.graphics.Brush.verticalGradient(
                    listOf(
                        Color(0xFF123047).copy(alpha = veilAlpha),
                        Color(0xFF0C2133).copy(alpha = veilAlpha * 0.85f)
                    )
                )
            )
        }
    }
}

/** PNG drawn ON TOP of content (album frame) — square, uniform fit. */
fun Modifier.frostOverlay(drawableRes: Int, slice: FrostSlice): Modifier = composed {
    val image = ImageBitmap.imageResource(drawableRes)
    this.drawWithContent {
        drawContent()
        drawFillExact(image, slice)
    }
}

// ---------------------------------------------------------------------------
// Public surface helpers (used across screens)
// ---------------------------------------------------------------------------

/** List / folder card with an intact snow cap + icicles that never get squashed. */
fun Modifier.frostyCardSurface(shape: Shape, veil: Float = 0.12f): Modifier =
    frostSurface(R.drawable.card_snow_icicle_bg, shape, SLICE_CARD, veil)

/** Pill chip / action button — rounded ends stay round at any width. */
fun Modifier.frostyPillSurface(shape: Shape): Modifier =
    frostSurface(R.drawable.btn_pill_frosted_snow, shape, SLICE_PILL)

/** Context menu: tall frost panel, 9-sliced so no vertical ice column is formed. */
fun Modifier.frostyMenuSurface(
    shape: Shape = androidx.compose.foundation.shape.RoundedCornerShape(16.dp)
): Modifier = this
    .width(264.dp)
    .frostSurface(R.drawable.popup_menu_frosted_glass, shape, SLICE_MENU, veil = 0.10f)

/** Bottom navigation dock — wide bar with intact rounded snow corners. */
fun Modifier.frostyNavDock(shape: Shape): Modifier =
    frostSurface(R.drawable.nav_bottom_dock_snow, shape, SLICE_DOCK)

/** Selected-tab cyan ice capsule — corners stay circular. */
fun Modifier.frostyTabIndicator(): Modifier = frostSurface(
    R.drawable.tab_indicator_cyan_glow,
    androidx.compose.foundation.shape.RoundedCornerShape(50),
    SLICE_TAB
)

/** Square album-art frame with snow + icicle top. */
fun Modifier.frostyAlbumFrame(): Modifier = frostOverlay(R.drawable.frame_album_snow_icicle, SLICE_FRAME)

/** Frosted ice capsule used as the seek-bar thumb (cropped from the bundled slider art). */
fun Modifier.frostySeekThumb(): Modifier = composed {
    val image = ImageBitmap.imageResource(R.drawable.slider_thumb_frosted_ice)
    this.drawBehind { drawUniform(image, SLICE_THUMB) }
}

/** Decorative floating snowflake. */
@Composable
fun FrostySnowflake(size: Dp = 16.dp, alpha: Float = 0.55f, modifier: Modifier = Modifier) {
    Image(
        painter = painterResource(R.drawable.ic_snowflake_crystal),
        contentDescription = null,
        alpha = alpha.coerceIn(0f, 1f),
        modifier = modifier.size(size)
    )
}

/** Top clearance so row text sits below the icicle cap instead of on top of it. */
fun Modifier.frostyTopClearance(): Modifier = this.padding(top = 16.dp)
