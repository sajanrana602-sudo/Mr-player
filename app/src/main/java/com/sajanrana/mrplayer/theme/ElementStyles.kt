package com.sajanrana.mrplayer.theme

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.padding
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.ImageShader
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asComposePath
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.sajanrana.mrplayer.ui.theme.LocalResolvedTheme
import com.sajanrana.mrplayer.theme.realLiquidGlassSurface
import org.json.JSONObject
import kotlin.random.Random

/**
 * Per-element customization used by the three inbuilt custom themes
 * (Full Neon Glow, Glass Frosty, Naughty). Every element can be
 * enabled/disabled and its intensity (0..2) and color adjusted from A to Z.
 */
data class ElementStyle(
    val id: String,
    val enabled: Boolean = false,
    val intensity: Float = 0f,
    val color: Long = 0L // 0 = use theme accent
)

/** A-Z catalog of every customizable UI element. Sorted by label. */
object ElementCatalog {
    val ALL: List<Pair<String, String>> = listOf(
        "admin_panel" to "Admin panel",
        "body_text" to "Body text",
        "bottom_navigation" to "Bottom navigation",
        "buttons" to "Buttons",
        "cards" to "Cards",
        "checkboxes" to "Checkboxes",
        "chips" to "Chips / filters",
        "file_rows" to "File rows",
        "folder_icons" to "Folder icons",
        "folder_names" to "Folder names",
        "folder_rows" to "Folder rows",
        "headings" to "Headings",
        "icons" to "Icons",
        "list_rows" to "List rows",
        "music_rows" to "Music rows",
        "nav_labels" to "Nav labels",
        "player_controls" to "Player controls",
        "player_seekbar" to "Player seek bar",
        "search_bar" to "Search bar",
        "section_titles" to "Section titles",
        "selection_bar" to "Selection bar",
        "settings_rows" to "Settings rows",
        "sliders" to "Sliders",
        "switches" to "Switches",
        "thumbnails" to "Thumbnails",
        "toolbars" to "Toolbars"
    ).sortedBy { it.second }

    val BY_ID: Map<String, String> = ALL.toMap()
}

/** One-tap defaults so enabling a theme instantly shows a full effect. */
fun defaultElementSeed(themeId: String): Map<String, ElementStyle> = when (themeId) {
    "neon_glow_custom" -> seed(
        0xFF00FFF0,
        mapOf(
            "folder_icons" to 1.6f, "folder_names" to 1.1f, "folder_rows" to 0.9f,
            "bottom_navigation" to 1.3f, "nav_labels" to 1.1f, "section_titles" to 1.2f,
            "headings" to 1.1f, "buttons" to 1.0f, "chips" to 0.8f, "cards" to 0.8f,
            "thumbnails" to 0.7f, "search_bar" to 0.9f, "icons" to 1.0f,
            "list_rows" to 0.6f, "music_rows" to 0.6f, "settings_rows" to 0.6f
        )
    )
    "glass_frosty_custom" -> seed(
        0xFFE3F2FD,
        mapOf(
            "cards" to 1.4f, "list_rows" to 1.2f, "folder_rows" to 1.2f,
            "settings_rows" to 1.2f, "file_rows" to 1.2f, "music_rows" to 1.2f,
            "search_bar" to 1.2f, "chips" to 1.0f, "buttons" to 1.0f,
            "bottom_navigation" to 1.4f, "selection_bar" to 1.0f,
            "section_titles" to 0.8f, "headings" to 0.8f, "thumbnails" to 0.9f
        )
    )
    "naughty_custom" -> seed(
        0xFFFF2D78,
        mapOf(
            "folder_icons" to 1.4f, "folder_names" to 1.0f, "folder_rows" to 0.8f,
            "headings" to 1.0f, "section_titles" to 1.0f, "buttons" to 0.8f,
            "bottom_navigation" to 0.9f, "nav_labels" to 0.8f, "cards" to 0.7f,
            "thumbnails" to 0.9f, "search_bar" to 0.7f, "chips" to 0.6f
        )
    )
    "animation_showcase" -> seed(
        0xFF7C4DFF,
        mapOf(
            "folder_icons" to 1.3f, "folder_names" to 0.9f, "folder_rows" to 0.7f,
            "bottom_navigation" to 1.2f, "nav_labels" to 1.0f, "icons" to 1.2f,
            "headings" to 1.0f, "section_titles" to 1.1f, "buttons" to 0.9f,
            "cards" to 0.8f, "thumbnails" to 1.0f, "search_bar" to 0.8f, "chips" to 0.7f
        )
    )
    "touch_responsive" -> seed(
        0xFF00E5FF,
        mapOf(
            "folder_icons" to 1.2f, "folder_names" to 0.9f, "folder_rows" to 0.8f,
            "bottom_navigation" to 1.2f, "nav_labels" to 0.9f, "icons" to 1.1f,
            "headings" to 0.9f, "section_titles" to 1.0f, "buttons" to 0.9f,
            "cards" to 0.8f, "thumbnails" to 0.9f, "search_bar" to 0.8f, "chips" to 0.7f
        )
    )
    "watery_glass" -> seed(
        0xFF80DEEA,
        mapOf(
            "cards" to 1.4f, "list_rows" to 1.2f, "folder_rows" to 1.2f,
            "settings_rows" to 1.2f, "file_rows" to 1.2f, "music_rows" to 1.2f,
            "search_bar" to 1.2f, "chips" to 1.0f, "buttons" to 1.0f,
            "bottom_navigation" to 1.4f, "selection_bar" to 1.0f,
            "folder_icons" to 1.1f, "folder_names" to 0.9f,
            "section_titles" to 0.8f, "headings" to 0.8f, "thumbnails" to 1.0f
        )
    )
    "ambiance_match" -> seed(
        0xFFFF6EC7,
        mapOf(
            "folder_icons" to 1.2f, "folder_names" to 1.0f, "folder_rows" to 0.8f,
            "bottom_navigation" to 1.2f, "nav_labels" to 1.0f, "icons" to 1.0f,
            "headings" to 1.0f, "section_titles" to 1.1f, "buttons" to 0.9f,
            "cards" to 0.8f, "thumbnails" to 0.9f, "search_bar" to 0.8f, "chips" to 0.7f
        )
    )
    else -> emptyMap()
}

