package com.sajanrana.mrplayer.ui.components

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.sin

// ============================================================================
// iOS-style Liquid Glass / SwiftUI blocky effects (Jetpack Compose, native)
// All effects honour reduce-motion. `reduceMotionOn()` lives in
// AnimationEffects.kt (same package) and is reused here.
// No `by` delegates are used here to keep this file maximally compatible.
// ============================================================================

/** Shared durations (ms). */
internal object GlassAnimDur {
    const val Fast = 150
    const val Normal = 280
}

/** Default easing. */
internal val GlassEasing = FastOutSlowInEasing

// ============================================================================
// 1. GLASS SURFACE — iOS frosted-glass card
// ============================================================================

@Composable
fun GlassSurface(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(16.dp),
    alpha: Float = 0.55f,
    borderAlpha: Float = 0.35f,
    contentPadding: Dp = 0.dp,
    content: @Composable () -> Unit
) {
    Box(
        modifier = modifier
            .then(if (contentPadding > 0.dp) Modifier.padding(contentPadding) else Modifier)
            .background(
                brush = Brush.linearGradient(
                    colors = listOf(
                        Color.White.copy(alpha = alpha * 0.10f),
                        Color.White.copy(alpha = alpha * 0.04f)
                    ),
                    start = Offset(0f, 0f),
                    end = Offset(0f, 20f)
                ),
                shape = shape
            )
            .border(
                width = 0.75.dp,
                color = Color.White.copy(alpha = borderAlpha),
                shape = shape
            )
    ) {
        content()
    }
}

// ============================================================================
// 2. LIQUID GLOSS SURFACE — glossy sheen highlight band
// ============================================================================

@Composable
fun LiquidGlossSurface(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(16.dp),
    tint: Color = Color.White,
    intensity: Float = 0.5f
) {
    Box(
        modifier = modifier
            .background(
                brush = Brush.linearGradient(
                    colors = listOf(
                        tint.copy(alpha = 0.55f * intensity),
                        tint.copy(alpha = 0.08f * intensity),
                        Color.Transparent
                    ),
                    start = Offset(0f, 0f),
                    end = Offset(0f, 60f)
                ),
                shape = shape
            )
            .border(
                width = 1.dp,
                color = Color.White.copy(alpha = 0.30f * intensity),
                shape = shape
            )
    )
}

// ============================================================================
// 3. BENTO CARD — SwiftUI-style blocky card with soft shadow
// ============================================================================

@Composable
fun BentoCard(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(20.dp),
    fill: Color = MaterialTheme.colorScheme.surface,
    shadowAlpha: Float = 0.25f,
    contentPadding: Dp = 16.dp,
    content: @Composable () -> Unit
) {
    Box(
        modifier = modifier
            .then(if (contentPadding > 0.dp) Modifier.padding(contentPadding) else Modifier)
            .background(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color.Black.copy(alpha = shadowAlpha * 0.35f),
                        Color.Black.copy(alpha = 0f)
                    ),
                    startY = 0f,
                    endY = 14f
                ),
                shape = shape
            )
            .background(fill, shape = shape)
            .border(
                width = 0.5.dp,
                color = Color.Black.copy(alpha = 0.12f),
                shape = shape
            )
    ) {
        content()
    }
}

// ============================================================================
// 4. SPRING BUTTON — press with spring scale
// ============================================================================

@Composable
fun SpringButton(
    onClick: () -> Unit,
    enabled: Boolean = true,
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(12.dp),
    content: @Composable () -> Unit
) {
    val rm = reduceMotionOn()
    val s = animateFloatAsState(
        targetValue = if (rm || !enabled) 1f else 0.95f,
        animationSpec = spring(
            dampingRatio = if (rm) 1f else 0.22f,
            stiffness = if (rm) 1f else 200f
        ),
        label = "spring_button"
    ).value
    Box(
        modifier
            .clickable(enabled = enabled, onClick = onClick)
            .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.18f), shape)
            .border(
                width = 0.5.dp,
                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.35f),
                shape = shape
            )
            .padding(horizontal = 14.dp, vertical = 10.dp)
            .graphicsLayer { scaleX = s; scaleY = s },
        contentAlignment = Alignment.Center
    ) {
        content()
    }
}

// ============================================================================
// 5. SHIMMER PROGRESS — animated gradient progress bar
// ============================================================================

@Composable
fun ShimmerProgress(
    progress: Float, // 0..1
    modifier: Modifier = Modifier.fillMaxWidth(),
    height: Dp = 6.dp,
    color: Color = MaterialTheme.colorScheme.primary,
    trackColor: Color = Color.White.copy(alpha = 0.12f),
    reduceMotion: Boolean = false
) {
    val rm = reduceMotion || reduceMotionOn()
    val shift = animateFloatAsState(
        targetValue = 1.2f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = if (rm) 60000 else 1400, delayMillis = 300),
            repeatMode = RepeatMode.Reverse
        ),
        label = "shimmer_progress"
    ).value

    Box(modifier = modifier.then(Modifier.height(height))) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height.toFloat()
            val radius = h / 2f
            val cr = CornerRadius(radius)
            // Track.
            drawRoundRect(color = trackColor, cornerRadius = cr, size = Size(w, h))
            val fillW = w * progress.coerceIn(0f, 1f)
            if (fillW > 0f) {
                // Fill base.
                drawRoundRect(color = color, cornerRadius = cr, size = Size(fillW, h))
                // Moving shimmer over the fill.
                val startX = (shift * fillW).coerceAtLeast(-fillW)
                val brush = Brush.linearGradient(
                    colors = listOf(Color.Transparent, Color.White.copy(alpha = 0.45f), Color.Transparent),
                    start = Offset(startX, 0f),
                    end = Offset(startX + fillW * 2f, 0f)
                )
                drawRoundRect(brush, cornerRadius = cr, size = Size(fillW * 4f, h))
            }
        }
    }
}
