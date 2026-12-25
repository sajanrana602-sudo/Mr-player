package com.sajanrana.mrplayer.ui.player
import com.sajanrana.mrplayer.theme.drawLavaSeekBar
import com.sajanrana.mrplayer.theme.isLavaHot
import com.sajanrana.mrplayer.theme.isNeonGlow
import com.sajanrana.mrplayer.theme.drawNeonThumb
import com.sajanrana.mrplayer.theme.drawLiquidThumb
import com.sajanrana.mrplayer.theme.isLiquidGloss
import com.sajanrana.mrplayer.theme.isRealLiquidGlass
import com.sajanrana.mrplayer.theme.RealLiquidMenuContainer

import com.sajanrana.mrplayer.theme.themeMenuSurface

import androidx.compose.ui.res.imageResource

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.provider.MediaStore
import android.widget.FrameLayout
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.clickable
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.ui.zIndex
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import com.sajanrana.mrplayer.theme.isFrostyGlass
import com.sajanrana.mrplayer.theme.frostyMenuSurface
import com.sajanrana.mrplayer.theme.elementStyle
import com.sajanrana.mrplayer.diagnostics.DiagCategory
import com.sajanrana.mrplayer.diagnostics.DiagSeverity
import com.sajanrana.mrplayer.diagnostics.Diagnostics
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import com.sajanrana.mrplayer.ui.theme.LocalResolvedTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.abs

