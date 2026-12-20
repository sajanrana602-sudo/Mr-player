package com.sajanrana.mrplayer.core.model

enum class MediaKind { VIDEO, AUDIO }

data class MediaItem(
    val id: String,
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
    val kind: MediaKind,
    val isFavorite: Boolean = false,
    val lastPositionMs: Long = 0,
    val lastPlayedAt: Long = 0,
    val sourceType: String = "MEDIASTORE",
    val isOsHidden: Boolean = false,
    val externalSubtitleUri: String? = null,
    val width: Int = 0,
    val height: Int = 0,
    val fps: Float = 0f,
    val extension: String = "",
    val addedAt: Long = 0
)

data class FolderItem(
    val path: String,
    val name: String,
    val itemCount: Int,
    val videoCount: Int,
    val audioCount: Int,
    val unplayedCount: Int,
    val totalSize: Long,
    val newestTimestamp: Long,
    val lastPlayedAt: Long,
    val isOsHidden: Boolean = false
) {
    val isDotFolder: Boolean get() = name.startsWith(".")
}

data class LibrarySnapshot(
    val videos: List<MediaItem> = emptyList(),
    val audio: List<MediaItem> = emptyList(),
    val folders: List<FolderItem> = emptyList()
)
