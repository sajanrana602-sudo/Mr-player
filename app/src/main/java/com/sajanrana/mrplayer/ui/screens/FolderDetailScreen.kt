package com.sajanrana.mrplayer.ui.screens
import com.sajanrana.mrplayer.theme.LavaIcon
import com.sajanrana.mrplayer.theme.isLavaHot
import com.sajanrana.mrplayer.theme.isNeonGlow
import com.sajanrana.mrplayer.theme.isLiquidGloss
import com.sajanrana.mrplayer.theme.isRealLiquidGlass
import com.sajanrana.mrplayer.theme.RealLiquidMenuContainer

import com.sajanrana.mrplayer.theme.themeMenuSurface

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sajanrana.mrplayer.theme.isFrostyGlass
import com.sajanrana.mrplayer.theme.frostyMenuSurface
import com.sajanrana.mrplayer.theme.elementStyle
import com.sajanrana.mrplayer.ui.components.MediaCinemaCard
import com.sajanrana.mrplayer.ui.components.MediaMinimalRow
import com.sajanrana.mrplayer.ui.components.ViewMode
import com.sajanrana.mrplayer.ui.components.ViewModeDialog
import com.sajanrana.mrplayer.ui.components.viewModeItems
import com.sajanrana.mrplayer.ui.MainViewModel

/**
 * Folder contents screen: opens when a folder row is tapped.
 * Header holds Select + the 3-dot menu with Copy / Move / Delete / Rename.
 */
