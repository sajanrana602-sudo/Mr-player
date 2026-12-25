package com.sajanrana.mrplayer.theme

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.sin
import kotlin.random.Random

/** Signature visual archetype for a theme — drives backdrop, borders and motion. */
enum class ThemeArchetype {
    NEON_OUTLINE, GLOW, FROSTY_GLASS, ANIMATION, LIQUID, MATTE, AMBIANCE, OBSIDIAN, CUSTOM
}

/** Classifies every theme (incl. studio) into one unmistakable signature look. */
fun archetypeOf(theme: ResolvedTheme): ThemeArchetype {
    if (theme.spec.id == "animation_showcase") return ThemeArchetype.ANIMATION
    val engine = theme.visualEngine ?: VisualEngine.fromTheme(theme.spec.id)
    return when (engine) {
        VisualEngine.NEON_GLOW -> ThemeArchetype.NEON_OUTLINE
        VisualEngine.FROSTED_GLASS -> ThemeArchetype.FROSTY_GLASS
        VisualEngine.LIQUID_GLOSS -> ThemeArchetype.LIQUID
        VisualEngine.REAL_LIQUID_GLASS -> ThemeArchetype.LIQUID
        VisualEngine.OBSIDIAN_CLEAN -> ThemeArchetype.OBSIDIAN
        VisualEngine.LAVA_HOT -> ThemeArchetype.CUSTOM
        VisualEngine.CUSTOM_LIVE -> when {
            theme.spec.id == "ambiance_match" || theme.spec.family == ThemeFamily.AMBIANCE ->
                ThemeArchetype.AMBIANCE
            theme.spec.id == "animation_showcase" -> ThemeArchetype.ANIMATION
            else -> if (theme.spec.family == ThemeFamily.NEON) ThemeArchetype.GLOW
                    else ThemeArchetype.CUSTOM
        }
    }
}

/** 0..1 loop driven by settings animation speed; static mid-point when reduced. */
@Composable
fun rememberArchetypeTick(speed: Float, reduceMotion: Boolean): Float {
    val transition = rememberInfiniteTransition(label = "archetype_tick")
    val duration = if (reduceMotion || speed <= 0.01f) 60_000
        else (9000f / speed.coerceIn(0.25f, 2.5f)).toInt().coerceIn(1200, 60_000)
    return transition.animateFloat(
        0f, 1f,
        infiniteRepeatable(tween(duration, easing = LinearEasing), RepeatMode.Restart),
        label = "archetype_phase"
    ).value
}

/** Neon tubing / glow aura / liquid shimmer ambience per archetype. */
@Composable
fun ArchetypeLayer(theme: ResolvedTheme, modifier: Modifier = Modifier) {
    val arch = remember(theme.spec.id, theme.visualEngine) { archetypeOf(theme) }
    if (arch == ThemeArchetype.FROSTY_GLASS) {
        FrostyGlassBackdrop(null, modifier)
        return
    }
    val tick = rememberArchetypeTick(theme.animationSpeed, theme.reduceMotion)
    val accent = theme.accent
    val neon = theme.neonIntensity.coerceIn(0f, 2f)
    val glass = theme.glassDensity.coerceIn(0f, 1f)

    Canvas(modifier.fillMaxSize()) {
        when (arch) {
            // Neon Glow is drawable-backed (NeonGlow.kt) — no Canvas glow.
            ThemeArchetype.NEON_OUTLINE -> Unit
            ThemeArchetype.GLOW -> GlowBackdrop(tick, accent, neon, theme.primary)
            ThemeArchetype.ANIMATION -> AnimationBackdrop(tick, accent, theme.primary)
            ThemeArchetype.LIQUID -> LiquidBackdrop(tick, accent, glass)
            ThemeArchetype.MATTE -> MatteBackdrop(theme)
            ThemeArchetype.OBSIDIAN -> ObsidianBackdrop(theme)
            ThemeArchetype.AMBIANCE -> AmbianceBackdrop(tick, theme.primary, accent)
            ThemeArchetype.CUSTOM -> CustomBackdrop(tick, theme.primary, accent, glass, neon)
            ThemeArchetype.FROSTY_GLASS -> Unit
        }
    }
}

