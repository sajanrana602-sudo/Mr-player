package com.sajanrana.mrplayer.theme

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.sajanrana.mrplayer.ui.theme.LocalResolvedTheme
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

// ---------------------------------------------------------------------------
// Shared helpers
// ---------------------------------------------------------------------------

/** A 0..1 looping tick used by all theme animations (respects reduce-motion). */
@Composable
fun rememberThemeTick(durationMs: Int, reduceMotion: Boolean): Float {
    val transition = rememberInfiniteTransition(label = "theme_tick")
    val duration = (if (reduceMotion) 60_000 else durationMs.coerceIn(600, 60_000))
    val value = transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(duration, easing = LinearEasing)),
        label = "theme_tick_value"
    )
    return value.value
}

private fun wrap(v: Float, m: Float): Float = ((v % m) + m) % m

private fun phase(p: Float, cycles: Float, offset: Float): Float =
    sin(2.0 * PI * (p * cycles + offset)).toFloat()

private data class Particle(
    val x: Float, val y: Float, val size: Float,
    val phase: Float, val speed: Float, val tint: Int
)

private fun buildParticles(count: Int, seed: Int = 7): List<Particle> {
    val rnd = kotlin.random.Random(seed)
    return List(count) {
        Particle(
            x = rnd.nextFloat(),
            y = rnd.nextFloat(),
            size = 1.5f + rnd.nextFloat() * 4f,
            phase = rnd.nextFloat(),
            speed = 0.5f + rnd.nextFloat(),
            tint = rnd.nextInt(4)
        )
    }
}

// ---------------------------------------------------------------------------
// Touch events (shared between the observer on the root and the layer)
// ---------------------------------------------------------------------------

class TouchPoint(val x: Float, val y: Float, val startMs: Long, val seed: Float)

class TouchFx {
    val points = mutableStateListOf<TouchPoint>()
    fun add(x: Float, y: Float) {
        points.add(
            TouchPoint(
                x, y,
                android.os.SystemClock.elapsedRealtime(),
                kotlin.random.Random.nextFloat()
            )
        )
        while (points.size > 6) points.removeAt(0)
    }
}

/**
 * Observes taps anywhere on the screen (even on top of items) WITHOUT
 * consuming them, so all normal clicks keep working.
 */
fun Modifier.touchObserver(fx: TouchFx?, enabled: Boolean): Modifier {
    if (fx == null || !enabled) return this
    return this.pointerInput(enabled) {
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false)
            fx.add(down.position.x, down.position.y)
            while (true) {
                val event = awaitPointerEvent()
                if (event.changes.none { it.pressed }) break
            }
        }
    }
}

// ---------------------------------------------------------------------------
// Theme backdrop dispatcher
// ---------------------------------------------------------------------------

