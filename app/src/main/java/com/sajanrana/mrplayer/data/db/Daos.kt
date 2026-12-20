package com.sajanrana.mrplayer.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface LibraryDao {
    @Query("SELECT * FROM library WHERE isAudio = 0 ORDER BY title COLLATE NOCASE ASC")
    fun observeVideos(): Flow<List<LibraryItemEntity>>

    @Query("SELECT * FROM library WHERE isAudio = 1 ORDER BY title COLLATE NOCASE ASC")
    fun observeAudio(): Flow<List<LibraryItemEntity>>

    @Query("SELECT * FROM library ORDER BY title COLLATE NOCASE ASC")
    fun observeAll(): Flow<List<LibraryItemEntity>>

    @Query("SELECT * FROM library WHERE isFavorite = 1 ORDER BY title COLLATE NOCASE ASC")
    fun observeFavorites(): Flow<List<LibraryItemEntity>>

    @Query("SELECT * FROM library WHERE lastPlayedAt > 0 ORDER BY lastPlayedAt DESC LIMIT 40")
    fun observeRecent(): Flow<List<LibraryItemEntity>>

    @Query("SELECT * FROM library WHERE id = :id LIMIT 1")
    suspend fun findById(id: String): LibraryItemEntity?

    @Query("SELECT * FROM library")
    suspend fun getAll(): List<LibraryItemEntity>

    @Upsert
    suspend fun upsertAll(items: List<LibraryItemEntity>)

    @Query("DELETE FROM library WHERE id NOT IN (:ids)")
    suspend fun deleteNotIn(ids: List<String>)

    @Query("DELETE FROM library WHERE id IN (:ids)")
    suspend fun deleteByIds(ids: List<String>)

    @Query("SELECT * FROM library WHERE folderPath = :folderPath")
    suspend fun getByFolder(folderPath: String): List<LibraryItemEntity>

    @Query("SELECT * FROM library WHERE path = :path LIMIT 1")
    suspend fun findByPath(path: String): LibraryItemEntity?

    @Query("DELETE FROM library WHERE path = :path")
    suspend fun deleteByPath(path: String)

    @Query("DELETE FROM library WHERE folderPath = :folderPath")
    suspend fun deleteByFolder(folderPath: String)

    @Query("DELETE FROM library WHERE sourceType = :sourceType AND id NOT IN (:ids)")
    suspend fun deleteNotInSource(sourceType: String, ids: List<String>)

    @Query("DELETE FROM library WHERE sourceType = :sourceType AND isAudio = :isAudio AND id NOT IN (:ids)")
    suspend fun deleteNotInSourceAudio(sourceType: String, isAudio: Boolean, ids: List<String>)

    @Query("DELETE FROM library WHERE sourceType = :sourceType")
    suspend fun clearSource(sourceType: String)

    @Query("DELETE FROM library WHERE sourceType = :sourceType AND isAudio = :isAudio")
    suspend fun clearSourceAudio(sourceType: String, isAudio: Boolean)

    @Query("DELETE FROM library")
    suspend fun clear()

    @Query("UPDATE library SET isFavorite = :favorite WHERE id = :id")
    suspend fun setFavorite(id: String, favorite: Boolean)

    @Query("UPDATE library SET lastPositionMs = :positionMs, lastPlayedAt = :playedAt WHERE id = :id")
    suspend fun updateProgress(id: String, positionMs: Long, playedAt: Long)

    @Query("UPDATE library SET externalSubtitleUri = :uri WHERE id = :id")
    suspend fun setExternalSubtitle(id: String, uri: String?)

    @Query("UPDATE library SET title = :title WHERE id = :id")
    suspend fun rename(id: String, title: String)

    @Query("SELECT COUNT(*) FROM library")
    suspend fun count(): Int

    @Query(
        """
        SELECT * FROM library
        WHERE title LIKE '%' || :query || '%'
           OR folderName LIKE '%' || :query || '%'
           OR folderPath LIKE '%' || :query || '%'
        ORDER BY title COLLATE NOCASE ASC
        """
    )
    fun search(query: String): Flow<List<LibraryItemEntity>>
}

@Dao
interface BookmarkDao {
    @Query("SELECT * FROM bookmarks WHERE mediaId = :mediaId ORDER BY positionMs ASC")
    fun observeForMedia(mediaId: String): Flow<List<BookmarkEntity>>

    @Query("SELECT * FROM bookmarks ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<BookmarkEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(bookmark: BookmarkEntity): Long

    @Query("DELETE FROM bookmarks WHERE id = :id")
    suspend fun delete(id: Int)

    @Query("DELETE FROM bookmarks WHERE mediaId IN (:ids)")
    suspend fun deleteForMedia(ids: List<String>)
}

@Dao
interface PlaylistDao {
    @Query("SELECT * FROM playlists ORDER BY createdAt DESC")
    fun observePlaylistEntities(): Flow<List<PlaylistEntity>>

    @Query(
        """
        SELECT p.id AS playlistId, i.mediaId AS mediaId, i.sortOrder AS sortOrder,
               l.id AS id, l.uri AS uri, l.title AS title, l.path AS path,
               l.folderPath AS folderPath, l.folderName AS folderName,
               l.durationMs AS durationMs, l.mimeType AS mimeType, l.isAudio AS isAudio
        FROM playlist_items i
        INNER JOIN playlists p ON p.id = i.playlistId
        INNER JOIN library l ON l.id = i.mediaId
        WHERE p.id = :playlistId
        ORDER BY i.sortOrder ASC
        """
    )
    fun observePlaylistMedia(playlistId: Int): Flow<List<PlaylistMediaJoin>>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertPlaylist(playlist: PlaylistEntity): Long

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertItem(item: PlaylistItemEntity)

    @Query("DELETE FROM playlist_items WHERE playlistId = :playlistId")
    suspend fun deletePlaylistItems(playlistId: Int)

    @Query("DELETE FROM playlists WHERE id = :playlistId")
    suspend fun deletePlaylist(playlistId: Int)

    @Transaction
    suspend fun deletePlaylistCascade(playlistId: Int) {
        deletePlaylistItems(playlistId)
        deletePlaylist(playlistId)
    }

    @Query("DELETE FROM playlist_items WHERE playlistId = :playlistId AND mediaId = :mediaId")
    suspend fun removeItem(playlistId: Int, mediaId: String)

    @Query("DELETE FROM playlist_items WHERE mediaId IN (:ids)")
    suspend fun deleteItemsForMedia(ids: List<String>)

    @Query("SELECT * FROM playlist_items WHERE playlistId = :playlistId ORDER BY sortOrder ASC")
    fun observePlaylistItems(playlistId: Int): Flow<List<PlaylistItemEntity>>

    @Query("SELECT COALESCE(MAX(sortOrder), -1) + 1 FROM playlist_items WHERE playlistId = :playlistId")
    suspend fun nextOrder(playlistId: Int): Int

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun addToPlaylist(item: PlaylistItemEntity)
}