@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
fun FolderDetailScreen(
    viewModel: MainViewModel,
    folderPath: String,
    onBack: () -> Unit,
    onOpenFolder: (String) -> Unit = {}
) {
    val context = LocalContext.current
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val videos by viewModel.allVideos.collectAsStateWithLifecycle()
    val audio by viewModel.allAudio.collectAsStateWithLifecycle()
    val hidden by viewModel.hidden.collectAsStateWithLifecycle()
    val items = remember(videos, audio, hidden, folderPath, settings.sortOrder, settings.sortAscending) {
        val merged = ((videos + audio + hidden).distinctBy { it.path })
            .filter { it.folderPath == folderPath }
        com.sajanrana.mrplayer.data.repository.MediaSorter.sorted(
            merged, settings.sortOrder, settings.sortAscending
        )
    }
    // Breadcrumb segments: hide the storage prefix, keep the real path to navigate.
    val rootPrefix = "/storage/emulated/0"
    val hasRoot = folderPath.startsWith(rootPrefix)
    val segments = (if (hasRoot) folderPath.removePrefix(rootPrefix) else folderPath)
        .trim('/').split('/').filter { it.isNotEmpty() }
    fun pathAt(index: Int): String {
        val rel = segments.take(index + 1).joinToString("/")
        return if (hasRoot) "$rootPrefix/$rel" else "/$rel"
    }

    var selectionMode by remember { mutableStateOf(false) }
    var selection by remember { mutableStateOf<Set<String>>(emptySet()) }
    var menuOpen by remember { mutableStateOf(false) }
    var showCopy by remember { mutableStateOf(false) }
    var showMove by remember { mutableStateOf(false) }
    var showDelete by remember { mutableStateOf(false) }
    var showRename by remember { mutableStateOf(false) }
    var destPath by remember { mutableStateOf("/storage/emulated/0/") }
    var renameName by remember { mutableStateOf("") }
    var showViewMode by remember { mutableStateOf(false) }
    var showFieldsDialog by remember { mutableStateOf(false) }
    val fileMode = ViewMode.byId(settings.filesViewMode)

    val selectedItems = items.filter { it.id in selection }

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
            Column(Modifier.weight(1f)) {
                Row(
                    Modifier.fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    BreadcrumbSegment("All files", isLast = segments.isEmpty()) { onBack() }
                    segments.forEachIndexed { index, segment ->
                        Text(
                            "›",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f),
                            modifier = Modifier.padding(horizontal = 3.dp)
                        )
                        BreadcrumbSegment(
                            segment,
                            isLast = index == segments.lastIndex
                        ) { onOpenFolder(pathAt(index)) }
                    }
                }
                if (selectionMode) {
                    Text(
                        "${selection.size} selected",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.secondary
                    )
                } else {
                    Text(
                        "${items.size} items",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                    )
                }
            }
            TextButton(
                onClick = {
                    selectionMode = !selectionMode
                    if (!selectionMode) selection = emptySet()
                },
                modifier = Modifier.elementStyle("buttons")
            ) { Text(if (selectionMode) "Done" else "Select") }
            IconButton(onClick = { menuOpen = true }) {
                if (com.sajanrana.mrplayer.ui.theme.LocalResolvedTheme.current.isLavaHot()) {
                    LavaIcon(com.sajanrana.mrplayer.R.drawable.lava_ember_ic_more, 24.dp)
                } else Icon(Icons.Default.MoreVert, contentDescription = "More options")
            }
            androidx.compose.material3.DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }, containerColor = if (com.sajanrana.mrplayer.ui.theme.LocalResolvedTheme.current.isFrostyGlass()) androidx.compose.ui.graphics.Color(0xFFD6EEFA).copy(alpha = 0.86f)
                    else if (com.sajanrana.mrplayer.ui.theme.LocalResolvedTheme.current.isRealLiquidGlass())
                        com.sajanrana.mrplayer.theme.RealLiquidMenuContainer
                    else if (com.sajanrana.mrplayer.ui.theme.LocalResolvedTheme.current.isLiquidGloss())
                        com.sajanrana.mrplayer.theme.LiquidMenuContainer
                    else if (com.sajanrana.mrplayer.ui.theme.LocalResolvedTheme.current.isNeonGlow())
                        com.sajanrana.mrplayer.theme.NeonMenuContainer
                    else if (com.sajanrana.mrplayer.ui.theme.LocalResolvedTheme.current.isLavaHot())
                        com.sajanrana.mrplayer.theme.LavaMenuContainer
                    else androidx.compose.material3.MaterialTheme.colorScheme.surface,
                        modifier = Modifier.themeMenuSurface()) {
                androidx.compose.material3.DropdownMenuItem(
                    text = { Text(if (selectionMode) "Exit select" else "Select") },
                    onClick = {
                        selectionMode = !selectionMode
                        if (!selectionMode) selection = emptySet()
                        menuOpen = false
                    }
                )
                androidx.compose.material3.DropdownMenuItem(
                    text = { Text("Copy") },
                    enabled = selectedItems.isNotEmpty(),
                    onClick = { menuOpen = false; showCopy = true }
                )
                androidx.compose.material3.DropdownMenuItem(
                    text = { Text("Move") },
                    enabled = selectedItems.isNotEmpty(),
                    onClick = { menuOpen = false; showMove = true }
                )
                androidx.compose.material3.DropdownMenuItem(
                    text = { Text("Delete") },
                    enabled = selectedItems.isNotEmpty(),
                    onClick = { menuOpen = false; showDelete = true }
                )
                androidx.compose.material3.DropdownMenuItem(
                    text = { Text("Rename") },
                    enabled = selectedItems.size == 1,
                    onClick = {
                        menuOpen = false
                        renameName = selectedItems.firstOrNull()?.title ?: ""
                        showRename = true
                    }
                )
                androidx.compose.material3.DropdownMenuItem(
                    text = { Text("View mode: ${fileMode.label}") },
                    onClick = { menuOpen = false; showViewMode = true }
                )
                androidx.compose.material3.DropdownMenuItem(
                    text = { Text("Select file details") },
                    onClick = { menuOpen = false; showFieldsDialog = true }
                )
                androidx.compose.material3.DropdownMenuItem(
                    text = { Text("Scan now") },
                    onClick = { menuOpen = false; viewModel.refreshLibrary() }
                )
            }
        }

        if (items.isEmpty()) {
            Column(
                Modifier.fillMaxWidth().padding(top = 56.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text("No media in this folder", style = MaterialTheme.typography.titleMedium)
                Text(
                    "Tap Scan if you just added files",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                )
                Button(
                    onClick = { viewModel.refreshLibrary() },
                    modifier = Modifier.padding(top = 12.dp).elementStyle("buttons")
                ) { Text("Scan now") }
            }
        } else {
            LazyColumn(
                Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                viewModeItems(fileMode, items, key = { it.id }) { item, effectiveMode, slot ->
                    val onClick: () -> Unit = {
                        if (selectionMode) {
                            selection = if (item.id in selection) selection - item.id
                            else selection + item.id
                        } else {
                            com.sajanrana.mrplayer.ui.player.PlayerLauncher.play(
                                context, items, items.indexOf(item)
                            )
                        }
                    }
                    val onLongClick: () -> Unit = {
                        selectionMode = true
                        selection = if (item.id in selection) selection - item.id
                        else selection + item.id
                    }
                    when (effectiveMode) {
                        ViewMode.GRID2, ViewMode.GRID3, ViewMode.GRID4,
                        ViewMode.SMALL, ViewMode.LARGE, ViewMode.CAROUSEL ->
                            com.sajanrana.mrplayer.ui.MediaCard(
                                item = item,
                                modifier = slot,
                                showDuration = settings.displayLengthOverThumbnail,
                                selected = item.id in selection,
                                selectionMode = selectionMode,
                                onClick = onClick,
                                onLongClick = onLongClick
                            )
                        ViewMode.MASONRY ->
                            com.sajanrana.mrplayer.ui.MediaCard(
                                item = item,
                                modifier = slot,
                                showDuration = true,
                                selected = item.id in selection,
                                selectionMode = selectionMode,
                                onClick = onClick,
                                onLongClick = onLongClick
                            )
                        ViewMode.CINEMA -> MediaCinemaCard(item, slot)
                        ViewMode.MINIMAL -> MediaMinimalRow(
                            item,
                            slot.clickable(onClick = onClick)
                        )
                        ViewMode.COMPACT -> com.sajanrana.mrplayer.ui.MediaRow(
                            item = item,
                            modifier = slot,
                            selected = item.id in selection,
                            selectionMode = selectionMode,
                            layoutMode = "COMPACT",
                            showLengthOnThumb = settings.displayLengthOverThumbnail,
                            onClick = onClick,
                            onLongClick = onLongClick
                        )
                        ViewMode.DETAILED -> com.sajanrana.mrplayer.ui.MediaRow(
                            item = item,
                            modifier = slot,
                            selected = item.id in selection,
                            selectionMode = selectionMode,
                            fileFields = com.sajanrana.mrplayer.data.repository.FileFieldConfig(
                                com.sajanrana.mrplayer.data.repository.FileFieldConfig.ALL
                            ),
                            layoutMode = "DETAILED",
                            showLengthOnThumb = settings.displayLengthOverThumbnail,
                            onClick = onClick,
                            onLongClick = onLongClick
                        )
                        else -> com.sajanrana.mrplayer.ui.MediaRow(
                            item = item,
                            modifier = slot,
                            selected = item.id in selection,
                            selectionMode = selectionMode,
                            fileFields = settings.fileFields,
                            layoutMode = settings.layoutMode,
                            showLengthOnThumb = settings.displayLengthOverThumbnail,
                            onClick = onClick,
                            onLongClick = onLongClick
                        )
                    }
                }
            }
        }
    }

    if (showCopy || showMove) {
        AlertDialog(
            onDismissRequest = { showCopy = false; showMove = false },
            title = { Text(if (showCopy) "Copy selected" else "Move selected") },
            text = {
                OutlinedTextField(
                    value = destPath,
                    onValueChange = { destPath = it },
                    label = { Text("Destination folder path") },
                    singleLine = true
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    val paths = selectedItems.map { it.path }
                    if (destPath.isNotBlank() && paths.isNotEmpty()) {
                        if (showCopy) viewModel.copyPaths(paths, destPath.trim())
                        else viewModel.movePaths(paths, destPath.trim())
                    }
                    showCopy = false; showMove = false
                    selection = emptySet(); selectionMode = false
                }) { Text(if (showCopy) "Copy" else "Move") }
            },
            dismissButton = { TextButton(onClick = { showCopy = false; showMove = false }) { Text("Cancel") } }
        )
    }
    if (showDelete) {
        AlertDialog(
            onDismissRequest = { showDelete = false },
            title = { Text("Delete selected") },
            text = { Text("Delete ${selectedItems.size} file(s)?") },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.deletePaths(selectedItems.map { it.path })
                    showDelete = false
                    selection = emptySet(); selectionMode = false
                }) { Text("Delete") }
            },
            dismissButton = { TextButton(onClick = { showDelete = false }) { Text("Cancel") } }
        )
    }
    if (showRename) {
        AlertDialog(
            onDismissRequest = { showRename = false },
            title = { Text("Rename file") },
            text = {
                OutlinedTextField(
                    value = renameName,
                    onValueChange = { renameName = it },
                    label = { Text("New name") },
                    singleLine = true
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    val target = selectedItems.firstOrNull()
                    if (target != null && renameName.isNotBlank()) {
                        viewModel.renamePath(target.path, renameName.trim())
                    }
                    showRename = false
                    selection = emptySet(); selectionMode = false
                }) { Text("Rename") }
            },
            dismissButton = { TextButton(onClick = { showRename = false }) { Text("Cancel") } }
        )
    }
    if (showViewMode) {
        ViewModeDialog(
            current = fileMode,
            onPick = { viewModel.setFilesViewMode(it.id) },
            onDismiss = { showViewMode = false }
        )
    }
    if (showFieldsDialog) {
        val ffc = com.sajanrana.mrplayer.data.repository.FileFieldConfig
        val labels = listOf("name" to "Name", "duration" to "Duration", "size" to "Size",
            "date" to "Date", "resolution" to "Resolution", "fps" to "FPS",
            "path" to "Path", "extension" to "Extension")
        val picked = ffc.keys(settings.fileFields).toMutableSet()
        AlertDialog(
            onDismissRequest = { showFieldsDialog = false },
            title = { Text("Select file details") },
            text = {
                Column {
                    labels.forEach { (key, label) ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            androidx.compose.material3.Checkbox(checked = key in picked, onCheckedChange = { checked ->
                                if (checked) picked.add(key) else picked.remove(key)
                            })
                            Text(label)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.saveViewConfig(settings.toViewConfig().copy(
                        fileFields = ffc.from(picked)
                    ))
                    showFieldsDialog = false
                }) { Text("Apply") }
            },
            dismissButton = { TextButton(onClick = { showFieldsDialog = false }) { Text("Cancel") } }
        )
    }
}

@Composable
private fun BreadcrumbSegment(label: String, isLast: Boolean, onClick: () -> Unit) {
    Text(
        label,
        style = if (isLast) MaterialTheme.typography.titleMedium
        else MaterialTheme.typography.bodyMedium,
        fontWeight = if (isLast) androidx.compose.ui.text.font.FontWeight.SemiBold else null,
        maxLines = 1,
        softWrap = false,
        overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
        color = if (isLast) MaterialTheme.colorScheme.onSurface
        else MaterialTheme.colorScheme.primary,
        modifier = Modifier
            .clickable(enabled = !isLast, onClick = onClick)
            .padding(horizontal = 2.dp, vertical = 2.dp)
    )
}
