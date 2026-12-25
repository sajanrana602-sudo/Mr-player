package com.sajanrana.mrplayer.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.*
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sajanrana.mrplayer.R
import com.sajanrana.mrplayer.ui.theme.LocalResolvedTheme
import com.sajanrana.mrplayer.theme.rememberThemeTick
import com.sajanrana.mrplayer.theme.folderAnim
import kotlin.math.PI
import kotlin.math.sin

// ============================================================================
// Timing / helpers
// ============================================================================

/** True when the user enabled "Reduce motion" in Settings (must be called in composition). */
@Composable
fun reduceMotionOn(): Boolean = LocalResolvedTheme.current.reduceMotion

/** Shared durations (ms) for all UI animations. */
internal object AnimDur {
    const val Fast = 120
    const val Normal = 240
    const val Slow = 380
    const val Page = 300
}

/** Default easing used across the app. */
internal val AnimEasing = FastOutSlowInEasing

// ============================================================================
// 1. LOADING SPINNER (arc angle animation)
// ============================================================================

/** A rotating circular loader. Respects [reduceMotion] (spins very slowly when on). */
@Composable
fun LoadingSpinner(
    modifier: Modifier = Modifier,
    diameter: Dp = 40.dp,
    strokeWidth: Dp = 4.dp,
    color: Color = MaterialTheme.colorScheme.primary,
    reduceMotion: Boolean = false
) {
    val density = LocalDensity.current
    val strokePx = with(density) { strokeWidth.toPx() }

    val rotation by animateFloatAsState(
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = if (reduceMotion) 60000 else 900),
            repeatMode = RepeatMode.Restart
        ),
        label = "loading_spinner"
    )

    Box(modifier = modifier.then(Modifier.size(diameter))) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val center = Offset(size.width / 2f, size.height / 2f)
            val radius = (size.width.coerceAtLeast(1f) / 2f).coerceAtLeast(1f)
            drawArc(
                color = color,
                startAngle = -90f + rotation,
                sweepAngle = 270f,
                useCenter = false,
                topLeft = Offset(center.x - radius, center.y - radius),
                size = Size(radius * 2f, radius * 2f),
                style = androidx.compose.ui.graphics.drawscope.Stroke(width = strokePx)
            )
        }
    }
}

// ============================================================================
// 2. SCREEN LOADER (full-screen overlay shown while a screen loads)
// ============================================================================

@Composable
fun ScreenLoader(
    loading: Boolean,
    message: String = "Loading media…",
    modifier: Modifier = Modifier.fillMaxSize()
) {
    val rm = reduceMotionOn()
    AnimatedVisibility(
        visible = loading,
        modifier = modifier,
        enter = fadeIn(animationSpec = tween(durationMillis = AnimDur.Fast)),
        exit = fadeOut(animationSpec = tween(durationMillis = AnimDur.Fast))
    ) {
        Box(
            Modifier.fillMaxSize()
                .background(MaterialTheme.colorScheme.background.copy(alpha = 0.6f))
        ) {
            Column(
                Modifier.fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                LoadingSpinner(diameter = 44.dp, strokeWidth = 5.dp, reduceMotion = rm)
                Spacer(Modifier.size(14.dp))
                Text(
                    text = message,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.85f)
                )
            }
        }
    }
}

// ============================================================================
// 3. FLOATING EFFECT (icons / cards gently bob up and down)
// ============================================================================

/** Makes the decorated element float up and down. Honors [reduceMotion]. */
@Composable
fun Modifier.floating(
    amplitude: Dp = 8.dp,
    speed: Float = 1f,
    reduceMotion: Boolean = false
): Modifier = if (reduceMotion) this else {
    val tick = rememberThemeTick((4000 / speed.coerceIn(0.2f, 6f)).toInt(), reduceMotion)
    val density = LocalDensity.current
    val ampPx = with(density) { amplitude.toPx() }
    val phase = ((0.5f + 0.5f * sin(tick * 2f * PI)) * ampPx).toFloat()
    this.graphicsLayer { translationY = phase }
}

// ============================================================================
// 4. STAGGERED REVEAL (list items fade/slide in one after another)
// ============================================================================

/** Reveals the decorated element with a small delay based on [index]. */
@Composable
fun Modifier.staggeredReveal(
    index: Int,
    delayMs: Int = 40,
    duration: Int = AnimDur.Normal,
    reduceMotion: Boolean = false
): Modifier = if (reduceMotion) this else {
    val alpha by animateFloatAsState(
        targetValue = 1f,
        animationSpec = tween(durationMillis = duration, delayMillis = index * delayMs, easing = AnimEasing),
        label = "staggered_alpha_$index"
    )
    val y by animateFloatAsState(
        targetValue = 0f,
        animationSpec = tween(durationMillis = duration, delayMillis = index * delayMs, easing = AnimEasing),
        label = "staggered_y_$index"
    )
    this.graphicsLayer { this@graphicsLayer.alpha = alpha; translationY = y }
}

// ============================================================================
// 5. PAGE / WINDOW TRANSITION (cross-fade between screens/tabs)
// ============================================================================

/** Cross-fades content when [screenKey] changes instead of an abrupt cut. */
@Composable
fun PageTransition(
    screenKey: Any,
    body: @Composable () -> Unit
) {
    AnimatedContent(screenKey) {
        body()
    }
}

// ============================================================================
// 6. ANIMATED BUTTON (clickable + Material ripple press feedback)
// ============================================================================

@Composable
fun AnimatedButton(
    onClick: () -> Unit,
    enabled: Boolean = true,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    Box(
        modifier
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp)
    ) {
        content()
    }
}

// ============================================================================
// 7. NAV ICON WITH FLOAT + PULSE (replacement for plain nav icons)
// ============================================================================

/** A bottom-nav icon that floats and pulses when selected, themed per engine. */
@Composable
fun AnimatedNavIcon(
    painter: androidx.compose.ui.graphics.painter.Painter,
    contentDescription: String?,
    selected: Boolean,
    size: Dp = 26.dp,
    tint: Color,
    animKind: String = "OFF",
    animSpeed: Float = 1f,
    reduceMotion: Boolean = false
) {
    val scale by animateFloatAsState(
        targetValue = if (selected) 1.16f else 1f,
        animationSpec = tween(durationMillis = AnimDur.Normal),
        label = "nav_icon_scale"
    )
    val iconSize = if (selected) (size + 4.dp) else size
    Icon(
        painter = painter,
        contentDescription = contentDescription,
        tint = tint,
        modifier = Modifier
            .size(iconSize)
            .floating(amplitude = 4.dp, speed = animSpeed, reduceMotion = reduceMotion)
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .folderAnim(animKind, animSpeed, reduceMotion)
    )
}
