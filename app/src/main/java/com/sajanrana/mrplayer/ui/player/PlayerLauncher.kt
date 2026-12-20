package com.sajanrana.mrplayer.ui.player

import android.content.Context
import android.content.Intent
import com.sajanrana.mrplayer.core.model.MediaItem

object PlayerLauncher {
    private const val EXTRA_URIS = "uris"
    private const val EXTRA_TITLES = "titles"
    private const val EXTRA_IDS = "ids"
    private const val EXTRA_PATHS = "paths"
    private const val EXTRA_START_INDEX = "startIndex"

    fun play(context: Context, items: List<MediaItem>, startIndex: Int = 0) {
        val intent = Intent(context, PlayerActivity::class.java).apply {
            putExtra(EXTRA_URIS, ArrayList(items.map { it.uri }))
            putExtra(EXTRA_TITLES, ArrayList(items.map { it.title }))
            putExtra(EXTRA_IDS, ArrayList(items.map { it.id }))
            putExtra(EXTRA_PATHS, ArrayList(items.map { it.path }))
            putExtra(EXTRA_START_INDEX, startIndex)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }

    data class LaunchData(
        val uris: List<String>,
        val titles: List<String>,
        val ids: List<String>,
        val paths: List<String>,
        val startIndex: Int
    )

    fun read(intent: Intent): Triple<List<String>, List<String>, Int> {
        val data = readData(intent)
        return Triple(data.uris, data.titles, data.startIndex)
    }

    fun readData(intent: Intent): LaunchData {
        val uris = intent.getStringArrayListExtra(EXTRA_URIS) ?: emptyList<String>()
        val titles = intent.getStringArrayListExtra(EXTRA_TITLES) ?: emptyList<String>()
        val rawIds = intent.getStringArrayListExtra(EXTRA_IDS)
        val paths = intent.getStringArrayListExtra(EXTRA_PATHS) ?: emptyList<String>()
        // Older launches (no ids extra): derive the MediaStore id from the uri tail.
        val ids = if (rawIds != null && rawIds.size == uris.size) {
            rawIds
        } else {
            uris.map { uri -> uri.substringAfterLast('/', uri) }
        }
        val index = intent.getIntExtra(EXTRA_START_INDEX, 0)
        return LaunchData(uris, titles, ids, paths, index)
    }
}
