package com.sajanrana.mrplayer.theme

import android.os.Build
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.SwitchColors
import androidx.compose.material3.SwitchDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import com.sajanrana.mrplayer.ui.theme.LocalResolvedTheme
import kotlin.math.PI
import kotlin.math.sin

/** "Real Liquid Glass" theme engine — first-class selectable theme.
 *  Visual intent audited from reference repos:
 *   - Kyant0/AndroidLiquidGlass (AGSL lens/refraction/specular concept, SdfShader model)
 *   - Kashif-E/KMPLiquidGlass (blur + lens refraction + chromatic highlight model)
 *   - Mortd3kay/liquid-glass-android (AGSL glass morphism + fallbacks)
 *   - CuriousNikhil/neumorphic-compose (soft depth cue only, never overriding glass)
 *
 *  HARD SAFETY: no RuntimeShader / backdrop capture is ever applied over
 *  Media3 PlayerView (SurfaceView). Shaders only paint normal UI surfaces.
 */

/** Engine detection – mutual-exclusive with other themes. */
fun ResolvedTheme.isRealLiquidGlass(): Boolean {
    return visualEngine == VisualEngine.REAL_LIQUID_GLASS ||
        engineForDisplay == VisualEngine.REAL_LIQUID_GLASS ||
        spec.id == "real_liquid_glass"
}

val RealLiquidAccent = Color(0xFF8BE7FF)
val RealLiquidAccent2 = Color(0xFF7C8CFF)
val RealLiquidPink = Color(0xFFFF8BD5)
val RealLiquidLime = Color(0xFF9BFFCC)
val RealLiquidText = Color(0xFFF4FBFF)
val RealLiquidSubText = Color(0xFFB9D7E6)
val RealLiquidMenuContainer = Color(0xE61A2B3A)

/** Chromatic rim stops shared by every glass surface (outer rim). */
private val ChromaticRim = listOf(
    Color.White.copy(alpha = 0.85f),
    RealLiquidAccent.copy(alpha = 0.62f),
    RealLiquidAccent2.copy(alpha = 0.48f),
    RealLiquidPink.copy(alpha = 0.40f),
    RealLiquidLime.copy(alpha = 0.34f),
    Color.White.copy(alpha = 0.28f)
)

// ---------------------------------------------------------------------------
// Backdrop: obsidian-navy foundation + animated glowing orbs + specular sweep
// Uses only native Compose gradients + RenderEffect blur (no AGSL shader)
// ---------------------------------------------------------------------------

@Composable
fun RealLiquidGlassBackdrop(route: String?, modifier: Modifier = Modifier) {
    val theme = LocalResolvedTheme.current
    val speed = (theme.animationSpeed.takeIf { it > 0f } ?: 2.0f).coerceIn(0.5f, 4f)
    val tick = if (theme.reduceMotion) 0.35f else {
        val t = rememberInfiniteTransition(label = "rlg_backdrop")
        t.animateFloat(
            0f, 1f,
            infiniteRepeatable(
                tween((6000f / speed).toInt().coerceIn(900, 12000), easing = LinearEasing),
                RepeatMode.Reverse
            ),
            label = "phase"
        ).value
    }
    val blurMod = if (Build.VERSION.SDK_INT >= 31) {
        Modifier.graphicsLayer {
            renderEffect = android.graphics.RenderEffect
                .createBlurEffect(26f, 26f, android.graphics.Shader.TileMode.CLAMP)
                .asComposeRenderEffect()
        }
    } else Modifier

    Box(modifier.fillMaxSize().background(Color(0xFF060F18))) {
        Box(modifier.fillMaxSize().background(
            Brush.verticalGradient(
                listOf(Color(0xFF060F18), Color(0xFF0C2133), Color(0xFF101F3A), Color(0xFF060F18))
            )
        ))
        // Bokeh / caustic orbs behind the glass (the refraction targets).
        Canvas(modifier.fillMaxSize().then(blurMod)) {
            val w = size.width
            val h = size.height
            val p = tick
            fun orb(cx: Float, cy: Float, r: Float, core: Color, halo: Color) {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(core, halo, Color.Transparent),
                        center = Offset(cx, cy),
                        radius = r
                    ),
                    radius = r,
                    center = Offset(cx, cy)
                )
            }
            orb(w * (0.18f + 0.06f * p), h * (0.20f + 0.04f * p), w * 0.30f,
                Color(0xCC7EF2FF), Color(0x3360AFFF))
            orb(w * (0.82f - 0.05f * p), h * (0.26f + 0.03f * p), w * 0.26f,
                Color(0xCCFF9AD8), Color(0x334D6BFF))
            orb(w * (0.72f - 0.04f * p), h * (0.74f - 0.05f * p), w * 0.32f,
                Color(0xAA8A7CFF), Color(0x2225D8FF))
            orb(w * (0.24f + 0.03f * p), h * (0.80f - 0.03f * p), w * 0.24f,
                Color(0xAA9CFFCF), Color(0x2237C7A8))
            orb(w * (0.52f + 0.02f * p), h * 0.46f, w * 0.16f,
                Color(0x88FFFFFF), Color.Transparent)
        }
        // Specular sweep / top gloss.
        Canvas(Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val x = w * (0.08f + 0.84f * tick)
            drawRect(
                brush = Brush.linearGradient(
                    listOf(
                        Color.Transparent,
                        Color.White.copy(alpha = 0.10f),
                        RealLiquidAccent.copy(alpha = 0.13f),
                        RealLiquidPink.copy(alpha = 0.06f),
                        Color.Transparent
                    ),
                    start = Offset(x - w * 0.25f, 0f),
                    end = Offset(x + w * 0.25f, h)
                )
            )
            drawRect(
                brush = Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.10f), Color.Transparent)),
                size = Size(w, h * 0.30f)
            )
        }
    }
}

