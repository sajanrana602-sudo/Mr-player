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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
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
 * Neon Glow theme — built ONLY from the 12 bundled neon PNGs.
 *
 * Measured alpha content boxes (alpha >= 90):
 *   card_neon_glow_bg        1024²  x[ 50,973] y[314,712]  923x398  wide 2.32
 *   btn_pill_neon_glow       1024²  x[ 83,942] y[353,674]  859x321  wide 2.68
 *   popup_menu_neon_glow     864x1152 x[172,692] y[115,1037] 520x922 TALL 0.56
 *   nav_bottom_dock_neon     1344x756 x[  0,1344] y[309,681] 1344x371 wide 3.62
 *   tab_indicator_neon_cyan  1024²  x[190,834] y[364,661]  644x297  wide 2.17
 *   slider_thumb_neon_glow   1024²  x[301,724] y[301,725]  423x424  square
 *   frame_album_neon_glow    1024²  x[128,896] y[130,898]  768x768  square
 *   ic_neon_spark_glow       1024²  x[116,908] y[102,922]  792x820  square-ish
 *   4x bg_neon_glow_*        756x1344 full-bleed 0.56
 *
 * The procedural Canvas neon layer and the code-drawn gradient/softGlow
 * element style were removed. Accent switching is preserved via a low-alpha
 * tint pass over the drawable, never by recolouring the source rim.
 */

val NeonCyan: Color = Color(0xFF00F0FF)
val NeonMagenta: Color = Color(0xFFFF1E9E)
val NeonWhite: Color = Color(0xFFFFFFFF)
val NeonMuted: Color = Color(0xFFB9E9F2)

/** Preset accent choices kept in sync with SettingsScreen's AccentPalette. */
enum class NeonAccentChoice(val label: String, val color: Color) {
    CYAN("Cyan", Color(0xFF00E5FF)),
    BLUE("Blue", Color(0xFF448AFF)),
    PINK("Pink", Color(0xFFFF2D78)),
    GREEN("Green", Color(0xFF39FF14)),
    YELLOW("Yellow", Color(0xFFFFC400)),
    VIOLET("Violet", Color(0xFFB388FF))
}

private fun Color.distanceTo(other: Color): Float =
    kotlin.math.abs(red - other.red) + kotlin.math.abs(green - other.green) +
        kotlin.math.abs(blue - other.blue)

/** Current accent snapped to one of the five neon presets (no asset recolouring). */
@Composable
fun neonAccentColor(): Color {
    val accent = LocalResolvedTheme.current.accent
    return NeonAccentChoice.entries.minByOrNull { it.color.distanceTo(accent) }?.color
        ?: NeonCyan
}

/** True only for Neon Glow — mutually exclusive with Frosty and Liquid. */
fun ResolvedTheme.isNeonGlow(): Boolean {
    if (isFrostyGlass() || isLiquidGloss() || visualEngine == VisualEngine.LAVA_HOT ||
        engineForDisplay == VisualEngine.LAVA_HOT || spec.id == "lava_hot" ||
        visualEngine == VisualEngine.REAL_LIQUID_GLASS ||
        engineForDisplay == VisualEngine.REAL_LIQUID_GLASS || spec.id == "real_liquid_glass") return false
    return visualEngine == VisualEngine.NEON_GLOW ||
        engineForDisplay == VisualEngine.NEON_GLOW ||
        spec.id in NEON_THEME_IDS ||
        spec.family == ThemeFamily.NEON
}

/** Neon theme ids — shared by all three exclusivity guards. */
internal val NEON_THEME_IDS = setOf(
    "neon_glow_custom", "midnight_neon", "cyber_neon", "pure_neon",
    "studio_neon_calibrated"
)

/** Route-aware full-screen synthwave backdrop. */
fun neonBackgroundFor(route: String?): Int = when {
    route?.startsWith("folder") == true -> R.drawable.bg_neon_glow_ribbon
    route == "settings" -> R.drawable.bg_neon_glow_grid
    route == "playback_lab" || route == "diagnostics" || route == "full_diagnosis" ->
        R.drawable.bg_neon_glow_depth
    else -> R.drawable.bg_neon_glow_waves
}

/** Edge-to-edge backdrop, aspect-safe CENTER_CROP equivalent. */
@Composable
fun NeonGlowBackdrop(route: String? = null, modifier: Modifier = Modifier) {
    Image(
        painter = painterResource(neonBackgroundFor(route)),
        contentDescription = null,
        contentScale = ContentScale.Crop,
        modifier = modifier.fillMaxSize()
    )
}

/** Faint depth wash for modal surfaces — base neon art stays visible. */
@Composable
fun NeonGlowDepthOverlay(modifier: Modifier = Modifier, alpha: Float = 0.10f) {
    Image(
        painter = painterResource(R.drawable.bg_neon_glow_depth),
        contentDescription = null,
        contentScale = ContentScale.Crop,
        alpha = alpha.coerceIn(0f, 1f),
        modifier = modifier.fillMaxSize()
    )
}

// ---------------------------------------------------------------------------
// Measured 9-slice boxes (shared FrostSlice geometry from FrostyGlass.kt)
// ---------------------------------------------------------------------------

