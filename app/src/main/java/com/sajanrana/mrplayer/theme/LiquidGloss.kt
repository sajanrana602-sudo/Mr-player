package com.sajanrana.mrplayer.theme

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Shape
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
 * Liquid Gloss theme — built ONLY from the 12 bundled liquid PNGs.
 *
 * Measured alpha content boxes (1024x1024 art, alpha >= 90):
 *   card_liquid_gloss_bg        x[ 51,973] y[300,724]  wide 922x424  (glossy rim)
 *   btn_pill_liquid_gloss       x[104,928] y[384,640]  wide 816x256  (capsule)
 *   popup_menu_liquid_gloss     x[256,768] y[ 78,946]  TALL 512x868  (gel panel)
 *   nav_bottom_dock_liquid      x[ 51,973] y[407,617]  wide 922x210
 *   tab_indicator_liquid_cyan   x[224,799] y[362,662]  wide 575x300
 *   slider_thumb_liquid_gloss   bubble crop x[590,790] y[410,610] (200x200)
 *   frame_album_liquid_gloss    x[146,878] y[146,878]  square 732x732
 *   ic_liquid_droplet_gloss     x[251,821] y[126,904]  570x778
 *
 * The old code-drawn liquid engine (Canvas sine waves + gradient specular band)
 * was removed. Every container is now a real 9-slice so the wet specular rims
 * stay crisp and only the smooth translucent centre stretches.
 */

val LiquidCyan: Color = Color(0xFF14E3EA)
val LiquidBright: Color = Color(0xFF00E5FF)
val LiquidText: Color = Color(0xFFFFFFFF)
val LiquidSubText: Color = Color(0xFFB2EBF2)
val LiquidSubBright: Color = Color(0xFFE0F7FA)

/** True only for the Liquid Gloss experience (engine or liquid theme id). */
fun ResolvedTheme.isLiquidGloss(): Boolean {
    // Frosty, Liquid and Neon are SEPARATE themes — guard all directions.
    if (isFrostyGlass() || spec.id in NEON_THEME_IDS ||
        visualEngine == VisualEngine.LAVA_HOT ||
        engineForDisplay == VisualEngine.LAVA_HOT || spec.id == "lava_hot" ||
        visualEngine == VisualEngine.NEON_GLOW ||
        engineForDisplay == VisualEngine.NEON_GLOW || spec.family == ThemeFamily.NEON ||
        visualEngine == VisualEngine.REAL_LIQUID_GLASS ||
        engineForDisplay == VisualEngine.REAL_LIQUID_GLASS || spec.id == "real_liquid_glass"
    ) return false
    return visualEngine == VisualEngine.LIQUID_GLOSS ||
        engineForDisplay == VisualEngine.LIQUID_GLOSS ||
        spec.id in LIQUID_THEME_IDS ||
        spec.family == ThemeFamily.LIQUID
}

/** Route-aware full-screen fluid background (all four are bundled liquid art). */
fun liquidBackgroundFor(route: String?): Int = when {
    route?.startsWith("folder") == true -> R.drawable.bg_liquid_gloss_ribbon
    route == "settings" -> R.drawable.bg_liquid_gloss_stream
    route == "playback_lab" || route == "diagnostics" || route == "full_diagnosis" ->
        R.drawable.bg_liquid_gloss_depth
    else -> R.drawable.bg_liquid_gloss_waves
}

/** Edge-to-edge fluid backdrop, aspect-safe (CENTER_CROP equivalent). */
@Composable
fun LiquidGlossBackdrop(route: String? = null, modifier: Modifier = Modifier) {
    Image(
        painter = painterResource(liquidBackgroundFor(route)),
        contentDescription = null,
        contentScale = ContentScale.Crop,
        modifier = modifier.fillMaxSize()
    )
}

/** Extra depth layer for modal surfaces — kept faint so the fluid art stays visible. */
@Composable
fun LiquidGlossDepthOverlay(modifier: Modifier = Modifier, alpha: Float = 0.12f) {
    Image(
        painter = painterResource(R.drawable.bg_liquid_gloss_depth),
        contentDescription = null,
        contentScale = ContentScale.Crop,
        alpha = alpha.coerceIn(0f, 1f),
        modifier = modifier.fillMaxSize()
    )
}

// ---------------------------------------------------------------------------
// Measured 9-slice boxes (reuses the shared FrostSlice geometry from FrostyGlass)
// ---------------------------------------------------------------------------

private val LIQ_CARD = FrostSlice(
    51, 300, 973, 724,
    capLeft = 72, capTop = 60, capRight = 72, capBottom = 60,
    dstLeft = 22.dp, dstTop = 22.dp, dstRight = 22.dp, dstBottom = 22.dp
)
private val LIQ_PILL = FrostSlice(
    104, 384, 928, 640,
    capLeft = 130, capTop = 58, capRight = 130, capBottom = 58,
    dstLeft = 18.dp, dstTop = 18.dp, dstRight = 18.dp, dstBottom = 18.dp
)
private val LIQ_MENU = FrostSlice(
    256, 78, 768, 946,
    capLeft = 60, capTop = 60, capRight = 60, capBottom = 60,
    dstLeft = 18.dp, dstTop = 18.dp, dstRight = 18.dp, dstBottom = 18.dp
)
private val LIQ_DOCK = FrostSlice(
    51, 407, 973, 617,
    capLeft = 72, capTop = 55, capRight = 72, capBottom = 55,
    dstLeft = 24.dp, dstTop = 12.dp, dstRight = 24.dp, dstBottom = 12.dp
)
private val LIQ_TAB = FrostSlice(
    224, 362, 799, 662,
    capLeft = 150, capTop = 140, capRight = 150, capBottom = 140,
    dstLeft = 17.dp, dstTop = 17.dp, dstRight = 17.dp, dstBottom = 17.dp
)
/** The round gel bubble only — the rest of this PNG is the track art. */
private val LIQ_THUMB = FrostSlice(620, 430, 760, 590, 0, 0, 0, 0, 0.dp, 0.dp, 0.dp, 0.dp)
private val LIQ_FRAME = FrostSlice(146, 146, 878, 878, 0, 0, 0, 0, 0.dp, 0.dp, 0.dp, 0.dp)
private val LIQ_DROPLET = FrostSlice(251, 126, 821, 904, 0, 0, 0, 0, 0.dp, 0.dp, 0.dp, 0.dp)

