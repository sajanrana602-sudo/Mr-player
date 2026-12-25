package com.sajanrana.mrplayer.theme

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.withTransform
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
 * Lava Hot theme — isolated, drawable-backed, uses ONLY the 32 lava_ember_* PNGs.
 *
 * IMPORTANT: unlike the frost/liquid/neon packs, every lava PNG is FULLY OPAQUE
 * with a baked-in dark background and a uniform 96px black pad at right/bottom.
 * The artwork content boxes below were measured by luminance (not alpha). All
 * bindings crop to those boxes before any 9-slice / exact-fill, so no black pad
 * or double border can reach the UI.
 */

val LavaOrange: Color = Color(0xFFFF7A00)
val LavaRed: Color = Color(0xFFFF3D00)
val LavaText: Color = Color(0xFFFFF1E0)
val LavaMuted: Color = Color(0xFFE8C4A8)

/** Lava Hot — mutually exclusive with Frosty, Liquid and Neon. */
fun ResolvedTheme.isLavaHot(): Boolean {
    if (isFrostyGlass() || isLiquidGloss() || isNeonGlow() ||
        visualEngine == VisualEngine.REAL_LIQUID_GLASS ||
        engineForDisplay == VisualEngine.REAL_LIQUID_GLASS || spec.id == "real_liquid_glass") return false
    return visualEngine == VisualEngine.LAVA_HOT ||
        engineForDisplay == VisualEngine.LAVA_HOT || spec.id == "lava_hot"
}

/** Single full-bleed volcanic backdrop, used on every route. */
@Composable
fun LavaHotBackdrop(modifier: Modifier = Modifier) {
    Image(
        painter = painterResource(R.drawable.lava_ember_bg_screen),
        contentDescription = null,
        contentScale = ContentScale.Crop,
        modifier = modifier.fillMaxSize()
    )
}

// ---------------------------------------------------------------------------
// Measured content boxes (luminance >= 18; black 96px pad excluded)
// ---------------------------------------------------------------------------

private val L_CARD = FrostSlice(174, 197, 799, 1024, 120, 90, 120, 90,
    20.dp, 20.dp, 20.dp, 20.dp)
private val L_CARD_FRAME = FrostSlice(135, 116, 768, 1056, 110, 90, 110, 90,
    18.dp, 18.dp, 18.dp, 18.dp)
private val L_CORNER = FrostSlice(138, 101, 928, 928, 0, 0, 0, 0, 0.dp, 0.dp, 0.dp, 0.dp)
private val L_PILL_ON = FrostSlice(255, 158, 1164, 550, 160, 100, 160, 100,
    18.dp, 18.dp, 18.dp, 18.dp)
private val L_PILL_OFF = FrostSlice(255, 204, 1164, 550, 160, 100, 160, 100,
    18.dp, 18.dp, 18.dp, 18.dp)
private val L_BAR = FrostSlice(163, 65, 1876, 376, 130, 70, 130, 70,
    24.dp, 12.dp, 24.dp, 12.dp)
private val L_DIVIDER = FrostSlice(114, 265, 1632, 480, 120, 60, 120, 60,
    16.dp, 4.dp, 16.dp, 4.dp)
private val L_SW_ON = FrostSlice(365, 161, 1041, 469, 130, 100, 130, 100,
    16.dp, 16.dp, 16.dp, 16.dp)
private val L_SW_OFF = FrostSlice(363, 189, 1014, 488, 130, 100, 130, 100,
    16.dp, 16.dp, 16.dp, 16.dp)
private val L_TRACK_ON = FrostSlice(116, 188, 1610, 343, 130, 0, 130, 0,
    16.dp, 0.dp, 16.dp, 0.dp)
private val L_TRACK_OFF = FrostSlice(94, 242, 1617, 322, 130, 0, 130, 0,
    16.dp, 0.dp, 16.dp, 0.dp)