private val NEO_CARD = FrostSlice(
    50, 314, 973, 712,
    capLeft = 72, capTop = 58, capRight = 72, capBottom = 58,
    dstLeft = 22.dp, dstTop = 22.dp, dstRight = 22.dp, dstBottom = 22.dp
)
private val NEO_PILL = FrostSlice(
    83, 353, 942, 674,
    capLeft = 130, capTop = 58, capRight = 130, capBottom = 58,
    dstLeft = 18.dp, dstTop = 18.dp, dstRight = 18.dp, dstBottom = 18.dp
)
private val NEO_MENU = FrostSlice(
    172, 115, 692, 1037,
    capLeft = 60, capTop = 58, capRight = 60, capBottom = 58,
    dstLeft = 18.dp, dstTop = 18.dp, dstRight = 18.dp, dstBottom = 18.dp
)
private val NEO_DOCK = FrostSlice(
    0, 309, 1344, 681,
    capLeft = 120, capTop = 78, capRight = 120, capBottom = 78,
    dstLeft = 26.dp, dstTop = 12.dp, dstRight = 26.dp, dstBottom = 12.dp
)
private val NEO_TAB = FrostSlice(
    190, 364, 834, 661,
    capLeft = 150, capTop = 138, capRight = 150, capBottom = 138,
    dstLeft = 17.dp, dstTop = 17.dp, dstRight = 17.dp, dstBottom = 17.dp
)
/** The whole square thumb is the glowing orb; no surrounding track art. */
private val NEO_THUMB = FrostSlice(301, 301, 724, 725, 0, 0, 0, 0, 0.dp, 0.dp, 0.dp, 0.dp)
private val NEO_FRAME = FrostSlice(128, 130, 896, 898, 0, 0, 0, 0, 0.dp, 0.dp, 0.dp, 0.dp)
private val NEO_SPARK = FrostSlice(116, 102, 908, 922, 0, 0, 0, 0, 0.dp, 0.dp, 0.dp, 0.dp)

/**
 * 9-sliced neon surface. [tintStrength] adds a controlled accent wash over the
 * glass body only — the cyan/magenta rim of the PNG is never recoloured.
 */
private fun Modifier.neonSurface(
    res: Int,
    shape: Shape,
    slice: FrostSlice,
    tintStrength: Float = 0f
): Modifier = composed {
    val image = ImageBitmap.imageResource(res)
    val accent = neonAccentColor()
    this.clip(shape).drawBehind {
        drawNineSlice(image, slice)
        if (tintStrength > 0.01f) {
            drawRect(accent.copy(alpha = tintStrength.coerceAtMost(0.12f)))
        }
    }
}

private fun Modifier.neonUniform(res: Int, slice: FrostSlice, onTop: Boolean = false): Modifier =
    composed {
        val image = ImageBitmap.imageResource(res)
        if (onTop) this.drawWithContent { drawContent(); drawFillExact(image, slice) }
        else this.drawBehind { drawUniform(image, slice) }
    }

// ---------------------------------------------------------------------------
// Public surface helpers
// ---------------------------------------------------------------------------

/** List / folder / song row — crisp glowing rim, dark transparent body. */
fun Modifier.neonCardSurface(shape: Shape): Modifier =
    neonSurface(R.drawable.card_neon_glow_bg, shape, NEO_CARD, tintStrength = 0.06f)

/** Chip / pill button — capsule endpoints preserved, no stretched glow. */
fun Modifier.neonPillSurface(shape: Shape): Modifier =
    neonSurface(R.drawable.btn_pill_neon_glow, shape, NEO_PILL)

/** Context menu — tall panel, rim highlighted, no vertical tube. */
fun Modifier.neonMenuSurface(
    shape: Shape = androidx.compose.foundation.shape.RoundedCornerShape(18.dp)
): Modifier = this
    .width(216.dp)
    .neonSurface(R.drawable.popup_menu_neon_glow, shape, NEO_MENU, tintStrength = 0.05f)

/** Bottom dock — wide circuitry bar, corners and end caps preserved. */
fun Modifier.neonNavDock(shape: Shape): Modifier =
    neonSurface(R.drawable.nav_bottom_dock_neon, shape, NEO_DOCK)

/** Active tab capsule — cyan glow, corners stay round. */
fun Modifier.neonTabIndicator(): Modifier = neonSurface(
    R.drawable.tab_indicator_neon_cyan,
    androidx.compose.foundation.shape.RoundedCornerShape(50),
    NEO_TAB
)

/** Square album frame — content box mapped exactly onto thumbnail bounds. */
fun Modifier.neonAlbumFrame(): Modifier =
    neonUniform(R.drawable.frame_album_neon_glow, NEO_FRAME, onTop = true)

/** Glowing orb seek thumb. */
fun Modifier.neonSeekThumb(): Modifier =
    neonUniform(R.drawable.slider_thumb_neon_glow, NEO_THUMB)

/** Small crisp spark accent for headers / folder rows. */
@Composable
fun NeonSpark(size: Dp = 18.dp, modifier: Modifier = Modifier) {
    Image(
        painter = painterResource(R.drawable.ic_neon_spark_glow),
        contentDescription = null,
        modifier = modifier.size(size)
    )
}

/** Draw the orb directly inside a Canvas at an exact centre. */
fun androidx.compose.ui.graphics.drawscope.DrawScope.drawNeonThumb(
    image: ImageBitmap,
    cx: Float,
    cy: Float,
    diameterPx: Float
) {
    val half = diameterPx / 2f
    drawImage(
        image,
        IntOffset(NEO_THUMB.srcLeft, NEO_THUMB.srcTop),
        IntSize(NEO_THUMB.srcRight - NEO_THUMB.srcLeft, NEO_THUMB.srcBottom - NEO_THUMB.srcTop),
        IntOffset((cx - half).toInt(), (cy - half).toInt()),
        IntSize(diameterPx.toInt(), diameterPx.toInt())
    )
}

/** Container tint behind a neon menu — deep obsidian, never opaque black. */
val NeonMenuContainer: Color = Color(0xFF0A0A18).copy(alpha = 0.80f)