private fun seed(color: Long, values: Map<String, Float>): Map<String, ElementStyle> =
    values.map { (id, intensity) -> id to ElementStyle(id, true, intensity, color) }.toMap()

/**
 * JSON layout: {"themes": {"neon_glow_custom": {"folder_icons": {"e":1,"i":1.6,"c":0}}}}
 */
fun parseElementConfig(json: String): Map<String, Map<String, ElementStyle>> {
    if (json.isBlank()) return emptyMap()
    return runCatching {
        val root = JSONObject(json)
        val themes = root.optJSONObject("themes") ?: return emptyMap()
        val result = mutableMapOf<String, Map<String, ElementStyle>>()
        themes.keys().forEach { themeId ->
            val themeObj = themes.optJSONObject(themeId)
            if (themeObj != null) {
                val styles = mutableMapOf<String, ElementStyle>()
                themeObj.keys().forEach { id ->
                    val o = themeObj.getJSONObject(id)
                    styles[id] = ElementStyle(
                        id = id,
                        enabled = o.optInt("e", 1) == 1,
                        intensity = o.optDouble("i", 0.0).toFloat(),
                        color = o.optLong("c", 0L)
                    )
                }
                result[themeId] = styles
            }
        }
        result
    }.getOrDefault(emptyMap())
}

fun serializeElementConfig(all: Map<String, Map<String, ElementStyle>>): String {
    val root = JSONObject()
    val themes = JSONObject()
    all.forEach { (themeId, styles) ->
        val themeObj = JSONObject()
        styles.forEach { (id, s) ->
            val o = JSONObject()
            o.put("e", if (s.enabled) 1 else 0)
            o.put("i", s.intensity.toDouble())
            o.put("c", s.color)
            themeObj.put(id, o)
        }
        themes.put(themeId, themeObj)
    }
    root.put("themes", themes)
    return root.toString()
}

/**
 * Resolves the style map for the active theme: the one-tap seed provides the
 * defaults and any saved per-element customization is merged over it, so
 * editing a single element never wipes the seeded effects of all the others.
 */
fun stylesForTheme(all: Map<String, Map<String, ElementStyle>>, themeId: String): Map<String, ElementStyle> {
    val seed = defaultElementSeed(themeId)
    val saved = all[themeId] ?: return seed
    return seed + saved
}

/** Colour used for an element (custom color or theme accent). */
@Composable
@ReadOnlyComposable
fun elementColor(style: ElementStyle, fallback: Color): Color =
    if (style.color != 0L) Color(style.color) else fallback

/**
 * Content elements (text, glyphs, thumbnails, native controls): never draw a
 * box, border, background or shadow behind them. Only their host container
 * (row / card / bar) carries the theme surface.
 */
