package com.sajanrana.mrplayer.playback

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Bounded, in-memory diagnostics for playback initialization failures. */
object PlaybackDiagnostics {
    private const val MAX = 4000
    @Volatile var log: String = ""
    @Volatile var lastServiceError: String? = null

    fun add(tag: String, message: String) {
        val ts = SimpleDateFormat("HH:mm:ss.SSS", Locale.US).format(Date())
        val line = "[$ts] $tag: $message\n"
        log = (log + line).takeLast(MAX)
    }

    fun clear() {
        log = ""
        lastServiceError = null
    }
}