private val L_THUMB = FrostSlice(263, 252, 928, 928, 0, 0, 0, 0, 0.dp, 0.dp, 0.dp, 0.dp)
private val L_BADGE = FrostSlice(352, 238, 1312, 608, 0, 0, 0, 0, 0.dp, 0.dp, 0.dp, 0.dp)
private val L_CHECK_ON = FrostSlice(300, 301, 928, 928, 0, 0, 0, 0, 0.dp, 0.dp, 0.dp, 0.dp)
private val L_CHECK_OFF = FrostSlice(317, 317, 928, 928, 0, 0, 0, 0, 0.dp, 0.dp, 0.dp, 0.dp)
private val L_RADIO_ON = FrostSlice(248, 250, 928, 928, 0, 0, 0, 0, 0.dp, 0.dp, 0.dp, 0.dp)
private val L_RADIO_OFF = FrostSlice(205, 205, 928, 928, 0, 0, 0, 0, 0.dp, 0.dp, 0.dp, 0.dp)
private val L_IC_FOLDER = FrostSlice(133, 164, 928, 928, 0, 0, 0, 0, 0.dp, 0.dp, 0.dp, 0.dp)
private val L_IC_MUSIC = FrostSlice(228, 70, 928, 928, 0, 0, 0, 0, 0.dp, 0.dp, 0.dp, 0.dp)
private val L_IC_SETTINGS = FrostSlice(0, 138, 928, 928, 0, 0, 0, 0, 0.dp, 0.dp, 0.dp, 0.dp)

/** Content boxes for the action icons (all 1024² with 96px right/bottom pad). */
private val L_ICONS: Map<Int, FrostSlice> = mapOf(
    R.drawable.lava_ember_ic_add to FrostSlice(176, 143, 928, 928, 0, 0, 0, 0, 0.dp, 0.dp, 0.dp, 0.dp),
    R.drawable.lava_ember_ic_back to FrostSlice(256, 232, 928, 928, 0, 0, 0, 0, 0.dp, 0.dp, 0.dp, 0.dp),
    R.drawable.lava_ember_ic_close to FrostSlice(230, 176, 928, 928, 0, 0, 0, 0, 0.dp, 0.dp, 0.dp, 0.dp),
    R.drawable.lava_ember_ic_more to FrostSlice(415, 216, 928, 928, 0, 0, 0, 0, 0.dp, 0.dp, 0.dp, 0.dp),
    R.drawable.lava_ember_ic_next to FrostSlice(208, 204, 928, 928, 0, 0, 0, 0, 0.dp, 0.dp, 0.dp, 0.dp),
    R.drawable.lava_ember_ic_pause to FrostSlice(292, 165, 928, 928, 0, 0, 0, 0, 0.dp, 0.dp, 0.dp, 0.dp),
    R.drawable.lava_ember_ic_play to FrostSlice(247, 174, 928, 928, 0, 0, 0, 0, 0.dp, 0.dp, 0.dp, 0.dp),
    R.drawable.lava_ember_ic_search to FrostSlice(212, 173, 928, 928, 0, 0, 0, 0, 0.dp, 0.dp, 0.dp, 0.dp),
    R.drawable.lava_ember_ic_folder_alt to FrostSlice(181, 172, 928, 928, 0, 0, 0, 0, 0.dp, 0.dp, 0.dp, 0.dp),
    R.drawable.lava_ember_ic_music_alt to FrostSlice(260, 129, 928, 928, 0, 0, 0, 0, 0.dp, 0.dp, 0.dp, 0.dp),
    R.drawable.lava_ember_ic_settings_alt to FrostSlice(204, 202, 928, 928, 0, 0, 0, 0, 0.dp, 0.dp, 0.dp, 0.dp)
)

// ---------------------------------------------------------------------------
// Surface helpers — reuse shared FrostSlice + 9-slice engine from FrostyGlass
// ---------------------------------------------------------------------------

private fun Modifier.lavaSurface(
    res: Int,
    shape: Shape,
    slice: FrostSlice,
    accentTint: Float = 0f
): Modifier = composed {
    val image = ImageBitmap.imageResource(res)
    val accent = LocalResolvedTheme.current.accent
    this.clip(shape).drawBehind {
        drawNineSlice(image, slice)
        if (accentTint > 0.01f) drawRect(accent.copy(alpha = accentTint.coerceAtMost(0.10f)))
    }
}

