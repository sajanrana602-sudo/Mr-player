package com.sajanrana.mrplayer.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.sajanrana.mrplayer.core.model.MediaItem
import com.sajanrana.mrplayer.data.repository.AppSettings
import com.sajanrana.mrplayer.data.repository.CustomColor
import com.sajanrana.mrplayer.data.repository.MediaRepository
import com.sajanrana.mrplayer.data.repository.SettingsRepository
import com.sajanrana.mrplayer.data.repository.ViewConfig
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class MainViewModel @Inject constructor(
    val settingsRepository: SettingsRepository,
    val mediaRepository: MediaRepository,
    val featureState: com.sajanrana.mrplayer.data.repository.FeatureStateRepository,
    val fileOps: com.sajanrana.mrplayer.data.repository.FileOperationsRepository
) : ViewModel() {

    init {
        // Always scan on app open: hidden/dot folders with media must be detected
        // immediately without any user button or manual refresh.
        viewModelScope.launch { refreshLibrary() }
    }

    val pinnedFolders: StateFlow<Set<String>> = featureState.pinnedFolders
    val playCounts: StateFlow<Map<String, Int>> = featureState.playCounts

    val settings: StateFlow<AppSettings> = settingsRepository.settings.stateIn(
        viewModelScope, SharingStarted.Eagerly, settingsRepository.current
    )
    val allVideos: StateFlow<List<MediaItem>> = mediaRepository.observeVideos().stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList()
    )
    val allAudio: StateFlow<List<MediaItem>> = mediaRepository.observeAudio().stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList()
    )
    val allFolders = mediaRepository.observeFolders().stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList()
    )
    val favorites = mediaRepository.observeFavorites().stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList()
    )
    val recent = mediaRepository.observeRecent().stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList()
    )
    val hidden = mediaRepository.observeHidden().stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList()
    )
    val hiddenFolders = mediaRepository.observeHiddenFolders().stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList()
    )
    val playlists = mediaRepository.observePlaylists().stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList()
    )
    val bookmarks = mediaRepository.observeBookmarks().stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList()
    )

    private val _message = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val message: SharedFlow<String> = _message

    fun refreshLibrary() = viewModelScope.launch {
        runCatching { mediaRepository.refreshLibrary() }
            .onFailure { _message.tryEmit("Scan failed: ${it.message ?: "unknown"}") }
    }

    fun setTheme(id: String) = settingsRepository.setThemeId(id)

    /** Pick one of the 6 realtime engines (switches to the neutral base theme). */
    fun selectEngine(id: String) {
        val engine = com.sajanrana.mrplayer.theme.VisualEngine.byId(id) ?: return
        val previous = settingsRepository.current.visualEngine
        settingsRepository.setVisualEngine(engine.id)
        // Full-theme engines use their own theme id; others use neutral base.
        settingsRepository.setThemeId(
            when (engine) {
                com.sajanrana.mrplayer.theme.VisualEngine.LAVA_HOT -> "lava_hot"
                com.sajanrana.mrplayer.theme.VisualEngine.REAL_LIQUID_GLASS -> "real_liquid_glass"
                else -> "fully_custom"
            }
        )
        if (previous == engine.id) return
        // Sensible per-engine defaults (never near-zero for glass/frost/liquid/neon);
        // the sliders stay fully manual afterwards.
        val s = settingsRepository.current
        when (engine) {
            com.sajanrana.mrplayer.theme.VisualEngine.FROSTED_GLASS -> {
                setGlassEnabled(true); setGlassDensity(0.6f); setBlur(0.5f)
            }
            com.sajanrana.mrplayer.theme.VisualEngine.LIQUID_GLOSS -> {
                setGlassEnabled(true); setGlassDensity(0.7f); setBlur(0.4f)
            }
            com.sajanrana.mrplayer.theme.VisualEngine.NEON_GLOW -> {
                setNeonAccent(true); setNeon(0.8f)
            }
            com.sajanrana.mrplayer.theme.VisualEngine.LAVA_HOT -> {
                setGlassEnabled(true); setGlassDensity(0.4f); setBlur(0.3f)
            }
            com.sajanrana.mrplayer.theme.VisualEngine.REAL_LIQUID_GLASS -> {
                setGlassEnabled(true); setGlassDensity(0.8f); setBlur(0.45f)
            }
            com.sajanrana.mrplayer.theme.VisualEngine.OBSIDIAN_CLEAN -> {
                if (s.glassDensity == 0f) setGlassDensity(0.15f)
                if (s.blurStrength == 0f) setBlur(0.1f)
                if (s.neonIntensity == 0f) setNeon(0.1f)
            }
            com.sajanrana.mrplayer.theme.VisualEngine.CUSTOM_LIVE -> {
                if (s.glassDensity == 0f) setGlassDensity(0.5f)
                if (s.blurStrength == 0f) setBlur(0.3f)
                if (s.neonIntensity == 0f) setNeon(0.5f)
            }
        }
    }

    /** Pick a legacy theme from the 10-slot list (clears the engine). */
    fun selectTheme(id: String) {
        settingsRepository.setVisualEngine(null)
        settingsRepository.setThemeId(id)
        // Family defaults so Glass/Neon presets are never visually dead on first tap.
        val spec = com.sajanrana.mrplayer.theme.themeById(id)
        val s = settingsRepository.current
        when (spec.family) {
            com.sajanrana.mrplayer.theme.ThemeFamily.GLASS,
            com.sajanrana.mrplayer.theme.ThemeFamily.LIQUID -> {
                setGlassEnabled(true)
                if (s.glassDensity == 0f) setGlassDensity(0.6f)
                if (s.blurStrength == 0f) setBlur(0.3f)
            }
            com.sajanrana.mrplayer.theme.ThemeFamily.NEON -> {
                setNeonAccent(true)
                if (s.neonIntensity == 0f) setNeon(0.8f)
            }
            else -> Unit
        }
        if (id == "glow_glass_neon") {
            setNeonAccent(true)
            if (s.neonIntensity == 0f) setNeon(0.8f)
        }
    }

    /** One-tap balanced defaults for the visual engine + sliders. */
    fun resetVisualDefaults() {
        settingsRepository.setThemeId("midnight")
        settingsRepository.setVisualEngine(com.sajanrana.mrplayer.theme.VisualEngine.OBSIDIAN_CLEAN.id)
        settingsRepository.setCustomColor(CustomColor("primary", 0))
        settingsRepository.setCustomColor(CustomColor("accent", 0))
        settingsRepository.setCustomColor(CustomColor("background", 0))
        settingsRepository.setGlassEnabled(true)
        settingsRepository.setNeonAccent(true)
        settingsRepository.setReduceMotion(false)
        settingsRepository.setGlassDensity(0.5f)
        settingsRepository.setBlurStrength(0.3f)
        settingsRepository.setNeonIntensity(0.6f)
        settingsRepository.setAnimationSpeed(1.0f)
        settingsRepository.setDensity(1.0f)
        featureState.setGestureSensitivity(1.0f)
    }

    fun setAccentColor(argb: Long) =
        settingsRepository.setCustomColor(CustomColor("accent", argb))
    fun setCustomColor(color: CustomColor) = settingsRepository.setCustomColor(color)
    fun setGlassDensity(value: Float) = settingsRepository.setGlassDensity(value)
    fun setBlur(value: Float) = settingsRepository.setBlurStrength(value)
    fun setNeon(value: Float) = settingsRepository.setNeonIntensity(value)
    fun setAnimationSpeed(value: Float) = settingsRepository.setAnimationSpeed(value)
    fun setWallpaper(uri: String?) = settingsRepository.setWallpaper(uri)
    fun setWallpaperMode(value: String) = settingsRepository.setWallpaperMode(value)
    fun setDensity(value: Float) = settingsRepository.setDensity(value)
    fun setReduceMotion(value: Boolean) = settingsRepository.setReduceMotion(value)
    fun setGlassEnabled(value: Boolean) = settingsRepository.setGlassEnabled(value)
    fun setNeonAccent(value: Boolean) = settingsRepository.setNeonAccent(value)
    fun setDynamicAmbiance(value: Boolean) = settingsRepository.setDynamicAmbiance(value)
    fun setFolderFlicker(value: Boolean) = settingsRepository.setFolderFlicker(value)
    fun setBackgroundPlay(value: Boolean) = settingsRepository.setBackgroundPlay(value)
    fun setResumePlayback(value: Boolean) = settingsRepository.setResumePlayback(value)
    fun setAutoScan(value: Boolean) = settingsRepository.setAutoScan(value)
    fun setHiddenTreeUri(uri: String?) = settingsRepository.setHiddenTreeUri(uri)
    fun setShowHiddenGlobally(value: Boolean) {
        settingsRepository.setShowHiddenGlobally(value)
        // Dot-folders and .nomedia media are only scanned when this toggle is on.
        // Rescan immediately so they appear without a manual "Scan now".
        refreshLibrary()
    }
    fun setStudyButtonVisible(value: Boolean) = settingsRepository.setStudyButtonVisible(value)
    fun setStudyBiometric(value: Boolean) = settingsRepository.setStudyBiometric(value)
    fun setFoldersTabVisible(value: Boolean) = settingsRepository.setFoldersTabVisible(value)
    fun setMusicTabVisible(value: Boolean) = settingsRepository.setMusicTabVisible(value)
    fun setListsTabVisible(value: Boolean) = settingsRepository.setListsTabVisible(value)
    fun setHideFromHomeOnly(value: Boolean) = settingsRepository.setHideFromHomeOnly(value)
    fun setTrulyHidden(value: Boolean) = settingsRepository.setTrulyHidden(value)
    fun setRequireUnhideBiometric(value: Boolean) = settingsRepository.setRequireUnhideBiometric(value)
    fun setDecoderMode(value: String) = settingsRepository.setDecoderMode(value)
    fun setDecoderQuickMode(value: String) = settingsRepository.setDecoderQuickMode(value)
    fun setDecoderProfileEnabled(id: String, enabled: Boolean) =
        settingsRepository.setDecoderProfileEnabled(id, enabled)
    fun setAllDecoderProfilesEnabled(enabled: Boolean) =
        settingsRepository.setAllDecoderProfilesEnabled(enabled)
    fun setFoldersViewMode(value: String) = settingsRepository.setFoldersViewMode(value)
    fun setFilesViewMode(value: String) = settingsRepository.setFilesViewMode(value)
    fun setSubtitleSize(value: Float) = settingsRepository.setSubtitleSize(value)
    fun setSubtitleColor(value: Long) = settingsRepository.setSubtitleColor(value)
    fun setSubtitleBackground(value: Float) = settingsRepository.setSubtitleBackground(value)
    fun setSubtitleOutline(value: Boolean) = settingsRepository.setSubtitleOutline(value)
    fun deleteBookmark(id: Int) = viewModelScope.launch { mediaRepository.deleteBookmark(id) }
    fun setDeepScanEnabled(value: Boolean) = settingsRepository.setDeepScanEnabled(value)
    fun setCustomAppTitle(value: String?) = settingsRepository.setCustomAppTitle(value)
    fun setFolderColor(path: String, argb: Long) = settingsRepository.setFolderColor(path, argb)
    fun clearFolderColor(path: String) = settingsRepository.clearFolderColor(path)
    fun toggleHiddenFolder(path: String) = settingsRepository.toggleHiddenFolder(path)
    fun saveViewConfig(config: ViewConfig) = settingsRepository.saveViewConfig(config)

    fun toggleFavorite(item: MediaItem) = viewModelScope.launch {
        mediaRepository.setFavorite(item.id, !item.isFavorite)
    }

    fun createFolder(parent: String, name: String) = viewModelScope.launch {
        val created = fileOps.createDestinationFolder(parent, name)
        if (created != null) {
            _message.tryEmit("Folder created")
            refreshLibrary()
        } else {
            _message.tryEmit("Could not create folder — allow All files access and retry")
        }
    }

    fun deletePaths(paths: List<String>) = viewModelScope.launch {
        val result = fileOps.deleteSelection(paths)
        _message.tryEmit(result.message)
        refreshLibrary()
    }

    fun copyPaths(paths: List<String>, destination: String) = viewModelScope.launch {
        val result = fileOps.execute(
            com.sajanrana.mrplayer.data.repository.FileOpMode.COPY, paths, destination
        )
        _message.tryEmit(result.message)
        refreshLibrary()
    }

    fun movePaths(paths: List<String>, destination: String) = viewModelScope.launch {
        val result = fileOps.execute(
            com.sajanrana.mrplayer.data.repository.FileOpMode.MOVE, paths, destination
        )
        _message.tryEmit(result.message)
        refreshLibrary()
    }

    fun renamePath(path: String, newName: String) = viewModelScope.launch {
        val result = fileOps.renamePath(path, newName)
        _message.tryEmit(result.message)
        if (result.success > 0) refreshLibrary()
    }

    fun batchFavorite(items: List<MediaItem>, favorite: Boolean) = viewModelScope.launch {
        items.forEach { mediaRepository.setFavorite(it.id, favorite) }
    }

    fun batchAddToPlaylist(playlistId: Int, items: List<MediaItem>) = viewModelScope.launch {
        items.forEach { runCatching { mediaRepository.addToPlaylist(playlistId, it.id) } }
    }

    fun batchRename(items: List<MediaItem>, suffix: String) = viewModelScope.launch {
        items.forEach { mediaRepository.rename(it.id, it.title + suffix) }
    }

    fun addBookmark(item: MediaItem, positionMs: Long) = viewModelScope.launch {
        mediaRepository.addBookmark(item.id, item.title, positionMs)
    }

    fun createPlaylist(name: String) = viewModelScope.launch {
        runCatching { mediaRepository.createPlaylist(name) }
            .onFailure { _message.tryEmit("Could not create playlist") }
    }

    fun createPlaylistAndAdd(name: String, items: List<MediaItem>) = viewModelScope.launch {
        runCatching {
            val id = mediaRepository.createPlaylist(name)
            if (id > 0) items.forEach { mediaRepository.addToPlaylist(id.toInt(), it.id) }
            _message.tryEmit("Added ${items.size} item(s) to \"$name\"")
        }.onFailure { _message.tryEmit("Could not create playlist") }
    }

    /** Full backup: playlists + bookmarks + key settings (Settings → Export). */
    suspend fun buildBackupJson(): String = featureState.exportBackup(
        playlists = mediaRepository.exportPlaylists(),
        bookmarks = mediaRepository.exportBookmarks(),
        settings = settingsRepository.current
    )

    /** Restore a backup produced by [buildBackupJson]. Returns false on bad input. */
    suspend fun restoreBackupJson(json: String): Boolean {
        val data = featureState.importBackup(json) ?: return false
        val current = settingsRepository.current
        data.themeId?.let { setTheme(it) }
        data.reduceMotion?.let { setReduceMotion(it) }
        data.glassEnabled?.let { setGlassEnabled(it) }
        data.neonAccent?.let { setNeonAccent(it) }
        val viewConfig = current.toViewConfig().copy(
            viewMode = data.viewMode ?: current.viewMode,
            layoutMode = data.layoutMode ?: current.layoutMode,
            sortOrder = data.sortOrder ?: current.sortOrder,
            sortAscending = data.sortAscending ?: current.sortAscending
        )
        saveViewConfig(viewConfig)
        if (data.playlists.isNotEmpty()) mediaRepository.importPlaylists(data.playlists)
        if (data.bookmarks.isNotEmpty()) mediaRepository.importBookmarks(data.bookmarks)
        _message.tryEmit("Backup restored")
        return true
    }

    fun addToPlaylist(playlistId: Int, mediaId: String) = viewModelScope.launch {
        runCatching { mediaRepository.addToPlaylist(playlistId, mediaId) }
    }

    fun deletePlaylist(id: Int) = viewModelScope.launch { mediaRepository.deletePlaylist(id) }
    fun removeFromPlaylist(playlistId: Int, mediaId: String) = viewModelScope.launch {
        mediaRepository.removeFromPlaylist(playlistId, mediaId)
    }
}
