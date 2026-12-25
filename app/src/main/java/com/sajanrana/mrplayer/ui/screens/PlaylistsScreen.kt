package com.sajanrana.mrplayer.ui.screens
import com.sajanrana.mrplayer.theme.LavaIcon
import com.sajanrana.mrplayer.theme.isLavaHot
import com.sajanrana.mrplayer.theme.isNeonGlow
import com.sajanrana.mrplayer.theme.isLiquidGloss
import com.sajanrana.mrplayer.theme.isRealLiquidGlass

import com.sajanrana.mrplayer.theme.themeMenuSurface
import com.sajanrana.mrplayer.theme.isFrostyGlass
import com.sajanrana.mrplayer.theme.frostyMenuSurface

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sajanrana.mrplayer.core.model.MediaItem
import com.sajanrana.mrplayer.theme.elementStyle
import com.sajanrana.mrplayer.ui.MainViewModel

/**
 * Playlists manager (route kept, but deliberately not a bottom tab).
 * Create/delete playlists, expand to see items, tap to play, remove items.
 */
@Composable
fun PlaylistsScreen(viewModel: MainViewModel, onBack: () -> Unit) {
    val context = LocalContext.current
    val playlists by viewModel.playlists.collectAsStateWithLifecycle()
    val videos by viewModel.allVideos.collectAsStateWithLifecycle()
    val audio by viewModel.allAudio.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val bookmarks by viewModel.bookmarks.collectAsStateWithLifecycle()
    val hiddenMedia by viewModel.hidden.collectAsStateWithLifecycle()
    var expandedId by remember { mutableStateOf<Int?>(null) }
    var showCreate by remember { mutableStateOf(false) }
    var newName by remember { mutableStateOf("") }
    var deleteTarget by remember { mutableStateOf<Pair<Int, String>?>(null) }
    var menuForId by remember { mutableStateOf<Int?>(null) }

    Column(Modifier.fillMaxSize()) {
        Row(
            Modifier.fillMaxWidth().padding(start = 4.dp, end = 6.dp, top = 6.dp, bottom = 2.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                if (com.sajanrana.mrplayer.ui.theme.LocalResolvedTheme.current.isLavaHot()) {
                    LavaIcon(com.sajanrana.mrplayer.R.drawable.lava_ember_ic_back, 24.dp)
                } else Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
            }
            Text(
                "Playlists (${playlists.size})",
                style = MaterialTheme.typography.titleLarge,
                maxLines = 1,
                modifier = Modifier.weight(1f).elementStyle("section_titles")
            )
            TextButton(
                onClick = { newName = ""; showCreate = true },
                modifier = Modifier.elementStyle("buttons")
            ) { Text("New") }
        }

        LazyColumn(
            Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (playlists.isEmpty()) {
                item {
                    Column(
                        Modifier.fillMaxWidth().padding(top = 24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text("No playlists yet", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "Tap New to create one, or add media from a folder's Select menu.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                            modifier = Modifier.padding(top = 6.dp)
                        )
                    }
                }
            }
            items(playlists, key = { it.id }) { playlist ->
                var itemIds by remember(playlist.id) { mutableStateOf<List<String>>(emptyList()) }
                LaunchedEffect(playlist.id) {
                    itemIds = viewModel.mediaRepository.playlistMediaIds(playlist.id)
                }
                val items = remember(itemIds, videos, audio) {
                    val byId = (videos + audio).associateBy { it.id }
                    itemIds.mapNotNull { byId[it] }
                }
                Column(
                    Modifier.fillMaxWidth()
                        .elementStyle("list_rows", androidx.compose.foundation.shape.RoundedCornerShape(12.dp), extraPadding = 3.dp)
                ) {
                    Row(
                        Modifier.fillMaxWidth()
                            .clickable { expandedId = if (expandedId == playlist.id) null else playlist.id }
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(
                                playlist.name,
                                style = MaterialTheme.typography.bodyLarge,
                                maxLines = 1,
                                modifier = Modifier.elementStyle("headings")
                            )
                            Text(
                                "${items.size} items",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.65f)
                            )
                        }
                        IconButton(onClick = { menuForId = playlist.id }) {
                            if (com.sajanrana.mrplayer.ui.theme.LocalResolvedTheme.current.isLavaHot()) {
                    LavaIcon(com.sajanrana.mrplayer.R.drawable.lava_ember_ic_more, 24.dp)
                } else Icon(Icons.Default.MoreVert, contentDescription = "Playlist options")
                        }
                        androidx.compose.material3.DropdownMenu(
                            expanded = menuForId == playlist.id,
                            onDismissRequest = { menuForId = null },
                            containerColor = when {
                                com.sajanrana.mrplayer.ui.theme.LocalResolvedTheme.current.isFrostyGlass() ->
                                    androidx.compose.ui.graphics.Color(0xFFD6EEFA).copy(alpha = 0.86f)
                                com.sajanrana.mrplayer.ui.theme.LocalResolvedTheme.current.isLiquidGloss() ->
                                    com.sajanrana.mrplayer.theme.LiquidMenuContainer
                                com.sajanrana.mrplayer.ui.theme.LocalResolvedTheme.current.isNeonGlow() ->
                                    com.sajanrana.mrplayer.theme.NeonMenuContainer
                                com.sajanrana.mrplayer.ui.theme.LocalResolvedTheme.current.isLavaHot() ->
                                    com.sajanrana.mrplayer.theme.LavaMenuContainer
                                else -> androidx.compose.material3.MaterialTheme.colorScheme.surface
                            },
                            modifier = Modifier.themeMenuSurface()
                        ) {
                            androidx.compose.material3.DropdownMenuItem(
                                text = { Text("Delete playlist") },
                                onClick = {
                                    menuForId = null
                                    deleteTarget = playlist.id to playlist.name
                                }
                            )
                        }
                    }
                    if (expandedId == playlist.id) {
                        if (items.isEmpty()) {
                            Text(
                                "No playable items in this playlist yet.",
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                        } else {
                            items.forEach { item: MediaItem ->
                                Row(
                                    Modifier.fillMaxWidth().padding(start = 8.dp, end = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    com.sajanrana.mrplayer.ui.MediaRow(
                                        item = item,
                                        modifier = Modifier.weight(1f),
                                        fileFields = settings.fileFields,
                                        layoutMode = settings.layoutMode,
                                        showLengthOnThumb = settings.displayLengthOverThumbnail,
                                        onClick = {
                                            com.sajanrana.mrplayer.ui.player.PlayerLauncher.play(
                                                context, items, items.indexOf(item)
                                            )
                                        }
                                    )
                                    IconButton(onClick = {
                                        viewModel.removeFromPlaylist(playlist.id, item.id)
                                    }) {
                                        Icon(
                                            Icons.Default.Close,
                                            contentDescription = "Remove from playlist"
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            item {
                Text("Bookmarks", style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.padding(top = 14.dp, bottom = 2.dp).elementStyle("section_titles"))
            }
            if (bookmarks.isEmpty()) {
                item {
                    Text(
                        "No bookmarks yet. Add one from the player ⋮ menu → Add bookmark.",
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(8.dp)
                    )
                }
            }
            items(bookmarks, key = { it.id }) { bookmark ->
                val media = remember(bookmark.mediaId, videos, audio, hiddenMedia) {
                    (videos + audio + hiddenMedia).firstOrNull { it.id == bookmark.mediaId }
                }
                Row(
                    Modifier.fillMaxWidth()
                        .clickable {
                            if (media != null) {
                                com.sajanrana.mrplayer.ui.player.PlayerLauncher.play(
                                    context, listOf(media), 0
                                )
                            }
                        }
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                        .elementStyle("list_rows", androidx.compose.foundation.shape.RoundedCornerShape(12.dp), extraPadding = 3.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(bookmark.mediaTitle, style = MaterialTheme.typography.bodyMedium, maxLines = 1)
                        Text(
                            "at ${com.sajanrana.mrplayer.ui.formatDuration(bookmark.positionMs)}" +
                                (bookmark.note?.takeIf { it.isNotBlank() }?.let { " • $it" } ?: ""),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.65f)
                        )
                    }
                    IconButton(onClick = { viewModel.deleteBookmark(bookmark.id) }) {
                        Icon(Icons.Default.Close, contentDescription = "Delete bookmark")
                    }
                }
            }
        }
    }

    if (showCreate) {
        AlertDialog(
            onDismissRequest = { showCreate = false },
            title = { Text("New playlist") },
            text = {
                OutlinedTextField(
                    value = newName, onValueChange = { newName = it },
                    label = { Text("Playlist name") }, singleLine = true
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    if (newName.isNotBlank()) viewModel.createPlaylist(newName.trim())
                    showCreate = false
                }) { Text("Create") }
            },
            dismissButton = { TextButton(onClick = { showCreate = false }) { Text("Cancel") } }
        )
    }
    deleteTarget?.let { (id, name) ->
        AlertDialog(
            onDismissRequest = { deleteTarget = null },
            title = { Text("Delete playlist") },
            text = { Text("Delete \"$name\"? The media files themselves are kept.") },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.deletePlaylist(id)
                    if (expandedId == id) expandedId = null
                    deleteTarget = null
                }) { Text("Delete") }
            },
            dismissButton = { TextButton(onClick = { deleteTarget = null }) { Text("Cancel") } }
        )
    }
}