private fun Modifier.lavaExact(res: Int, slice: FrostSlice, onTop: Boolean = false): Modifier =
    composed {
        val image = ImageBitmap.imageResource(res)
        if (onTop) this.drawWithContent { drawContent(); drawFillExact(image, slice) }
        else this.drawBehind { drawFillExact(image, slice) }
    }

/**
 * Folder / song / list card. card_bg is a TALL portrait panel (625x827) and
 * stretched into wide rows — that produced the ugly horizontal crack bands.
 * bar_lava is a WIDE 1805x385 strip, the correct geometry for full-width rows
 * (same ratio choice Frosty makes with its wide card asset).
 */
fun Modifier.lavaCardSurface(shape: Shape): Modifier =
    lavaSurface(R.drawable.lava_ember_bar_lava, shape, L_BAR)

/** Menu panel: dark cracked vertical basalt with magma border. */
fun Modifier.lavaMenuSurface(
    shape: Shape = androidx.compose.foundation.shape.RoundedCornerShape(18.dp)
): Modifier = this
    .width(216.dp)
    .lavaSurface(R.drawable.lava_ember_card_frame, shape, L_CARD_FRAME)

/** Bottom dock / mini-player: wide lava bar, end circuitry preserved. */
fun Modifier.lavaNavDock(shape: Shape): Modifier =
    lavaSurface(R.drawable.lava_ember_bar_lava, shape, L_BAR)

/** Active/inactive pill chip. */
fun Modifier.lavaPillSurface(shape: Shape, active: Boolean): Modifier =
    lavaSurface(
        if (active) R.drawable.lava_ember_pill_active else R.drawable.lava_ember_pill_inactive,
        shape, if (active) L_PILL_ON else L_PILL_OFF,
        accentTint = if (active) 0.06f else 0f
    )

/** Divider with lava glow. */
fun Modifier.lavaDivider(): Modifier =
    lavaSurface(R.drawable.lava_ember_divider, androidx.compose.foundation.shape.RoundedCornerShape(4.dp), L_DIVIDER)

/**
 * Square album / thumbnail frame. The lava pack has no transparent frame:
 * corner_frame is only an "L" and card_frame has an opaque basalt centre.
 * Therefore we draw ONLY the eight border cells of card_frame's rim, leaving
 * the artwork in the centre completely untouched (same result as Frosty's
 * transparent frame overlay).
 */
internal fun androidx.compose.ui.graphics.drawscope.DrawScope.drawLavaFrame(
    image: ImageBitmap,
    slice: FrostSlice,
    capDp: Dp = 9.dp
) {
    val L = slice.srcLeft; val T = slice.srcTop
    val R = slice.srcRight; val B = slice.srcBottom
    val c = 95 // measured rim thickness in source px
    val d = capDp.toPx().toInt()
    val W = size.width.toInt(); val H = size.height.toInt()
    val xL = d.coerceAtMost(W / 2); val xR = (W - d).coerceAtLeast(xL)
    val yT = d.coerceAtMost(H / 2); val yB = (H - d).coerceAtLeast(yT)
    fun cell(sx1: Int, sy1: Int, sx2: Int, sy2: Int, dx1: Int, dy1: Int, dx2: Int, dy2: Int) {
        val sw = sx2 - sx1; val sh = sy2 - sy1; val dw = dx2 - dx1; val dh = dy2 - dy1
        if (sw <= 0 || sh <= 0 || dw <= 0 || dh <= 0) return
        drawImage(image, IntOffset(sx1, sy1), IntSize(sw, sh),
            IntOffset(dx1, dy1), IntSize(dw, dh))
    }
    // top, bottom, left, right rim only — centre intentionally skipped
    cell(L, T, R, T + c, 0, 0, W, yT)
    cell(L, B - c, R, B, 0, yB, W, H)
    cell(L, T + c, L + c, B - c, 0, yT, xL, yB)
    cell(R - c, T + c, R, B - c, xR, yT, W, yB)
}

fun Modifier.lavaAlbumFrame(): Modifier = composed {
    val image = ImageBitmap.imageResource(R.drawable.lava_ember_card_frame)
    this.drawWithContent {
        drawContent()
        drawLavaFrame(image, L_CARD_FRAME)
    }
}

