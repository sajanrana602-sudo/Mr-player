package com.sajanrana.mrplayer.ui.components

import com.sajanrana.mrplayer.theme.isFrostyGlass
import com.sajanrana.mrplayer.theme.isLiquidGloss
import com.sajanrana.mrplayer.theme.liquidNavDock
import com.sajanrana.mrplayer.theme.isNeonGlow
import com.sajanrana.mrplayer.theme.neonNavDock
import com.sajanrana.mrplayer.theme.isLavaHot
import com.sajanrana.mrplayer.theme.lavaNavDock
import com.sajanrana.mrplayer.theme.LavaIcon
import com.sajanrana.mrplayer.theme.frostyNavDock

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.session.MediaController

/**
 * Persistent mini-player row, stacked ABOVE [AppBottomNav] in the Scaffold's
 * bottomBar Column. Fixed 60dp height, single-line title + subtitle and compact
 * controls — no text/icon overlap, edge-to-edge with the navigation dock.
 */
@Composable
fun MiniPlayer(controller: MediaController?, onExpand: () -> Unit) {
    if (controller == null) return
    var title by remember {
        mutableStateOf(
            controller.currentMediaItem?.mediaMetadata?.title?.toString().orEmpty()
        )
    }
    var playing by remember { mutableStateOf(controller.isPlaying) }
    DisposableEffect(controller) {
        val listener = object : Player.Listener {
            override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
                title = mediaItem?.mediaMetadata?.title?.toString().orEmpty()
            }
            override fun onIsPlayingChanged(isPlaying: Boolean) {
                playing = isPlaying
            }
        }
        controller.addListener(listener)
        onDispose { controller.removeListener(listener) }
    }
    val themeNow = com.sajanrana.mrplayer.ui.theme.LocalResolvedTheme.current
    val rm = reduceMotionOn()
    val frostyMini = themeNow.isFrostyGlass()
    val liquidMini = themeNow.isLiquidGloss()
    val neonMini = themeNow.isNeonGlow()
    val lavaMini = themeNow.isLavaHot()
    val darkText = frostyMini || liquidMini || neonMini || lavaMini
    Row(
        Modifier
            .fillMaxWidth()
            .height(60.dp)
            .then(
                when {
                    frostyMini -> Modifier.frostyNavDock(
                        RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp)
                    )
                    liquidMini -> Modifier.liquidNavDock(
                        RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp)
                    )
                    neonMini -> Modifier.neonNavDock(
                        RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp)
                    )
                    lavaMini -> Modifier.lavaNavDock(
                        RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp)
                    )
                    else -> Modifier.background(MaterialTheme.colorScheme.surface)
                }
            )
            .clickable(onClick = onExpand)
            .padding(horizontal = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier.size(38.dp).clip(RoundedCornerShape(12.dp))
                .background(
                    if (darkText) androidx.compose.ui.graphics.Color.White.copy(alpha = 0.22f)
                    else MaterialTheme.colorScheme.secondary.copy(alpha = 0.2f)
                ),
            contentAlignment = Alignment.Center
        ) {
            if (lavaMini) {
                LavaIcon(com.sajanrana.mrplayer.R.drawable.lava_ember_ic_music, 20.dp)
            } else {
                Icon(
                    Icons.Default.MusicNote, contentDescription = null,
                    tint = if (frostyMini) androidx.compose.ui.graphics.Color.White
                    else if (liquidMini) androidx.compose.ui.graphics.Color(0xFFE0F7FA)
                    else MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.size(20.dp)
                        .floating(amplitude = 4.dp, speed = 1f, reduceMotion = rm)
                )
            }
        }
        Column(
            Modifier.weight(1f).padding(horizontal = 10.dp),
            verticalArrangement = androidx.compose.foundation.layout.Arrangement.Center
        ) {
            Text(
                title.ifBlank { "No title" },
                style = MaterialTheme.typography.bodyMedium,
                color = if (liquidMini || neonMini || lavaMini) androidx.compose.ui.graphics.Color(0xFFFFFFFF)
                else if (frostyMini) androidx.compose.ui.graphics.Color(0xFF0B2436)
                else MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                "Now playing",
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
                style = MaterialTheme.typography.labelSmall,
                color = if (lavaMini) com.sajanrana.mrplayer.theme.LavaMuted
                else if (neonMini) com.sajanrana.mrplayer.theme.NeonMuted
                else if (liquidMini) com.sajanrana.mrplayer.theme.LiquidSubText
                else if (frostyMini) androidx.compose.ui.graphics.Color(0xFF0B2436).copy(alpha = 0.7f)
                else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.75f)
            )
        }
        IconButton(
            onClick = { if (playing) controller.pause() else controller.play() },
            modifier = Modifier.size(40.dp)
        ) {
            if (lavaMini) {
                LavaIcon(
                    if (playing) com.sajanrana.mrplayer.R.drawable.lava_ember_ic_pause
                    else com.sajanrana.mrplayer.R.drawable.lava_ember_ic_play, 22.dp
                )
            } else Icon(
                if (playing) Icons.Default.Pause else Icons.Default.PlayArrow,
                contentDescription = if (playing) "Pause" else "Play",
                modifier = Modifier.size(22.dp)
                    .floating(amplitude = 4.dp, speed = 1f, reduceMotion = rm),
                tint = if (liquidMini || neonMini) androidx.compose.ui.graphics.Color(0xFFFFFFFF)
                else if (frostyMini) androidx.compose.ui.graphics.Color(0xFF0B2436)
                else MaterialTheme.colorScheme.onSurface
            )
        }
        IconButton(onClick = { controller.seekToNext() }, modifier = Modifier.size(40.dp)) {
            if (lavaMini) {
                LavaIcon(com.sajanrana.mrplayer.R.drawable.lava_ember_ic_next, 22.dp)
            } else Icon(
                Icons.Default.SkipNext, contentDescription = "Next",
                modifier = Modifier.size(22.dp)
                    .floating(amplitude = 4.dp, speed = 1f, reduceMotion = rm),
                tint = if (liquidMini || neonMini) androidx.compose.ui.graphics.Color(0xFFFFFFFF)
                else if (frostyMini) androidx.compose.ui.graphics.Color(0xFF0B2436)
                else MaterialTheme.colorScheme.onSurface
            )
        }
        IconButton(onClick = { controller.stop() }, modifier = Modifier.size(40.dp)) {
            if (lavaMini) {
                LavaIcon(com.sajanrana.mrplayer.R.drawable.lava_ember_ic_close, 22.dp)
            } else Icon(
                Icons.Default.Close, contentDescription = "Stop",
                modifier = Modifier.size(22.dp)
                    .floating(amplitude = 4.dp, speed = 1f, reduceMotion = rm),
                tint = if (liquidMini || neonMini) androidx.compose.ui.graphics.Color(0xFFFFFFFF)
                else if (frostyMini) androidx.compose.ui.graphics.Color(0xFF0B2436)
                else MaterialTheme.colorScheme.onSurface
            )
        }
    }
}