@Composable
fun PlayerScreen(
    title: String,
    controller: Player?,
    onClose: () -> Unit,
    onBookmark: (Long) -> Unit = {},
    onFavorite: () -> Unit = {},
    gestureSensitivity: Float = 1f,
    decoderMode: String = "AUTO",
    subtitleSize: Float = 0f,
    subtitleColor: Long = 0L,
    subtitleBackground: Float = 0f,
    subtitleOutline: Boolean = false,
    hiddenFeatures: Set<String> = emptySet()
) {
    val context = LocalContext.current
    val activity = context as? PlayerActivity
    val playerScope = androidx.compose.runtime.rememberCoroutineScope()
    val playerVm = androidx.hilt.navigation.compose.hiltViewModel<com.sajanrana.mrplayer.ui.MainViewModel>()
    val playerSettings by playerVm.settings.collectAsStateWithLifecycle()
    var playing by remember { mutableStateOf(false) }
    var position by remember { mutableLongStateOf(0L) }
    var duration by remember { mutableLongStateOf(0L) }
    var speed by remember { mutableFloatStateOf(1f) }
    var showMenu by remember { mutableStateOf(false) }
    var showDecoderManager by remember { mutableStateOf(false) }
    var showSpeedSheet by remember { mutableStateOf(false) }
    var sleepTimer by remember { mutableStateOf(0L) }
    var abStart by remember { mutableLongStateOf(-1L) }
    var abEnd by remember { mutableLongStateOf(-1L) }
    var message by remember { mutableStateOf<String?>(null) }
    // Gesture feedback driven by real values (not animations).
    var gestureHud by remember { mutableStateOf<Pair<String, Float>?>(null) }
    var hudVisible by remember { mutableStateOf(true) }
    var hudInteractionTick by remember { mutableIntStateOf(0) }
    var isGestureSeeking by remember { mutableStateOf(false) }
    var gestureSeekStart by remember { mutableLongStateOf(0L) }
    var gestureSeekTarget by remember { mutableLongStateOf(0L) }
    var diagSnapshot by remember { mutableStateOf("") }
    var zoomMode by remember { mutableStateOf(0) }
    var keepAwake by remember { mutableStateOf(false) }
    var audioOnly by remember { mutableStateOf(false) }
    var playerView by remember { mutableStateOf<PlayerView?>(null) }
    var showJump by remember { mutableStateOf(false) }
    var jumpMinutes by remember { mutableLongStateOf(0L) }
    var volumeBoost by remember { mutableFloatStateOf(1f) }
    var superLocked by remember { mutableStateOf(false) }
    var unlockTaps by remember { mutableStateOf(0) }
    var sleepAtEnd by remember { mutableStateOf(false) }
    var consecutiveErrors by remember { mutableIntStateOf(0) }
    var showEqualizer by remember { mutableStateOf(false) }
    var showVisual by remember { mutableStateOf(false) }
    var showDelay by remember { mutableStateOf(false) }
    var brightness by remember { mutableFloatStateOf(0f) }
    var contrast by remember { mutableFloatStateOf(0f) }
    var saturation by remember { mutableFloatStateOf(0f) }
    var audioDelayMs by remember { mutableLongStateOf(0) }
    val eqController = remember { com.sajanrana.mrplayer.playback.EqualizerController() }
    val uiContext = androidx.compose.ui.platform.LocalContext.current
    var dragging by remember { mutableStateOf(false) }
    var sliderPos by remember { mutableFloatStateOf(0f) }
    // Ignore player polling briefly after a seek so UI never snaps back.
    var seekSettleUntilMs by remember { mutableLongStateOf(0L) }
    var lastLiveSeekMs by remember { mutableLongStateOf(0L) }
    var orientationMode by remember { mutableStateOf(playerSettings.playerOrientationMode) }
    // Prevent repeated requestedOrientation calls: each one can restart the
    // surface/activity ~2s in, right after the first frame arrives.
    var orientationAppliedKey by remember { mutableStateOf("") }
    var liveSeek by remember { mutableStateOf(true) }
    var lastTickMs by remember { mutableLongStateOf(0L) }

    // Automatic video-aware orientation (Auto by Video / locked / sensor).
    fun applyOrientation(
        width: Int,
        height: Int,
        rotationDegrees: Int = 0,
        pixelRatio: Float = 1f,
        force: Boolean = false
    ) {
        val act = activity ?: return
        val key = "$orientationMode|$width|$height|$rotationDegrees"
        if (!force && key == orientationAppliedKey) return
        orientationAppliedKey = key
        act.requestedOrientation = when (orientationMode) {
            "PORTRAIT" -> android.content.pm.ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
            "LANDSCAPE" -> android.content.pm.ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE
            "SENSOR" -> android.content.pm.ActivityInfo.SCREEN_ORIENTATION_SENSOR
            else -> {
                val decision = OrientationResolver.decide(width, height, rotationDegrees, pixelRatio)
                    ?: return
                if (decision == EffectiveVideoOrientation.AMBIGUOUS) return // keep current (hysteresis)
                if (decision == EffectiveVideoOrientation.LANDSCAPE)
                    android.content.pm.ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE
                else android.content.pm.ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
            }
        }
    }

    var visualEffectsApplied by remember { mutableStateOf(false) }
    // Renderer-side visual effects via the service (no canvas filter on SurfaceView).
    // CRITICAL: never call setVideoEffects with an empty list on player open —
    // that switches the video renderer to the GL pipeline (black screen +
    // runtime error on some devices). Only touch the pipeline when a preset
    // is actually active, or once when returning to Neutral.
    LaunchedEffect(brightness, contrast, saturation) {
        val c = controller ?: return@LaunchedEffect
        val effects = com.sajanrana.mrplayer.playback.VisualCommands.buildEffects(brightness, contrast, saturation)
        if (effects.isEmpty() && !visualEffectsApplied) return@LaunchedEffect
        visualEffectsApplied = effects.isNotEmpty()
        when (c) {
            is androidx.media3.session.MediaController -> c.sendCustomCommand(
                com.sajanrana.mrplayer.playback.VisualCommands.SET_MATRIX,
                android.os.Bundle().apply {
                    putFloat("brightness", brightness)
                    putFloat("contrast", contrast)
                    putFloat("saturation", saturation)
                }
            )
            is androidx.media3.exoplayer.ExoPlayer -> runCatching { c.setVideoEffects(effects) }
            else -> Unit
        }
    }

    LaunchedEffect(gestureHud) {
        if (gestureHud != null) {
            delay(900L)
            gestureHud = null
        }
    }

    fun pokeHud() {
        hudVisible = true
        hudInteractionTick++
    }

    LaunchedEffect(hudVisible, playing, hudInteractionTick) {
        if (hudVisible && playing) {
            delay(3000L)
            hudVisible = false
        }
    }

    DisposableEffect(controller) {
        val listener = object : Player.Listener {
            override fun onIsPlayingChanged(isPlaying: Boolean) {
                playing = isPlaying
                Diagnostics.log(DiagCategory.PLAYBACK, DiagSeverity.INFO,
                    if (isPlaying) "PLAYBACK STARTED" else "PLAYBACK STOPPED",
                    "title=$title", "PlayerScreen.kt:onIsPlayingChanged")
            }
            override fun onPlaybackStateChanged(playbackState: Int) {
                controller?.let { duration = it.duration.coerceAtLeast(0) }
                Diagnostics.log(DiagCategory.PLAYBACK, DiagSeverity.INFO,
                    "PLAYER STATE=$playbackState", "duration=$duration", "PlayerScreen.kt:onPlaybackStateChanged")
                if (playbackState == Player.STATE_READY) {
                    consecutiveErrors = 0
                }
                if (playbackState == Player.STATE_ENDED && sleepAtEnd) {
                    sleepAtEnd = false
                    controller?.pause()
                    message = "Sleep timer ended"
                }
            }

            override fun onVideoSizeChanged(videoSize: androidx.media3.common.VideoSize) {
                Diagnostics.log(DiagCategory.VIDEO, DiagSeverity.INFO, "VIDEO SIZE",
                    "${videoSize.width}x${videoSize.height} rotation=${videoSize.unappliedRotationDegrees} mode=$orientationMode",
                    "PlayerScreen.kt:onVideoSizeChanged")
                // Apply once per video. The guard in applyOrientation() prevents
                // repeated requestedOrientation calls (which caused surface restarts).
                if (orientationMode == "AUTO_VIDEO") {
                    applyOrientation(
                        videoSize.width, videoSize.height,
                        videoSize.unappliedRotationDegrees, videoSize.pixelWidthHeightRatio
                    )
                    Diagnostics.log(DiagCategory.ORIENTATION, DiagSeverity.INFO,
                        "AUTO ORIENTATION APPLIED",
                        "${videoSize.width}x${videoSize.height} rot=${videoSize.unappliedRotationDegrees}",
                        "PlayerScreen.kt:onVideoSizeChanged")
                }
            }

            override fun onPlayerError(error: androidx.media3.common.PlaybackException) {
                consecutiveErrors++
                // Never silently skip: surface the real code so the root cause is visible.
                message = "Playback error ${error.errorCode}: ${error.message ?: "decoder failed"}"
                Diagnostics.log(DiagCategory.ERROR, DiagSeverity.ERROR, "PLAYBACK ERROR",
                    "${error.errorCode}: ${error.message ?: "decoder failed"}",
                    "PlayerScreen.kt:onPlayerError")
            }
        }
        controller?.addListener(listener)
        // The initial isPlaying/READY event fires before listeners attach in some
        // paths; seed UI state from the actual player immediately.
        controller?.let {
            playing = it.isPlaying
            duration = it.duration.coerceAtLeast(0)
            position = it.currentPosition
        }
        onDispose { controller?.removeListener(listener) }
    }

    LaunchedEffect(controller) {
        lastTickMs = android.os.SystemClock.elapsedRealtime()
        while (isActive) {
            controller?.let {
                duration = it.duration.coerceAtLeast(0)
                diagSnapshot = com.sajanrana.mrplayer.playback.PlaybackDiagnostics.log.takeLast(420)
                if (!dragging && android.os.SystemClock.elapsedRealtime() > seekSettleUntilMs) {
                    position = it.currentPosition
                }
                val now = android.os.SystemClock.elapsedRealtime()
                val dt = (now - lastTickMs).coerceIn(0L, 500L)
                lastTickMs = now
                if (sleepTimer > 0L) {
                    sleepTimer -= dt
                    if (sleepTimer <= 0L) {
                        it.pause()
                        sleepTimer = 0L
                        message = "Sleep timer ended"
                    }
                }
                if (abStart >= 0 && abEnd > abStart && it.currentPosition >= abEnd) {
                    it.seekTo(abStart)
                }
            }
            // 100 ms while playing: smooth enough for the seek bar, far cheaper
            // than the previous 33 ms poll (battery/recomposition risk).
            delay(if (playing) 100L else 250L)
        }
    }

    Box(Modifier.fillMaxSize().background(androidx.compose.ui.graphics.Color.Black)) {
        if (controller != null) {
            val visualFilter = visualColorMatrix(brightness, contrast, saturation)
            // NOTE: no canvas/graphicsLayer filter is applied to this SurfaceView.
            // Compositing a filtered layer over a SurfaceView hole rendered
            // fully black while playback continued. Renderer-side effects are
            // applied through the service custom command instead (see below).
            AndroidView(
                modifier = Modifier.fillMaxSize()
                    .pointerInput(Unit) {
                        var totalDx = 0f
                        var totalDy = 0f
                        val slop = android.view.ViewConfiguration.get(uiContext).scaledTouchSlop.toFloat()
                        var horizontalMode: Boolean? = null
                        fun commitGestureSeek() {
                            if (isGestureSeeking && duration > 0) {
                                controller?.seekTo(gestureSeekTarget)
                                position = gestureSeekTarget
                                seekSettleUntilMs = android.os.SystemClock.elapsedRealtime() + 600L
                                Diagnostics.log(DiagCategory.SEEK, DiagSeverity.INFO, "GESTURE SEEK COMMITTED",
                                    "target=$gestureSeekTarget delta=${gestureSeekTarget - gestureSeekStart}",
                                    "PlayerScreen.kt:pointerInput")
                            }
                            isGestureSeeking = false
                            totalDx = 0f
                            totalDy = 0f
                            horizontalMode = null
                        }
                        detectDragGestures(
                            onDragStart = {
                                pokeHud()
                                gestureSeekStart = controller?.currentPosition ?: 0L
                                gestureSeekTarget = gestureSeekStart
                                isGestureSeeking = false
                                totalDx = 0f
                                totalDy = 0f
                                horizontalMode = null
                            },
                            onDragEnd = { commitGestureSeek() },
                            onDragCancel = { commitGestureSeek() },
                            onDrag = { change, dragAmount ->
                            change.consume()
                            totalDx += dragAmount.x
                            totalDy += dragAmount.y
                            if (horizontalMode == null &&
                                (kotlin.math.abs(totalDx) > slop || kotlin.math.abs(totalDy) > slop)
                            ) {
                                horizontalMode = kotlin.math.abs(totalDx) > kotlin.math.abs(totalDy)
                            }
                            when (horizontalMode) {
                                null -> Unit // axis not locked yet — no side effects
                                true -> {
                                    if (duration > 0) {
                                        val seek = (totalDx * 80f * gestureSensitivity).toLong()
                                        gestureSeekTarget = (gestureSeekStart + seek).coerceIn(0L, duration)
                                        isGestureSeeking = true
                                        hudVisible = true
                                    }
                                }
                                false -> {
                                val factor = dragAmount.y / 200f * gestureSensitivity
                                val isLeft = change.position.x < uiContext.resources.displayMetrics.widthPixels / 2f
                                if (isLeft) {
                                    activity?.window?.attributes?.let { attrs ->
                                        // -1f means "follow system brightness" — start from the system value.
                                        val current = if (attrs.screenBrightness < 0f) {
                                            android.provider.Settings.System.getInt(
                                                uiContext.contentResolver,
                                                android.provider.Settings.System.SCREEN_BRIGHTNESS, 128
                                            ) / 255f
                                        } else attrs.screenBrightness
                                        val next = (current - factor).coerceIn(0.01f, 1f)
                                        attrs.screenBrightness = next
                                        activity.window.attributes = attrs
                                        gestureHud = "BRIGHTNESS" to next
                                        Diagnostics.log(DiagCategory.BRIGHTNESS, DiagSeverity.INFO, "BRIGHTNESS GESTURE",
                                            "value=${(next * 100).toInt()}%", "PlayerScreen.kt:pointerInput")
                                    }
                                } else {
                                    volumeBoost = (volumeBoost - factor).coerceIn(0f, 2f)
                                    controller?.volume = volumeBoost.coerceAtMost(1f)
                                    eqController.attach(com.sajanrana.mrplayer.playback.lastAudioSessionId)
                                    eqController.setVolumeBoost((volumeBoost * 100f).coerceAtLeast(100f))
                                    gestureHud = if (volumeBoost <= 0.01f) "MUTED" to 0f
                                        else "VOLUME" to volumeBoost.coerceAtMost(1f)
                                    Diagnostics.log(DiagCategory.VOLUME, DiagSeverity.INFO, "VOLUME GESTURE",
                                        "playerVolume=${(volumeBoost.coerceAtMost(1f) * 100).toInt()}%", "PlayerScreen.kt:pointerInput")
                                }
                                }
                            }
                        }
                        )
                    }
                    .pointerInput(Unit) {
                        detectTapGestures {
                            val wasVisible = hudVisible
                            pokeHud()
                            hudVisible = !wasVisible
                        }
                    },
                factory = { ctx ->
                    PlayerView(ctx).apply {
                        playerView = this
                        player = controller
                        useController = false
                        applySubtitleStyle(this, subtitleSize, subtitleColor, subtitleBackground, subtitleOutline)
                        resizeMode = when (zoomMode) {
                            0 -> AspectRatioFrameLayout.RESIZE_MODE_FIT
                            1 -> AspectRatioFrameLayout.RESIZE_MODE_FILL
                            else -> AspectRatioFrameLayout.RESIZE_MODE_ZOOM
                        }
                        layoutParams = FrameLayout.LayoutParams(
                            FrameLayout.LayoutParams.MATCH_PARENT,
                            FrameLayout.LayoutParams.MATCH_PARENT
                        )
                    }
                },
                update = { view ->
                    // CRITICAL: factory runs with controller == null on first composition.
                    // Re-bind whenever the MediaController arrives or changes, otherwise
                    // the surface stays detached → audio plays but no video is rendered.
                    if (view.player !== controller) view.player = controller
                    view.resizeMode = when (zoomMode) {
                        0 -> AspectRatioFrameLayout.RESIZE_MODE_FIT
                        1 -> AspectRatioFrameLayout.RESIZE_MODE_FILL
                        else -> AspectRatioFrameLayout.RESIZE_MODE_ZOOM
                    }
                    applySubtitleStyle(view, subtitleSize, subtitleColor, subtitleBackground, subtitleOutline)
                }
            )
        }

        Column(
            Modifier
                .fillMaxSize()
                .graphicsLayer { alpha = if (hudVisible) 1f else 0f }
                .padding(8.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onClose) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back",
                        tint = androidx.compose.ui.graphics.Color.White)
                }
                Text(title, color = androidx.compose.ui.graphics.Color.White,
                    fontWeight = FontWeight.Bold, maxLines = 1,
                    modifier = Modifier.weight(1f).elementStyle("headings"))
                Box {
                    IconButton(onClick = { showMenu = true }) {
                        Icon(Icons.Default.MoreVert, contentDescription = "More options",
                            tint = androidx.compose.ui.graphics.Color.White)
                    }
                    DropdownMenu(expanded = showMenu, onDismissRequest = { showMenu = false }, containerColor = if (com.sajanrana.mrplayer.ui.theme.LocalResolvedTheme.current.isFrostyGlass()) androidx.compose.ui.graphics.Color(0xFFD6EEFA).copy(alpha = 0.86f)
                    else if (com.sajanrana.mrplayer.ui.theme.LocalResolvedTheme.current.isRealLiquidGlass())
                        com.sajanrana.mrplayer.theme.RealLiquidMenuContainer
                    else if (com.sajanrana.mrplayer.ui.theme.LocalResolvedTheme.current.isLiquidGloss())
                        com.sajanrana.mrplayer.theme.LiquidMenuContainer
                    else if (com.sajanrana.mrplayer.ui.theme.LocalResolvedTheme.current.isNeonGlow())
                        com.sajanrana.mrplayer.theme.NeonMenuContainer
                    else if (com.sajanrana.mrplayer.ui.theme.LocalResolvedTheme.current.isLavaHot())
                        com.sajanrana.mrplayer.theme.LavaMenuContainer
                    else androidx.compose.material3.MaterialTheme.colorScheme.surface,
                        modifier = Modifier.themeMenuSurface()) {
                        if ("ab_loop" !in hiddenFeatures) DropdownMenuItem(text = { Text("A-B Loop") }, onClick = {
                            showMenu = false
                            if (abStart < 0) { abStart = position; message = "Loop A set" }
                            else if (abEnd < 0) { abEnd = position; message = "Loop B set" }
                            else { abStart = -1; abEnd = -1; message = "Loop cleared" }
                        })
                        if ("speed_chips" !in hiddenFeatures) DropdownMenuItem(text = { Text("Speed: ${speed}x") }, onClick = {
                            showMenu = false; showSpeedSheet = !showSpeedSheet
                        })
                        if ("sleep_timer" !in hiddenFeatures) DropdownMenuItem(text = { Text("Sleep timer") }, onClick = {
                            showMenu = false; sleepTimer = 15 * 60_000L; message = "Sleep in 15 min"
                        })
                        if ("sleep_timer" !in hiddenFeatures) DropdownMenuItem(text = { Text("Sleep: end of media") }, onClick = {
                            showMenu = false; sleepAtEnd = true; sleepTimer = 0L; message = "Stops at end of media"
                        })
                        if ("keep_awake" !in hiddenFeatures) DropdownMenuItem(text = { Text("Keep awake: ${if (keepAwake) "on" else "off"}") }, onClick = {
                            showMenu = false; keepAwake = !keepAwake; activity?.keepScreenOn(keepAwake)
                        })
                        DropdownMenuItem(text = {
                            Text("Orientation: ${when (orientationMode) {
                                "PORTRAIT" -> "Lock portrait"
                                "LANDSCAPE" -> "Lock landscape"
                                "SENSOR" -> "Follow sensor"
                                else -> "Auto by video"
                            }}")
                        }, onClick = {
                            showMenu = false
                            orientationMode = when (orientationMode) {
                                "AUTO_VIDEO" -> "PORTRAIT"
                                "PORTRAIT" -> "LANDSCAPE"
                                "LANDSCAPE" -> "SENSOR"
                                else -> "AUTO_VIDEO"
                            }
                            playerVm.settingsRepository.setPlayerOrientationMode(orientationMode)
                            val vs = controller?.videoSize
                            applyOrientation(
                                vs?.width ?: 0, vs?.height ?: 0,
                                vs?.unappliedRotationDegrees ?: 0, vs?.pixelWidthHeightRatio ?: 1f,
                                force = true
                            )
                        })
                        DropdownMenuItem(text = { Text("Live seek while dragging: ${if (liveSeek) "on" else "off"}") }, onClick = {
                            showMenu = false; liveSeek = !liveSeek
                        })
                        if ("playlist_shuffle" !in hiddenFeatures) DropdownMenuItem(text = { Text("Shuffle") }, onClick = {
                            showMenu = false
                            controller?.let {
                                val on = !it.shuffleModeEnabled
                                it.setShuffleModeEnabled(on)
                                message = if (on) "Shuffle on" else "Shuffle off"
                            }
                        })
                        DropdownMenuItem(text = { Text("Repeat cycle") }, onClick = {
                            showMenu = false
                            controller?.let {
                                val next = when (it.repeatMode) {
                                    Player.REPEAT_MODE_OFF -> Player.REPEAT_MODE_ALL
                                    Player.REPEAT_MODE_ALL -> Player.REPEAT_MODE_ONE
                                    else -> Player.REPEAT_MODE_OFF
                                }
                                it.setRepeatMode(next)
                                message = "Repeat: ${when (next) {
                                    Player.REPEAT_MODE_ALL -> "All"
                                    Player.REPEAT_MODE_ONE -> "One"
                                    else -> "Off"
                                }}"
                            }
                        })
                        if ("audio_only" !in hiddenFeatures) DropdownMenuItem(text = { Text("Audio only: ${if (audioOnly) "on" else "off"}") }, onClick = {
                            showMenu = false
                            audioOnly = !audioOnly
                            controller?.let {
                                it.trackSelectionParameters = androidx.media3.common.TrackSelectionParameters.Builder()
                                    .setTrackTypeDisabled(androidx.media3.common.C.TRACK_TYPE_VIDEO, audioOnly)
                                    .build()
                            }
                            message = "Audio only ${if (audioOnly) "on" else "off"}"
                        })
                        if ("zoom_pan" !in hiddenFeatures) DropdownMenuItem(text = { Text("Zoom mode") }, onClick = {
                            showMenu = false; zoomMode = (zoomMode + 1) % 3
                        })
                        if ("frame_step" !in hiddenFeatures) DropdownMenuItem(text = { Text("Frame step +1") }, onClick = {
                            showMenu = false; controller?.let { it.seekTo(it.currentPosition + 33) }
                        })
                        if ("frame_step" !in hiddenFeatures) DropdownMenuItem(text = { Text("Frame step -1") }, onClick = {
                            showMenu = false; controller?.let { it.seekTo((it.currentPosition - 33).coerceAtLeast(0)) }
                        })
                        if ("frame_capture" !in hiddenFeatures) DropdownMenuItem(text = { Text("Save frame") }, onClick = {
                            showMenu = false
                            saveFrame(playerScope, context, controller, title) { message = it }
                        })
                        DropdownMenuItem(text = { Text("Add bookmark") }, onClick = {
                            showMenu = false; onBookmark(position); message = "Bookmark saved"
                        })
                        DropdownMenuItem(text = { Text("Favorite") }, onClick = {
                            showMenu = false; onFavorite(); message = "Favorite toggled"
                        })
                        DropdownMenuItem(text = { Text(if (superLocked) "Unlock Super Lock" else "Super Lock") }, onClick = {
                            showMenu = false; superLocked = !superLocked
                        })
                        DropdownMenuItem(text = { Text("Jump to timestamp") }, onClick = {
                            showMenu = false; showJump = true
                        })
                        if ("decoder_switch" !in hiddenFeatures) DropdownMenuItem(text = { Text("Decoder: $decoderMode (Settings)") }, onClick = {
                            showMenu = false; message = "Decoder mode is set in Settings and applies on next playback"
                        })
                        DropdownMenuItem(text = { Text("Decoder manager (1000 profiles)") }, onClick = {
                            showMenu = false
                            showDecoderManager = true
                        })
                        if ("volume_boost" !in hiddenFeatures) DropdownMenuItem(text = { Text("Volume boost +10%") }, onClick = {
                            showMenu = false
                            volumeBoost = (volumeBoost + 0.1f).coerceAtMost(2f)
                            controller?.volume = volumeBoost.coerceAtMost(1f)
                            eqController.attach(com.sajanrana.mrplayer.playback.lastAudioSessionId)
                            eqController.setVolumeBoost((volumeBoost * 100f).coerceAtLeast(100f))
                            message = "Volume boost ${(volumeBoost * 100).toInt()}%"
                        })
                        DropdownMenuItem(text = { Text("Equalizer") }, onClick = {
                            showMenu = false
                            controller?.let { eqController.attach(com.sajanrana.mrplayer.playback.lastAudioSessionId) }
                            showEqualizer = true
                        })
                        if ("visual_tuning" !in hiddenFeatures) DropdownMenuItem(text = { Text("Visual tuning") }, onClick = {
                            showMenu = false; showVisual = true
                        })
                        if ("audio_delay" !in hiddenFeatures) DropdownMenuItem(text = { Text("Audio delay") }, onClick = {
                            showMenu = false; showDelay = true
                        })
                        if ("share_info" !in hiddenFeatures) DropdownMenuItem(text = { Text("Share / media info") }, onClick = {
                            showMenu = false
                            val intent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_TEXT, "$title — ${description(controller)}")
                            }
                            runCatching { context.startActivity(Intent.createChooser(intent, "Share")) }
                        })
                    }
                }
            }

            Spacer(Modifier.weight(1f))

            if (message != null) {
                Column(Modifier.fillMaxWidth().padding(8.dp)) {
                    Text(message!!, color = MaterialTheme.colorScheme.error)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        androidx.compose.material3.TextButton(onClick = {
                            controller?.prepare(); controller?.play()
                        }) { Text("Retry", color = androidx.compose.ui.graphics.Color.White) }
                        androidx.compose.material3.TextButton(onClick = {
                            controller?.seekToNext()
                        }) { Text("Next", color = androidx.compose.ui.graphics.Color.White) }
                        androidx.compose.material3.TextButton(onClick = {
                            audioOnly = !audioOnly
                            controller?.setTrackSelectionParameters(
                                controller!!.trackSelectionParameters.buildUpon()
                                    .setTrackTypeDisabled(androidx.media3.common.C.TRACK_TYPE_VIDEO, audioOnly)
                                    .build()
                            )
                        }) { Text("Audio only", color = androidx.compose.ui.graphics.Color.White) }
                    }
                }
            }

            if (duration <= 0 && !playing) {
                Column(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp)) {
                    Text("PLAYBACK DIAGNOSTICS", color = androidx.compose.ui.graphics.Color.White,
                        style = MaterialTheme.typography.labelSmall)
                    Text(
                        diagSnapshot.ifBlank { "Waiting for media timeline…" } +
                            " | state=" + (controller?.playbackState ?: -1) +
                            " windows=" + (controller?.currentTimeline?.windowCount ?: -1),
                        color = androidx.compose.ui.graphics.Color.White.copy(alpha = 0.8f),
                        style = MaterialTheme.typography.labelSmall
                    )
                }
            }
            gestureHud?.let { (label, value) ->
                Column(
                    Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text("$label ${(value * 100).toInt()}%", color = androidx.compose.ui.graphics.Color.White,
                        style = MaterialTheme.typography.labelMedium)
                    Box(
                        Modifier.fillMaxWidth().height(6.dp)
                            .background(androidx.compose.ui.graphics.Color.White.copy(alpha = 0.2f),
                                RoundedCornerShape(3.dp))
                    ) {
                        Box(
                            Modifier.fillMaxWidth(value.coerceIn(0f, 1f)).height(6.dp)
                                .background(LocalResolvedTheme.current.accent, RoundedCornerShape(3.dp))
                        )
                    }
                }
            }
            Column(Modifier.fillMaxWidth().padding(8.dp)) {
                val progress = if (duration > 0) (position.toFloat() / duration).coerceIn(0f, 1f) else 0f
                val shownProgress = if (dragging) sliderPos else progress
                if (dragging && duration > 0) {
                    val target = (sliderPos * duration).toLong()
                    val delta = target - position
                    val sign = if (delta >= 0) "+" else "-"
                    Text(
                        "SEEK ${if (delta >= 0) "FORWARD" else "BACKWARD"}  ${time(position)} → ${time(target)}  " +
                            "$sign${time(kotlin.math.abs(delta))}",
                        color = LocalResolvedTheme.current.accent,
                        style = MaterialTheme.typography.labelMedium,
                        modifier = Modifier.padding(bottom = 4.dp)
                    )
                }
                GlowSeekBar(
                    progress = shownProgress,
                    onScrub = { value ->
                        pokeHud()
                        if (!dragging) { dragging = true; sliderPos = value }
                        else sliderPos = value
                        // Realtime scrub: seek the video while dragging (throttled)
                        val now = android.os.SystemClock.elapsedRealtime()
                        if (liveSeek && duration > 0 && now - lastLiveSeekMs > 350L) {
                            lastLiveSeekMs = now
                            val target = (value * duration).toLong()
                            controller?.seekTo(target)
                            position = target
                            seekSettleUntilMs = now + 500L
                        }
                    },
                    onScrubFinished = { value ->
                        if (duration > 0) {
                            val target = (value * duration).toLong()
                            controller?.seekTo(target)
                            position = target
                            seekSettleUntilMs = android.os.SystemClock.elapsedRealtime() + 600L
                            Diagnostics.log(DiagCategory.SEEK, DiagSeverity.INFO, "SEEK COMMITTED",
                                "target=$target duration=$duration", "PlayerScreen.kt:GlowSeekBar")
                        }
                        dragging = false
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(32.dp)
                        .elementStyle("player_seekbar")
                )
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    val shownMs = if (dragging) (sliderPos * duration).toLong() else position
                    val remain = (duration - shownMs).coerceAtLeast(0)
                    Text("Remaining -${time(remain)}", color = androidx.compose.ui.graphics.Color.White,
                        style = MaterialTheme.typography.labelMedium)
                    Text("Length ${time(duration)}", color = androidx.compose.ui.graphics.Color.White,
                        style = MaterialTheme.typography.labelMedium)
                }

                // Main controls: ONLY prev / play-pause / next / back-to-folder.
                // Every other playback feature lives in the 3-dot menu.
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    IconButton(onClick = { controller?.seekToPrevious() }) {
                        Icon(Icons.Default.SkipPrevious, contentDescription = "Previous",
                            tint = androidx.compose.ui.graphics.Color.White, modifier = Modifier.size(36.dp))
                    }
                    IconButton(onClick = {
                        Diagnostics.log(DiagCategory.PLAYBACK, DiagSeverity.INFO, "PLAY/PAUSE BUTTON",
                            "screen=VideoPlayer file=PlayerScreen.kt method=onPlayToggle", "PlayerScreen.kt:transport")
                        if (playing) controller?.pause() else controller?.play()
                    }) {
                        Icon(
                            if (playing) Icons.Default.Pause else Icons.Default.PlayArrow,
                            contentDescription = if (playing) "Pause" else "Play",
                            tint = androidx.compose.ui.graphics.Color.White,
                            modifier = Modifier.size(44.dp)
                        )
                    }
                    IconButton(onClick = { controller?.seekToNext() }) {
                        Icon(Icons.Default.SkipNext, contentDescription = "Next",
                            tint = androidx.compose.ui.graphics.Color.White, modifier = Modifier.size(36.dp))
                    }
                    IconButton(onClick = onClose) {
                        Icon(Icons.Default.FolderOpen, contentDescription = "Back to folder",
                            tint = androidx.compose.ui.graphics.Color.White, modifier = Modifier.size(32.dp))
                    }
                }

                if (showSpeedSheet) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        items(listOf(0.5f, 0.75f, 1f, 1.25f, 1.5f, 2f)) { value ->
                            TextButton(onClick = {
                                speed = value
                                controller?.setPlaybackSpeed(value)
                                showSpeedSheet = false
                            }) { Text("${value}x", color = androidx.compose.ui.graphics.Color.White) }
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        TextButton(onClick = {
                            speed = (speed - 0.1f).coerceIn(0.1f, 4f)
                            controller?.setPlaybackSpeed(speed)
                        }) { Text("-0.1x", color = androidx.compose.ui.graphics.Color.White) }
                        TextButton(onClick = {
                            speed = (speed + 0.1f).coerceIn(0.1f, 4f)
                            controller?.setPlaybackSpeed(speed)
                        }) { Text("+0.1x", color = androidx.compose.ui.graphics.Color.White) }
                    }
                }
            }
        }

        // Scrub watermark — drawn last so it is always above the HUD.
        if ((dragging || isGestureSeeking) && duration > 0) {
            val target = if (dragging) (sliderPos * duration).toLong() else gestureSeekTarget
            val base = if (dragging) position else gestureSeekStart
            val delta = target - base
            Box(
                Modifier
                    .align(Alignment.Center)
                    .zIndex(10f)
                    .background(androidx.compose.ui.graphics.Color(0xDD000000), RoundedCornerShape(12.dp))
                    .padding(horizontal = 20.dp, vertical = 12.dp)
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("SEEKING ${if (delta >= 0) "FORWARD" else "BACKWARD"}",
                        color = LocalResolvedTheme.current.accent,
                        style = MaterialTheme.typography.labelSmall)
                    Text(time(target), color = androidx.compose.ui.graphics.Color.White,
                        style = MaterialTheme.typography.headlineMedium)
                    Text("${if (delta >= 0) "+" else "-"}${time(kotlin.math.abs(delta))}  •  from ${time(base)}",
                        color = androidx.compose.ui.graphics.Color.White.copy(alpha = 0.85f),
                        style = MaterialTheme.typography.labelMedium)
                }
            }
        }

        if (showEqualizer) {
            AlertDialog(
                onDismissRequest = { showEqualizer = false },
                title = { Text("Equalizer") },
                text = {
                    Column {
                        repeat(eqController.bandCount) { i ->
                            var level by remember { mutableFloatStateOf(eqController.bandLevel(i.toShort()).toFloat()) }
                            Text("Band $i")
                            Slider(value = level, onValueChange = {
                                level = it
                                eqController.setBand(i.toShort(), it.toInt().toShort())
                            }, valueRange = -15000f..15000f)
                        }
                        var bass by remember { mutableFloatStateOf(0f) }
                        Text("Bass boost")
                        Slider(value = bass, onValueChange = {
                            bass = it
                            eqController.setBass(it.toInt().toShort())
                        }, valueRange = 0f..1000f)
                        var virt by remember { mutableFloatStateOf(0f) }
                        Text("Virtualizer")
                        Slider(value = virt, onValueChange = {
                            virt = it
                            eqController.setVirtualizer((it * 1000).toInt().toShort())
                        }, valueRange = 0f..1000f)
                    }
                },
                confirmButton = { TextButton(onClick = { showEqualizer = false }) { Text("Done") } }
            )
        }

        if (showVisual) {
            AlertDialog(
                onDismissRequest = { showVisual = false },
                title = { Text("Visual tuning") },
                text = {
                    Column {
                        Text("Brightness ${"%.2f".format(brightness)}")
                        Slider(value = brightness, onValueChange = { brightness = it }, valueRange = -0.5f..0.5f)
                        Text("Contrast ${"%.2f".format(contrast)}")
                        Slider(value = contrast, onValueChange = { contrast = it }, valueRange = -0.5f..0.5f)
                        Text("Saturation ${"%.2f".format(saturation)}")
                        Slider(value = saturation, onValueChange = { saturation = it }, valueRange = -0.5f..0.5f)
                        Text("Studio presets", style = MaterialTheme.typography.titleSmall)
                        Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                            listOf(
                                "HDR Look" to Triple(0.06f, 0.18f, 0.22f),
                                "Vivid" to Triple(0.02f, 0.12f, 0.35f),
                                "4K Sharp" to Triple(0f, 0.15f, 0.05f),
                                "Cinema" to Triple(-0.02f, 0.06f, -0.05f),
                                "Neutral" to Triple(0f, 0f, 0f)
                            ).forEach { (name, values) ->
                                TextButton(onClick = {
                                    brightness = values.first
                                    contrast = values.second
                                    saturation = values.third
                                }) { Text(name, maxLines = 1, softWrap = false) }
                            }
                        }
                        val hdrLabel = remember {
                            runCatching {
                                val types = context.display?.hdrCapabilities?.supportedHdrTypes
                                if (types != null && types.isNotEmpty()) {
                                    "HDR display: supported (${types.size} format(s))"
                                } else "HDR display: SDR only (simulated grading applied)"
                            }.getOrDefault("HDR display: unknown")
                        }
                        Text(hdrLabel, style = MaterialTheme.typography.bodySmall)
                    }
                },
                confirmButton = { TextButton(onClick = { showVisual = false }) { Text("Done") } }
            )
        }

        if (showDelay) {
            AlertDialog(
                onDismissRequest = { showDelay = false },
                title = { Text("Audio delay") },
                text = {
                    Column {
                        Text("$audioDelayMs ms")
                        Slider(value = audioDelayMs.toFloat(), onValueChange = {
                            audioDelayMs = it.toLong()
                            com.sajanrana.mrplayer.playback.AudioDelayState.delayMs = it.toLong()
                        },
                            valueRange = 0f..2000f)
                    }
                },
                confirmButton = { TextButton(onClick = { showDelay = false }) { Text("Done") } }
            )
        }

        if (superLocked) {
            Box(
                Modifier
                    .fillMaxSize()
                    .background(androidx.compose.ui.graphics.Color(0xCC000000))
                    .clickable {
                        unlockTaps++
                        if (unlockTaps >= 2) {
                            superLocked = false
                            unlockTaps = 0
                        }
                    },
                contentAlignment = Alignment.Center
            ) {
                Text("Super Lock — tap twice to unlock", color = androidx.compose.ui.graphics.Color.White)
            }
        }

        if (showJump) {
            AlertDialog(
                onDismissRequest = { showJump = false },
                title = { Text("Jump to timestamp") },
                text = {
                    Column {
                        Text("Minute: $jumpMinutes")
                        Slider(value = jumpMinutes.toFloat(), onValueChange = { jumpMinutes = it.toLong() },
                            valueRange = 0f..(duration / 60_000f).coerceAtLeast(1f))
                    }
                },
                confirmButton = {
                    TextButton(onClick = {
                        controller?.seekTo(jumpMinutes * 60_000L)
                        showJump = false
                    }) { Text("Jump") }
                },
                dismissButton = { TextButton(onClick = { showJump = false }) { Text("Cancel") } }
            )
        }

        if (message != null) {
            LaunchedEffect(message) {
                delay(2500L)
                message = null
            }
        }
    }

    com.sajanrana.mrplayer.ui.components.DecoderManagerDialog(
        open = showDecoderManager,
        onClose = { showDecoderManager = false },
        settings = playerSettings,
        onQuickMode = playerVm::setDecoderQuickMode,
        onToggleProfile = playerVm::setDecoderProfileEnabled,
        onEnableAll = { playerVm.setAllDecoderProfilesEnabled(true) },
        onDisableAll = { playerVm.setAllDecoderProfilesEnabled(false) },
        activeLabel = decoderMode
    )
}