/** Folder icon for folder rows (fire icon). */
@Composable
fun LavaFolderIcon(size: Dp = 18.dp, modifier: Modifier = Modifier) {
    LavaIcon(R.drawable.lava_ember_ic_folder, size, modifier)
}

/** Note icon for music rows. */
@Composable
fun LavaMusicIcon(size: Dp = 18.dp, modifier: Modifier = Modifier) {
    LavaIcon(R.drawable.lava_ember_ic_music, size, modifier)
}

/** Generic lava action icon, cropped to its measured content box. */
@Composable
fun LavaIcon(res: Int, size: Dp = 22.dp, modifier: Modifier = Modifier) {
    val image = ImageBitmap.imageResource(res)
    val slice = L_ICONS[res] ?: L_ICONS[R.drawable.lava_ember_ic_add]!!
    Box(modifier.size(size).drawBehind {
        val sw = slice.srcRight - slice.srcLeft
        val sh = slice.srcBottom - slice.srcTop
        drawImage(
            image,
            IntOffset(slice.srcLeft, slice.srcTop), IntSize(sw, sh),
            IntOffset.Zero, IntSize(size.toPx().toInt(), size.toPx().toInt())
        )
    })
}

/** Lava switch drawn from the bundled ON/OFF gel images. */
@Composable
fun LavaSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val image = ImageBitmap.imageResource(
        if (checked) R.drawable.lava_ember_switch_on else R.drawable.lava_ember_switch_off
    )
    // The switch PNG already contains its own knob (flame ON / basalt OFF).
    val slice = if (checked) L_SW_ON else L_SW_OFF
    Box(
        modifier
            .size(width = 52.dp, height = 32.dp)
            .clickable { onCheckedChange(!checked) }
            .drawBehind {
                drawNineSlice(image, slice)
            }
    )
}

/** Lava checkbox. */
@Composable
fun LavaCheckbox(checked: Boolean, modifier: Modifier = Modifier) {
    val image = ImageBitmap.imageResource(
        if (checked) R.drawable.lava_ember_check_on else R.drawable.lava_ember_check_off
    )
    val slice = if (checked) L_CHECK_ON else L_CHECK_OFF
    Box(modifier.size(24.dp).drawBehind {
        drawImage(
            image,
            IntOffset(slice.srcLeft, slice.srcTop),
            IntSize(slice.srcRight - slice.srcLeft, slice.srcBottom - slice.srcTop),
            IntOffset.Zero, IntSize(size.width.toInt(), size.height.toInt())
        )
    })
}

/** Lava radio button. */
@Composable
fun LavaRadio(checked: Boolean, modifier: Modifier = Modifier) {
    val image = ImageBitmap.imageResource(
        if (checked) R.drawable.lava_ember_radio_on else R.drawable.lava_ember_radio_off
    )
    val slice = if (checked) L_RADIO_ON else L_RADIO_OFF
    Box(modifier.size(24.dp).drawBehind {
        drawImage(
            image,
            IntOffset(slice.srcLeft, slice.srcTop),
            IntSize(slice.srcRight - slice.srcLeft, slice.srcBottom - slice.srcTop),
            IntOffset.Zero, IntSize(size.width.toInt(), size.height.toInt())
        )
    })
}

/** Horizontal 3-slice track: fixed glowing caps, molten centre stretches. */
private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawLavaTrack(
    image: ImageBitmap,
    slice: FrostSlice,
    width: Float,
    height: Float
) {
    if (width <= 0f || height <= 0f) return
    val cap = (height * 1.4f).coerceAtMost(width / 2f)
    val sw = slice.srcRight - slice.srcLeft
    fun seg(sx1: Int, sx2: Int, dx1: Float, dx2: Float) {
        val dw = dx2 - dx1
        if (sx2 <= sx1 || dw <= 0f) return
        drawImage(
            image,
            IntOffset(sx1, slice.srcTop), IntSize(sx2 - sx1, slice.srcBottom - slice.srcTop),
            IntOffset(dx1.toInt(), 0), IntSize(dw.toInt(), height.toInt())
        )
    }
    val l = slice.srcLeft
    val r = slice.srcRight
    val capSrc = ((r - l) * 0.10f).toInt().coerceAtLeast(1)
    seg(l, l + capSrc, 0f, cap)
    seg(l + capSrc, r - capSrc, cap, width - cap)
    seg(r - capSrc, r, width - cap, width)
}