/** Full-screen animated backdrop for the active theme (behind all content). */
@Composable
fun ThemeBackdrop(route: String?, fx: TouchFx? = null, modifier: Modifier = Modifier) {
    val theme = LocalResolvedTheme.current
    // In-app wallpaper (Settings → Wallpaper) always sits behind theme layers.
    val wallpaper = theme.wallpaperUri
    if (!wallpaper.isNullOrEmpty() && theme.wallpaperMode != "NONE") {
        coil.compose.AsyncImage(
            model = wallpaper,
            contentDescription = null,
            contentScale = if (theme.wallpaperMode == "FIT") ContentScale.Fit else ContentScale.Crop,
            modifier = modifier.fillMaxSize()
        )
        Box(modifier.fillMaxSize().background(Color(0x59000000)))
    }
    // Frosty Glass (any frosty theme OR the Frosted Glass engine) gets the
    // winter backdrop + falling snow. Checked first so the engine path also
    // applies when the user taps "Frosted Glass" in Visual engine.
    if (theme.isFrostyGlass()) {
        FrostyGlassBackdrop(route, modifier)
        // Very light frozen-glass sheen over the winter art: keeps the backdrop
        // visible while tying frosted cards/chips to the same glass language.
        FrostyGlassOverlay(modifier, alpha = 0.10f)
        return
    }
    // Real Liquid Glass — native Compose refraction-style backdrop (no shader over video surfaces).
    if (theme.isRealLiquidGlass()) {
        RealLiquidGlassBackdrop(route, modifier)
        return
    }
    // Liquid Gloss — the old Canvas liquid layer was removed; use the bundled
    // fluid PNGs with a faint depth layer for modal surfaces.
    if (theme.isLiquidGloss()) {
        LiquidGlossBackdrop(route, modifier)
        LiquidGlossDepthOverlay(modifier, alpha = 0.10f)
        return
    }
    // Neon Glow — old Canvas glow/grid layer removed; use bundled PNG art.
    if (theme.isNeonGlow()) {
        NeonGlowBackdrop(route, modifier)
        NeonGlowDepthOverlay(modifier, alpha = 0.08f)
        return
    }
    // Lava Hot — fully isolated volcanic backdrop from lava_ember assets.
    if (theme.isLavaHot()) {
        LavaHotBackdrop(modifier)
        return
    }
    when (theme.spec.id) {
        "naughty_custom" -> if (theme.naughtyPageBg) NaughtyBackdrop(route, modifier)
        "animation_showcase" -> AnimationShowcaseLayer(modifier)
        "touch_responsive" -> TouchReactiveLayer(fx, modifier)
        "ambiance_match" -> AmbianceLayer(modifier)
        // Every other theme (incl. all studio + legacy families) gets its
        // signature archetype layer — no flat/unthemed screens.
        else -> ArchetypeLayer(theme, modifier)
    }
}

// ---------------------------------------------------------------------------
// Naughty backdrop (bundled / user page artwork)
// ---------------------------------------------------------------------------

@Composable
private fun NaughtyBackdrop(route: String?, modifier: Modifier) {
    if (route == null) return
    val context = LocalContext.current
    val bitmap = remember(route) { runCatching { NaughtyArt.loadPage(context, route) }.getOrNull() }
    if (bitmap != null) {
        Image(
            bitmap = bitmap.asImageBitmap(),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = modifier.fillMaxSize()
        )
        Box(
            modifier.fillMaxSize()
                .background(Color(0x88000000))
        )
    }
}

// ---------------------------------------------------------------------------
// Theme 4 — Animation Show (stars / firefly / light show / rain / snow ...)
// ---------------------------------------------------------------------------

