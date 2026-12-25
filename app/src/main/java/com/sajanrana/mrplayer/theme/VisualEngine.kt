package com.sajanrana.mrplayer.theme

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.sajanrana.mrplayer.ui.theme.LocalResolvedTheme
import kotlin.math.PI
import kotlin.math.sin

/**
 * The 6 realtime visual engines. Each one renders a genuinely different look
 * (surfaces, borders, highlights, backdrop) driven by the live sliders
 * (glass density, blur, neon intensity, animation speed, UI density).
 *
 * The engine is an explicit opt-in layer ([AppSettings.visualEngine]); the
 * legacy 10-slot theme system keeps working untouched when no engine is set.
 */
enum class VisualEngine(val id: String, val label: String, val description: String) {
    OBSIDIAN_CLEAN(
        "OBSIDIAN_CLEAN", "Obsidian Clean",
        "Deep dark, razor-sharp contrast, minimal decoration"
    ),
    FROSTED_GLASS(
        "FROSTED_GLASS", "Frosted Glass",
        "Translucent frosted surfaces with inner border sheen"
    ),
    LIQUID_GLOSS(
        "LIQUID_GLOSS", "Liquid Gloss",
        "Specular highlight band and fluid sheen"
    ),
    REAL_LIQUID_GLASS(
        "REAL_LIQUID_GLASS", "Real Liquid Glass",
        "Real liquid refraction, chromatic rim, specular depth and spring motion"
    ),
    LAVA_HOT(
        "LAVA_HOT", "Lava Hot",
        "Volcanic cracked-lava backdrop with molten glowing rims"
    ),
    NEON_GLOW(
        "NEON_GLOW", "Neon Glow",
        "Crisp accent borders with controlled outer glow"
    ),
    CUSTOM_LIVE(
        "CUSTOM_LIVE", "Custom Live",
        "Your accent color + every live slider combined"
    );

    companion object {
        val ALL: List<VisualEngine> = entries

        fun byId(id: String?): VisualEngine? = entries.firstOrNull { it.id == id }

        /** Best-matching engine for the current legacy theme (used for the selector's highlight). */
        fun fromTheme(themeId: String?): VisualEngine = when (themeId) {
            "glass_frosty_custom", "pure_glass", "animated_glass", "deep_glass", "glow_glass_neon" -> FROSTED_GLASS
            "liquid_glass", "watery_glass" -> LIQUID_GLOSS
            "real_liquid_glass" -> REAL_LIQUID_GLASS
            "lava_hot" -> LAVA_HOT
            "neon_glow_custom", "midnight_neon", "cyber_neon", "pure_neon" -> NEON_GLOW
            "soft_matte_glass", "folder", "ambiance", "cycle",
            "studio_obsidian_4k", "studio_oled_pitch" -> OBSIDIAN_CLEAN
            "studio_frosted_pro" -> FROSTED_GLASS
            "studio_liquid_hdr" -> LIQUID_GLOSS
            "studio_neon_calibrated" -> NEON_GLOW
            "studio_arctic_light" -> CUSTOM_LIVE
            "custom_live_custom", "naughty_custom", "animation_showcase", "touch_responsive", "ambiance_match", "fully_custom" -> CUSTOM_LIVE
            else -> OBSIDIAN_CLEAN
        }
    }
}

/** Accent presets for the single-line accent chips. */
object AccentPalette {
    val ALL: List<Pair<String, Long>> = listOf(
        "Cyan" to 0xFF00E5FFL,
        "Blue" to 0xFF448AFFL,
        "Pink" to 0xFFFF2D78L,
        "Green" to 0xFF39FF14L,
        "Amber" to 0xFFFFC400L,
        "Violet" to 0xFFB388FFL
    )
}

/** Linear ARGB blend used for engine surface tints. */
fun blendArgb(base: Long, other: Long, t: Float): Long {
    val tt = t.coerceIn(0f, 1f)
    val ar = (base shr 16) and 0xFF
    val ag = (base shr 8) and 0xFF
    val ab = base and 0xFF
    val br = (other shr 16) and 0xFF
    val bg = (other shr 8) and 0xFF
    val bb = other and 0xFF
    val r = (ar + (br - ar) * tt).toInt().coerceIn(0, 255)
    val g = (ag + (bg - ag) * tt).toInt().coerceIn(0, 255)
    val b = (ab + (bb - ab) * tt).toInt().coerceIn(0, 255)
    return 0xFF000000L or (r.toLong() shl 16) or (g.toLong() shl 8) or b.toLong()
}

/** Surface color for an engine (small, readable tints only). */
fun engineSurface(base: Long, accent: Long, engine: VisualEngine): Long = when (engine) {
    VisualEngine.OBSIDIAN_CLEAN -> blendArgb(base, 0xFF000000, 0.22f)
    VisualEngine.FROSTED_GLASS -> blendArgb(base, 0xFFFFFFFF, 0.06f)
    VisualEngine.LIQUID_GLOSS -> blendArgb(base, accent, 0.10f)
    VisualEngine.NEON_GLOW -> blendArgb(base, 0xFF000000, 0.28f)
    VisualEngine.REAL_LIQUID_GLASS -> blendArgb(base, 0xFFBFEFFF, 0.10f)
    VisualEngine.LAVA_HOT -> blendArgb(base, 0xFFFF3D00, 0.10f)
    VisualEngine.CUSTOM_LIVE -> blendArgb(base, accent, 0.14f)
}

