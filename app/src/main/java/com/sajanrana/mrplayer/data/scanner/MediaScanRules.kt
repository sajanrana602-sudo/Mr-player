package com.sajanrana.mrplayer.data.scanner

import java.io.File
import java.util.Locale

object MediaScanRules {
    val VIDEO_EXTENSIONS = setOf(
        "mp4", "mkv", "avi", "mov", "flv", "webm", "wmv", "m4v", "3gp", "ts", "mts", "m2ts"
    )
    val AUDIO_EXTENSIONS = setOf(
        "mp3", "aac", "flac", "wav", "ogg", "m4a", "opus", "amr", "wma", "mid", "mka"
    )
    private val SKIPPED_DIR_NAMES = setOf(".thumbnails", "data", "obb")

    fun extensionOf(name: String): String =
        (name.substringAfterLast('.', "")).lowercase(Locale.US)

    fun isAudio(name: String): Boolean = extensionOf(name) in AUDIO_EXTENSIONS
    fun isVideo(name: String): Boolean = extensionOf(name) in VIDEO_EXTENSIONS
    fun isSupportedMedia(name: String): Boolean = isAudio(name) || isVideo(name)

    /**
     * Volume-root aware, case-insensitive detection of Android system directories.
     * Matches a leading `Android/...` as well as `.../storage/<root>/Android/...`.
     */
    fun isInsideAndroidSystemDir(path: String?): Boolean {
        if (path.isNullOrBlank()) return false
        val segments = path.replace('\\', '/').lowercase(Locale.US)
            .split('/')
            .filter { it.isNotEmpty() && it != "." }
        if (segments.isEmpty()) return false
        if (segments[0] == "android") return true
        for (i in segments.indices) {
            if (segments[i] != "android") continue
            val previous = segments.getOrNull(i - 1) ?: return true
            val storageRootSegment = previous == "0" || previous == "1" ||
                previous.contains('-') || previous == "emulated" || previous == "sdcard"
            val underStorage = segments.getOrNull(i - 2) == "storage"
            if ((storageRootSegment && (underStorage || i >= 2 || previous == "sdcard")) ||
                previous == "storage") return true
        }
        return false
    }

    fun needsVideoProbe(width: Int, height: Int, fps: Float): Boolean =
        width <= 0 || height <= 0 || fps <= 0f

    fun mimeFor(name: String): String = when (extensionOf(name)) {
        "mp4", "m4v" -> "video/mp4"
        "mkv" -> "video/x-matroska"
        "webm" -> "video/webm"
        "avi" -> "video/x-msvideo"
        "mov" -> "video/quicktime"
        "3gp" -> "video/3gpp"
        "mp3" -> "audio/mpeg"
        "m4a", "aac" -> "audio/mp4"
        "flac" -> "audio/flac"
        "wav" -> "audio/wav"
        "ogg", "opus" -> "audio/ogg"
        else -> if (isAudio(name)) "audio/*" else "video/*"
    }

    fun isDotDirectory(name: String?): Boolean =
        !name.isNullOrEmpty() && name.startsWith(".") && name !in setOf(".", "..")

    /** True when any path segment is a dot directory (e.g. Download/.x/file.mp4). */
    fun hasHiddenSegment(path: String?): Boolean {
        if (path.isNullOrEmpty()) return false
        return path.replace('\\', '/').split('/')
            .any { isDotDirectory(it) }
    }

    fun shouldSkipDirectory(name: String?): Boolean =
        name in SKIPPED_DIR_NAMES

    fun containsNoMediaMarker(directory: File): Boolean =
        File(directory, ".nomedia").exists()

    fun folderPath(raw: String?): String {
        if (raw.isNullOrEmpty()) return ""
        val normalized = raw.replace('\\', '/').trimEnd('/')
        return normalized.substringBeforeLast('/', "")
    }

    fun folderKey(relativePath: String?, dataPath: String?, storageRoot: String?): String {
        val path = when {
            !relativePath.isNullOrEmpty() -> relativePath.replace('\\', '/')
            !dataPath.isNullOrEmpty() && !storageRoot.isNullOrEmpty() ->
                dataPath.replace('\\', '/').removePrefix(storageRoot.replace('\\', '/')).trimStart('/')
            else -> ""
        }
        return path.substringBeforeLast('/', "").lowercase(Locale.US)
    }
}