/** Molten seekbar: active + inactive track and glowing thumb, all from PNGs. */
@Composable
fun LavaSeekBar(
    progress: Float,
    onScrub: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val on = ImageBitmap.imageResource(R.drawable.lava_ember_slider_track)
    val off = ImageBitmap.imageResource(R.drawable.lava_ember_slider_track_inactive)
    val thumb = ImageBitmap.imageResource(R.drawable.lava_ember_slider_thumb)
    Canvas(
        modifier
            .fillMaxWidth()
            .height(32.dp)
            .pointerInput(Unit) {
                val w = size.width.toFloat().coerceAtLeast(1f)
                fun valueAt(x: Float) = (x / w).coerceIn(0f, 1f)
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    onScrub(valueAt(down.position.x))
                    down.consume()
                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.pressed } ?: break
                        onScrub(valueAt(change.position.x))
                        change.consume()
                    }
                }
            }
    ) {
        drawLavaSeekBar(on, off, thumb, progress, size.width, size.height)
    }
}

/** Draw lava seekbar inside an existing Canvas (used by AccentSlider/player). */
fun androidx.compose.ui.graphics.drawscope.DrawScope.drawLavaSeekBar(
    onTrack: ImageBitmap,
    offTrack: ImageBitmap,
    thumb: ImageBitmap,
    progress: Float,
    width: Float,
    height: Float
) {
    val cy = height / 2f
    val trackH = 8.dp.toPx()
    val x = (progress.coerceIn(0f, 1f)) * width
    val top = cy - trackH / 2f
    withTransform({ translate(0f, top) }) {
        drawLavaTrack(offTrack, L_TRACK_OFF, width, trackH)
        if (x > 1f) drawLavaTrack(onTrack, L_TRACK_ON, x, trackH)
    }
    val d = 20.dp.toPx()
    val half = d / 2f
    drawImage(
        thumb,
        IntOffset(L_THUMB.srcLeft, L_THUMB.srcTop),
        IntSize(L_THUMB.srcRight - L_THUMB.srcLeft, L_THUMB.srcBottom - L_THUMB.srcTop),
        IntOffset((x - half).toInt(), (cy - half).toInt()),
        IntSize(d.toInt(), d.toInt())
    )
}

/** Container tint behind a lava menu — dark basalt, never opaque black. */
val LavaMenuContainer: Color = Color(0xFF120803).copy(alpha = 0.82f)

/** Transparent FilterChip colors so the lava pill PNG is visible behind content. */
@Composable
fun lavaFilterChipColors() = androidx.compose.material3.FilterChipDefaults.filterChipColors(
    containerColor = Color.Transparent,
    labelColor = LavaText,
    iconColor = LavaText,
    selectedContainerColor = Color.Transparent,
    selectedLabelColor = LavaText,
    selectedLeadingIconColor = LavaText,
    selectedTrailingIconColor = LavaText,
    disabledContainerColor = Color.Transparent,
    disabledLabelColor = LavaMuted,
    disabledLeadingIconColor = LavaMuted,
    disabledTrailingIconColor = LavaMuted,
    disabledSelectedContainerColor = Color.Transparent
)

/** No thin M3 outline around lava pills — the bundled pill PNG is the border. */
@Composable
fun lavaChipBorder(selected: Boolean) = androidx.compose.material3.FilterChipDefaults.filterChipBorder(
    enabled = true,
    selected = selected,
    borderColor = Color.Transparent,
    selectedBorderColor = Color.Transparent,
    disabledBorderColor = Color.Transparent,
    disabledSelectedBorderColor = Color.Transparent,
    borderWidth = 0.dp,
    selectedBorderWidth = 0.dp
)

/** Lava PNG for a bottom-nav route. */
fun lavaIconFor(route: String): Int = when {
    route.contains("settings", true) -> R.drawable.lava_ember_ic_settings
    route.contains("music", true) -> R.drawable.lava_ember_ic_music
    else -> R.drawable.lava_ember_ic_folder
}