@Composable
fun AnimationShowcaseLayer(modifier: Modifier = Modifier) {
    val theme = LocalResolvedTheme.current
    val extras = theme.themeExtras
    val kind = ThemeExtras.string(extras, "particles", "FIREFLY")
    val speed = (ThemeExtras.double(extras, "speed", 1.0).toFloat() *
        (theme.animationSpeed.takeIf { it > 0f } ?: 1f)).coerceIn(0.2f, 8f)
    val density = ThemeExtras.double(extras, "density", 1.0).toFloat().coerceIn(0.2f, 3f)
    val bgOn = ThemeExtras.bool(extras, "background", true)
    val folderAnim = ThemeExtras.string(extras, "folderAnim", "PULSE")

    val tick = rememberThemeTick((9000 / speed).toInt(), theme.reduceMotion)
    val particles = remember(kind, density) {
        buildParticles((46 * density).toInt().coerceIn(12, 170), kind.hashCode())
    }

    Canvas(modifier) {
        val w = size.width
        val h = size.height
        if (bgOn) {
            drawRect(
                Brush.verticalGradient(
                    listOf(theme.background, Color.Black, theme.background.copy(alpha = 0.95f))
                )
            )
        }
        val p = tick
        when (kind) {
            "STARS" -> particles.forEach { pt ->
                val x = pt.x * w
                val y = pt.y * h
                val tw = 0.30f + 0.70f * abs(phase(p, 2f, pt.phase))
                val c = when (pt.tint) { 0 -> Color.White; 1 -> Color(0xFFCFE8FF); 2 -> theme.accent; else -> Color(0xFFFFE9A8) }
                drawCircle(c.copy(alpha = tw), radius = pt.size.dp.toPx() * 0.6f, center = Offset(x, y))
                if (pt.phase < 0.18f) {
                    val r = pt.size.dp.toPx() * 2.4f * tw
                    drawLine(c.copy(alpha = tw * 0.6f), Offset(x - r, y), Offset(x + r, y), 1.2.dp.toPx())
                    drawLine(c.copy(alpha = tw * 0.6f), Offset(x, y - r), Offset(x, y + r), 1.2.dp.toPx())
                }
            }
            "RAIN" -> particles.forEach { pt ->
                val y = wrap(pt.y * h + p * h * 1.4f * pt.speed, h)
                val x = pt.x * w
                val len = (26 + pt.size * 6).dp.toPx()
                drawLine(
                    Color(0xFF9FD8FF).copy(alpha = 0.35f + pt.phase * 0.4f),
                    Offset(x, y), Offset(x - 6.dp.toPx(), y + len), 1.6.dp.toPx()
                )
            }
            "SNOW" -> particles.forEach { pt ->
                val y = wrap(pt.y * h + p * h * 0.45f * pt.speed, h)
                val x = wrap(pt.x * w + phase(p, 1.5f, pt.phase) * 26.dp.toPx(), w)
                drawCircle(Color.White.copy(alpha = 0.45f + pt.phase * 0.5f), radius = pt.size.dp.toPx() * 0.7f, center = Offset(x, y))
            }
            "SPARKS" -> particles.forEach { pt ->
                val rise = wrap(pt.y * h + p * h * 0.9f * pt.speed, h)
                val y = h - rise
                val x = wrap(pt.x * w + phase(p, 1f, pt.phase) * 18.dp.toPx(), w)
                val fade = (1f - rise / h).coerceIn(0f, 1f)
                val c = when (pt.tint) { 0 -> Color(0xFFFFD166); 1 -> Color(0xFFFF8C42); 2 -> theme.accent; else -> Color(0xFFFF6EC7) }
                drawCircle(c.copy(alpha = fade * 0.9f), radius = pt.size.dp.toPx() * 0.8f, center = Offset(x, y))
                drawCircle(c.copy(alpha = fade * 0.25f), radius = pt.size.dp.toPx() * 2.6f, center = Offset(x, y))
            }
            "BOKEH" -> particles.forEach { pt ->
                val y = wrap(pt.y * h + p * h * 0.35f * pt.speed, h)
                val x = wrap(pt.x * w + phase(p, 0.6f, pt.phase) * 40.dp.toPx(), w)
                val r = (28 + pt.size * 14).dp.toPx()
                val c = when (pt.tint) { 0 -> theme.accent; 1 -> theme.primary; 2 -> Color(0xFFFF6EC7); else -> Color(0xFF64FFDA) }
                drawCircle(c.copy(alpha = 0.10f + pt.phase * 0.14f), radius = r, center = Offset(x, y))
                drawCircle(c.copy(alpha = 0.22f), radius = r, center = Offset(x, y), style = androidx.compose.ui.graphics.drawscope.Stroke(2.dp.toPx()))
            }
            "LIGHT_SHOW" -> {
                val cx = w / 2f
                val cy = h * 0.42f
                for (i in 0 until 5) {
                    val base = p * 360f + i * 72f
                    val wob = phase(p, 1f, i * 0.2f) * 18f
                    val c = when (i % 3) { 0 -> theme.accent; 1 -> theme.primary; else -> Color(0xFFFF6EC7) }
                    drawArc(
                        color = c.copy(alpha = 0.10f),
                        startAngle = base + wob - 16f,
                        sweepAngle = 32f,
                        useCenter = true,
                        topLeft = Offset(cx - h, cy - h),
                        size = androidx.compose.ui.geometry.Size(h * 2, h * 2)
                    )
                    val rad = Math.toRadians((base + wob).toDouble())
                    val len = h * 1.1f
                    drawLine(
                        c.copy(alpha = 0.35f),
                        Offset(cx, cy),
                        Offset(cx + (cos(rad) * len).toFloat(), cy + (sin(rad) * len).toFloat()),
                        3.dp.toPx()
                    )
                }
                particles.forEach { pt ->
                    val x = pt.x * w
                    val y = pt.y * h
                    val tw = 0.4f + 0.6f * abs(phase(p, 3f, pt.phase))
                    drawCircle(Color.White.copy(alpha = tw * 0.7f), radius = pt.size.dp.toPx() * 0.5f, center = Offset(x, y))
                }
            }
            else -> { // FIREFLY (default)
                particles.forEach { pt ->
                    val x = wrap(pt.x * w + phase(p, 1f, pt.phase) * 44.dp.toPx(), w)
                    val y = wrap(pt.y * h - p * h * 0.12f * pt.speed + phase(p, 0.7f, pt.phase + 0.3f) * 30.dp.toPx(), h)
                    val glow = 0.30f + 0.70f * abs(phase(p, 2f, pt.phase))
                    val c = when (pt.tint) { 0 -> Color(0xFFEFFF7A); 1 -> Color(0xFFA6FF7A); 2 -> theme.accent; else -> Color(0xFFFFF59D) }
                    drawCircle(c.copy(alpha = glow * 0.18f), radius = pt.size.dp.toPx() * 4f, center = Offset(x, y))
                    drawCircle(c.copy(alpha = glow * 0.5f), radius = pt.size.dp.toPx() * 1.8f, center = Offset(x, y))
                    drawCircle(c.copy(alpha = glow), radius = pt.size.dp.toPx() * 0.7f, center = Offset(x, y))
                }
            }
        }
    }
}

