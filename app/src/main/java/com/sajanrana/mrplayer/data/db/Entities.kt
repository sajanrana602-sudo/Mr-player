package com.sajanrana.mrplayer.data.db

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "library",
    indices = [
        Index("folderPath"), Index("isAudio"), Index("isFavorite"),
        Index("lastPlayedAt"), Index("title"), Index("sourceType"), Index("isOsHidden")
    ]
)
data class LibraryItemEntity(
    @PrimaryKey val id: String,
    val mediaStoreId: Long,
    val uri: String,
    val title: String,
    val path: String,
    val folderPath: String,
    val folderName: String,
    val durationMs: Long,
    val sizeBytes: Long,
    val dateModified: Long,
    val mimeType: String,
    val isAudio: Boolean,
    val isFavorite: Boolean = false,
    val lastPositionMs: Long = 0,
    val lastPlayedAt: Long = 0,
    val indexedAt: Long = 0,
    val sourceType: String = "MEDIASTORE",
    val isOsHidden: Boolean = false,
    val externalSubtitleUri: String? = null,
    val width: Int = 0,
    val height: Int = 0,
    val fps: Float = 0f,
    @ColumnInfo(name = "extension") val extension: String = "",
    val addedAt: Long = 0
)

@Entity(tableName = "bookmarks", indices = [Index("mediaId")])
data class BookmarkEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val mediaId: String,
    val mediaTitle: String,
    val positionMs: Long,
    val note: String? = null,
    val createdAt: Long
)

@Entity(tableName = "playlists")
data class PlaylistEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val name: String,
    val createdAt: Long
)

@Entity(
    tableName = "playlist_items",
    primaryKeys = ["playlistId", "mediaId"],
    indices = [Index("playlistId"), Index("mediaId")],
    foreignKeys = [ForeignKey(
        entity = PlaylistEntity::class,
        parentColumns = ["id"],
        childColumns = ["playlistId"],
        onDelete = ForeignKey.CASCADE
    )]
)
data class PlaylistItemEntity(
    val playlistId: Int,
    val mediaId: String,
    val sortOrder: Int
)

data class PlaylistWithCount(
    val id: Int,
    val name: String,
    val createdAt: Long,
    val itemCount: Int
)

data class PlaylistMediaJoin(
    val playlistId: Int,
    val mediaId: String,
    val sortOrder: Int,
    val id: String,
    val uri: String,
    val title: String,
    val path: String,
    val folderPath: String,
    val folderName: String,
    val durationMs: Long,
    val mimeType: String,
    val isAudio: Boolean
)

data class BookmarkWithMedia(
    val id: Int,
    val mediaId: String,
    val mediaTitle: String,
    val positionMs: Long,
    val note: String?,
    val createdAt: Long,
    val uri: String?,
    val path: String?
)
