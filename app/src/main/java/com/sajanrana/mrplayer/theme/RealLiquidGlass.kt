package com.sajanrana.mrplayer.theme

import android.graphics.RuntimeShader
import android.os.Build
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.sajanrana.mrplayer.ui.theme.LocalResolvedTheme
import kotlin.math.PI
import kotlin.math.sin

/**
 * "Real Liquid Glass" theme (first-class).
 *
 * Design intent audited from:
 * - Kyant0/AndroidLiquidGlass (AGSL lens/refraction/specular math concept)
 * - Kashif-E/KMPLiquidGlass (blur + color + lens/refraction/highlight model)
 * - Mortd3kay/liquid-glass-android (AGSL glass morphism / fallback concept)
 * - CuriousNikhil/neumorphic-compose (depth/soft elevation cue, used sparingly)
 *
 * Safety: no RuntimeShader/backdrop capture over Media3 PlayerView (SurfaceView).
 */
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

private const val LIQUID_LENS_AGSL = """
uniform float2 size;
uniform float time;
half4 main(float2 fragCoord) {
    float2 uv = fragCoord / size;
    float2 c = uv - 0.5;
    float d = length(c);
    float lens = smoothstep(0.75, 0.0, d);
    float edge = smoothstep(0.52, 0.18, abs(d - 0.42));
    float sweep = 0.5 + 0.5*sin((uv.x*1.8 - uv.y*1.2 + time*0.25) * 6.28318);
    float ca = 0.015 * edge;
    float r = lens * (0.10 + 0.08*sweep) + edge*0.10;
    float g = lens * (0.12 + 0.10*sweep) + edge*0.06;
    float b = lens * (0.18 + 0.12*sweep) + edge*0.16;
    float spec = smoothstep(0.35, 0.0, distance(uv, float2(0.28 + 0.05*sin(time*0.2), 0.24))) * 0.35;
    float inner = smoothstep(0.62, 0.28, d) * 0.06;
    return half4(r + spec + inner, g + spec*0.9 + inner, b + spec + inner + ca*2.0, 0.22 + edge*0.18 + spec*0.35);
}
"""

@Composable
fun RealLiquidGlassBackdrop(route: String?, modifier: Modifier = Modifier) {
    val theme = LocalResolvedTheme.current
    val speed = (theme.animationSpeed.takeIf { it > 0f } ?: 2.0f).coerceIn(0.5f, 4f)
    val tick = if (theme.reduceMotion) 0.35f else {
        val t = rememberInfiniteTransition(label = "real_liquid_backdrop")
        t.animateFloat(
            0f, 1f,
            infiniteRepeatable(tween((6000f / speed).toInt().coerceIn(900, 12000), easing = LinearEasing), RepeatMode.Reverse),
            label = "phase"
        ).value
    }
    val blurMod = if (Build.VERSION.SDK_INT >= 31) {
        Modifier.graphicsLayer {
            renderEffect = android.graphics.RenderEffect.createBlurEffect(28f, 28f, android.graphics.Shader.TileMode.CLAMP)
                .asComposeRenderEffect()
        }
    } else Modifier

    Box(modifier.fillMaxSize().background(Color(0xFF07131D))) {
        Box(Modifier.fillMaxSize().background(
            Brush.verticalGradient(listOf(Color(0xFF07131D), Color(0xFF0F2638), Color(0xFF081824)))
        ))
        // Bokeh/caustic orbs behind glass (visible refraction targets).
        Canvas(Modifier.fillMaxSize().then(blurMod)) {
            val w = size.width; val h = size.height
            val p = tick
            fun orb(cx: Float, cy: Float, r: Float, c1: Color, c2: Color) {
                drawCircle(Brush.radialGradient(listOf(c1, c2, Color.Transparent), center = Offset(cx, cy), radius = r), r, Offset(cx, cy))
            }
            orb(w*(0.18f+0.06f*p), h*(0.20f+0.04f*p), w*0.28f, Color(0xCC7EF2FF), Color(0x3360AFFF))
            orb(w*(0.80f-0.05f*p), h*(0.26f+0.03f*p), w*0.24f, Color(0xCCFF9AD8), Color(0x334D6BFF))
            orb(w*(0.72f-0.04f*p), h*(0.74f-0.05f*p), w*0.30f, Color(0xAA8A7CFF), Color(0x2225D8FF))
            orb(w*(0.26f+0.03f*p), h*(0.78f-0.03f*p), w*0.22f, Color(0xAA9CFFCF), Color(0x2237C7A8))
            orb(w*(0.52f+0.02f*p), h*(0.46f), w*0.16f, Color(0x88FFFFFF), Color.Transparent)
        }
        // Caustic ribbon/sweep
        Canvas(Modifier.fillMaxSize()) {
            val w = size.width; val h = size.height
            val x = w * (0.1f + 0.8f * tick)
            drawRect(Brush.linearGradient(listOf(Color.Transparent, Color.White.copy(alpha = 0.10f), RealLiquidAccent.copy(alpha = 0.13f), RealLiquidPink.copy(alpha = 0.06f), Color.Transparent), start = Offset(x-w*0.25f, 0f), end = Offset(x+w*0.25f, h)))
            drawRect(Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.10f), Color.Transparent)), size = Size(w, h*0.30f))
        }
    }
}

