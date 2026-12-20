package com.sajanrana.mrplayer.data.repository

import com.sajanrana.mrplayer.core.model.MediaItem
import com.sajanrana.mrplayer.core.model.MediaKind
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MediaSorterTest {

    private fun item(
        id: String,
        title: String,
        durationMs: Long = 0,
        sizeBytes: Long = 0,
        dateModified: Long = 0,
        addedAt: Long = 0,
        width: Int = 0,
        height: Int = 0,
        extension: String = "",
        folderName: String = "",
        lastPlayedAt: Long = 0,
        path: String = ""
    ) = MediaItem(
        id = id,
        mediaStoreId = id.toLongOrNull() ?: 0,
        uri = "content://media/$id",
        title = title,
        path = path.ifEmpty { "/storage/emulated/0/Movies/$title" },
        folderPath = "/storage/emulated/0/Movies",
        folderName = folderName,
        durationMs = durationMs,
        sizeBytes = sizeBytes,
        dateModified = dateModified,
        mimeType = "",
        kind = MediaKind.VIDEO,
        lastPlayedAt = lastPlayedAt,
        width = width,
        height = height,
        extension = extension,
        addedAt = addedAt
    )

    private val videos = listOf(
        item("3", "Charlie", durationMs = 3000, sizeBytes = 30, dateModified = 300, addedAt = 30, width = 640, height = 480, extension = "mkv", folderName = "B", lastPlayedAt = 0),
        item("1", "alpha", durationMs = 1000, sizeBytes = 10, dateModified = 100, addedAt = 10, width = 1920, height = 1080, extension = "mp4", folderName = "A", lastPlayedAt = 500),
        item("2", "Bravo", durationMs = 2000, sizeBytes = 20, dateModified = 200, addedAt = 20, width = 1280, height = 720, extension = "avi", folderName = "A", lastPlayedAt = 900)
    )

    @Test
    fun title_sort_ascending_and_descending() {
        val asc = MediaSorter.sorted(videos, "TITLE", true).map { it.id }
        assertEquals(listOf("1", "2", "3"), asc)
        val desc = MediaSorter.sorted(videos, "TITLE", false).map { it.id }
        assertEquals(listOf("3", "2", "1"), desc)
    }

    @Test
    fun numeric_sorts() {
        assertEquals(listOf("1", "2", "3"), MediaSorter.sorted(videos, "DURATION", true).map { it.id })
        assertEquals(listOf("3", "2", "1"), MediaSorter.sorted(videos, "SIZE", false).map { it.id })
        assertEquals(listOf("1", "2", "3"), MediaSorter.sorted(videos, "DATE_MODIFIED", true).map { it.id })
        assertEquals(listOf("3", "2", "1"), MediaSorter.sorted(videos, "DATE_ADDED", false).map { it.id })
    }

    @Test
    fun resolution_and_last_played_sorts() {
        assertEquals(listOf("3", "2", "1"), MediaSorter.sorted(videos, "RESOLUTION", true).map { it.id })
        assertEquals(listOf("3", "1", "2"), MediaSorter.sorted(videos, "LAST_PLAYED", true).map { it.id })
    }

    @Test
    fun extension_and_folder_sorts() {
        // avi(2) < mkv(3) < mp4(1)
        assertEquals(listOf("2", "3", "1"), MediaSorter.sorted(videos, "EXTENSION", true).map { it.id })
        // Folder A: alpha(1), Bravo(2); Folder B: Charlie(3)
        assertEquals(listOf("1", "2", "3"), MediaSorter.sorted(videos, "FOLDER", true).map { it.id })
    }

    @Test
    fun unknown_order_falls_back_to_title() {
        val sorted = MediaSorter.sorted(videos, "WHATEVER", true).map { it.id }
        assertEquals(listOf("1", "2", "3"), sorted)
        assertTrue(MediaSorter.ORDERS.size == 10)
    }
}
