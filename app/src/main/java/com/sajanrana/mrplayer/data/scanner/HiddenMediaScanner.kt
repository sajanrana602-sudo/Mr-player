package com.sajanrana.mrplayer.data.scanner

import android.content.Context
import android.net.Uri
import android.os.Environment
import com.sajanrana.mrplayer.data.db.LibraryItemEntity
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton

data class HiddenScanResult(val items: List<LibraryItemEntity>)

/**
 * Filesystem scan for media that MediaStore does not index:
 *  - files under dot-directories (e.g. `.hidden/`),
 *  - files under folders containing a `.nomedia` marker (unless nomedia
 *    recognition is on, in which case those subtrees are skipped entirely),
 *  - files under user-hidden folders ([hiddenRoots]).
 * Normal folders are NOT emitted here — those belong to [MediaScanner], and
 * emitting them used to create duplicate "hidden" rows for indexed files.
 */
@Singleton
class HiddenMediaScanner @Inject constructor(
    @ApplicationContext private val context: Context,
    private val probe: MediaProbe
) {
    suspend fun scan(
        includeDotFolders: Boolean,
        recognizeNomedia: Boolean,
        hiddenRoots: Set<String> = emptySet()
    ): HiddenScanResult =
        withContext(Dispatchers.IO) {
            val out = mutableListOf<LibraryItemEntity>()
            val roots = hiddenRoots.map { it.trimEnd('/') }.filter { it.isNotEmpty() }.toSet()
            for (root in storageRoots()) {
                walk(root, 0, includeDotFolders, recognizeNomedia, roots, inHidden = false, out)
            }
            HiddenScanResult(out)
        }

    private fun storageRoots(): List<File> = buildList {
        runCatching { Environment.getExternalStorageDirectory() }.getOrNull()?.let { add(it) }
        runCatching { File("/storage/emulated").listFiles()?.forEach { add(it) } }
    }.distinctBy { it.absolutePath }

    private suspend fun walk(
        dir: File, depth: Int, includeDot: Boolean, recognizeNomedia: Boolean,
        hiddenRoots: Set<String>, inHidden: Boolean,
        out: MutableList<LibraryItemEntity>
    ) {
        if (depth > 10 || !dir.exists() || !dir.isDirectory) return
        if (MediaScanRules.isInsideAndroidSystemDir(dir.absolutePath)) return
        val name = dir.name
        if (MediaScanRules.shouldSkipDirectory(name)) return

        var hiddenHere = inHidden
        if (MediaScanRules.isDotDirectory(name)) {
            if (!includeDot) return
            hiddenHere = true
        }
        if (MediaScanRules.containsNoMediaMarker(dir)) {
            if (recognizeNomedia) return
            hiddenHere = true
        }
        val dirPath = dir.absolutePath.trimEnd('/')
        if (dirPath in hiddenRoots) hiddenHere = true

        val children = runCatching { dir.listFiles() }.getOrNull() ?: return
        for (file in children) {
            if (MediaScanRules.isInsideAndroidSystemDir(file.absolutePath)) continue
            if (file.isDirectory) {
                walk(file, depth + 1, includeDot, recognizeNomedia, hiddenRoots, hiddenHere, out)
            } else if (hiddenHere && MediaScanRules.isSupportedMedia(file.name)) {
                val id = "hidden:${file.absolutePath.hashCode()}"
                val isVideo = MediaScanRules.isVideo(file.name)
                val uri = Uri.fromFile(file)
                val meta = if (isVideo) runCatching { probe.probe(uri) }.getOrNull() else null
                out += LibraryItemEntity(
                    id = id,
                    mediaStoreId = 0,
                    uri = uri.toString(),
                    title = file.name,
                    path = file.absolutePath,
                    folderPath = MediaScanRules.folderPath(file.absolutePath),
                    folderName = dir.name,
                    durationMs = meta?.durationMs ?: 0L,
                    sizeBytes = file.length(),
                    dateModified = file.lastModified(),
                    mimeType = MediaScanRules.mimeFor(file.name),
                    isAudio = !isVideo,
                    width = meta?.width ?: 0,
                    height = meta?.height ?: 0,
                    fps = meta?.fps ?: 0f,
                    extension = MediaScanRules.extensionOf(file.name),
                    sourceType = "FILESYSTEM",
                    isOsHidden = true,
                    addedAt = System.currentTimeMillis()
                )
            }
        }
    }
}