private val PLAIN_ELEMENTS = setOf(
    "body_text", "folder_names", "headings", "section_titles", "nav_labels", "admin_panel",
    "icons", "folder_icons", "thumbnails", "checkboxes", "sliders", "switches",
    "player_seekbar",
    // Frosty: slider / switch rows must NOT carry the snow-card PNG behind them —
    // it stretched the icicle cap into a horizontal band across the whole row.
    // They get a plain translucent scrim instead (handled by AccentSlider/SwitchRow).
    "settings_rows"
)

/**
 * Soft, clipped-free illumination drawn behind a container. Unlike
 * Modifier.shadow(clip = false), this never paints a dark rectangular box
 * around rows/icons — the radial falloff fades to transparent at the bounds.
 */
private fun Modifier.softGlow(color: Color, intensity: Float): Modifier = composed {
    val i = intensity.coerceIn(0f, 2f)
    val core = (0.08f + 0.14f * i).coerceAtMost(0.48f)
    val halo = (0.04f + 0.08f * i).coerceAtMost(0.28f)
    this.drawBehind {
        val center = Offset(size.width / 2f, size.height / 2f)
        val radius = (maxOf(size.width, size.height) / 2f).coerceAtLeast(1f)
        // Layer 1: bright core close to the control.
        drawRect(
            brush = Brush.radialGradient(
                listOf(color.copy(alpha = core), Color.Transparent),
                center = center, radius = radius
            )
        )
        // Layer 2: wide, soft environmental spill.
        drawRect(
            brush = Brush.radialGradient(
                listOf(color.copy(alpha = halo), Color.Transparent),
                center = center, radius = radius * 1.7f
            )
        )
    }
}

/** Cached micro-grain texture, generated once per theme palette. */
private fun makeTextureBitmap(): Bitmap {
    val size = 96
    val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bmp)
    val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    val rnd = Random(0x4D52)
    repeat(size * 3) {
        val x = rnd.nextInt(size).toFloat()
        val y = rnd.nextInt(size).toFloat()
        val light = rnd.nextBoolean()
        paint.color = if (light) 0x14FFFFFF else 0x12000000
        canvas.drawCircle(x, y, rnd.nextFloat() * 1.6f + 0.4f, paint)
    }
    return bmp
}

/**
 * Signature edge treatments (clipped, hollow — never a solid block):
 * NEON_OUTLINE = bright colored tube + outer halo, no fill.
 * GLOW = layered soft aura + bright rim.
 * FROSTY_GLASS = icy highlight edge.
 */
private fun Modifier.signatureEdge(shape: Shape, color: Color, arch: ThemeArchetype, intensity: Float): Modifier = composed {
    val i = intensity.coerceIn(0f, 2f)
    this.clip(shape).drawBehind {
        val outline = shape.createOutline(size, layoutDirection, this)
        fun stroke(color: Color, width: androidx.compose.ui.unit.Dp) {
            val w = width.toPx()
            when (outline) {
                is androidx.compose.ui.graphics.Outline.Rectangle -> drawRect(
                    color, style = Stroke(width = w)
                )
                is androidx.compose.ui.graphics.Outline.Rounded -> {
                    // Fallback: uniform corner from the shape's own radius via outline rect.
                    drawRoundRect(
                        color, style = Stroke(width = w),
                        cornerRadius = androidx.compose.ui.geometry.CornerRadius(12.dp.toPx())
                    )
                }
                is androidx.compose.ui.graphics.Outline.Generic -> drawPath(
                    outline.path, color, style = Stroke(width = w)
                )
            }
        }
        when (arch) {
            ThemeArchetype.NEON_OUTLINE -> {
                // Outer halo (wide, faint) then crisp tube stroke. Hollow: no fill.
                stroke(color.copy(alpha = (0.10f + 0.10f * i).coerceAtMost(0.38f)), (3f + 2f * i).dp)
                stroke(color.copy(alpha = (0.45f + 0.25f * i).coerceAtMost(0.95f)), 1.4.dp)
                stroke(Color.White.copy(alpha = 0.25f), 0.7.dp)
            }
            ThemeArchetype.GLOW -> {
                stroke(color.copy(alpha = (0.14f + 0.12f * i).coerceAtMost(0.42f)), 2.2.dp)
                stroke(color.copy(alpha = (0.35f + 0.2f * i).coerceAtMost(0.8f)), 1.0.dp)
            }
            ThemeArchetype.FROSTY_GLASS -> {
                stroke(Color.White.copy(alpha = (0.20f + 0.12f * i).coerceAtMost(0.45f)), 1.0.dp)
            }
            else -> Unit
        }
    }
}

