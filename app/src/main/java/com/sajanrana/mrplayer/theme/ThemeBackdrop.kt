package com.sajanrana.mrplayer.theme

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.ImageShader
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.asImageBitmap
import kotlin.random.Random

private fun makeBackdropGrain(): Bitmap {
    val size = 128
    val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
    val c = Canvas(bmp)
    val p = Paint(Paint.ANTI_ALIAS_FLAG)
    val rnd = Random(0x51A7)
    repeat(size * 4) {
        p.color = if (rnd.nextBoolean()) 0x10FFFFFF else 0x0E000000
        c.drawCircle(rnd.nextInt(size).toFloat(), rnd.nextInt(size).toFloat(),
            rnd.nextFloat() * 1.8f + 0.4f, p)
    }
    return bmp
}

/**
 * App-wide ambient backdrop used by every screen. Renders a real multi-layer
 * environment per theme: vertical base gradient, two colored light blooms,
 * a top specular light, a bottom depth shade, and fine grain texture — with a
 * slow drift animation controlled by the active theme's animationSpeed.
 */
@Composable
fun ThemeBackdrop(theme: ResolvedTheme, modifier: Modifier = Modifier) {
    val grain = remember { makeBackdropGrain().asImageBitmap() }
    val enabled = !theme.reduceMotion && theme.animationSpeed > 0.01f
    val phase = if (enabled) {
        val t = rememberInfiniteTransition(label = "theme-backdrop")
        val duration = (9000f / theme.animationSpeed.coerceIn(0.25f, 2.5f)).toInt().coerceAtLeast(1200)
        t.animateFloat(0f, 1f, infiniteRepeatable(tween(duration), RepeatMode.Reverse), label = "phase").value
    } else 0.5f

    Box(modifier.fillMaxSize().drawBehind {
        val w = size.width
        val h = size.height
        val drift = (phase - 0.5f) * 0.12f

        // 1) Base vertical gradient (theme canvas → surface).
        drawRect(Brush.verticalGradient(listOf(theme.background, theme.surface, theme.background)))

        // 2) Ambient colored blooms (primary + accent), softly moving.
        drawRect(Brush.radialGradient(
            listOf(theme.primary.copy(alpha = 0.16f), Color.Transparent),
            center = Offset(w * (0.22f + drift), h * 0.18f),
            radius = (maxOf(w, h) * 0.95f).coerceAtLeast(1f)
        ))
        drawRect(Brush.radialGradient(
            listOf(theme.accent.copy(alpha = 0.12f), Color.Transparent),
            center = Offset(w * (0.82f - drift), h * 0.78f),
            radius = (maxOf(w, h) * 0.85f).coerceAtLeast(1f)
        ))

        // 3) Pseudo-3D lighting: top-left specular, bottom-right depth shade.
        drawRect(Brush.radialGradient(
            listOf(Color.White.copy(alpha = 0.08f), Color.Transparent),
            center = Offset(w * 0.1f, h * 0.05f),
            radius = (maxOf(w, h) * 0.8f).coerceAtLeast(1f)
        ))
        drawRect(Brush.radialGradient(
            listOf(theme.primary.copy(alpha = 0.12f), Color.Transparent),
            center = Offset(w * 0.92f, h * 0.96f),
            radius = (maxOf(w, h) * 0.8f).coerceAtLeast(1f)
        ))

        // 4) Fine grain texture, subtle and tiled.
        drawRect(
            brush = ShaderBrush(ImageShader(grain, TileMode.Repeated, TileMode.Repeated)),
            alpha = 0.035f
        )
    })
}
