package com.sajanrana.mrplayer.ui.components
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.input.pointer.pointerInput

import androidx.compose.animation.core.animate
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.sajanrana.mrplayer.theme.elementStyle
import com.sajanrana.mrplayer.theme.folderAnim
import com.sajanrana.mrplayer.theme.isFrostyGlass
import com.sajanrana.mrplayer.theme.isLiquidGloss
import com.sajanrana.mrplayer.theme.isRealLiquidGlass
import com.sajanrana.mrplayer.theme.isNeonGlow
import com.sajanrana.mrplayer.theme.isLavaHot
import com.sajanrana.mrplayer.theme.lavaPillSurface
import com.sajanrana.mrplayer.theme.lavaNavDock
import com.sajanrana.mrplayer.theme.realLiquidGlassSurface
import com.sajanrana.mrplayer.theme.LavaSeekBar
import com.sajanrana.mrplayer.theme.lavaFilterChipColors
import com.sajanrana.mrplayer.theme.lavaChipBorder
import com.sajanrana.mrplayer.theme.lavaIconFor
import com.sajanrana.mrplayer.theme.LavaIcon
import com.sajanrana.mrplayer.theme.neonPillSurface
import com.sajanrana.mrplayer.theme.neonNavDock
import com.sajanrana.mrplayer.theme.neonTabIndicator
import com.sajanrana.mrplayer.theme.liquidPillSurface
import com.sajanrana.mrplayer.theme.liquidNavDock
import com.sajanrana.mrplayer.theme.liquidTabIndicator
import com.sajanrana.mrplayer.theme.frostyCardSurface
import com.sajanrana.mrplayer.theme.frostyPillSurface
import com.sajanrana.mrplayer.theme.frostyTabIndicator
import com.sajanrana.mrplayer.theme.frostyNavDock

/**
 * A card surface driven by the active visual engine (glass / neon / gloss /
 * matte / obsidian / custom): rounded, no square borders.
 */
@Composable
fun GlassNeonCard(
    modifier: Modifier = Modifier,
    shape: androidx.compose.ui.graphics.Shape = RoundedCornerShape(16.dp),
    contentPadding: Dp = 12.dp,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(
        modifier.elementStyle("cards", shape).padding(contentPadding),
        content = content
    )
}

/**
 * Single-line theme chip. Never wraps a label vertically ("Green" stays one
 * line) and never draws a square box around the label.
 */
@Composable
fun ThemeChip(
    label: String,
    selected: Boolean,
    modifier: Modifier = Modifier,
    swatch: Color? = null,
    onClick: () -> Unit
) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = {
            Text(
                label,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
        },
        leadingIcon = if (swatch != null) {
            {
                Box(
                    Modifier
                        .size(14.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(swatch)
                )
            }
        } else null,
        colors = if (com.sajanrana.mrplayer.ui.theme.LocalResolvedTheme.current.isLavaHot())
            lavaFilterChipColors() else androidx.compose.material3.FilterChipDefaults.filterChipColors(),
        border = if (com.sajanrana.mrplayer.ui.theme.LocalResolvedTheme.current.isLavaHot())
            lavaChipBorder(selected) else androidx.compose.material3.FilterChipDefaults.filterChipBorder(
                enabled = true, selected = selected
            ),
        modifier = modifier.elementStyle("chips", RoundedCornerShape(50))
            .then(
                when {
                    selected && com.sajanrana.mrplayer.ui.theme.LocalResolvedTheme.current.isFrostyGlass() ->
                        Modifier.frostyPillSurface(androidx.compose.foundation.shape.RoundedCornerShape(50))
                    selected && com.sajanrana.mrplayer.ui.theme.LocalResolvedTheme.current.isLiquidGloss() ->
                        Modifier.liquidPillSurface(androidx.compose.foundation.shape.RoundedCornerShape(50))
                    selected && com.sajanrana.mrplayer.ui.theme.LocalResolvedTheme.current.isNeonGlow() ->
                        Modifier.neonPillSurface(androidx.compose.foundation.shape.RoundedCornerShape(50))
                    com.sajanrana.mrplayer.ui.theme.LocalResolvedTheme.current.isLavaHot() ->
                        Modifier.lavaPillSurface(androidx.compose.foundation.shape.RoundedCornerShape(50), selected)
                    else -> Modifier
                }
            )
    )
}

/**
 * Thin, rounded slider: a 3dp track with a small 6x18dp pill thumb — no
 * oversized cylinder. Used for every non-lava settings slider.
 */
