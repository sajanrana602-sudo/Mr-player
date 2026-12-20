package com.sajanrana.mrplayer.theme

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import java.io.File
import java.util.LinkedHashMap

/**
 * Loads the Naughty theme artwork.
 *
 * Sources (checked in order):
 *  1. User images: /sdcard/Pictures/MrPlayer/  (page_home.jpg, gal_1.jpg ... or any name
 *     starting with the same base, e.g. page_home.png / gallery_1.jpg)
 *  2. Bundled assets: assets/naughty/
 *
 * Bundled artwork ships with the APK; the user can drop their own images
 * into the user folder at any time to replace them without a rebuild.
 */
object NaughtyArt {
    const val USER_DIR = "/sdcard/Pictures/MrPlayer"
    const val BUNDLE_DIR = "naughty"

    /** route/file-base -> bundled file base name. Different image per page. */
    val PAGE_BASES: Map<String, String> = mapOf(
        "home" to "page_home",
        "folders" to "page_folders",
        "music" to "page_music",
        "files" to "page_files",
        "settings" to "page_settings",
        "playlists" to "page_playlists",
        "study" to "page_settings",
        "admin" to "page_home",
        "admin_panel" to "page_home"
    )

    private val pageCache = object : LinkedHashMap<String, Bitmap>(4, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, Bitmap>): Boolean = size > 3
    }
    private val galleryCache = object : LinkedHashMap<String, Bitmap>(8, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, Bitmap>): Boolean = size > 16
    }

    private fun userFile(base: String): File? {
        val dir = File(USER_DIR)
        if (!dir.isDirectory) return null
        return dir.listFiles()?.firstOrNull {
            val name = it.name
            val dot = name.lastIndexOf('.')
            val stem = if (dot > 0) name.substring(0, dot) else name
            stem == base && it.isFile
        }
    }

    private fun decode(context: Context, base: String, targetWidth: Int): Bitmap? {
        synchronized(pageCache) {
            pageCache["$base@$targetWidth"]?.let { if (!it.isRecycled) return it }
        }
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        runCatching {
            userFile(base)?.inputStream()?.use { BitmapFactory.decodeStream(it, null, bounds) }
                ?: context.assets.open("$BUNDLE_DIR/$base.jpg").use { BitmapFactory.decodeStream(it, null, bounds) }
        }
        var sample = 1
        val w = bounds.outWidth
        if (w > targetWidth) {
            while (w / (sample * 2) >= targetWidth) sample *= 2
        }
        val opts = BitmapFactory.Options().apply { inSampleSize = sample }
        val bmp = runCatching {
            userFile(base)?.inputStream()?.use { BitmapFactory.decodeStream(it, null, opts) }
                ?: context.assets.open("$BUNDLE_DIR/$base.jpg").use { BitmapFactory.decodeStream(it, null, opts) }
        }.getOrNull() ?: return null
        synchronized(pageCache) { pageCache["$base@$targetWidth"] = bmp }
        return bmp
    }

    /** Background image for a screen page (different image per page). */
    fun loadPage(context: Context, route: String): Bitmap? {
        val base = PAGE_BASES[route] ?: PAGE_BASES["home"] ?: return null
        return decode(context, base, 540)
    }

    /** Sorted gallery of folder-icon images (bundled + user supplied). */
    fun gallery(context: Context): List<String> {
        val bundled = runCatching { context.assets.list(BUNDLE_DIR) ?: emptyArray() }
            .getOrDefault(emptyArray())
            .filter { it.startsWith("gal_") }
            .sorted()
        val user = File(USER_DIR).listFiles()
            ?.filter { it.isFile && it.name.startsWith("gallery_") }
            ?.map { it.name.substringBeforeLast('.') }
            ?.sorted()
            ?: emptyList()
        return (bundled + user).distinct()
    }

    fun galleryCount(context: Context): Int = gallery(context).size

    /** 1-based gallery index -> bitmap. */
    fun loadGallery(context: Context, index: Int): Bitmap? {
        if (index <= 0) return null
        val entry = gallery(context).getOrNull(index - 1) ?: return null
        synchronized(galleryCache) {
            galleryCache[entry]?.let { if (!it.isRecycled) return it }
        }
        val bmp = runCatching {
            userFile(entry)?.inputStream()?.use { BitmapFactory.decodeStream(it) }
                ?: listOf("jpg", "png", "webp").asSequence().mapNotNull { ext ->
                    runCatching {
                        context.assets.open("$BUNDLE_DIR/$entry.$ext").use { BitmapFactory.decodeStream(it) }
                    }.getOrNull()
                }.firstOrNull()
        }.getOrNull() ?: return null
        synchronized(galleryCache) { galleryCache[entry] = bmp }
        return bmp
    }

    /**
     * Folder icon imagery for the Naughty theme.
     * Returns null when disabled; otherwise a gallery image, chosen per folder
     * (VARIED = different image per folder, FIXED = same image, or an explicit
     * per-folder override from the admin panel).
     */
    fun folderIcon(
        context: Context,
        path: String,
        mode: String,
        fixedIndex: Int,
        overrides: Map<String, Int>
    ): Bitmap? {
        if (mode.equals("OFF", ignoreCase = true)) return null
        val count = galleryCount(context)
        if (count == 0) return null
        val index = overrides[path]?.takeIf { it > 0 }
            ?: when {
                mode.equals("FIXED", ignoreCase = true) -> fixedIndex
                else -> (Math.abs(path.hashCode()) % count) + 1
            }
        return loadGallery(context, index)
    }
}
