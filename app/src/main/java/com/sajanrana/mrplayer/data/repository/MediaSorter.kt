package com.sajanrana.mrplayer.data.repository

import com.sajanrana.mrplayer.core.model.FolderItem
import com.sajanrana.mrplayer.core.model.MediaItem

/**
 * Pure sorting for library lists. The active order comes from
 * [AppSettings.sortOrder] / [AppSettings.sortAscending] persisted in DataStore
 * and is applied by [MediaRepository] to every media flow.
 */
object MediaSorter {

    /** The 10 user-facing sort orders (Settings → View & sort). */
    val ORDERS = listOf(
        "TITLE",
        "DATE_ADDED",
        "DATE_MODIFIED",
        "DURATION",
        "SIZE",
        "PATH",
        "EXTENSION",
        "LAST_PLAYED",
        "RESOLUTION",
        "FOLDER"
    )

    fun labels(): Map<String, String> = mapOf(
        "TITLE" to "Title",
        "DATE_ADDED" to "Date added",
        "DATE_MODIFIED" to "Date modified",
        "DURATION" to "Duration",
        "SIZE" to "Size",
        "PATH" to "Path",
        "EXTENSION" to "Extension",
        "LAST_PLAYED" to "Last played",
        "RESOLUTION" to "Resolution",
        "FOLDER" to "Folder"
    )

    fun comparator(order: String?, ascending: Boolean): Comparator<MediaItem> {
        val base: Comparator<MediaItem> = when (order) {
            "DATE_ADDED" -> compareBy<MediaItem> { it.addedAt }.thenBy { it.title.lowercase() }
            "DATE_MODIFIED" -> compareBy<MediaItem> { it.dateModified }.thenBy { it.title.lowercase() }
            "DURATION" -> compareBy<MediaItem> { it.durationMs }.thenBy { it.title.lowercase() }
            "SIZE" -> compareBy<MediaItem> { it.sizeBytes }.thenBy { it.title.lowercase() }
            "PATH" -> compareBy<MediaItem> { it.path.lowercase() }
            "EXTENSION" -> compareBy<MediaItem> { it.extension.lowercase() }
                .thenBy { it.title.lowercase() }
            "LAST_PLAYED" -> compareBy<MediaItem> { it.lastPlayedAt }.thenBy { it.title.lowercase() }
            "RESOLUTION" -> compareBy<MediaItem> { it.width * it.height }
                .thenBy { it.title.lowercase() }
            "FOLDER" -> compareBy<MediaItem> { it.folderName.lowercase() }
                .thenBy { it.title.lowercase() }
            else -> compareBy<MediaItem> { it.title.lowercase() }
        }
        return if (ascending) base else base.reversed()
    }

    fun sorted(items: List<MediaItem>, order: String?, ascending: Boolean): List<MediaItem> =
        items.sortedWith(comparator(order, ascending))

    fun folderComparator(order: String?, ascending: Boolean): Comparator<FolderItem> {
        val base: Comparator<FolderItem> = when (order) {
            "DATE_MODIFIED", "DATE_ADDED", "LAST_PLAYED" ->
                compareBy<FolderItem> { it.newestTimestamp }.thenBy { it.name.lowercase() }
            "SIZE" -> compareBy<FolderItem> { it.totalSize }.thenBy { it.name.lowercase() }
            "PATH" -> compareBy<FolderItem> { it.path.lowercase() }
            "DURATION" -> compareBy<FolderItem> { it.itemCount }.thenBy { it.name.lowercase() }
            else -> compareBy<FolderItem> { it.name.lowercase() }
        }
        return if (ascending) base else base.reversed()
    }

    fun sortedFolders(items: List<FolderItem>, order: String?, ascending: Boolean): List<FolderItem> =
        items.sortedWith(folderComparator(order, ascending))
}