/** Small icicle teeth hanging from the top edge (frosty containers only). */
private fun Modifier.frostIcicles(color: Color, intensity: Float): Modifier = composed {
    val i = intensity.coerceIn(0f, 2f)
    this.clip(shape = androidx.compose.foundation.shape.RoundedCornerShape(28.dp)).drawBehind {
        val count = (size.width / 46.dp.toPx()).toInt().coerceIn(3, 14)
        val step = size.width / count.coerceAtLeast(1)
        val path = androidx.compose.ui.graphics.Path()
        for (k in 0 until count) {
            val x = step * k
            val len = (7f + (k % 3) * 4f + 4f * i).dp.toPx()
            path.moveTo(x, 0f)
            path.lineTo(x + step * 0.28f, len)
            path.lineTo(x + step * 0.56f, 0f)
            path.close()
            drawPath(path, Color.White.copy(alpha = (0.10f + 0.06f * i).coerceAtMost(0.30f)))
            path.reset()
        }
    }
}

/** Thin bright ice border for frosty folder cards (clipped, hollow). */
private fun Modifier.frostyCardBorder(shape: Shape): Modifier = composed {
    this.clip(shape).drawBehind {
        val outline = shape.createOutline(size, layoutDirection, this)
        fun stroke(color: Color, width: androidx.compose.ui.unit.Dp) {
            val w = width.toPx()
            when (outline) {
                is androidx.compose.ui.graphics.Outline.Rectangle -> drawRect(
                    color, style = Stroke(width = w)
                )
                is androidx.compose.ui.graphics.Outline.Rounded -> drawRoundRect(
                    color, style = Stroke(width = w),
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(18.dp.toPx())
                )
                is androidx.compose.ui.graphics.Outline.Generic -> drawPath(
                    outline.path, color, style = Stroke(width = w)
                )
            }
        }
        // soft outer glow rim + crisp ice line (no fill, no strip)
        stroke(Color(0xFFBFE6F7).copy(alpha = 0.35f), 2.5.dp)
        stroke(Color.White.copy(alpha = 0.75f), 1.dp)
    }
}

/**
 * Universal material layer used by EVERY theme: fine grain texture, a top-left
 * specular light and a bottom-right accent-tinted depth shade (pseudo-3D).
 * No black boxes — all layers are clipped to the container shape.
 */
private fun Modifier.themeMaterial(
    shape: Shape,
    texture: ImageBitmap,
    accent: Color,
    intensity: Float
): Modifier = composed {
    val grainAlpha = (0.018f + 0.035f * intensity).coerceAtMost(0.09f)
    val depth = (0.06f + 0.06f * intensity).coerceAtMost(0.18f)
    this.clip(shape).drawBehind {
        drawRect(
            brush = ShaderBrush(ImageShader(texture, TileMode.Repeated, TileMode.Repeated)),
            alpha = grainAlpha
        )
        drawRect(
            brush = Brush.radialGradient(
                listOf(Color.White.copy(alpha = 0.12f), Color.Transparent),
                center = Offset(size.width * 0.18f, size.height * 0.10f),
                radius = (maxOf(size.width, size.height) * 0.95f).coerceAtLeast(1f)
            )
        )
        drawRect(
            brush = Brush.radialGradient(
                listOf(accent.copy(alpha = depth), Color.Transparent),
                center = Offset(size.width * 0.88f, size.height * 0.92f),
                radius = (maxOf(size.width, size.height) * 0.85f).coerceAtLeast(1f)
            )
        )
    }
}

/**
 * Applies the active theme's per-element surface effect to container elements:
 * translucent glass tint, liquid sheen, neon glow or matte surface. It never
 * draws a hard border/box (that is what made controls look like debug frames).
 */