/**
 * Ultra-thin progress bar with a small glowing dot indicator.
 * Scrubbing is realtime: the value follows the finger while pressed and
 * [onScrub] fires continuously (caller can throttle live seeks).
 */
@Composable
private fun GlowSeekBar(
    progress: Float,
    onScrub: (Float) -> Unit,
    onScrubFinished: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val resolved = LocalResolvedTheme.current
    val accent = resolved.accent
    val primary = resolved.primary
    val frostThumbImage = androidx.compose.ui.graphics.ImageBitmap.imageResource(
        com.sajanrana.mrplayer.R.drawable.slider_thumb_frosted_ice
    )
    val liquidThumbImage = androidx.compose.ui.graphics.ImageBitmap.imageResource(
        com.sajanrana.mrplayer.R.drawable.slider_thumb_liquid_gloss
    )
    val neonThumbImage = androidx.compose.ui.graphics.ImageBitmap.imageResource(
        com.sajanrana.mrplayer.R.drawable.slider_thumb_neon_glow
    )
    val lavaOn = androidx.compose.ui.graphics.ImageBitmap.imageResource(
        com.sajanrana.mrplayer.R.drawable.lava_ember_slider_track
    )
    val lavaOff = androidx.compose.ui.graphics.ImageBitmap.imageResource(
        com.sajanrana.mrplayer.R.drawable.lava_ember_slider_track_inactive
    )
    val lavaThumb = androidx.compose.ui.graphics.ImageBitmap.imageResource(
        com.sajanrana.mrplayer.R.drawable.lava_ember_slider_thumb
    )
    Canvas(
        modifier = modifier
            .pointerInput(Unit) {
                val w = size.width.toFloat().coerceAtLeast(1f)
                fun valueAt(x: Float) = (x / w).coerceIn(0f, 1f)
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    var value = valueAt(down.position.x)
                    onScrub(value)
                    down.consume()
                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.pressed } ?: break
                        value = valueAt(change.position.x)
                        onScrub(value)
                        change.consume()
                    }
                    onScrubFinished(value)
                }
            }
    ) {
        val cy = size.height / 2f
        val track = 2.dp.toPx()
        val thumbR = 5.5.dp.toPx()
        val x = (progress.coerceIn(0f, 1f)) * size.width

        // inactive track
        drawLine(
            color = Color.White.copy(alpha = 0.22f),
            start = Offset(0f, cy),
            end = Offset(size.width, cy),
            strokeWidth = track
        )
        // active track (gradient = primary → accent, both theme-driven)
        drawLine(
            brush = Brush.linearGradient(listOf(primary, accent)),
            start = Offset(0f, cy),
            end = Offset(x, cy),
            strokeWidth = track
        )
        // glow rings around the dot
        for (i in 4 downTo 1) {
            drawCircle(
                color = accent.copy(alpha = 0.10f),
                radius = thumbR + i * 4.dp.toPx(),
                center = Offset(x, cy)
            )
        }
        // Frosty thumb: crop ONLY the ice capsule from the bundled slider art.
        // Drawing the whole 1024x1024 PNG into a 26dp box squashed the track
        // into an unreadable bar — the measured capsule is x[394,629] y[300,720].
        if (resolved.isLavaHot()) {
            drawLavaSeekBar(lavaOn, lavaOff, lavaThumb, progress, size.width, size.height)
            return@Canvas
        }
        if (resolved.isNeonGlow()) {
            drawNeonThumb(neonThumbImage, x, cy, 28.dp.toPx())
            return@Canvas
        }
        if (resolved.isLiquidGloss()) {
            // Plump 30dp gel bubble, centred exactly on the track axis.
            drawLiquidThumb(liquidThumbImage, x, cy, 30.dp.toPx())
            return@Canvas
        }
        if (resolved.isFrostyGlass()) {
            val slice = com.sajanrana.mrplayer.theme.SLICE_THUMB
            val tw = 20.dp.toPx()
            val th = 28.dp.toPx()
            drawImage(
                frostThumbImage,
                androidx.compose.ui.unit.IntOffset(slice.srcLeft, slice.srcTop),
                androidx.compose.ui.unit.IntSize(
                    slice.srcRight - slice.srcLeft, slice.srcBottom - slice.srcTop
                ),
                androidx.compose.ui.unit.IntOffset((x - tw / 2f).toInt(), (cy - th / 2f).toInt()),
                androidx.compose.ui.unit.IntSize(tw.toInt(), th.toInt())
            )
            return@Canvas
        }
        // the small glowing dot indicator — primary core, accent rim, theme-driven
        drawCircle(color = accent.copy(alpha = 0.55f), radius = thumbR * 1.5f, center = Offset(x, cy))
        drawCircle(color = primary, radius = thumbR, center = Offset(x, cy))
        drawCircle(color = Color.White.copy(alpha = 0.75f), radius = thumbR * 0.35f, center = Offset(x, cy))
    }
}