/** Current folder-icon animation kind is read straight from themeExtras by rows. */

/**
 * Animated modifier for folder icons / thumbnails in the Animation theme.
 * Kinds: PULSE, SPIN, BOUNCE, GLOW, BREATH, OFF.
 */
@Composable
fun Modifier.folderAnim(kind: String, speed: Float = 1f, reduceMotion: Boolean = false): Modifier {
    if (kind.isEmpty() || kind == "OFF") return this
    // Settings → Animation speed (0 = unset → 1x) scales every folder animation.
    val globalSpeed = LocalResolvedTheme.current.animationSpeed.takeIf { it > 0f } ?: 1f
    val tick = rememberThemeTick((4200 / (speed.coerceIn(0.2f, 4f) * globalSpeed).coerceIn(0.2f, 8f)).toInt(), reduceMotion)
    return this.graphicsLayer {
        val t = tick
        when (kind) {
            "PULSE" -> {
                val s = 1f + 0.08f * phase(t, 1f, 0f)
                scaleX = s; scaleY = s
            }
            "SPIN" -> rotationZ = t * 360f
            "BOUNCE" -> translationY = -8.dp.toPx() * abs(phase(t, 1f, 0f))
            "GLOW" -> {
                alpha = 0.72f + 0.28f * abs(phase(t, 2f, 0f))
                val s = 1f + 0.04f * phase(t, 1f, 0.25f)
                scaleX = s; scaleY = s
            }
            "BREATH" -> {
                val s = 0.94f + 0.10f * (0.5f + 0.5f * phase(t, 1f, 0f))
                scaleX = s; scaleY = s
            }
        }
    }
}

// ---------------------------------------------------------------------------
// Theme 5 — Touch Reactive (firefly / water / flames / meteor / glass)
// ---------------------------------------------------------------------------

