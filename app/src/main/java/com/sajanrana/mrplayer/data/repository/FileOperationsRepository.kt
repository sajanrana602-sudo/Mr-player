package com.sajanrana.mrplayer.data.repository

import android.content.Context
import android.media.MediaScannerConnection
import android.net.Uri
import android.provider.MediaStore
import com.sajanrana.mrplayer.data.db.BookmarkDao
import com.sajanrana.mrplayer.data.db.LibraryDao
import com.sajanrana.mrplayer.data.db.PlaylistDao
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton

enum class FileOpMode { DELETE, COPY, MOVE }

data class FileOperationResult(
    val success: Int,
    val failed: Int,
    val message: String
)

@Singleton
class FileOperationsRepository @Inject constructor(
    @ApplicationContext private val context: Context,
    private val libraryDao: LibraryDao,
    private val playlistDao: PlaylistDao,
    private val bookmarkDao: BookmarkDao
) {
    private var accessPromptShown = false

    /**
     * On Android 11+ plain file operations on shared storage require
     * MANAGE_EXTERNAL_STORAGE ("All files access"). If it is missing we open
     * the exact settings page once and tell the user to retry afterwards.
     */
    private fun ensureAllFilesAccess(): Boolean {
        if (android.os.Build.VERSION.SDK_INT < 30) return true
        if (android.os.Environment.isExternalStorageManager()) return true
        if (!accessPromptShown) {
            accessPromptShown = true
            runCatching {
                val intent = android.content.Intent(
                    android.provider.Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION,
                    android.net.Uri.parse("package:${context.packageName}")
                ).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(intent)
            }
        }
        return false
    }

    private val accessDeniedMessage =
        "Allow \"All files access\" for Mr Player (screen just opened), then retry"

    suspend fun renamePath(path: String, newName: String): FileOperationResult =
        withContext(Dispatchers.IO) {
            if (!ensureAllFilesAccess()) {
                return@withContext FileOperationResult(0, 0, accessDeniedMessage)
            }
            val src = File(path)
            if (!src.exists()) return@withContext FileOperationResult(0, 1, "Item no longer exists")
            if (newName.isBlank()) return@withContext FileOperationResult(0, 1, "Name cannot be empty")
            if (newName == src.name) return@withContext FileOperationResult(1, 0, "No change")
            val parent = src.parentFile
                ?: return@withContext FileOperationResult(0, 1, "Parent folder not found")
            // Keep the file extension when the user types a name without one.
            val finalName = if (src.isFile && !newName.contains('.')) {
                val ext = src.name.substringAfterLast('.', "")
                if (ext.isNotEmpty()) "$newName.$ext" else newName
            } else newName
            if (finalName == src.name) return@withContext FileOperationResult(1, 0, "No change")
            val target = File(parent, finalName)
            if (target.exists()) {
                return@withContext FileOperationResult(0, 1, "\"$finalName\" already exists")
            }
            var ok = false
            if (src.isFile && android.os.Build.VERSION.SDK_INT >= 29) {
                ok = runCatching {
                    val values = android.content.ContentValues().apply {
                        put(MediaStore.MediaColumns.DISPLAY_NAME, finalName)
                    }
                    context.contentResolver.update(
                        MediaStore.Files.getContentUri("external"),
                        values,
                        "${MediaStore.MediaColumns.DATA} = ?",
                        arrayOf(path)
                    ) > 0
                }.getOrDefault(false)
            }
            if (!ok) ok = runCatching { src.renameTo(target) }.getOrDefault(false)
            if (!ok) {
                return@withContext FileOperationResult(
                    0, 1, "Rename failed — check All files access, then retry"
                )
            }
            runCatching {
                if (src.isDirectory) {
                    val children = src.listFiles()?.map { it.absolutePath }?.toTypedArray()
                        ?: emptyArray()
                    if (children.isNotEmpty()) {
                        MediaScannerConnection.scanFile(context, children, null, null)
                    }
                } else {
                    MediaScannerConnection.scanFile(context, arrayOf(target.absolutePath), null, null)
                }
            }
            FileOperationResult(1, 0, "Renamed to \"$finalName\"")
        }

    suspend fun deleteSelection(paths: List<String>): FileOperationResult = withContext(Dispatchers.IO) {
        if (!ensureAllFilesAccess()) {
            return@withContext FileOperationResult(0, 0, accessDeniedMessage)
        }
        var ok = 0
        var failed = 0
        for (path in paths) {
            runCatching {
                val file = File(path)
                val wasDirectory = file.isDirectory
                if (file.exists()) {
                    val deleted = file.deleteRecursively()
                    if (deleted) ok++ else failed++
                } else {
                    ok++
                }
                // Remove library rows for this file/folder and clean up
                // playlist entries + bookmarks pointing at them.
                val rows = if (wasDirectory) {
                    libraryDao.getByFolder(file.absolutePath)
                } else {
                    listOfNotNull(libraryDao.findByPath(file.absolutePath))
                }
                val removedIds = rows.map { it.id }
                if (removedIds.isNotEmpty()) {
                    playlistDao.deleteItemsForMedia(removedIds)
                    bookmarkDao.deleteForMedia(removedIds)
                    libraryDao.deleteByIds(removedIds)
                }
                if (wasDirectory) libraryDao.deleteByFolder(file.absolutePath)
                else libraryDao.deleteByPath(file.absolutePath)
                removeFromMediaStore(file)
                scanFile(file)
            }.onFailure { failed++ }
        }
        FileOperationResult(ok, failed, "Deleted $ok item(s)")
    }

    suspend fun execute(
        mode: FileOpMode,
        paths: List<String>,
        destination: String
    ): FileOperationResult = withContext(Dispatchers.IO) {
        if (!ensureAllFilesAccess()) {
            return@withContext FileOperationResult(0, 0, accessDeniedMessage)
        }
        var ok = 0
        var failed = 0
        val destDir = File(destination)
        if (!destDir.exists()) runCatching { destDir.mkdirs() }
        for (path in paths) {
            runCatching {
                val source = File(path)
                if (!source.exists()) { failed++; return@runCatching }
                // Guard: never copy/move a folder into itself.
                val srcCanon = source.canonicalPath
                val dstCanon = destDir.canonicalPath
                if (dstCanon == srcCanon || dstCanon.startsWith(srcCanon + File.separator)) {
                    failed++
                    return@runCatching
                }
                val target = File(destDir, uniqueName(source.name, destDir))
                when (mode) {
                    FileOpMode.COPY -> {
                        if (source.isDirectory) source.copyRecursively(target, overwrite = false)
                        else source.copyTo(target, overwrite = false)
                        ok++
                    }
                    FileOpMode.MOVE -> {
                        val wasDirectory = source.isDirectory
                        if (!source.renameTo(target)) {
                            if (wasDirectory) source.copyRecursively(target, overwrite = false)
                            else source.copyTo(target, overwrite = false)
                            source.deleteRecursively()
                        }
                        if (wasDirectory) libraryDao.deleteByFolder(source.absolutePath)
                        else libraryDao.deleteByPath(source.absolutePath)
                        ok++
                    }
                    FileOpMode.DELETE -> { /* handled by deleteSelection */ }
                }
                scanFile(target)
            }.onFailure { failed++ }
        }
        FileOperationResult(ok, failed, "${mode.name}: $ok item(s)")
    }

    suspend fun createDestinationFolder(parent: String, name: String): String? = withContext(Dispatchers.IO) {
        if (!ensureAllFilesAccess()) return@withContext null
        val dir = File(parent, uniqueName(name, File(parent), isDirectory = true))
        if (runCatching { dir.mkdirs() }.getOrDefault(false)) dir.absolutePath else null
    }

    private fun uniqueName(name: String, dir: File, isDirectory: Boolean = false): String {
        val dot = name.lastIndexOf('.')
        val base = if (dot > 0 && !isDirectory) name.substring(0, dot) else name
        val ext = if (dot > 0 && !isDirectory) name.substring(dot) else ""
        var candidate = name
        var counter = 1
        while (File(dir, candidate).exists()) {
            candidate = "$base ($counter)$ext"
            counter++
        }
        return candidate
    }

    private fun removeFromMediaStore(file: File) {
        // With All-files access we can delete the MediaStore rows directly.
        runCatching {
            context.contentResolver.delete(
                MediaStore.Files.getContentUri("external"),
                "${MediaStore.MediaColumns.DATA} = ?",
                arrayOf(file.absolutePath)
            )
        }
    }

    private fun scanFile(file: File) {
        runCatching {
            MediaScannerConnection.scanFile(context, arrayOf(file.absolutePath), null, null)
        }
    }
}