private fun time(ms: Long): String {
    val total = (ms / 1000).coerceAtLeast(0)
    val h = total / 3600
    val m = (total % 3600) / 60
    val s = total % 60
    return if (h > 0) "%d:%02d:%02d".format(h, m, s) else "%02d:%02d".format(m, s)
}

/** Brightness/contrast/saturation → Compose [androidx.compose.ui.graphics.ColorMatrix], null when neutral. */
private fun visualColorMatrix(
    brightness: Float,
    contrast: Float,
    saturation: Float
): androidx.compose.ui.graphics.ColorMatrix? {
    if (brightness == 0f && contrast == 0f && saturation == 0f) return null
    val cm = android.graphics.ColorMatrix()
    val sat = saturation.coerceIn(-0.5f, 0.5f)
    val b = brightness.coerceIn(-0.25f, 0.25f)
    val c = contrast.coerceIn(-0.2f, 0.3f)
    cm.setSaturation((1f + sat).coerceIn(0.5f, 1.8f))
    val f = 1f + c
    // Clamp translation hard: -128*(1-f)+b*255 with negative values produced
    // a fully black video layer for some studio presets.
    val t = ((128f * (1f - f)) + (b * 255f)).coerceIn(-45f, 45f)
    val cbm = android.graphics.ColorMatrix(
        floatArrayOf(
            f, 0f, 0f, 0f, t,
            0f, f, 0f, 0f, t,
            0f, 0f, f, 0f, t,
            0f, 0f, 0f, 1f, 0f
        )
    )
    cm.postConcat(cbm)
    return androidx.compose.ui.graphics.ColorMatrix(cm.array)
}

