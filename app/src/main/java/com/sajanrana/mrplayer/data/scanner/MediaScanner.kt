package com.sajanrana.mrplayer.data.scanner

import android.content.ContentResolver
import android.content.Context
import android.net.Uri
import android.provider.MediaStore
import com.sajanrana.mrplayer.data.db.LibraryItemEntity
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

data class ScanResult(
    val videos: List<LibraryItemEntity>,
    val audio: List<LibraryItemEntity>,
    /** False when the corresponding MediaStore query could not be trusted (missing permission / query error). */
    val videoComplete: Boolean = true,
    val audioComplete: Boolean = true
)

@Singleton
class MediaScanner @Inject constructor(@ApplicationContext private val context: Context) {
    private val resolver: ContentResolver get() = context.contentResolver

    suspend fun scan(): ScanResult = withContext(Dispatchers.IO) {
        val sdk33 = android.os.Build.VERSION.SDK_INT >= 33
        // Visible = we may run the query at all (Android 14 partial access counts as visible
        // but NOT complete, so a partial grant can never wipe previously stored rows).
        val videoVisible = if (sdk33) {
            hasPermission(android.Manifest.permission.READ_MEDIA_VIDEO) ||
                hasPermission("android.permission.READ_MEDIA_VISUAL_USER_SELECTED")
        } else hasPermission(android.Manifest.permission.READ_EXTERNAL_STORAGE)
        val videoComplete = if (sdk33) {
            hasPermission(android.Manifest.permission.READ_MEDIA_VIDEO)
        } else hasPermission(android.Manifest.permission.READ_EXTERNAL_STORAGE)
        val audioVisible = if (sdk33) {
            hasPermission(android.Manifest.permission.READ_MEDIA_AUDIO)
        } else hasPermission(android.Manifest.permission.READ_EXTERNAL_STORAGE)

        val videos = if (videoVisible) query(
            MediaStore.Video.Media.EXTERNAL_CONTENT_URI,
            arrayOf(
                MediaStore.Video.Media._ID,
                if (android.os.Build.VERSION.SDK_INT >= 29)
                    MediaStore.Video.Media.RELATIVE_PATH else MediaStore.Video.Media.DATA,
                MediaStore.Video.Media.DISPLAY_NAME,
                MediaStore.Video.Media.DURATION,
                MediaStore.Video.Media.SIZE,
                MediaStore.Video.Media.DATE_MODIFIED,
                MediaStore.Video.Media.MIME_TYPE,
                MediaStore.Video.Media.WIDTH,
                MediaStore.Video.Media.HEIGHT,
                MediaStore.Video.Media.BUCKET_DISPLAY_NAME
            ),
            isVideo = true
        ) else null
        val audio = if (audioVisible) query(
            MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
            arrayOf(
                MediaStore.Audio.Media._ID,
                if (android.os.Build.VERSION.SDK_INT >= 29)
                    MediaStore.Audio.Media.RELATIVE_PATH else MediaStore.Audio.Media.DATA,
                MediaStore.Audio.Media.DISPLAY_NAME,
                MediaStore.Audio.Media.DURATION,
                MediaStore.Audio.Media.SIZE,
                MediaStore.Audio.Media.DATE_MODIFIED,
                MediaStore.Audio.Media.MIME_TYPE,
                MediaStore.Audio.Media.BUCKET_DISPLAY_NAME
            ),
            isVideo = false
        ) else null
        ScanResult(
            videos = videos ?: emptyList(),
            audio = audio ?: emptyList(),
            videoComplete = videoComplete && videos != null,
            audioComplete = audioVisible && audio != null
        )
    }

    private fun hasPermission(permission: String): Boolean =
        androidx.core.content.ContextCompat.checkSelfPermission(context, permission) ==
            android.content.pm.PackageManager.PERMISSION_GRANTED

