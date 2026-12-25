package com.sajanrana.mrplayer.ui.player

import android.content.ComponentName
import android.view.WindowManager
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.google.common.util.concurrent.MoreExecutors
import com.sajanrana.mrplayer.data.repository.SettingsRepository
import com.sajanrana.mrplayer.playback.PlaybackService
import com.sajanrana.mrplayer.theme.ThemeManager
import com.sajanrana.mrplayer.theme.resolveTheme
import com.sajanrana.mrplayer.ui.theme.MrPlayerTheme
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import javax.inject.Inject

@AndroidEntryPoint
class PlayerActivity : ComponentActivity() {
    @Inject lateinit var themeManager: ThemeManager
    @Inject lateinit var settingsRepository: SettingsRepository
    private val viewModel: com.sajanrana.mrplayer.ui.MainViewModel by viewModels()

    private var controller: Player? = null
    private var localPlayer: ExoPlayer? = null
    private var keepAwake = false
    private val detachedScope = kotlinx.coroutines.CoroutineScope(
        kotlinx.coroutines.SupervisorJob() + Dispatchers.IO
    )
    private val controllerState = mutableStateOf<Player?>(null)
    private val titleState = mutableStateOf("")
    private val currentIndexState = mutableIntStateOf(0)

    private lateinit var ids: List<String>
    private lateinit var paths: List<String>
    private lateinit var titles: List<String>
    private lateinit var uris: List<String>

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val data = PlayerLauncher.readData(intent)
        uris = data.uris
        titles = data.titles
        ids = data.ids
        paths = data.paths
        // External VIEW / SAF document launch: no extras, single-item queue.
        intent.data?.let { uri ->
            if (uris.isEmpty()) {
                uris = listOf(uri.toString())
                titles = listOf(uri.lastPathSegment ?: "External media")
                ids = listOf("external:${uri}")
                paths = listOf("")
            }
        }
        val startIndex = data.startIndex.coerceIn(0, (uris.size - 1).coerceAtLeast(0))
        currentIndexState.intValue = startIndex
        titleState.value = titles.getOrNull(startIndex) ?: ""

        setContent {
            val theme by themeManager.current.collectAsStateWithLifecycle(
                initialValue = resolveTheme(com.sajanrana.mrplayer.data.repository.AppSettings())
            )
            val settings by settingsRepository.settings.collectAsStateWithLifecycle()
            val gestureSensitivity by viewModel.featureState.gestureSensitivity
                .collectAsStateWithLifecycle()
            val placements by settingsRepository.placements.collectAsStateWithLifecycle()
            val hiddenFeatures = placements
                .filter { it.slot == "THREE_DOT_MENU" && !it.visible }
                .map { it.featureId }
                .toSet()
            MrPlayerTheme(theme) {
                PlayerScreen(
                    title = titleState.value,
                    controller = controllerState.value,
                    onClose = { closePlayer() },
                    onBookmark = { pos -> saveBookmark(pos) },
                    onFavorite = { toggleFavorite() },
                    gestureSensitivity = gestureSensitivity,
                    decoderMode = settings.decoderMode,
                    subtitleSize = settings.subtitleSize,
                    subtitleColor = settings.subtitleColor,
                    subtitleBackground = settings.subtitleBackground,
                    subtitleOutline = settings.subtitleOutline,
                    hiddenFeatures = hiddenFeatures
                )
            }
        }