/** Applies Settings → subtitle appearance (size/color/background/outline) to the PlayerView. */
private fun applySubtitleStyle(
    view: PlayerView,
    size: Float,
    color: Long,
    backgroundAlpha: Float,
    outline: Boolean
) {
    val subtitleView = view.subtitleView ?: return
    val fraction = androidx.media3.ui.SubtitleView.DEFAULT_TEXT_SIZE_FRACTION *
        if (size > 0f) size else 1f
    subtitleView.setFractionalTextSize(fraction, true)
    val fg = if (color != 0L) color.toInt() else android.graphics.Color.WHITE
    val bgAlpha255 = ((if (backgroundAlpha > 0f) backgroundAlpha.coerceIn(0.05f, 1f) else 0.5f) * 255).toInt()
    val bg = android.graphics.Color.argb(bgAlpha255, 0, 0, 0)
    subtitleView.setStyle(
        androidx.media3.ui.CaptionStyleCompat(
            fg,
            bg,
            android.graphics.Color.TRANSPARENT,
            if (outline) androidx.media3.ui.CaptionStyleCompat.EDGE_TYPE_OUTLINE
            else androidx.media3.ui.CaptionStyleCompat.EDGE_TYPE_DROP_SHADOW,
            android.graphics.Color.WHITE,
            android.graphics.Typeface.DEFAULT
        )
    )
}

