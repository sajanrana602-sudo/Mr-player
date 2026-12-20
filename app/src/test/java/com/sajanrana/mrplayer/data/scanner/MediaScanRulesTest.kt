package com.sajanrana.mrplayer.data.scanner

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MediaScanRulesTest {
    @Test
    fun extension_and_kind_detection() {
        assertTrue(MediaScanRules.isVideo("Movie.MKV"))
        assertTrue(MediaScanRules.isAudio("song.flac"))
        assertFalse(MediaScanRules.isSupportedMedia("notes.txt"))
        assertTrue(MediaScanRules.extensionOf("Archive.Tar.GZ") == "gz")
    }

    @Test
    fun android_system_dirs_are_excluded() {
        assertTrue(MediaScanRules.isInsideAndroidSystemDir("/storage/emulated/0/Android/data/com.foo/files/a.mp4"))
        assertTrue(MediaScanRules.isInsideAndroidSystemDir("/sdcard/Android/obb/com.foo/a.mp4"))
        assertTrue(MediaScanRules.isInsideAndroidSystemDir("Android/media/a.mp3"))
        assertTrue(MediaScanRules.isInsideAndroidSystemDir("\\storage\\emulated\\0\\ANDROID\\data\\x"))
        assertFalse(MediaScanRules.isInsideAndroidSystemDir("/storage/emulated/0/Movies/Android/a.mp4"))
        assertFalse(MediaScanRules.isInsideAndroidSystemDir("/storage/emulated/0/android.jpg"))
        assertFalse(MediaScanRules.isInsideAndroidSystemDir(null))
    }

    @Test
    fun dot_folders_are_allowed_outside_android() {
        assertTrue(MediaScanRules.isDotDirectory(".hidden"))
        assertFalse(MediaScanRules.isDotDirectory("normal"))
        assertFalse(MediaScanRules.isInsideAndroidSystemDir("/storage/emulated/0/.hidden/a.mp4"))
    }

    @Test
    fun folder_path_and_probe_need() {
        assertTrue(MediaScanRules.folderPath("/storage/emulated/0/Movies/a.mp4") == "/storage/emulated/0/Movies")
        assertTrue(MediaScanRules.needsVideoProbe(0, 1080, 30f))
        assertFalse(MediaScanRules.needsVideoProbe(1920, 1080, 30f))
    }
}