private fun DrawScope.GlowBackdrop(tick: Float, accent: Color, neon: Float, secondary: Color) {
    val pulse = 0.85f + 0.15f * sin(2.0 * PI * tick * 2.0).toFloat()
    for (i in 0 until 3) {
        val c = if (i % 2 == 0) accent else secondary
        val cx = size.width * (0.22f + 0.28f * i)
        val cy = size.height * (0.22f + 0.24f * i)
        drawCircle(c.copy(alpha = (0.07f + 0.05f * neon) * pulse),
            radius = (190 + i * 55).dp.toPx(), center = Offset(cx, cy))
    }
}

private fun DrawScope.AnimationBackdrop(tick: Float, accent: Color, primary: Color) {
    val bandY = (((tick * 1.6f) % 1.4f) - 0.2f) * size.height
    drawRect(
        Brush.verticalGradient(
            listOf(Color.Transparent, accent.copy(alpha = 0.09f),
                Color.White.copy(alpha = 0.05f), Color.Transparent),
            startY = bandY - 170.dp.toPx(), endY = bandY + 170.dp.toPx()
        ),
        topLeft = Offset(0f, bandY - 170.dp.toPx()),
        size = Size(size.width, 340.dp.toPx())
    )
    for (i in 0 until 4) {
        val px = ((i * 0.27f + tick * (0.4f + i * 0.15f)) % 1.2f - 0.1f) * size.width
        val py = size.height * (0.15f + (i % 4) * 0.22f) +
            sin(2.0 * PI * (tick + i * 0.25)).toFloat() * 36.dp.toPx()
        drawCircle((if (i % 2 == 0) primary else accent).copy(alpha = 0.08f),
            radius = (150 + i * 40).dp.toPx(), center = Offset(px, py))
    }
}

private fun DrawScope.LiquidBackdrop(tick: Float, accent: Color, glass: Float) {
    val bandY = (((tick * 1.4f) % 1.35f) - 0.17f) * size.height
    drawRect(
        Brush.verticalGradient(
            listOf(Color.Transparent, accent.copy(alpha = 0.08f + glass * 0.07f),
                Color.White.copy(alpha = 0.05f + glass * 0.04f), Color.Transparent),
            startY = bandY - 160.dp.toPx(), endY = bandY + 160.dp.toPx()
        ),
        topLeft = Offset(0f, bandY - 160.dp.toPx()),
        size = Size(size.width, 320.dp.toPx())
    )
}

private fun DrawScope.MatteBackdrop(theme: ResolvedTheme) {
    drawRect(Brush.radialGradient(
        listOf(Color(0xFF6B5E52).copy(alpha = 0.10f), Color.Transparent),
        center = Offset(size.width * 0.3f, size.height * 0.15f), radius = size.width * 0.9f))
}

private fun DrawScope.ObsidianBackdrop(theme: ResolvedTheme) {
    drawRect(Brush.verticalGradient(listOf(
        theme.background, Color.Black
    )))
}

private fun DrawScope.AmbianceBackdrop(tick: Float, primary: Color, accent: Color) {
    val drift = (tick - 0.5f) * 0.14f
    drawCircle(primary.copy(alpha = 0.10f), radius = size.width * 0.45f,
        center = Offset(size.width * (0.25f + drift), size.height * 0.2f))
    drawCircle(accent.copy(alpha = 0.08f), radius = size.width * 0.4f,
        center = Offset(size.width * (0.8f - drift), size.height * 0.8f))
}

private fun DrawScope.CustomBackdrop(tick: Float, primary: Color, accent: Color, glass: Float, neon: Float) {
    val pulse = 0.8f + 0.2f * sin(2.0 * PI * tick * 2.0).toFloat()
    drawCircle(primary.copy(alpha = (0.08f + glass * 0.05f) * pulse),
        radius = size.width * 0.5f, center = Offset(size.width * 0.25f, size.height * 0.2f))
    drawCircle(accent.copy(alpha = (0.06f + neon * 0.03f) * pulse),
        radius = size.width * 0.45f, center = Offset(size.width * 0.8f, size.height * 0.82f))
}
