package com.sajanrana.mrplayer.data.scanner

import android.content.Context
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaMetadataRetriever
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

data class ProbedVideoMeta(
    val width: Int = 0,
    val height: Int = 0,
    val fps: Float = 0f,
    val durationMs: Long = 0
)

@Singleton
class MediaProbe @Inject constructor(@dagger.hilt.android.qualifiers.ApplicationContext private val context: Context) {
    suspend fun probe(uri: Uri): ProbedVideoMeta = withContext(Dispatchers.IO) {
        var width = 0
        var height = 0
        var fps = 0f
        var duration = 0L

        runCatching {
            val retriever = MediaMetadataRetriever()
            try {
                retriever.setDataSource(context, uri)
                runCatching { retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH)?.toIntOrNull() } .getOrNull()?.let { width = it }
                runCatching { retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT)?.toIntOrNull() } .getOrNull()?.let { height = it }
                runCatching { retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() } .getOrNull()?.let { duration = it }
                if (fps <= 0f) {
                    runCatching { retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_CAPTURE_FRAMERATE)?.toFloatOrNull() }
                        .getOrNull()?.let { fps = it }
                }
            } finally {
                runCatching { retriever.release() }
            }
        }

        if (width <= 0 || height <= 0 || fps <= 0f) {
            runCatching {
                val extractor = MediaExtractor()
                try {
                    extractor.setDataSource(context, uri, emptyMap())
                    for (i in 0 until extractor.trackCount) {
                        val format = extractor.getTrackFormat(i)
                        val mime = format.getString(MediaFormat.KEY_MIME) ?: ""
                        if (mime.startsWith("video/")) {
                            if (width <= 0 || height <= 0) {
                                width = runCatching { format.getInteger(MediaFormat.KEY_WIDTH) }.getOrDefault(0)
                                height = runCatching { format.getInteger(MediaFormat.KEY_HEIGHT) }.getOrDefault(0)
                            }
                            if (fps <= 0f) {
                                fps = runCatching { format.getInteger(MediaFormat.KEY_FRAME_RATE).toFloat() }.getOrDefault(0f)
                            }
                            if (duration <= 0) {
                                duration = runCatching { format.getLong(MediaFormat.KEY_DURATION) }.getOrDefault(0) / 1000L
                            }
                            break
                        }
                    }
                } finally {
                    runCatching { extractor.release() }
                }
            }
        }
        ProbedVideoMeta(width, height, fps, duration)
    }
}