@Composable
private fun SlimSlider(
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    activeColor: Color,
    inactiveColor: Color,
    thumbColor: Color
) {
    Canvas(
        modifier
            .fillMaxWidth()
            .height(26.dp)
            .pointerInput(Unit) {
                val w = size.width.toFloat().coerceAtLeast(1f)
                fun valueAt(x: Float): Float {
                    val f = (x / w).coerceIn(0f, 1f)
                    return range.start + f * (range.endInclusive - range.start)
                }
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    onValueChange(valueAt(down.position.x))
                    down.consume()
                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.pressed } ?: break
                        onValueChange(valueAt(change.position.x))
                        change.consume()
                    }
                }
            }
    ) {
        val span = (range.endInclusive - range.start).coerceAtLeast(0.0001f)
        val frac = ((value - range.start) / span).coerceIn(0f, 1f)
        val cy = size.height / 2f
        val h = 3.dp.toPx()
        val rad = CornerRadius(h / 2f, h / 2f)
        drawRoundRect(inactiveColor, Offset(0f, cy - h / 2f), Size(size.width, h), rad)
        if (frac > 0f) {
            drawRoundRect(activeColor, Offset(0f, cy - h / 2f), Size(frac * size.width, h), rad)
        }
        val x = frac * size.width
        val tw = 6.dp.toPx()
        val th = 18.dp.toPx()
        drawRoundRect(
            thumbColor,
            Offset(x - tw / 2f, cy - th / 2f),
            Size(tw, th),
            CornerRadius(3.dp.toPx(), 3.dp.toPx())
        )
    }
}

/**
 * Realtime accent slider: the thumb/label follow the finger every frame while
 * persistence is throttled (~20 writes/s), so dragging never stalls on IO.
 */
@Composable
fun AccentSlider(
    label: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    modifier: Modifier = Modifier,
    onChange: (Float) -> Unit,
    valueFormat: (Float) -> String = { "%.2f".format(it) }
) {
    var local by remember { mutableFloatStateOf(value.coerceIn(range)) }
    var dragging by remember { mutableStateOf(false) }
    var lastWrite by remember { mutableLongStateOf(0L) }
    LaunchedEffect(value, dragging) {
        if (!dragging) local = value.coerceIn(range)
    }
    Column(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
        Text("$label: ${valueFormat(local)}", style = MaterialTheme.typography.bodyMedium)
        val lavaNow = com.sajanrana.mrplayer.ui.theme.LocalResolvedTheme.current.isLavaHot()
        if (lavaNow) {
            val frac = (local - range.start) / (range.endInclusive - range.start)
            LavaSeekBar(
                progress = frac,
                onScrub = { f ->
                    val v = range.start + f * (range.endInclusive - range.start)
                    local = v
                    dragging = true
                    onChange(v)
                },
                modifier = Modifier.fillMaxWidth()
            )
        } else {
            val t = com.sajanrana.mrplayer.ui.theme.LocalResolvedTheme.current
            val active = when {
                t.isFrostyGlass() -> Color(0xFF00E5FF)
                t.isLiquidGloss() -> Color(0xFF14E3EA)
                t.isNeonGlow() -> Color(0xFFFF1E9E)
                else -> t.accent
            }
            val thumb = when {
                t.isFrostyGlass() -> Color.White
                t.isLiquidGloss() -> Color(0xFFE0F7FA)
                t.isNeonGlow() -> Color(0xFF00F0FF)
                else -> Color.White
            }
            SlimSlider(
                value = local,
                range = range,
                onValueChange = {
                    local = it
                    dragging = true
                    onChange(it)
                    lastWrite = android.os.SystemClock.elapsedRealtime()
                },
                modifier = modifier.fillMaxWidth(),
                activeColor = active,
                inactiveColor = Color.White.copy(alpha = 0.18f),
                thumbColor = thumb
            )
        }
    }
}

/**
 * MX-style docked bottom navigation: crisp vector icons + labels, accent
 * indicator, and the preserved 3-second hold on [settingsRoute] that opens the
 * admin login without breaking normal tap navigation.
 */