private fun description(controller: Player?): String {
    val c = controller ?: return "No media"
    return "${c.mediaMetadata.title ?: "Unknown"} • ${c.mediaMetadata.artist ?: "Unknown"}"
}

@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
private fun saveFrame(
    scope: kotlinx.coroutines.CoroutineScope,
    context: Context,
    controller: Player?,
    title: String,
    report: (String) -> Unit
) {
    val uri = controller?.currentMediaItem?.localConfiguration?.uri
    if (uri == null) {
        report("No media loaded")
        return
    }
    val positionMs = controller.currentPosition
    // Retriever + MediaStore writes are IO work — never on the main thread.
    scope.launch(kotlinx.coroutines.Dispatchers.IO) {
        val retriever = android.media.MediaMetadataRetriever()
        val bitmap: Bitmap? = runCatching {
            retriever.setDataSource(context, uri)
            val timeUs = (positionMs + 100L) * 1000L
            retriever.getFrameAtTime(timeUs, android.media.MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
        }.getOrNull().also { runCatching { retriever.release() } }
        if (bitmap == null) {
            kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Main) {
                report("Frame not available for this source")
            }
            return@launch
        }
        val values = android.content.ContentValues().apply {
            put(MediaStore.Images.Media.DISPLAY_NAME, "MrPlayer_${System.currentTimeMillis()}.png")
            put(MediaStore.Images.Media.MIME_TYPE, "image/png")
            if (android.os.Build.VERSION.SDK_INT >= 29)
                put(MediaStore.Images.Media.RELATIVE_PATH, "Pictures/MrPlayer")
        }
        val result = runCatching {
            val outUri: Uri? = context.contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
            if (outUri != null) {
                context.contentResolver.openOutputStream(outUri)?.use {
                    bitmap.compress(Bitmap.CompressFormat.PNG, 100, it)
                }
                "Frame saved"
            } else "Could not save frame"
        }.getOrDefault("Could not save frame")
        kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Main) { report(result) }
    }
}
