package com.sajanrana.mrplayer.data.repository

import com.sajanrana.mrplayer.core.model.FolderItem
import com.sajanrana.mrplayer.core.model.MediaItem
import com.sajanrana.mrplayer.core.model.MediaKind
import com.sajanrana.mrplayer.data.db.BookmarkDao
import com.sajanrana.mrplayer.data.db.BookmarkEntity
import com.sajanrana.mrplayer.data.db.LibraryDao
import com.sajanrana.mrplayer.data.db.LibraryItemEntity
import com.sajanrana.mrplayer.data.db.PlaylistDao
import com.sajanrana.mrplayer.data.db.PlaylistEntity
import com.sajanrana.mrplayer.data.scanner.MediaProbe
import com.sajanrana.mrplayer.data.scanner.MediaScanRules
import com.sajanrana.mrplayer.data.scanner.MediaScanner
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import org.json.JSONObject
import javax.inject.Inject
import javax.inject.Singleton

enum class MediaSurface { LIBRARY, HOME, STUDY, FOLDERS }

@Singleton
class MediaRepository @Inject constructor(
    private val libraryDao: LibraryDao,
    private val bookmarkDao: BookmarkDao,
    private val playlistDao: PlaylistDao,
    private val settingsRepository: SettingsRepository,
    private val mediaScanner: MediaScanner,
    private val hiddenMediaScanner: com.sajanrana.mrplayer.data.scanner.HiddenMediaScanner,
    private val mediaProbe: MediaProbe
) {
    private fun visible(entity: LibraryItemEntity, settings: AppSettings, surface: MediaSurface): Boolean {
        if (MediaScanRules.isInsideAndroidSystemDir(entity.path)) return false
        if (surface == MediaSurface.STUDY) return entity.isOsHidden
        if (!entity.isOsHidden) return true
        // "Truly hidden" overrides every other visibility toggle (Study surface handled above).
        if (settings.trulyHidden) return false
        // OS-hidden / dot-folder / user-hidden media (filesystem source):
        if (!settings.showHiddenGlobally) return false
        if (settings.hideFromHomeOnly && surface == MediaSurface.HOME) return false
        return true
    }

    private fun toMediaItem(entity: LibraryItemEntity) = MediaItem(
        id = entity.id,
        mediaStoreId = entity.mediaStoreId,
        uri = entity.uri,
        title = entity.title,
        path = entity.path,
        folderPath = entity.folderPath,
        folderName = entity.folderName,
        durationMs = entity.durationMs,
        sizeBytes = entity.sizeBytes,
        dateModified = entity.dateModified,
        mimeType = entity.mimeType,
        kind = if (entity.isAudio) MediaKind.AUDIO else MediaKind.VIDEO,
        isFavorite = entity.isFavorite,
        lastPositionMs = entity.lastPositionMs,
        lastPlayedAt = entity.lastPlayedAt,
        sourceType = entity.sourceType,
        isOsHidden = entity.isOsHidden,
        externalSubtitleUri = entity.externalSubtitleUri,
        width = entity.width,
        height = entity.height,
        fps = entity.fps,
        extension = entity.extension,
        addedAt = entity.addedAt
    )

    private fun filtered(
        source: Flow<List<LibraryItemEntity>>,
        surface: MediaSurface = MediaSurface.LIBRARY,
        applySort: Boolean = true
    ): Flow<List<MediaItem>> = combine(source, settingsRepository.settings) { list, settings ->
        val items = list.filter { visible(it, settings, surface) }.map(::toMediaItem)
        if (applySort) MediaSorter.sorted(items, settings.sortOrder, settings.sortAscending) else items
    }

    fun observeVideos(): Flow<List<MediaItem>> = filtered(libraryDao.observeVideos())
    fun observeAudio(): Flow<List<MediaItem>> = filtered(libraryDao.observeAudio())
    fun observeAll(): Flow<List<MediaItem>> = filtered(libraryDao.observeAll())
    fun observeFavorites(): Flow<List<MediaItem>> = filtered(libraryDao.observeFavorites())
    fun observeRecent(): Flow<List<MediaItem>> =
        filtered(libraryDao.observeRecent(), MediaSurface.HOME, applySort = false)

    fun observeHidden(): Flow<List<MediaItem>> = combine(
        libraryDao.observeAll(), settingsRepository.settings
    ) { list, settings ->
        list.filter { it.isOsHidden && !MediaScanRules.isInsideAndroidSystemDir(it.path) }
            .filter { settings.hiddenFolders.isEmpty() || it.folderPath in settings.hiddenFolders }
            .map(::toMediaItem)
    }

    fun observeFolders(): Flow<List<FolderItem>> = combine(
        libraryDao.observeAll(), settingsRepository.settings
    ) { list, settings ->
        MediaSorter.sortedFolders(
            list.filter { visible(it, settings, MediaSurface.FOLDERS) }
                .groupBy { it.folderPath }
                .map { (path, items) ->
                    FolderItem(
                        path = path,
                        name = items.firstOrNull()?.folderName ?: path.substringAfterLast('/', path),
                        itemCount = items.size,
                        videoCount = items.count { !it.isAudio },
                        audioCount = items.count { it.isAudio },
                        unplayedCount = items.count { it.lastPlayedAt == 0L },
                        totalSize = items.sumOf { it.sizeBytes },
                        newestTimestamp = items.maxOfOrNull { it.dateModified } ?: 0L,
                        lastPlayedAt = items.maxOfOrNull { it.lastPlayedAt } ?: 0L,
                        isOsHidden = items.any { it.isOsHidden }
                    )
                },
            settings.sortOrder, settings.sortAscending
        )
    }

    fun observeHiddenFolders(): Flow<List<FolderItem>> = combine(
        libraryDao.observeAll(), settingsRepository.settings
    ) { list, settings ->
        list.filter { it.isOsHidden && !MediaScanRules.isInsideAndroidSystemDir(it.path) }
            .groupBy { it.folderPath }
            .map { (path, items) ->
                FolderItem(path, items.firstOrNull()?.folderName ?: path, items.size,
                    items.count { !it.isAudio }, items.count { it.isAudio },
                    items.count { it.lastPlayedAt == 0L }, items.sumOf { it.sizeBytes },
                    items.maxOfOrNull { it.dateModified } ?: 0L,
                    items.maxOfOrNull { it.lastPlayedAt } ?: 0L, true)
            }
    }

    suspend fun refreshLibrary() = withContext(Dispatchers.IO) {
        val result = mediaScanner.scan()
        val settings = settingsRepository.current

        // Filesystem (hidden) scan runs only when needed; its result is trusted
        // for pruning FILESYSTEM rows only in that case (see below).
        val hiddenScanned = settings.showHiddenGlobally || settings.hiddenFolders.isNotEmpty()
        val hidden = if (hiddenScanned) {
            // Direct filesystem scan: only folders that actually contain
            // supported video/audio produce rows (and therefore folder tiles).
            hiddenMediaScanner.scan(true, settings.recognizeNomedia, settings.hiddenFolders).items
        } else emptyList()

        // MediaStore rows now carry isOsHidden (dot-segment detection), so
        // filesystem duplicates of the same path can be dropped safely.
        // Filesystem-only rows (not indexed by MediaStore) are kept.
        val mediaStorePaths = (result.videos + result.audio).map { it.path }.toHashSet()
        val hiddenOnly = hidden.filter { it.path !in mediaStorePaths }
        val mergedRaw = (result.videos + result.audio + hiddenOnly).filter {
            !MediaScanRules.isInsideAndroidSystemDir(it.path)
        }

        // Preserve user state across re-scans: favorites, playback progress,
        // external subtitle and in-app renames must survive a refresh instead
        // of being reset by the scanner's fresh rows.
        val existingById = libraryDao.getAll().associateBy { it.id }
        val merged = mergedRaw.map { entity ->
            val existing = existingById[entity.id] ?: existingById.values.firstOrNull { it.path == entity.path }
            if (existing == null) entity else entity.copy(
                id = existing.id,
                title = existing.title,
                isFavorite = existing.isFavorite,
                lastPositionMs = existing.lastPositionMs,
                lastPlayedAt = existing.lastPlayedAt,
                externalSubtitleUri = existing.externalSubtitleUri,
                addedAt = if (existing.addedAt != 0L) existing.addedAt else entity.addedAt
            )
        }

        // Deep scan: probe videos whose dimensions/fps MediaStore did not provide.
        val probed = if (settings.deepScanEnabled) {
            merged.map { entity ->
                if (!entity.isAudio &&
                    MediaScanRules.needsVideoProbe(entity.width, entity.height, entity.fps)
                ) {
                    val meta = runCatching {
                        mediaProbe.probe(android.net.Uri.parse(entity.uri))
                    }.getOrNull()
                    if (meta != null) entity.copy(
                        width = if (entity.width > 0) entity.width else meta.width,
                        height = if (entity.height > 0) entity.height else meta.height,
                        fps = if (entity.fps > 0f) entity.fps else meta.fps,
                        durationMs = if (entity.durationMs > 0) entity.durationMs else meta.durationMs
                    ) else entity
                } else entity
            }
        } else merged

        if (probed.isNotEmpty()) {
            libraryDao.upsertAll(probed)
        }
        val mergedIds = probed.map { it.id }
        val videoIds = result.videos.mapNotNull { e -> probed.firstOrNull { it.path == e.path }?.id }
        val audioIds = result.audio.mapNotNull { e -> probed.firstOrNull { it.path == e.path }?.id }
        val hiddenIds = hiddenOnly.mapNotNull { e -> probed.firstOrNull { it.path == e.path }?.id }
        if (mergedIds.isNotEmpty()) {
            val msKeepIds = videoIds + audioIds
            if (result.videoComplete && result.audioComplete) {
                // Full trusted sync: remove MEDIASTORE rows that no longer exist on disk.
                // FILESYSTEM (hidden) rows are only pruned when the hidden scan actually ran.
                if (msKeepIds.isNotEmpty()) {
                    libraryDao.deleteNotInSource("MEDIASTORE", msKeepIds)
                }
            } else {
                // Partial scan (permission missing/denied): only reconcile the sources we
                // could actually query — never wipe rows we were unable to see this time.
                if (result.videoComplete && videoIds.isNotEmpty()) {
                    libraryDao.deleteNotInSourceAudio("MEDIASTORE", false, videoIds)
                }
                if (result.audioComplete && audioIds.isNotEmpty()) {
                    libraryDao.deleteNotInSourceAudio("MEDIASTORE", true, audioIds)
                }
            }
            if (hiddenScanned && hiddenIds.isNotEmpty()) {
                libraryDao.deleteNotInSource("FILESYSTEM", hiddenIds)
            }
        }
        settingsRepository.setLastScanAt(System.currentTimeMillis())
    }

    suspend fun clearLibrary() = withContext(Dispatchers.IO) { libraryDao.clear() }

    fun observePlaylists() = playlistDao.observePlaylistEntities()
    fun observeBookmarks() = bookmarkDao.observeAll()
    fun observeBookmarksFor(mediaId: String) = bookmarkDao.observeForMedia(mediaId)
    suspend fun findById(id: String) = libraryDao.findById(id)
    suspend fun setFavorite(id: String, favorite: Boolean) = libraryDao.setFavorite(id, favorite)
    suspend fun updateProgress(id: String, positionMs: Long, playedAt: Long) =
        libraryDao.updateProgress(id, positionMs, playedAt)
    suspend fun setExternalSubtitle(id: String, uri: String?) = libraryDao.setExternalSubtitle(id, uri)
    suspend fun rename(id: String, title: String) = libraryDao.rename(id, title)

    suspend fun addBookmark(mediaId: String, title: String, positionMs: Long, note: String? = null) =
        bookmarkDao.insert(BookmarkEntity(0, mediaId, title, positionMs, note, System.currentTimeMillis()))
    suspend fun deleteBookmark(id: Int) = bookmarkDao.delete(id)

    suspend fun createPlaylist(name: String) =
        playlistDao.insertPlaylist(PlaylistEntity(0, name, System.currentTimeMillis()))
    suspend fun addToPlaylist(playlistId: Int, mediaId: String) =
        playlistDao.addToPlaylist(com.sajanrana.mrplayer.data.db.PlaylistItemEntity(
            playlistId, mediaId, playlistDao.nextOrder(playlistId)
        ))
    suspend fun deletePlaylist(id: Int) = playlistDao.deletePlaylistCascade(id)
    suspend fun removeFromPlaylist(playlistId: Int, mediaId: String) =
        playlistDao.removeItem(playlistId, mediaId)

    suspend fun playlistMediaIds(playlistId: Int): List<String> =
        playlistDao.observePlaylistItems(playlistId).first().map { it.mediaId }

    /** Playlists as (name, ordered media ids) for backup export. */
    suspend fun exportPlaylists(): List<Pair<String, List<String>>> =
        playlistDao.observePlaylistEntities().first().map { playlist ->
            playlist.name to playlistMediaIds(playlist.id)
        }

    /** Bookmarks as JSON objects for backup export. */
    suspend fun exportBookmarks(): List<JSONObject> =
        bookmarkDao.observeAll().first().map { b ->
            JSONObject().apply {
                put("mediaId", b.mediaId)
                put("mediaTitle", b.mediaTitle)
                put("positionMs", b.positionMs)
                put("note", b.note ?: "")
                put("createdAt", b.createdAt)
            }
        }

    /** Recreate playlists from a backup (existing library items only). */
    suspend fun importPlaylists(playlists: List<Pair<String, List<String>>>) {
        for ((name, mediaIds) in playlists) {
            if (name.isBlank()) continue
            val playlistId = createPlaylist(name)
            if (playlistId <= 0) continue
            var order = 0
            for (mediaId in mediaIds) {
                if (libraryDao.findById(mediaId) != null) {
                    playlistDao.addToPlaylist(
                        com.sajanrana.mrplayer.data.db.PlaylistItemEntity(playlistId.toInt(), mediaId, order++)
                    )
                }
            }
        }
    }

    /** Recreate bookmarks from a backup (existing library items only). */
    suspend fun importBookmarks(bookmarks: List<JSONObject>) {
        for (b in bookmarks) {
            val mediaId = b.optString("mediaId")
            if (mediaId.isEmpty() || libraryDao.findById(mediaId) == null) continue
            bookmarkDao.insert(
                BookmarkEntity(
                    id = 0,
                    mediaId = mediaId,
                    mediaTitle = b.optString("mediaTitle"),
                    positionMs = b.optLong("positionMs"),
                    note = b.optString("note").ifEmpty { null },
                    createdAt = b.optLong("createdAt", System.currentTimeMillis())
                )
            )
        }
    }
}