        val token = SessionToken(this, ComponentName(this, PlaybackService::class.java))
        val future = MediaController.Builder(this, token).buildAsync()
        future.addListener({
            try {
                val c = future.get()
                com.sajanrana.mrplayer.playback.PlaybackDiagnostics.add("ACTIVITY", "controller connected")
                controller = c
                controllerState.value = c
                val items = uris.mapIndexed { i, uri ->
                    MediaItem.Builder().setUri(uri).setMediaMetadata(
                        androidx.media3.common.MediaMetadata.Builder()
                            .setTitle(titles.getOrNull(i) ?: "")
                            .build()
                    ).build()
                }
                if (items.isEmpty()) {
                    titleState.value = c.mediaMetadata.title?.toString().orEmpty()
                    extractAmbiance(c.currentMediaItem?.localConfiguration?.uri)
                    c.addListener(object : Player.Listener {
                        override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
                            titleState.value = mediaItem?.mediaMetadata?.title?.toString().orEmpty()
                        }
                    })
                    return@addListener
                }
                c.setMediaItems(items, startIndex, 0L)
                if (settingsRepository.current.resumePlayback) {
                    val resumeId = ids.getOrNull(startIndex)
                    if (!resumeId.isNullOrBlank()) {
                        lifecycleScope.launch {
                            val saved = withContext(Dispatchers.IO) {
                                runCatching { viewModel.mediaRepository.findById(resumeId) }.getOrNull()
                            }
                            val pos = saved?.lastPositionMs ?: 0L
                            val dur = saved?.durationMs ?: 0L
                            if (pos > 0 && (dur <= 0 || pos < dur - 5_000)) c.seekTo(startIndex, pos)
                        }
                    }
                }
                c.prepare()
                c.play()
                extractAmbiance(uris.getOrNull(startIndex)?.let { android.net.Uri.parse(it) })
                viewModel.featureState.recordPlay(ids.getOrNull(startIndex) ?: "")
                c.addListener(object : Player.Listener {
                    override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
                        val index = c.currentMediaItemIndex
                        currentIndexState.intValue = index
                        titleState.value = titles.getOrNull(index) ?: ""
                        mediaItem?.localConfiguration?.uri?.let { extractAmbiance(it) }
                        viewModel.featureState.recordPlay(ids.getOrNull(index) ?: "")
                    }
                    override fun onIsPlayingChanged(isPlaying: Boolean) {
                        if (!isPlaying) saveProgress()
                    }
                    override fun onPlayerError(error: androidx.media3.common.PlaybackException) {
                        com.sajanrana.mrplayer.playback.PlaybackDiagnostics.add(
                            "ACTIVITY", "player error: ${error.errorCodeName} ${error.message}"
                        )
                        android.widget.Toast.makeText(
                            this@PlayerActivity,
                            "Playback error: ${error.errorCodeName}",
                            android.widget.Toast.LENGTH_LONG
                        ).show()
                    }
                })
                lifecycleScope.launch {
                    while (isActive) {
                        delay(5_000)
                        if (c.isPlaying) saveProgress()
                    }
                }
            } catch (t: Throwable) {
                com.sajanrana.mrplayer.playback.PlaybackDiagnostics.add(
                    "ACTIVITY", "controller failed: ${t.javaClass.simpleName}: ${t.message}; local fallback"
                )
                val lp = ExoPlayer.Builder(this@PlayerActivity).build()
                localPlayer = lp
                controller = lp
                controllerState.value = lp
                val items = uris.mapIndexed { i, uri ->
                    MediaItem.Builder().setUri(uri).setMediaMetadata(
                        androidx.media3.common.MediaMetadata.Builder().setTitle(titles.getOrNull(i) ?: "").build()
                    ).build()
                }
                lp.setMediaItems(items, startIndex, 0L)
                lp.prepare()
                lp.play()
            }
        }, MoreExecutors.directExecutor())
    }

    private fun currentId(): String? = ids.getOrNull(currentIndexState.intValue)
    private fun currentPath(): String? = paths.getOrNull(currentIndexState.intValue)

    private fun saveProgress() {
        val c = controller ?: return
        val id = currentId() ?: return
        if (id.isBlank()) return
        val pos = c.currentPosition
        // Detached scope: must survive onDestroy (lifecycleScope is cancelled
        // right after, which would drop the final save).
        detachedScope.launch {
            runCatching {
                viewModel.mediaRepository.updateProgress(id, pos, System.currentTimeMillis())
            }
        }
    }

    private fun saveBookmark(pos: Long) {
        val id = currentId()
        if (id.isNullOrBlank()) return
        viewModel.addBookmark(
            com.sajanrana.mrplayer.core.model.MediaItem(
                id = id,
                mediaStoreId = 0,
                uri = uris.getOrNull(currentIndexState.intValue).orEmpty(),
                title = titles.getOrNull(currentIndexState.intValue) ?: "",
                path = currentPath().orEmpty(),
                folderPath = "",
                folderName = "",
                durationMs = 0,
                sizeBytes = 0,
                dateModified = 0,
                mimeType = "",
                kind = com.sajanrana.mrplayer.core.model.MediaKind.VIDEO
            ),
            pos
        )
    }

    private fun toggleFavorite() {
        val id = currentId()
        if (id.isNullOrBlank()) return
        viewModel.toggleFavorite(
            com.sajanrana.mrplayer.core.model.MediaItem(
                id = id,
                mediaStoreId = 0,
                uri = uris.getOrNull(currentIndexState.intValue).orEmpty(),
                title = titles.getOrNull(currentIndexState.intValue) ?: "",
                path = currentPath().orEmpty(),
                folderPath = "",
                folderName = "",
                durationMs = 0,
                sizeBytes = 0,
                dateModified = 0,
                mimeType = "",
                kind = com.sajanrana.mrplayer.core.model.MediaKind.VIDEO
            )
        )
    }

    private fun closePlayer() {
        saveProgress()
        if (!settingsRepository.current.backgroundPlay) {
            runCatching { controller?.stop() }
        }
        finish()
    }

    /** Color Ambiance theme: pull the media's colors and re-theme the whole app. */
    private fun extractAmbiance(uri: android.net.Uri?) {
        if (uri == null) return
        lifecycleScope.launch(Dispatchers.IO) {
            val colors = com.sajanrana.mrplayer.theme.AmbianceExtractor.fromMedia(applicationContext, uri)
            if (colors != null) {
                withContext(Dispatchers.Main) {
                    themeManager.setAmbiance(colors)
                }
            }
        }
    }

    override fun onStart() {
        super.onStart()
        // While visible: keep awake only if user enabled "Keep awake" or video is playing.
        if (keepAwake || controller?.isPlaying == true) {
            window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
        hideSystemBars()
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus && !isInPictureInPictureMode) hideSystemBars()
    }

    /** Immersive player: system back/home/menu bars never collapse the HUD. */
    private fun hideSystemBars() {
        WindowCompat.setDecorFitsSystemWindows(window, false)
        WindowInsetsControllerCompat(window, window.decorView).apply {
            hide(WindowInsetsCompat.Type.systemBars())
            systemBarsBehavior =
                WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        }
    }

    override fun onStop() {
        super.onStop()
        // Not PiP, not finishing to background-play: if backgroundPlay is off, pause so no orphaned audio remains.
        val backgroundPlay = runCatching { settingsRepository.current.backgroundPlay }.getOrDefault(false)
        if (!backgroundPlay) {
            controller?.pause()
        }
    }

    override fun onUserLeaveHint() {
        super.onUserLeaveHint()
        val c = controller
        if (c != null && c.isPlaying && android.os.Build.VERSION.SDK_INT >= 26) {
            runCatching {
                val size = c.videoSize
                val aspect = if (size.width > 0 && size.height > 0) {
                    val ratio = size.width.toFloat() / size.height.toFloat()
                    android.util.Rational(
                        (ratio * 1000).toInt().coerceIn(420, 2380), 1000
                    )
                } else {
                    android.util.Rational(16, 9)
                }
                enterPictureInPictureMode(
                    android.app.PictureInPictureParams.Builder()
                        .setAspectRatio(aspect)
                        .build()
                )
            }
        }
    }

    override fun onPictureInPictureModeChanged(isInPictureInPictureMode: Boolean) {
        super.onPictureInPictureModeChanged(isInPictureInPictureMode)
        // Always re-apply the modern immersive controller; deprecated
        // View.SYSTEM_UI_* flags are no longer used here.
        hideSystemBars()
    }

    override fun onDestroy() {
        saveProgress()
        controller?.release()
        controller = null
        localPlayer = null
        super.onDestroy()
    }

    fun keepScreenOn(enabled: Boolean) {
        keepAwake = enabled
        if (enabled) window.addFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        else window.clearFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
    }
}