@Composable
fun AppBottomNav(
    tabs: List<Pair<String, String>>,
    isRouteSelected: (String) -> Boolean,
    iconFor: (String) -> Int,
    settingsRoute: String,
    animKind: String,
    animSpeed: Float,
    reduceMotion: Boolean,
    onAdminHold: () -> Unit,
    onNavigate: (String) -> Unit
) {
    var holdProgress by remember { mutableStateOf(0f) }
    var holding by remember { mutableStateOf(false) }
    var suppressClickUntil by remember { mutableStateOf(0L) }

    LaunchedEffect(holding) {
        if (holding) {
            animate(0f, 1f, animationSpec = tween(3000)) { v, _ -> holdProgress = v }
        } else {
            holdProgress = 0f
        }
    }

    Column {
        if (holdProgress > 0f) {
            LinearProgressIndicator(
                progress = { holdProgress },
                modifier = Modifier.fillMaxWidth().height(3.dp),
                color = MaterialTheme.colorScheme.primary
            )
        }
        val navTheme = com.sajanrana.mrplayer.ui.theme.LocalResolvedTheme.current
        NavigationBar(
            containerColor = if (navTheme.isFrostyGlass() || navTheme.isLiquidGloss() || navTheme.isNeonGlow() || navTheme.isLavaHot() || navTheme.isRealLiquidGlass())
                androidx.compose.ui.graphics.Color.Transparent
            else MaterialTheme.colorScheme.surfaceContainer,
            modifier = Modifier
                .navigationBarsPadding()
                .then(
                    when {
                        navTheme.isFrostyGlass() -> Modifier
                            .height(72.dp)
                            .frostyNavDock(RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp))
                        navTheme.isLiquidGloss() -> Modifier
                            .height(72.dp)
                            .liquidNavDock(RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp))
                        navTheme.isNeonGlow() -> Modifier
                            .height(72.dp)
                            .neonNavDock(RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp))
                        navTheme.isLavaHot() -> Modifier
                            .height(72.dp)
                            .lavaNavDock(RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp))
                        navTheme.isRealLiquidGlass() -> Modifier
                            .height(72.dp)
                            .liquidNavDock(RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp))
                        navTheme.isRealLiquidGlass() -> Modifier
                            .height(72.dp)
                            .realLiquidGlassSurface(RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp), alpha = 0.18f)
                        else -> Modifier.elementStyle(
                            "bottom_navigation",
                            RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp)
                        )
                    }
                )
        ) {
            tabs.forEach { (route, label) ->
                val isSettings = route == settingsRoute
                val selected = isRouteSelected(route)
                val iconScale by animateFloatAsState(
                    if (selected) 1.12f else 1f, label = "nav_icon_scale"
                )
                NavigationBarItem(
                    selected = selected,
                    colors = androidx.compose.material3.NavigationBarItemDefaults.colors(
                        indicatorColor = androidx.compose.ui.graphics.Color.Transparent
                    ),
                    onClick = {
                        if (isSettings && System.currentTimeMillis() < suppressClickUntil) {
                            return@NavigationBarItem
                        }
                        onNavigate(route)
                    },
                    modifier = if (isSettings) {
                        Modifier.pointerInput(Unit) {
                            detectTapGestures(onPress = {
                                val start = System.currentTimeMillis()
                                holding = true
                                tryAwaitRelease()
                                holding = false
                                if (System.currentTimeMillis() - start >= 3000) {
                                    suppressClickUntil = Long.MAX_VALUE
                                    onAdminHold()
                                    suppressClickUntil = System.currentTimeMillis() + 1500
                                }
                            })
                        }
                    } else Modifier,
                    label = {
                        Text(
                            label,
                            style = MaterialTheme.typography.labelMedium,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.elementStyle("nav_labels")
                        )
                    },
                    icon = {
                        if (selected && (navTheme.isFrostyGlass() || navTheme.isLiquidGloss() || navTheme.isNeonGlow() || navTheme.isLavaHot() || navTheme.isRealLiquidGlass())) {
                            // Cyan glow capsule (tab_indicator raster) behind active icon.
                            Box(
                                Modifier.size(width = 56.dp, height = 34.dp)
                                    .clip(RoundedCornerShape(17.dp))
                                    .then(
                                        when {
                                            navTheme.isNeonGlow() -> Modifier.neonTabIndicator()
                                            navTheme.isLavaHot() -> Modifier.lavaPillSurface(RoundedCornerShape(17.dp), true)
                                            navTheme.isLiquidGloss() -> Modifier.liquidTabIndicator()
                                            else -> Modifier.frostyTabIndicator()
                                        }
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                if (navTheme.isLavaHot()) {
                                    LavaIcon(
                                        lavaIconFor(route), 26.dp,
                                        Modifier.graphicsLayer { scaleX = iconScale; scaleY = iconScale }
                                            .elementStyle("icons")
                                            .folderAnim(animKind, animSpeed, reduceMotion)
                                    )
                                } else {
                                    Icon(
                                        painter = painterResource(iconFor(route)),
                                        contentDescription = label,
                                        modifier = Modifier.size(26.dp)
                                            .graphicsLayer { scaleX = iconScale; scaleY = iconScale }
                                            .elementStyle("icons")
                                            .folderAnim(animKind, animSpeed, reduceMotion)
                                    )
                                }
                            }
                        } else {
                            if (navTheme.isLavaHot()) {
                                LavaIcon(
                                    lavaIconFor(route), 28.dp,
                                    Modifier.graphicsLayer { scaleX = iconScale; scaleY = iconScale }
                                        .elementStyle("icons")
                                        .folderAnim(animKind, animSpeed, reduceMotion)
                                )
                            } else {
                                Icon(
                                    painter = painterResource(iconFor(route)),
                                    contentDescription = label,
                                    modifier = Modifier.size(28.dp)
                                        .graphicsLayer { scaleX = iconScale; scaleY = iconScale }
                                        .elementStyle("icons")
                                        .folderAnim(animKind, animSpeed, reduceMotion)
                                )
                            }
                        }
                    }
                )
            }
        }
    }
}