@Composable
fun TouchReactiveLayer(fx: TouchFx? = null, modifier: Modifier = Modifier) {
    val theme = LocalResolvedTheme.current
    val extras = theme.themeExtras
    val effect = ThemeExtras.string(extras, "effect", "RIPPLE")
    val force = ThemeExtras.string(extras, "force", "ATTRACT")
    val speed = (ThemeExtras.double(extras, "speed", 1.0).toFloat() *
        (theme.animationSpeed.takeIf { it > 0f } ?: 1f)).coerceIn(0.2f, 8f)
    val density = ThemeExtras.double(extras, "density", 1.0).toFloat().coerceIn(0.2f, 3f)
    val glow = ThemeExtras.double(extras, "glow", 1.0).toFloat().coerceIn(0f, 3f)
    val bgOn = ThemeExtras.bool(extras, "background", true)

    val tick = rememberThemeTick((9000 / speed).toInt(), theme.reduceMotion)
    val particles = remember(density) { buildParticles((40 * density).toInt().coerceIn(10, 150), 31) }

    Canvas(modifier) {
        val w = size.width
        val h = size.height
        val now = android.os.SystemClock.elapsedRealtime()
        if (bgOn) {
            drawRect(Brush.verticalGradient(listOf(Color(0xFF04090F), theme.background, Color(0xFF02050A))))
        }

        // ambient particles pulled toward / pushed away from touch points
        particles.forEach { pt ->
            var x = wrap(pt.x * w + phase(tick, 1f, pt.phase) * 34.dp.toPx(), w)
            var y = wrap(pt.y * h + phase(tick, 0.6f, pt.phase + 0.4f) * 26.dp.toPx(), h)
            fx?.points?.forEach { touch ->
                val age = now - touch.startMs
                if (age > 1500) return@forEach
                val dx = touch.x - x
                val dy = touch.y - y
                val d = hypot(dx, dy).coerceAtLeast(1f)
                if (d < 340.dp.toPx()) {
                    val fall = 1f - d / (340.dp.toPx())
                    val fade = 1f - age / 1500f
                    val step = fall * fall * fade * 70.dp.toPx() * (if (force == "FLEE") -1f else 1f)
                    x += dx / d * step
                    y += dy / d * step
                }
            }
            val tw = 0.35f + 0.65f * abs(phase(tick, 2f, pt.phase))
            val c = when (pt.tint) { 0 -> theme.accent; 1 -> Color(0xFF7AF9FF); 2 -> Color(0xFFFF6EC7); else -> Color(0xFFEFFF7A) }
            drawCircle(c.copy(alpha = tw * (0.35f + glow * 0.25f)), radius = pt.size.dp.toPx() * (2f + glow), center = Offset(x, y))
            drawCircle(c.copy(alpha = tw), radius = pt.size.dp.toPx() * 0.7f, center = Offset(x, y))
        }

        // per-touch bursts
        fx?.points?.forEach { touch ->
            val age = now - touch.startMs
            if (age > 1200) return@forEach
            val life = age / 1200f
            val seed = touch.seed
            when (effect) {
                "WATER", "RIPPLE" -> {
                    val rings = if (effect == "WATER") 3 else 2
                    for (i in 0 until rings) {
                        val local = (life - i * 0.18f).coerceIn(0f, 1f)
                        if (local <= 0f) continue
                        val r = local * 200.dp.toPx() * (1f + glow * 0.2f)
                        drawCircle(
                            Color(0xFF7AF9FF).copy(alpha = (1f - local) * 0.55f),
                            radius = r, center = Offset(touch.x, touch.y),
                            style = androidx.compose.ui.graphics.drawscope.Stroke((2.5f + glow).dp.toPx())
                        )
                    }
                    if (effect == "WATER") {
                        for (i in 0 until 6) {
                            val a = seed * 6.28f + i
                            val d = life * 90.dp.toPx()
                            val dx = cos(a) * d
                            val dy = sin(a) * d - life * 40.dp.toPx()
                            drawCircle(Color(0xFFBDEFFF).copy(alpha = (1f - life) * 0.8f),
                                radius = 3.5.dp.toPx(), center = Offset(touch.x + dx, touch.y + dy))
                        }
                    }
                }
                "FLAME" -> {
                    for (i in 0 until 12) {
                        val a = seed * 6.28f + i * 0.52f
                        val rise = life * (70 + (a * 37f % 60f)).dp.toPx()
                        val dx = sin(a + life * 3f) * 26.dp.toPx() * (0.4f + seed)
                        val x = touch.x + dx
                        val y = touch.y - rise * (0.5f + (i % 5) * 0.14f)
                        val c = when (i % 3) { 0 -> Color(0xFFFFD166); 1 -> Color(0xFFFF8C42); else -> Color(0xFFFF4D6D) }
                        val alpha = (1f - life) * 0.85f
                        drawCircle(c.copy(alpha = alpha * 0.35f), radius = (10 + i % 4 * 4).dp.toPx(), center = Offset(x, y))
                        drawCircle(c.copy(alpha = alpha), radius = 4.5.dp.toPx(), center = Offset(x, y))
                    }
                }
                "METEOR" -> {
                    val dirX = if (seed > 0.5f) 1f else -1f
                    val travel = life * 320.dp.toPx()
                    val mx = touch.x + dirX * travel
                    val my = touch.y + travel * 0.45f
                    val tail = 90.dp.toPx()
                    drawLine(Color.White.copy(alpha = (1f - life) * 0.9f),
                        Offset(mx, my), Offset(mx - dirX * tail, my - tail * 0.45f), 3.dp.toPx())
                    drawCircle(Color(0xFFFFF3B0).copy(alpha = (1f - life)), radius = 7.dp.toPx(), center = Offset(mx, my))
                    drawCircle(Color(0xFFFFD166).copy(alpha = (1f - life) * 0.35f), radius = 20.dp.toPx(), center = Offset(mx, my))
                }
                "GLASS" -> {
                    val r = life * 160.dp.toPx() * (1f + glow * 0.25f)
                    drawCircle(Color.White.copy(alpha = (1f - life) * 0.35f),
                        radius = r, center = Offset(touch.x, touch.y),
                        style = androidx.compose.ui.graphics.drawscope.Stroke((5f + glow * 3f).dp.toPx()))
                    drawCircle(theme.accent.copy(alpha = (1f - life) * 0.30f),
                        radius = r * 0.6f, center = Offset(touch.x, touch.y))
                    for (i in 0 until 5) {
                        val a = seed * 6.28f + i * 1.256f
                        val rr = r * 0.9f
                        drawLine(Color.White.copy(alpha = (1f - life) * 0.5f),
                            Offset(touch.x, touch.y),
                            Offset(touch.x + cos(a) * rr, touch.y + sin(a) * rr), 1.5.dp.toPx())
                    }
                }
                "FIREFLY" -> {
                    for (i in 0 until 14) {
                        val a = seed * 6.28f + i * 0.45f
                        val d = (0.3f + life) * (60 + (i * 13 % 70)).dp.toPx()
                        val x = touch.x + cos(a) * d + phase(life, 1f, i * 0.1f) * 14.dp.toPx()
                        val y = touch.y + sin(a) * d + phase(life, 1f, i * 0.13f + 0.5f) * 14.dp.toPx()
                        val alpha = (1f - life) * (0.5f + 0.5f * abs(phase(life, 3f, i * 0.1f)))
                        drawCircle(Color(0xFFEFFF7A).copy(alpha = alpha * 0.3f), radius = 12.dp.toPx(), center = Offset(x, y))
                        drawCircle(Color(0xFFEFFF7A).copy(alpha = alpha), radius = 3.5.dp.toPx(), center = Offset(x, y))
                    }
                }
            }
        }
    }
}