/**
 * Effective per-element intensity for an engine, fed by the realtime sliders.
 * Used when a theme has no saved per-element style.
 */
fun engineIntensity(engine: VisualEngine, theme: ResolvedTheme): Float = when (engine) {
    VisualEngine.OBSIDIAN_CLEAN -> 0.15f
    VisualEngine.FROSTED_GLASS -> if (theme.glassEnabled) theme.glassDensity.coerceIn(0f, 1f) else 0f
    VisualEngine.LIQUID_GLOSS -> if (theme.glassEnabled) theme.glassDensity.coerceIn(0f, 1f) else 0f
    VisualEngine.NEON_GLOW -> if (theme.neonAccent) theme.neonIntensity.coerceIn(0f, 2f) else 0f
    VisualEngine.REAL_LIQUID_GLASS -> 0.85f
    VisualEngine.LAVA_HOT -> 0.10f
    VisualEngine.CUSTOM_LIVE -> if (theme.glassEnabled) {
        (theme.glassDensity.coerceIn(0f, 1f) * 0.6f + theme.neonIntensity.coerceIn(0f, 2f) * 0.2f)
    } else theme.neonIntensity.coerceIn(0f, 2f) * 0.35f
}.coerceIn(0f, 2f)

/**
 * Full-screen engine backdrop (behind all content). Cheap Canvas drawing driven
 * by a single looping tick; respects reduce-motion and animation speed.
 */
@Composable
fun VisualEngineLayer(engine: VisualEngine, modifier: Modifier = Modifier) {
    val theme = LocalResolvedTheme.current
    val speed = (theme.animationSpeed.takeIf { it > 0f } ?: 1f).coerceIn(0.25f, 2.5f)
    val tick = rememberThemeTick((if (engine == VisualEngine.OBSIDIAN_CLEAN) 60_000 else 9000 / speed).toInt(), theme.reduceMotion)
    val accent = theme.accent
    val glass = theme.glassDensity.coerceIn(0f, 1f)
    val neon = theme.neonIntensity.coerceIn(0f, 2f)

    Canvas(modifier) {
        val w = size.width
        val h = size.height
        when (engine) {
            VisualEngine.OBSIDIAN_CLEAN -> {
                drawRect(
                    Brush.verticalGradient(
                        listOf(Color(0xFF050608), theme.background, Color(0xFF020304))
                    )
                )
            }
            VisualEngine.FROSTED_GLASS -> {
                drawRect(
                    Brush.verticalGradient(
                        listOf(Color(0xFF0B1220), theme.background, Color(0xFF070A10))
                    )
                )
                for (i in 0 until 3) {
                    val px = ((i * 0.37f + tick * 0.12f * (i + 1)) % 1.3f - 0.15f) * w
                    val py = h * (0.18f + i * 0.26f) + sin(2.0 * PI * (tick + i * 0.2)).toFloat() * 30.dp.toPx()
                    drawOval(
                        Color.White.copy(alpha = 0.05f + 0.05f * glass),
                        topLeft = Offset(px - 160.dp.toPx(), py - 60.dp.toPx()),
                        size = Size(320.dp.toPx(), 120.dp.toPx())
                    )
                }
                drawRect(Brush.verticalGradient(listOf(Color.Transparent, Color.White.copy(alpha = 0.03f + glass * 0.03f))))
            }
            // Liquid Gloss is drawn from PNGs by ThemeBackdrop, not here.
            VisualEngine.LIQUID_GLOSS -> Unit
            // Real Liquid Glass backdrop is drawn by ThemeBackdrop (Compose native).
            VisualEngine.REAL_LIQUID_GLASS -> Unit
            // Neon Glow is drawn from PNGs by ThemeBackdrop, not here.
            VisualEngine.NEON_GLOW -> Unit
            VisualEngine.LAVA_HOT -> Unit
            VisualEngine.CUSTOM_LIVE -> {
                drawRect(
                    Brush.verticalGradient(
                        listOf(theme.background, theme.surface, Color(0xFF03060B))
                    )
                )
                for (i in 0 until 4) {
                    val px = ((i * 0.27f + tick * (0.4f + i * 0.15f)) % 1.2f - 0.1f) * w
                    val py = h * (0.15f + (i % 4) * 0.22f) +
                        sin(2.0 * PI * (tick + i * 0.25)).toFloat() * 36.dp.toPx()
                    drawCircle(
                        (if (i % 2 == 0) theme.primary else accent).copy(alpha = 0.10f + glass * 0.05f),
                        radius = (150 + i * 40).dp.toPx(),
                        center = Offset(px, py)
                    )
                }
                val sheenY = ((tick * 1.4f) % 1.3f - 0.15f) * h
                drawRect(
                    Brush.verticalGradient(
                        listOf(Color.Transparent, Color.White.copy(alpha = 0.03f + glass * 0.04f), Color.Transparent),
                        startY = sheenY - 120.dp.toPx(), endY = sheenY + 120.dp.toPx()
                    ),
                    topLeft = Offset(0f, sheenY - 120.dp.toPx()),
                    size = Size(w, 240.dp.toPx())
                )
            }
        }
    }
}
