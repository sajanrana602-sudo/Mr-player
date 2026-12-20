package com.sajanrana.mrplayer.theme

import android.content.Context
import android.graphics.Bitmap
import android.media.MediaMetadataRetriever
import android.net.Uri
import kotlin.math.abs
import kotlin.math.max

/**
 * Extracts an app-wide color ambiance from the media that is currently
 * playing (a video frame or the embedded album art of a song).
 * Hand-rolled palette: no extra dependencies.
 */
object AmbianceExtractor {

    /** Extract colors from any bitmap (frame / album art / thumbnail). */
    fun fromBitmap(src: Bitmap?): AmbientColors? {
        if (src == null || src.width <= 0 || src.height <= 0) return null
        return runCatching {
            val small = Bitmap.createScaledBitmap(src, 48, 48, true)
            val pixels = IntArray(48 * 48)
            small.getPixels(pixels, 0, 48, 0, 0, 48, 48)
            if (small !== src) small.recycle()

            // 12 hue buckets weighted by chroma*luma, plus luma extremes
            val bucketChroma = FloatArray(12)
            val bucketR = FloatArray(12)
            val bucketG = FloatArray(12)
            val bucketB = FloatArray(12)
            var darkR = 0f; var darkG = 0f; var darkB = 0f; var darkW = 0f
            var lightR = 0f; var lightG = 0f; var lightB = 0f; var lightW = 0f
            var sumR = 0f; var sumG = 0f; var sumB = 0f

            for (p in pixels) {
                val r = (p shr 16 and 0xFF) / 255f
                val g = (p shr 8 and 0xFF) / 255f
                val b = (p and 0xFF) / 255f
                sumR += r; sumG += g; sumB += b
                val maxc = max(r, max(g, b))
                val minc = minOf(r, g, b)
                val chroma = maxc - minc
                val luma = 0.299f * r + 0.587f * g + 0.114f * b

                val weight = chroma * 3f + 0.05f
                if (chroma > 0.06f) {
                    val hue = when (maxc) {
                        r -> ((60f * ((g - b) / chroma) + 360f) % 360f)
                        g -> (60f * ((b - r) / chroma) + 120f)
                        else -> (60f * ((r - g) / chroma) + 240f)
                    }
                    val idx = ((hue / 30f).toInt()).coerceIn(0, 11)
                    bucketChroma[idx] += weight
                    bucketR[idx] += r * weight
                    bucketG[idx] += g * weight
                    bucketB[idx] += b * weight
                }
                if (luma < 0.22f) { darkR += r; darkG += g; darkB += b; darkW += 1f }
                if (luma > 0.72f) { lightR += r; lightG += g; lightB += b; lightW += 1f }
            }

            val count = pixels.size.toFloat()
            val avgR = sumR / count; val avgG = sumG / count; val avgB = sumB / count

            // dominant chromatic color
            var best = -1; var bestW = 0f
            for (i in 0..11) if (bucketChroma[i] > bestW) { bestW = bucketChroma[i]; best = i }
            val domR: Float; val domG: Float; val domB: Float
            if (best >= 0 && bestW > 0.5f) {
                domR = bucketR[best] / bestW
                domG = bucketG[best] / bestW
                domB = bucketB[best] / bestW
            } else { domR = avgR; domG = avgG; domB = avgB }

            // secondary: second best bucket far from the first, else light color
            var second = -1; var secondW = 0f
            for (i in 0..11) {
                if (i == best) continue
                if (bucketChroma[i] > secondW) { secondW = bucketChroma[i]; second = i }
            }
            val secR: Float; val secG: Float; val secB: Float
            if (second >= 0 && secondW > bestW * 0.4f && hueDistance(best, second) >= 2) {
                secR = bucketR[second] / secondW
                secG = bucketG[second] / secondW
                secB = bucketB[second] / secondW
            } else if (lightW > 0f) {
                secR = lightR / lightW; secG = lightG / lightW; secB = lightB / lightW
            } else { secR = avgR; secG = avgG; secB = avgB }

            val darkOk = darkW > count * 0.04f
            val bgR = if (darkOk) darkR / darkW else domR * 0.18f
            val bgG = if (darkOk) darkG / darkW else domG * 0.18f
            val bgB = if (darkOk) darkB / darkW else domB * 0.18f

            fun toLong(r: Float, g: Float, b: Float, lift: Float = 1f): Long {
                val rr = (r * lift * 255f).toInt().coerceIn(0, 255)
                val gg = (g * lift * 255f).toInt().coerceIn(0, 255)
                val bb = (b * lift * 255f).toInt().coerceIn(0, 255)
                return 0xFF000000L or (rr.toLong() shl 16) or (gg.toLong() shl 8) or bb.toLong()
            }

            AmbientColors(
                primary = toLong(domR, domG, domB, lift = 1.15f),
                accent = toLong(secR, secG, secB, lift = 1.2f),
                surface = toLong(domR, domG, domB, lift = 0.35f),
                background = toLong(bgR, bgG, bgB, lift = 1f),
                available = true
            )
        }.getOrNull()
    }

    /**
     * Extract colors from a media uri: tries a video frame first,
     * falls back to embedded picture (album art for audio).
     */
    fun fromMedia(context: Context, uri: Uri): AmbientColors? {
        val retriever = MediaMetadataRetriever()
        return runCatching {
            retriever.setDataSource(context, uri)
            val frame = runCatching {
                retriever.getFrameAtTime(1_000_000L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
            }.getOrNull()
            val fromFrame = fromBitmap(frame)
            fromFrame ?: runCatching {
                val bytes = retriever.embeddedPicture
                if (bytes != null) {
                    val opts = android.graphics.BitmapFactory.Options().apply { inSampleSize = 2 }
                    val art = android.graphics.BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts)
                    val c = fromBitmap(art)
                    art?.recycle()
                    c
                } else null
            }.getOrNull()
        }.getOrNull().also { runCatching { retriever.release() } }
    }

    private fun hueDistance(a: Int, b: Int): Int {
        val d = abs(a - b)
        return minOf(d, 12 - d)
    }
}
