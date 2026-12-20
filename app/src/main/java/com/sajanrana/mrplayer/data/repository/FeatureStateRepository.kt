package com.sajanrana.mrplayer.data.repository

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject
import javax.inject.Inject
import javax.inject.Singleton

private val Context.featureSettings: DataStore<Preferences> by preferencesDataStore(name = "mr_player_features")

@Singleton
class FeatureStateRepository @Inject constructor(@ApplicationContext context: Context) {
    private val store = context.featureSettings
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    val pinnedFolders: StateFlow<Set<String>> = store.data
        .map { it[Keys.PINNED] ?: emptySet() }
        .stateIn(scope, SharingStarted.Eagerly, emptySet())

    val playCounts: StateFlow<Map<String, Int>> = store.data
        .map { prefs ->
            (prefs[Keys.PLAY_COUNTS] ?: emptySet()).associate { raw ->
                val split = raw.indexOf('=')
                if (split > 0) raw.substring(0, split) to (raw.substring(split + 1).toIntOrNull() ?: 0)
                else raw to 0
            }
        }
        .stateIn(scope, SharingStarted.Eagerly, emptyMap())

    val gestureSensitivity: StateFlow<Float> = store.data
        .map { it[Keys.GESTURE_SENSITIVITY] ?: 1f }
        .stateIn(scope, SharingStarted.Eagerly, 1f)

    val recentFolders: StateFlow<List<String>> = store.data
        .map { prefs ->
            val ordered = prefs[Keys.RECENT_FOLDERS_ORDERED]
            if (!ordered.isNullOrEmpty()) {
                ordered.split("\n").filter { it.isNotEmpty() }
            } else {
                // Legacy storage was a StringSet (order lost); migrate once, unordered.
                prefs[Keys.RECENT_FOLDERS] ?: emptySet()
            }.toList()
        }
        .stateIn(scope, SharingStarted.Eagerly, emptyList())

    fun setGestureSensitivity(value: Float) = scope.launch {
        store.edit { it[Keys.GESTURE_SENSITIVITY] = value }
    }

    fun recordFolderOpen(path: String) = scope.launch {
        store.edit { prefs ->
            val current = prefs[Keys.RECENT_FOLDERS_ORDERED]
                ?.split("\n")?.filter { it.isNotEmpty() }
                ?: (prefs[Keys.RECENT_FOLDERS] ?: emptySet()).toList()
            val list = current.filter { it != path }.toMutableList()
            list.add(0, path)
            prefs[Keys.RECENT_FOLDERS_ORDERED] = list.take(6).joinToString("\n")
            prefs.remove(Keys.RECENT_FOLDERS)
        }
    }

    fun togglePin(path: String) = scope.launch {
        store.edit { prefs ->
            val set = (prefs[Keys.PINNED] ?: emptySet()).toMutableSet()
            if (!set.add(path)) set.remove(path)
            prefs[Keys.PINNED] = set
        }
    }

    fun recordPlay(mediaId: String) = scope.launch {
        if (mediaId.isBlank()) return@launch
        store.edit { prefs ->
            val map = (prefs[Keys.PLAY_COUNTS] ?: emptySet()).associate { raw ->
                val split = raw.indexOf('=')
                if (split > 0) raw.substring(0, split) to (raw.substring(split + 1).toIntOrNull() ?: 0)
                else raw to 0
            }.toMutableMap()
            map[mediaId] = (map[mediaId] ?: 0) + 1
            prefs[Keys.PLAY_COUNTS] = map.map { "${it.key}=${it.value}" }.toSet()
        }
    }

    fun exportBackup(
        playlists: List<Pair<String, List<String>>>,
        bookmarks: List<JSONObject>,
        settings: AppSettings
    ): String {
        val root = JSONObject()
        root.put("version", 1)
        root.put("exportedAt", System.currentTimeMillis())
        val playlistArray = JSONArray()
        playlists.forEach { (name, ids) ->
            playlistArray.put(JSONObject().apply {
                put("name", name)
                put("items", JSONArray(ids))
            })
        }
        root.put("playlists", playlistArray)
        root.put("bookmarks", JSONArray(bookmarks))
        root.put("settings", JSONObject().apply {
            put("themeId", settings.themeId ?: "")
            put("viewMode", settings.viewMode)
            put("layoutMode", settings.layoutMode)
            put("sortOrder", settings.sortOrder)
            put("sortAscending", settings.sortAscending)
            put("reduceMotion", settings.reduceMotion)
            put("glassEnabled", settings.glassEnabled)
            put("neonAccent", settings.neonAccent)
        })
        return root.toString(2)
    }

    fun importBackup(json: String): BackupData? = runCatching {
        val root = JSONObject(json)
        if (root.optInt("version", 0) != 1) return null
        val settings = root.optJSONObject("settings")
        val playlists = mutableListOf<Pair<String, List<String>>>()
        val playlistArray = root.optJSONArray("playlists")
        if (playlistArray != null) {
            for (i in 0 until playlistArray.length()) {
                val obj = playlistArray.optJSONObject(i) ?: continue
                val name = obj.optString("name")
                val items = mutableListOf<String>()
                val itemsArray = obj.optJSONArray("items")
                if (itemsArray != null) {
                    for (j in 0 until itemsArray.length()) {
                        itemsArray.optString(j).takeIf { it.isNotEmpty() }?.let { items.add(it) }
                    }
                }
                if (name.isNotEmpty()) playlists.add(name to items)
            }
        }
        val bookmarks = mutableListOf<JSONObject>()
        val bookmarkArray = root.optJSONArray("bookmarks")
        if (bookmarkArray != null) {
            for (i in 0 until bookmarkArray.length()) {
                bookmarkArray.optJSONObject(i)?.let { bookmarks.add(it) }
            }
        }
        BackupData(
            themeId = settings?.optString("themeId")?.takeIf { it.isNotEmpty() },
            viewMode = settings?.optString("viewMode"),
            layoutMode = settings?.optString("layoutMode"),
            sortOrder = settings?.optString("sortOrder"),
            sortAscending = if (settings?.has("sortAscending") == true)
                settings.optBoolean("sortAscending") else null,
            reduceMotion = settings?.optBoolean("reduceMotion"),
            glassEnabled = settings?.optBoolean("glassEnabled"),
            neonAccent = settings?.optBoolean("neonAccent"),
            playlists = playlists,
            bookmarks = bookmarks
        )
    }.getOrNull()

    data class BackupData(
        val themeId: String?,
        val viewMode: String?,
        val layoutMode: String?,
        val sortOrder: String?,
        val sortAscending: Boolean?,
        val reduceMotion: Boolean?,
        val glassEnabled: Boolean?,
        val neonAccent: Boolean?,
        val playlists: List<Pair<String, List<String>>> = emptyList(),
        val bookmarks: List<JSONObject> = emptyList()
    )

    private object Keys {
        val PINNED = stringSetPreferencesKey("pinned_folders")
        val PLAY_COUNTS = stringSetPreferencesKey("play_counts")
        val LAST_PLAY = stringPreferencesKey("last_play")
        val FEATURE_ORDER = stringPreferencesKey("feature_order")
        val GESTURE_SENSITIVITY = floatPreferencesKey("gesture_sensitivity")
        val RECENT_FOLDERS = stringSetPreferencesKey("recent_folders")
        val RECENT_FOLDERS_ORDERED = stringPreferencesKey("recent_folders_ordered")
    }
}