// ---------------------------------------------------------------------------
// Surface modifier: double rim + specular arc + inner shadow (no AGSL shader)
// Must be used as: Modifier.realLiquidGlassSurface(...)
// ---------------------------------------------------------------------------

@Composable
fun Modifier.realLiquidGlassSurface(
    shape: Shape = RoundedCornerShape(18.dp),
    alpha: Float = 0.20f,
    rim: Boolean = true,
    cornerPx: Float = 18f
): Modifier {
    return this
        .clip(shape)
        .background(
            Brush.linearGradient(
                listOf(
                    Color(0xFFBFEFFF).copy(alpha = alpha),
                    Color(0xFF8AA6FF).copy(alpha = alpha * 0.55f),
                    Color(0xFFFFAEE6).copy(alpha = alpha * 0.20f),
                    Color(0xFF89FFD8).copy(alpha = alpha * 0.22f)
                ),
                start = Offset(0f, 0f),
                end = Offset(900f, 900f)
            ),
            shape
        )
        .drawBehind {
            val cr = CornerRadius(cornerPx, cornerPx)
            // Curved top-left specular glare arc.
            drawRoundRect(
                brush = Brush.radialGradient(
                    listOf(
                        Color.White.copy(alpha = 0.40f),
                        Color.White.copy(alpha = 0.07f),
                        Color.Transparent
                    ),
                    center = Offset(size.width * 0.22f, size.height * 0.16f),
                    radius = size.maxDimension * 0.55f
                ),
                cornerRadius = cr
            )
            // Inner glass shadow (bottom-right depth).
            drawRoundRect(
                brush = Brush.radialGradient(
                    listOf(Color.Transparent, Color.Black.copy(alpha = 0.20f)),
                    center = Offset(size.width * 0.86f, size.height * 0.92f),
                    radius = size.maxDimension * 0.85f
                ),
                cornerRadius = cr
            )
        }
        .drawBehind {
            if (rim) {
                val inset = 2.dp.toPx()
                drawRoundRect(
                    brush = Brush.linearGradient(
                        listOf(
                            Color.White.copy(alpha = 0.34f),
                            RealLiquidAccent.copy(alpha = 0.14f),
                            Color.Transparent
                        )
                    ),
                    topLeft = Offset(inset, inset),
                    size = Size(
                        (size.width - inset * 2).coerceAtLeast(0f),
                        (size.height - inset * 2).coerceAtLeast(0f)
                    ),
                    cornerRadius = CornerRadius(
                        (cornerPx - inset).coerceAtLeast(0f),
                        (cornerPx - inset).coerceAtLeast(0f)
                    ),
                    style = Stroke(width = 0.8.dp.toPx())
                )
            }
        }
        // Rim applied by wrapper functions to avoid Modifier.border gradient signature issues
}

/** Rounded 3D refractive card with double rim + specular glint. */
@Composable
fun LiquidGlassCard(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(22.dp),
    alpha: Float = 0.20f,
    content: @Composable () -> Unit
) {
    Box(
        modifier.realLiquidGlassSurface(shape = shape, alpha = alpha, rim = true, cornerPx = 22f)
    ) {
        content()
    }
}

/** Glowing refractive pill button with snappy spring press depth. */
@Composable
fun LiquidGlassButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    shape: Shape = RoundedCornerShape(999.dp),
    content: @Composable () -> Unit
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed = interaction.collectIsPressedAsState().value
    val theme = LocalResolvedTheme.current
    val speed = (theme.animationSpeed.takeIf { it > 0f } ?: 2.0f).coerceIn(0.5f, 3f)
    val scale = animateFloatAsState(
        targetValue = if (pressed && enabled) 0.96f else 1f,
        animationSpec = spring(
            dampingRatio = 0.30f,
            stiffness = 320f * speed
        ),
        label = "rlg_button_scale"
    ).value
    Box(
        modifier
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .realLiquidGlassSurface(shape = shape, alpha = 0.24f, rim = true, cornerPx = 999f)
            .clickable(
                enabled = enabled,
                indication = null,
                interactionSource = remember { MutableInteractionSource() }
            ) { onClick }
            .padding(horizontal = 16.dp, vertical = 10.dp),
    ) {
        content()
    }
}

