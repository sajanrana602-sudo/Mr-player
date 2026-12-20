package com.sajanrana.mrplayer.ui.player

import android.net.Uri
import android.widget.FrameLayout
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.analytics.AnalyticsListener
import androidx.media3.ui.PlayerView

/** Pure test helpers, kept free of Android dependencies for unit tests. */
object LabMath {
    fun formatTime(ms: Long): String {
        if (ms <= 0) return "00:00"
        val total = ms / 1000
        val h = total / 3600
        val m = (total % 3600) / 60
        val s = total % 60
        return if (h > 0) "%d:%02d:%02d".format(h, m, s) else "%02d:%02d".format(m, s)
    }
    fun clampSeek(pos: Long, duration: Long): Long =
        if (duration <= 0) 0L else pos.coerceIn(0L, duration)
    fun remaining(position: Long, duration: Long): String =
        if (duration <= 0) "-00:00" else "-" + formatTime(duration - position)
}

/**
 * ISOLATED playback proof: one ExoPlayer owned by this screen, default Media3
 * renderers only (no MediaSessionService, no FFmpeg, no custom audio processor).
 * Every event shown comes from a real player callback.
 */
@Composable
fun PlaybackEngineLab(onBack: () -> Unit) {
    val context = LocalContext.current
    val events = remember { mutableStateListOf<String>() }
    val player = remember {
        ExoPlayer.Builder(context).build()
    }
    var currentUri by remember { mutableStateOf<Uri?>(null) }
    var isPlaying by remember { mutableStateOf(false) }
    var position by remember { mutableLongStateOf(0L) }
    var duration by remember { mutableLongStateOf(0L) }
    var buffered by remember { mutableLongStateOf(0L) }
    var slider by remember { mutableFloatStateOf(0f) }
    var dragging by remember { mutableStateOf(false) }
    var speed by remember { mutableFloatStateOf(1f) }
    var error by remember { mutableStateOf<String?>(null) }

    fun log(event: String) {
        if (events.size >= 120) events.removeAt(0)
        events.add(event)
    }

    DisposableEffect(player) {
        val listener = object : Player.Listener {
            override fun onPlaybackStateChanged(state: Int) {
                log("PLAYER STATE=$state")
                duration = player.duration
            }
            override fun onIsPlayingChanged(value: Boolean) { isPlaying = value; log("PLAYING=$value") }
            override fun onPlayerError(e: androidx.media3.common.PlaybackException) {
                error = "${e.errorCode}: ${e.message}"
                log("ERROR ${e.errorCode}: ${e.message}")
            }
            override fun onVideoSizeChanged(size: androidx.media3.common.VideoSize) {
                log("VIDEO SIZE=${size.width}x${size.height} rot=${size.unappliedRotationDegrees}")
            }
        }
        val analytics = object : AnalyticsListener {
            override fun onVideoDecoderInitialized(eventTime: AnalyticsListener.EventTime, decoderName: String, initializedTimestampMs: Long, initializationDurationMs: Long) {
                log("VIDEO DECODER $decoderName")
            }
            override fun onAudioDecoderInitialized(eventTime: AnalyticsListener.EventTime, decoderName: String, initializedTimestampMs: Long, initializationDurationMs: Long) {
                log("AUDIO DECODER $decoderName")
            }
            override fun onAudioSessionIdChanged(eventTime: AnalyticsListener.EventTime, audioSessionId: Int) {
                log("AUDIO SESSION=$audioSessionId")
            }
        }
        player.addListener(listener)
        player.addAnalyticsListener(analytics)
        onDispose {
            player.removeListener(listener)
            player.removeAnalyticsListener(analytics)
            player.release()
            log("PLAYER RELEASED")
        }
    }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) {
            currentUri = uri
            error = null
            log("MEDIA SELECTED $uri")
            runCatching {
                player.setMediaItem(MediaItem.fromUri(uri))
                player.prepare()
                player.play()
                log("PREPARE + PLAY")
            }.onFailure { log("SETUP FAILED ${it.message}") }
        }
    }

    // Position sampled from the real player only.
    LaunchedEffect(player) {
        while (true) {
            position = player.currentPosition
            duration = player.duration.coerceAtLeast(0)
            buffered = player.bufferedPosition
            if (!dragging && duration > 0) slider = position.toFloat() / duration
            kotlinx.coroutines.delay(200L)
        }
    }

    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).padding(12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Button(onClick = onBack) { Text("Back") }
            Text("  PLAYBACK ENGINE LAB", style = MaterialTheme.typography.titleMedium)
        }
        Box(
            Modifier.fillMaxWidth().height(260.dp)
                .background(Color.Black)
        ) {
            AndroidView(
                factory = { ctx ->
                    PlayerView(ctx).apply {
                        this.player = player
                        useController = false
                        layoutParams = FrameLayout.LayoutParams(
                            FrameLayout.LayoutParams.MATCH_PARENT,
                            FrameLayout.LayoutParams.MATCH_PARENT
                        )
                    }
                },
                update = { view -> if (view.player !== player) view.player = player },
                modifier = Modifier.fillMaxSize()
            )
        }
        Row(Modifier.fillMaxWidth().padding(top = 8.dp)) {
            Button(onClick = { picker.launch("video/*") }) { Text("Select video") }
            Button(onClick = { picker.launch("audio/*") }, Modifier.padding(start = 8.dp)) { Text("Select audio") }
            Button(onClick = { if (player.isPlaying) player.pause() else player.play() },
                Modifier.padding(start = 8.dp)) { Text(if (isPlaying) "Pause" else "Play") }
            Button(onClick = { player.stop(); player.prepare() }, Modifier.padding(start = 8.dp)) { Text("Stop") }
        }
        Text("State=${player.playbackState} pos=${LabMath.formatTime(position)} dur=${LabMath.formatTime(duration)} buffered=${LabMath.formatTime(buffered)}")
        Text("URI=${currentUri ?: "none"}", maxLines = 1)
        error?.let { Text("ERROR: $it", color = MaterialTheme.colorScheme.error) }
        Slider(
            value = slider,
            onValueChange = { dragging = true; slider = it },
            onValueChangeFinished = {
                dragging = false
                if (duration > 0) player.seekTo((slider * duration).toLong())
            },
            valueRange = 0f..1f
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Speed ${speed}x")
            Slider(value = speed, onValueChange = { speed = it; player.setPlaybackSpeed(speed) },
                valueRange = 0.25f..4f, modifier = Modifier.weight(1f))
        }
        Text("DIAGNOSTIC CONSOLE (real callbacks)", style = MaterialTheme.typography.titleSmall)
        LazyColumn(Modifier.weight(1f).fillMaxWidth()) {
            items(events) { Text(it, style = MaterialTheme.typography.labelSmall) }
        }
    }
}
