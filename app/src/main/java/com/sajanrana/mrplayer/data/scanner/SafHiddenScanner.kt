package com.sajanrana.mrplayer.data.scanner

import android.content.Context
import android.net.Uri
import androidx.documentfile.provider.DocumentFile
import com.sajanrana.mrplayer.data.db.LibraryItemEntity
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

data class SafFolderEntry(val uri: String, val name: String)

/** Scans a user-granted SAF tree for media inside dot-directories. */
@Singleton
class SafHiddenScanner @Inject constructor(
    @ApplicationContext private val context: Context,
    private val probe: MediaProbe
) {
    suspend fun scan(treeUri: String): List<LibraryItemEntity> = withContext(Dispatchers.IO) {
        val out = mutableListOf<LibraryItemEntity>()
        val root = runCatching { DocumentFile.fromTreeUri(context, Uri.parse(treeUri)) }.getOrNull() ?: return@withContext out
        walk(root, "", 0, out)
        out
    }

    /** Direct filesystem fallback: dot-folders visible without SAF grant. */
    fun scanFoldersDirect(): List<SafFolderEntry> {
        val out = mutableListOf<SafFolderEntry>()
        val root = runCatching { android.os.Environment.getExternalStorageDirectory() }.getOrNull()
            ?: return out
        fun walk(dir: java.io.File, depth: Int) {
            if (depth > 10) return
            val children = runCatching { dir.listFiles() }.getOrDefault(emptyArray())
            for (child in children) {
                if (!child.isDirectory) continue
                val n = child.name
                if (n.equals("Android", ignoreCase = true) && depth == 0) continue
                if (n == "data" || n == "obb" || n == ".thumbnails") continue
                if (n.startsWith(".")) out += SafFolderEntry(
                    android.net.Uri.fromFile(child).toString(), n
                )
                walk(child, depth + 1)
            }
        }
        walk(root, 0)
        return out
    }

    /** Returns every dot-folder (including nested ones) as a visible folder entry. */
    suspend fun scanFolders(treeUri: String): List<SafFolderEntry> = withContext(Dispatchers.IO) {
        val out = mutableListOf<SafFolderEntry>()
        val root = runCatching { DocumentFile.fromTreeUri(context, Uri.parse(treeUri)) }.getOrNull()
            ?: return@withContext out
        walkFolders(root, "", 0, out)
        out
    }

    private fun walkFolders(dir: DocumentFile, relative: String, depth: Int, out: MutableList<SafFolderEntry>) {
        if (depth > 10) return
        val children = runCatching { dir.listFiles() }.getOrDefault(emptyArray())
        for (child in children) {
            val name = child.name ?: continue
            val childRel = if (relative.isEmpty()) name else "$relative/$name"
            if (!child.isDirectory) continue
            if (name.equals("Android", ignoreCase = true) && relative.isEmpty()) continue
            if (name == "data" || name == "obb") continue
            if (name.startsWith(".") || relative.startsWith(".") || relative.contains("/.")) {
                out += SafFolderEntry(child.uri.toString(), name)
            }
            walkFolders(child, childRel, depth + 1, out)
        }
    }

    private suspend fun walk(dir: DocumentFile, relative: String, depth: Int, out: MutableList<LibraryItemEntity>) {
        if (depth > 10) return
        val children = runCatching { dir.listFiles() }.getOrDefault(emptyArray())
        for (child in children) {
            val name = child.name ?: continue
            val childRel = if (relative.isEmpty()) name else "$relative/$name"
            if (child.isDirectory) {
                // Traverse every normal folder too: a dot-folder can be nested
                // anywhere (e.g. Download/.secret). Only Android system dirs
                // are excluded.
                if (name.equals("Android", ignoreCase = true) && relative.isEmpty()) continue
                if (name == "data" || name == "obb") continue
                walk(child, childRel, depth + 1, out)
            } else if ((relative.startsWith(".") || relative.contains("/.")) &&
                MediaScanRules.isSupportedMedia(name)
            ) {
                val uri = child.uri
                val isVideo = MediaScanRules.isVideo(name)
                val meta = if (isVideo) runCatching { probe.probe(uri) }.getOrNull() else null
                val folderPath = "saf-hidden:${childRel.substringBeforeLast('/', "")}"
                out += LibraryItemEntity(
                    id = "safhidden:${uri.toString().hashCode()}",
                    mediaStoreId = 0,
                    uri = uri.toString(),
                    title = name,
                    path = "saf-hidden:$childRel",
                    folderPath = folderPath,
                    folderName = childRel.substringBeforeLast('/', "").substringAfterLast('/', "Hidden"),
                    durationMs = meta?.durationMs ?: 0L,
                    sizeBytes = child.length(),
                    dateModified = child.lastModified(),
                    mimeType = MediaScanRules.mimeFor(name),
                    isAudio = !isVideo,
                    width = meta?.width ?: 0,
                    height = meta?.height ?: 0,
                    fps = meta?.fps ?: 0f,
                    extension = MediaScanRules.extensionOf(name),
                    sourceType = "SAF_HIDDEN",
                    isOsHidden = true,
                    addedAt = System.currentTimeMillis()
                )
            }
        }
    }
}
