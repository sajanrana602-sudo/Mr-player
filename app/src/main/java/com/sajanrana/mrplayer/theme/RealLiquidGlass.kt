package com.sajanrana.mrplayer.theme

import android.os.Build
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.sajanrana.mrplayer.ui.theme.LocalResolvedTheme
import kotlin.math.sin
import kotlin.math.PI

/**
 * "Real Liquid Glass" theme (first-class).
 *
 * Design intent is informed by reference repos:
 * - Kyant0/AndroidLiquidGlass (AGSL/refraction lens concept)
 * - Kashif-E/KMPLiquidGlass (KMP liquid-glass concept)
 * - Mortd3kay/liquid-glass-android (Android liquid glass concept)
 * - CuriousNikhil/neumorphic-compose (depth/soft elevation cues)
 *
 * Implementation here is native Compose and API-safe (no shader applied to video SurfaceView).
 * On API 31+ a light RenderEffect blur is used for backdrop depth; on older APIs we fall back
 * to layered gradients/specular highlights.
 */
fun ResolvedTheme.isRealLiquidGlass(): Boolean {
    return visualEngine == VisualEngine.REAL_LIQUID_GLASS ||
        engineForDisplay == VisualEngine.REAL_LIQUID_GLASS ||
        spec.id == "real_liquid_glass"
}

val RealLiquidAccent = Color(0xFF8BE7FF)
val RealLiquidAccent2 = Color(0xFF7C8CFF)
val RealLiquidText = Color(0xFFF4FBFF)
val RealLiquidSubText = Color(0xFFB9D7E6)
val RealLiquidMenuContainer = Color(0xE61A2B3A)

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
        modifier.graphicsLayer {
            renderEffect = android.graphics.RenderEffect.createBlurEffect(18f, 18f, android.graphics.Shader.TileMode.CLAMP)
                .asComposeRenderEffect()
        }
    } else modifier

    Box(modifier.fillMaxSize().background(Color(0xFF08131D))) {
        // Deep base gradient
        Box(Modifier.fillMaxSize().background(
            Brush.verticalGradient(
                listOf(Color(0xFF08131D), Color(0xFF102636), Color(0xFF0A1824))
            )
        ))
        // Liquid blobs (refraction-like depth cues)
        Canvas(Modifier.fillMaxSize().then(blurMod)) {
            val w = size.width; val h = size.height
            val p = tick
            drawCircle(
                brush = Brush.radialGradient(listOf(Color(0xAA6FE9FF), Color.Transparent), center = Offset(w*(0.25f + 0.08f*p), h*(0.22f + 0.05f*p)), radius = w*0.55f),
                radius = w*0.55f,
                center = Offset(w*(0.25f + 0.08f*p), h*(0.22f + 0.05f*p))
            )
            drawCircle(
                brush = Brush.radialGradient(listOf(Color(0x99607CFF), Color.Transparent), center = Offset(w*(0.78f - 0.06f*p), h*(0.72f - 0.04f*p)), radius = w*0.60f),
                radius = w*0.60f,
                center = Offset(w*(0.78f - 0.06f*p), h*(0.72f - 0.04f*p))
            )
            drawCircle(
                brush = Brush.radialGradient(listOf(Color(0x66FFFFFF), Color.Transparent), center = Offset(w*(0.55f + 0.04f*p), h*(0.35f)), radius = w*0.28f),
                radius = w*0.28f,
                center = Offset(w*(0.55f + 0.04f*p), h*(0.35f))
            )
        }
        // Specular sweep / rim sheen overlay
        Canvas(Modifier.fillMaxSize()) {
            val w = size.width; val h = size.height
            val x = w * (0.15f + 0.7f * tick)
            drawRect(
                brush = Brush.linearGradient(
                    colors = listOf(Color.Transparent, Color.White.copy(alpha = 0.10f), RealLiquidAccent.copy(alpha = 0.10f), Color.Transparent),
                    start = Offset(x - w*0.25f, 0f),
                    end = Offset(x + w*0.25f, h)
                ),
                size = Size(w, h)
            )
            // top gloss
            drawRect(
                brush = Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.10f), Color.Transparent)),
                size = Size(w, h*0.28f)
            )
        }
    }
}

/** Glass surface for cards/containers in Real Liquid Glass mode. */
@Composable
fun Modifier.realLiquidGlassSurface(
    shape: Shape = RoundedCornerShape(18.dp),
    alpha: Float = 0.22f,
    rim: Boolean = true
): Modifier {
    return this
        .clip(shape)
        .background(
            Brush.linearGradient(
                listOf(
                    Color.White.copy(alpha = alpha),
                    RealLiquidAccent.copy(alpha = alpha * 0.45f),
                    RealLiquidAccent2.copy(alpha = alpha * 0.20f)
                )
            ),
            shape
        )
        .then(
            if (rim) Modifier.border(1.dp, Brush.linearGradient(listOf(Color.White.copy(alpha = 0.55f), RealLiquidAccent.copy(alpha = 0.35f), Color.White.copy(alpha = 0.15f))), shape)
            else Modifier
        )
}

@Composable
fun RealLiquidGlassCard(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(20.dp),
    content: @Composable () -> Unit
) {
    Box(modifier.realLiquidGlassSurface(shape = shape, alpha = 0.20f).then(Modifier)) {
        content()
    }
}