/** 9-sliced translucent gel surface. Alpha transparency of the PNG is preserved. */
private fun Modifier.liquidSurface(
    res: Int,
    shape: Shape,
    slice: FrostSlice,
    veil: Float = 0f
): Modifier = composed {
    val image = ImageBitmap.imageResource(res)
    this.clip(shape).drawBehind {
        drawNineSlice(image, slice)
        if (veil > 0.01f) {
            drawRect(Color(0xFF03212C).copy(alpha = veil.coerceAtMost(0.12f)))
        }
    }
}

/** Uniform fit for square/crisp accents (no distortion). */
private fun Modifier.liquidUniform(res: Int, slice: FrostSlice, onTop: Boolean = false): Modifier =
    composed {
        val image = ImageBitmap.imageResource(res)
        if (onTop) {
            // Exact edge mapping: frame rim lands on the thumbnail's real edges.
            this.drawWithContent { drawContent(); drawFillExact(image, slice) }
        } else {
            this.drawBehind { drawUniform(image, slice) }
        }
    }

// ---------------------------------------------------------------------------
// Public helpers
// ---------------------------------------------------------------------------

/** List/folder/song row — glossy rim stays crisp, translucent body stretches. */
fun Modifier.liquidCardSurface(shape: Shape): Modifier =
    liquidSurface(R.drawable.card_liquid_gloss_bg, shape, LIQ_CARD)

/** Chip / pill button — circular endpoints preserved at any width. */
fun Modifier.liquidPillSurface(shape: Shape): Modifier =
    liquidSurface(R.drawable.btn_pill_liquid_gloss, shape, LIQ_PILL)

/** Context menu — tall gel panel, border sliced, never a warped vertical tube. */
fun Modifier.liquidMenuSurface(
    shape: Shape = androidx.compose.foundation.shape.RoundedCornerShape(18.dp)
): Modifier = this
    .width(216.dp)
    .liquidSurface(R.drawable.popup_menu_liquid_gloss, shape, LIQ_MENU, veil = 0.06f)

/** Bottom dock — glossy rounded ends preserved edge-to-edge. */
fun Modifier.liquidNavDock(shape: Shape): Modifier =
    liquidSurface(R.drawable.nav_bottom_dock_liquid, shape, LIQ_DOCK)

/** Active tab capsule — cyan glow, corners stay round. */
fun Modifier.liquidTabIndicator(): Modifier = liquidSurface(
    R.drawable.tab_indicator_liquid_cyan,
    androidx.compose.foundation.shape.RoundedCornerShape(50),
    LIQ_TAB
)

/** Square album frame with a frosted gel centre (artwork visible through it). */
fun Modifier.liquidAlbumFrame(): Modifier =
    liquidUniform(R.drawable.frame_album_liquid_gloss, LIQ_FRAME, onTop = true)

/** Plump glossy gel bubble for sliders / seekbars. */
fun Modifier.liquidSeekThumb(): Modifier =
    liquidUniform(R.drawable.slider_thumb_liquid_gloss, LIQ_THUMB)

/** Menu surface following whichever PNG theme is active (frosty or liquid). */
fun Modifier.themeMenuSurface(): Modifier = composed {
    val t = LocalResolvedTheme.current
    when {
        t.isLiquidGloss() -> liquidMenuSurface()
        t.isFrostyGlass() -> frostyMenuSurface()
        t.isNeonGlow() -> neonMenuSurface()
        t.isLavaHot() -> lavaMenuSurface()
        else -> this
    }
}

/** Container tint behind a liquid menu — translucent teal, never opaque. */
val LiquidMenuContainer: Color = Color(0xFF0A3242).copy(alpha = 0.74f)

/** Small crisp droplet accent (header / folder rows). */
@Composable
fun LiquidDroplet(size: Dp = 18.dp, modifier: Modifier = Modifier) {
    val image = ImageBitmap.imageResource(R.drawable.ic_liquid_droplet_gloss)
    Image(
        bitmap = image,
        contentDescription = null,
        modifier = modifier.size(size)
    )
}

/** Draw the bubble directly inside a Canvas at an exact centre coordinate. */
fun androidx.compose.ui.graphics.drawscope.DrawScope.drawLiquidThumb(
    image: ImageBitmap,
    cx: Float,
    cy: Float,
    diameterPx: Float
) {
    val half = diameterPx / 2f
    drawImage(
        image,
        IntOffset(LIQ_THUMB.srcLeft, LIQ_THUMB.srcTop),
        IntSize(LIQ_THUMB.srcRight - LIQ_THUMB.srcLeft, LIQ_THUMB.srcBottom - LIQ_THUMB.srcTop),
        IntOffset((cx - half).toInt(), (cy - half).toInt()),
        IntSize(diameterPx.toInt(), diameterPx.toInt())
    )
}