    private fun query(uri: Uri, projection: Array<String>, isVideo: Boolean): List<LibraryItemEntity>? {
        val out = mutableListOf<LibraryItemEntity>()
        val selection = if (android.os.Build.VERSION.SDK_INT >= 29)
            "${MediaStore.MediaColumns.IS_PENDING} = 0" else null
        val cursor = runCatching {
            resolver.query(uri, projection, selection, null, "${MediaStore.MediaColumns.DATE_MODIFIED} DESC")
        }.getOrNull() ?: return null
        cursor.use { c ->
            if (!c.moveToFirst()) return out
            fun col(name: String): Int = runCatching { c.getColumnIndexOrThrow(name) }.getOrDefault(-1)
            fun str(i: Int): String = if (i >= 0 && !c.isNull(i)) c.getString(i) else ""
            fun lng(i: Int): Long = if (i >= 0 && !c.isNull(i)) c.getLong(i) else 0L
            fun int(i: Int): Int = if (i >= 0 && !c.isNull(i)) c.getInt(i) else 0

            val idI = col(MediaStore.MediaColumns._ID)
            val pathColumn = if (android.os.Build.VERSION.SDK_INT >= 29)
                MediaStore.MediaColumns.RELATIVE_PATH else MediaStore.MediaColumns.DATA
            val dataI = col(pathColumn)
            val nameI = col(MediaStore.MediaColumns.DISPLAY_NAME)
            val durI = col(MediaStore.MediaColumns.DURATION)
            val sizeI = col(MediaStore.MediaColumns.SIZE)
            val dateI = col(MediaStore.MediaColumns.DATE_MODIFIED)
            val mimeI = col(MediaStore.MediaColumns.MIME_TYPE)
            val widthI = if (isVideo) col(MediaStore.Video.Media.WIDTH) else -1
            val heightI = if (isVideo) col(MediaStore.Video.Media.HEIGHT) else -1
            val bucketI = col(MediaStore.Video.Media.BUCKET_DISPLAY_NAME)

            do {
                val name = str(nameI)
                val rawPath = str(dataI)
                // On API 29+ DATA is deprecated/restricted; reconstruct the file
                // path from RELATIVE_PATH + DISPLAY_NAME instead.
                val data = if (android.os.Build.VERSION.SDK_INT >= 29) {
                    if (rawPath.isBlank()) ""
                    else runCatching {
                        java.io.File(
                            android.os.Environment.getExternalStorageDirectory(),
                            rawPath.trimEnd('/') + "/" + name
                        ).absolutePath
                    }.getOrDefault("")
                } else rawPath
                if (data.isBlank() || MediaScanRules.isInsideAndroidSystemDir(data)) continue
                if (!MediaScanRules.isSupportedMedia(name) && data.isNotEmpty()) continue
                val id = str(idI)
                if (id.isEmpty()) continue
                val folderPath = MediaScanRules.folderPath(data)
                out += LibraryItemEntity(
                    id = id,
                    mediaStoreId = lng(idI).let { if (it == 0L) id.toLongOrNull() ?: 0L else it },
                    uri = Uri.withAppendedPath(uri, id).toString(),
                    title = name.ifBlank { data.substringAfterLast('/', id) },
                    path = data,
                    folderPath = folderPath,
                    folderName = str(bucketI).ifEmpty { folderPath.substringAfterLast('/', folderPath) },
                    durationMs = lng(durI),
                    sizeBytes = lng(sizeI),
                    dateModified = lng(dateI),
                    mimeType = str(mimeI).ifEmpty { MediaScanRules.mimeFor(name) },
                    isAudio = !isVideo,
                    width = if (isVideo) int(widthI) else 0,
                    height = if (isVideo) int(heightI) else 0,
                    extension = MediaScanRules.extensionOf(name),
                    isOsHidden = MediaScanRules.hasHiddenSegment(data) ||
                        MediaScanRules.hasHiddenSegment(rawPath),
                    sourceType = "MEDIASTORE",
                    addedAt = System.currentTimeMillis()
                )
            } while (c.moveToNext())
        }
        return out
    }
}