/** Dome knob sliding on a glossy refractive track. */
@Composable
fun LiquidGlassToggle(
    checked: Boolean,
    onCheckedChange: ((Boolean) -> Unit)?,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    val trackW = 54.dp
    val trackH = 32.dp
    val thumb = 24.dp
    val anim = animateFloatAsState(
        targetValue = if (checked) 1f else 0f,
        animationSpec = spring(dampingRatio = 0.55f, stiffness = 500f),
        label = "rlg_toggle"
    ).value
    val trackShape = RoundedCornerShape(trackH / 2)
    Box(
        modifier
            .width(trackW)
            .height(trackH)
            .clip(trackShape)
            .background(
                Brush.horizontalGradient(
                    if (checked) listOf(
                        RealLiquidAccent.copy(alpha = 0.80f),
                        RealLiquidAccent2.copy(alpha = 0.78f),
                        RealLiquidPink.copy(alpha = 0.50f)
                    ) else listOf(
                        Color(0xFF223446).copy(alpha = 0.88f),
                        Color(0xFF162533).copy(alpha = 0.88f)
                    )
                )
            )
            .drawBehind {
                // Glossy top sheen on the track.
                drawRoundRect(
                    brush = Brush.verticalGradient(
                        listOf(Color.White.copy(alpha = 0.22f), Color.Transparent),
                        startY = 0f,
                        endY = size.height * 0.55f
                    ),
                    cornerRadius = CornerRadius(size.height / 2, size.height / 2)
                )
            }
            .border(1.5.dp, Brush.linearGradient(ChromaticRim), trackShape)
            .clickable(
                enabled = enabled && onCheckedChange != null,
                indication = null,
                interactionSource = remember { MutableInteractionSource() }
            ) { onCheckedChange?.invoke(!checked) }
            .padding(4.dp)
    ) {
        Box(
            Modifier
                .offset(x = (trackW - thumb - 8.dp) * anim)
                .size(thumb)
                .clip(CircleShape)
                .background(
                    Brush.radialGradient(
                        listOf(Color.White, Color(0xFFE6FAFF), Color(0xFF9FC7D8)),
                        center = Offset(9f, 8f),
                        radius = 26f
                    )
                )
                .border(
                    1.dp,
                    Brush.linearGradient(
                        listOf(Color.White, RealLiquidAccent.copy(alpha = 0.55f))
                    ),
                    CircleShape
                )
        ) {
            Box(
                Modifier.align(Alignment.TopStart)
                    .padding(start = 4.dp, top = 3.dp)
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.9f))
            )
        }
    }
}

/** Deep refractive dock for MiniPlayer + BottomNav with top specular arc. */
@Composable
fun LiquidGlassDock(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp),
    content: @Composable () -> Unit
) {
    Box(
        modifier
            .clip(shape)
            .background(
                Brush.verticalGradient(
                    listOf(
                        Color(0xFF16324A).copy(alpha = 0.72f),
                        Color(0xFF0B1D2C).copy(alpha = 0.86f)
                    )
                )
            )
            .drawBehind {
                // Distinct top specular curved rim.
                drawRoundRect(
                    brush = Brush.radialGradient(
                        listOf(Color.White.copy(alpha = 0.38f), Color.Transparent),
                        center = Offset(size.width * 0.5f, -size.height * 0.15f),
                        radius = size.width * 0.75f
                    ),
                    cornerRadius = CornerRadius(22.dp.toPx(), 22.dp.toPx())
                )
                drawRoundRect(
                    brush = Brush.horizontalGradient(listOf(
                            RealLiquidAccent.copy(alpha = 0.18f),
                            Color.White.copy(alpha = 0.06f),
                            RealLiquidPink.copy(alpha = 0.16f)
                        ))
                )
            }
            .border(1.5.dp, Brush.linearGradient(ChromaticRim), shape)
    ) {
        content()
    }
}

/** Backwards-compatible alias used by SettingsScreen. */
@Composable
fun RealLiquidGlassSwitch(
    checked: Boolean,
    onCheckedChange: ((Boolean) -> Unit)?,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) = LiquidGlassToggle(checked, onCheckedChange, modifier, enabled)

/** For places that need SwitchColors fallback. */
@Composable
fun realLiquidSwitchColors(): SwitchColors = SwitchDefaults.colors()