/** Glass surface for cards/containers in Real Liquid Glass mode. */
@Composable
fun Modifier.realLiquidGlassSurface(
    shape: Shape = RoundedCornerShape(18.dp),
    alpha: Float = 0.20f,
    rim: Boolean = true
): Modifier {
    val theme = LocalResolvedTheme.current
    val speed = (theme.animationSpeed.takeIf { it > 0f } ?: 2.0f).coerceIn(0.5f, 4f)
    val t = if (theme.reduceMotion) 0.25f else {
        val tr = rememberInfiniteTransition(label = "rlg_surface")
        tr.animateFloat(0f, 1f, infiniteRepeatable(tween((5000f / speed).toInt().coerceIn(800, 10000), easing = LinearEasing), RepeatMode.Reverse), label = "p").value
    }
    val shaderBrush = if (Build.VERSION.SDK_INT >= 33) {
        remember(t) {
            val shader = RuntimeShader(LIQUID_LENS_AGSL)
            shader.setFloatUniform("size", 1000f, 1000f)
            shader.setFloatUniform("time", t * 6.28318f)
            ShaderBrush(shader)
        }
    } else null

    return this
        .clip(shape)
        .background(
            Brush.linearGradient(
                listOf(
                    Color(0xFFBFEFFF).copy(alpha = alpha),
                    Color(0xFF8AA6FF).copy(alpha = alpha * 0.55f),
                    Color(0xFFFFAEE6).copy(alpha = alpha * 0.18f),
                    Color(0xFF89FFD8).copy(alpha = alpha * 0.20f)
                ),
                start = Offset(0f, 0f),
                end = Offset(900f, 900f)
            ),
            shape
        )
        .drawBehind {
            if (shaderBrush != null) {
                // Procedural lens/specular overlay (no backdrop capture; safe over normal UI).
                drawRect(shaderBrush, size = size)
            }
            // curved top-left specular highlight
            drawRoundRect(
                brush = Brush.radialGradient(listOf(Color.White.copy(alpha = 0.38f), Color.White.copy(alpha = 0.06f), Color.Transparent), center = Offset(size.width*0.22f, size.height*0.18f), radius = size.maxDimension*0.55f),
                cornerRadius = CornerRadius(18.dp.toPx(), 18.dp.toPx())
            )
            // inner shadow bottom-right
            drawRoundRect(
                brush = Brush.radialGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.18f)), center = Offset(size.width*0.85f, size.height*0.90f), radius = size.maxDimension*0.8f),
                cornerRadius = CornerRadius(18.dp.toPx(), 18.dp.toPx())
            )
        }
        .then(
            if (rim) Modifier
                .border(1.dp, Brush.linearGradient(listOf(Color.White.copy(alpha = 0.75f), RealLiquidAccent.copy(alpha = 0.55f), RealLiquidPink.copy(alpha = 0.25f), Color.White.copy(alpha = 0.20f))), shape)
                .padding(0.dp)
            else Modifier
        )
        .drawBehind {
            if (rim) {
                // inner rim
                val inset = 2.dp.toPx()
                drawRoundRect(
                    brush = Brush.linearGradient(listOf(Color.White.copy(alpha = 0.28f), RealLiquidAccent.copy(alpha = 0.10f), Color.Transparent)),
                    topLeft = Offset(inset, inset),
                    size = Size((size.width - inset*2).coerceAtLeast(0f), (size.height - inset*2).coerceAtLeast(0f)),
                    cornerRadius = CornerRadius(16.dp.toPx(), 16.dp.toPx()),
                    style = Stroke(width = 1.dp.toPx())
                )
            }
        }
}

@Composable
fun RealLiquidGlassSwitch(
    checked: Boolean,
    onCheckedChange: ((Boolean) -> Unit)?,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    val w = 54.dp
    val h = 32.dp
    val thumb = 24.dp
    val anim = animateFloatAsState(targetValue = if (checked) 1f else 0f, label = "rlg_switch").value
    val trackShape = RoundedCornerShape(h / 2)
    Box(
        modifier
            .width(w)
            .height(h)
            .clip(trackShape)
            .background(
                Brush.horizontalGradient(
                    if (checked) listOf(RealLiquidAccent.copy(alpha = 0.75f), RealLiquidAccent2.copy(alpha = 0.75f), RealLiquidPink.copy(alpha = 0.45f))
                    else listOf(Color(0xFF223446).copy(alpha = 0.85f), Color(0xFF162533).copy(alpha = 0.85f))
                )
            )
            .border(1.dp, Brush.linearGradient(listOf(Color.White.copy(alpha = 0.55f), RealLiquidAccent.copy(alpha = 0.35f), Color.White.copy(alpha = 0.15f))), trackShape)
            .clickable(enabled = enabled && onCheckedChange != null, indication = null, interactionSource = remember { MutableInteractionSource() }) { onCheckedChange?.invoke(!checked) }
            .padding(4.dp)
    ) {
        // track highlight
        Box(Modifier.fillMaxSize().clip(trackShape).background(Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.12f), Color.Transparent))))
        Box(
            Modifier
                .offset(x = (w - thumb - 8.dp) * anim)
                .size(thumb)
                .clip(CircleShape)
                .background(Brush.radialGradient(listOf(Color.White, Color(0xFFDFF7FF), Color(0xFF9FC7D8)), center = Offset(8f, 8f)))
                .border(1.dp, Brush.linearGradient(listOf(Color.White, RealLiquidAccent.copy(alpha = 0.45f))), CircleShape)
        ) {
            Box(Modifier.align(Alignment.TopStart).padding(start = 4.dp, top = 3.dp).size(8.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.85f)))
        }
    }
}

/** For places that need SwitchColors fallback. */
@Composable
fun realLiquidSwitchColors(): SwitchColors = SwitchDefaults.colors()