fun Modifier.elementStyle(
    id: String,
    shape: Shape? = null,
    extraPadding: Dp = 0.dp
): Modifier = composed {
    if (id in PLAIN_ELEMENTS) {
        return@composed if (extraPadding > 0.dp) this.padding(extraPadding) else this
    }
    val theme = LocalResolvedTheme.current
    val texture = remember(theme.spec.id) { makeTextureBitmap().asImageBitmap() }
    val saved = theme.elementStyles[id]
    val engine = theme.visualEngine
    // Fallback for the built-in (non-custom) families: glass/liquid themes get a
    // translucent treatment from the global glass settings, neon themes get a
    // glow from the global neon settings — even without per-element styles.
    val arch = archetypeOf(theme)
    val fallbackIntensity = when {
        saved != null && saved.enabled && saved.intensity > 0.01f -> saved.intensity
        engine != null -> engineIntensity(engine, theme)
        arch == ThemeArchetype.FROSTY_GLASS || arch == ThemeArchetype.LIQUID ->
            if (theme.glassEnabled) theme.glassDensity else 0f
        arch == ThemeArchetype.NEON_OUTLINE || arch == ThemeArchetype.GLOW ->
            if (theme.neonAccent) theme.neonIntensity.coerceIn(0f, 2f) else 0.7f
        arch == ThemeArchetype.ANIMATION -> 0.9f
        else -> 0f
    }.coerceIn(0f, 2f)
    // PNG-backed themes must reach their surface branch even when no procedural
    // intensity is set (Frosty/Liquid/Neon come via a non-zero engine intensity).
    if (fallbackIntensity <= 0.01f && !theme.isLavaHot()) {
        return@composed if (extraPadding > 0.dp) this.padding(extraPadding) else this
    }
    val style = saved ?: ElementStyle(id, enabled = true, intensity = fallbackIntensity)
    val color = elementColor(style, theme.accent)
    val sh: Shape = shape ?: androidx.compose.foundation.shape.RoundedCornerShape(
        theme.cornerRadius.coerceIn(8.dp, 28.dp)
    )
    val i = style.intensity.takeIf { saved != null && saved.enabled }?.coerceIn(0f, 2f)
        ?: fallbackIntensity
    val base = if (extraPadding > 0.dp) Modifier.padding(extraPadding) else Modifier
    val isGlassLike = theme.spec.id == "glass_frosty_custom" ||
        theme.spec.family == ThemeFamily.GLASS || theme.spec.family == ThemeFamily.LIQUID
    val styled = when {
        theme.isLavaHot() && !(id in PLAIN_ELEMENTS) -> {
            this.then(base).lavaCardSurface(sh)
        }
        theme.isNeonGlow() && !(id in PLAIN_ELEMENTS) -> {
            this.then(base).neonCardSurface(sh)
        }
        theme.isLiquidGloss() && !(id in PLAIN_ELEMENTS) -> {
            this.then(base).liquidCardSurface(sh)
        }
        theme.isFrostyGlass() -> {
            // Snowy winter surfaces from the bundled PNGs only. The card PNG is
            // drawn as a true 9-slice, so its icicle cap keeps its shape on any
            // row width. Text gets top clearance to sit below the ice fringe.
            val clearance = if (id == "list_rows" || id == "folder_rows" || id == "cards") {
                Modifier.padding(top = 16.dp)
            } else Modifier
            this
                .then(base)
                .then(clearance)
                .frostyCardSurface(sh)
        }
        isGlassLike && theme.spec.id != "watery_glass" -> {
            // Non-frosty glass themes keep their code-drawn glass look.
            val blurK = 0.6f + 0.4f * theme.blurStrength.coerceIn(0f, 2f)
            val alpha = ((0.03f + 0.09f * i) * blurK).coerceAtMost(0.26f)
            this
                .then(base)
                .background(
                    Brush.verticalGradient(
                        listOf(
                            Color.White.copy(alpha = alpha),
                            Color.White.copy(alpha = alpha * 0.35f)
                        )
                    ),
                    sh
                )
        }
        engine == VisualEngine.CUSTOM_LIVE -> {
            this
                .then(base)
                .background(
                    Brush.verticalGradient(
                        listOf(color.copy(alpha = 0.08f * i.coerceAtMost(1f)), Color.Transparent)
                    ),
                    sh
                )
                .softGlow(color, i)
        }
        engine == VisualEngine.OBSIDIAN_CLEAN -> {
            this
                .then(base)
                .background(Color.White.copy(alpha = 0.02f), sh)
        }
        engine == VisualEngine.REAL_LIQUID_GLASS -> {
            this
                .then(base)
                .realLiquidGlassSurface(shape = sh, alpha = (0.14f + i * 0.12f).coerceIn(0.10f, 0.32f), rim = true)
        }
        else -> {
            this
                .then(base)
                .softGlow(color, i)
                .signatureEdge(sh, color,
                    if (arch == ThemeArchetype.GLOW) ThemeArchetype.GLOW else ThemeArchetype.NEON_OUTLINE, i)
        }
    }
    return@composed if (theme.isFrostyGlass() || theme.isLiquidGloss() ||
        theme.isNeonGlow() || theme.isLavaHot() || theme.isRealLiquidGlass()
    )
        styled else styled.themeMaterial(sh, texture, color, i)
}