// ---------------------------------------------------------------------------
// Theme 7 — Color Ambiance (whole app follows the playing media)
// ---------------------------------------------------------------------------

@Composable
fun AmbianceLayer(modifier: Modifier = Modifier) {
    val theme = LocalResolvedTheme.current
    val extras = theme.themeExtras
    val pulse = ThemeExtras.bool(extras, "pulse", true)
    val speed = (ThemeExtras.double(extras, "speed", 1.0).toFloat() *
        (theme.animationSpeed.takeIf { it > 0f } ?: 1f)).coerceIn(0.2f, 8f)

    val tick = rememberThemeTick((7000 / speed).toInt(), theme.reduceMotion)

    Canvas(modifier) {
        val w = size.width
        val h = size.height
        drawRect(Brush.verticalGradient(listOf(theme.background, theme.surface, theme.background)))
        // drifting color washes in the media's colors
        for (i in 0 until 4) {
            val px = wrap(i * w * 0.27f + tick * w * (0.5f + i * 0.15f), w + 240.dp.toPx()) - 120.dp.toPx()
            val py = h * (0.15f + (i % 4) * 0.22f) + phase(tick, 1f, i * 0.25f) * 40.dp.toPx()
            val c = if (i % 2 == 0) theme.primary else theme.accent
            drawCircle(c.copy(alpha = 0.14f), radius = (150 + i * 40).dp.toPx(), center = Offset(px, py))
        }
        if (pulse) {
            val a = 0.05f + 0.05f * abs(phase(tick, 2f, 0f))
            drawRect(theme.accent.copy(alpha = a))
        }
    }
}
