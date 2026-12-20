package com.sajanrana.mrplayer.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sajanrana.mrplayer.core.model.FolderItem
import com.sajanrana.mrplayer.core.model.MediaItem
import com.sajanrana.mrplayer.theme.elementStyle
import com.sajanrana.mrplayer.ui.FolderBadge
import com.sajanrana.mrplayer.ui.MediaThumbnail
import com.sajanrana.mrplayer.ui.formatDuration
import com.sajanrana.mrplayer.ui.formatFileDate
import com.sajanrana.mrplayer.ui.formatFileSize

/** The 12 real view modes available for both Folders and inside-folder / Music. */
enum class ViewMode(val id: String, val label: String) {
    LIST("LIST", "List"),
    DETAILED("DETAILED", "Detailed list"),
    COMPACT("COMPACT", "Compact list"),
    GRID2("GRID2", "Grid 2"),
    GRID3("GRID3", "Grid 3"),
    GRID4("GRID4", "Grid 4"),
    LARGE("LARGE", "Large thumbnails"),
    SMALL("SMALL", "Small thumbnails"),
    CAROUSEL("CAROUSEL", "Carousel"),
    MASONRY("MASONRY", "Masonry"),
    CINEMA("CINEMA", "Cinema banner"),
    MINIMAL("MINIMAL", "Title only");

    val columns: Int
        get() = when (this) {
            GRID2, MASONRY -> 2
            GRID3 -> 3
            GRID4, SMALL -> 4
            else -> 1
        }

    companion object {
        val ALL: List<ViewMode> = entries
        fun byId(id: String?): ViewMode = entries.firstOrNull { it.id == id } ?: LIST
    }
}

/**
 * Adds the right LazyList items for [mode] over [entries].
 * The [content] lambda receives the effective per-entry mode and the exact
 * modifier slot (weight for grid cells, fixed width for carousel cards, ...)
 * so no nested scrollable is ever created.
 */
fun <T> LazyListScope.viewModeItems(
    mode: ViewMode,
    entries: List<T>,
    key: (T) -> Any,
    contentType: String = mode.id,
    content: @Composable (T, ViewMode, Modifier) -> Unit
) {
    when (mode) {
        ViewMode.LIST, ViewMode.DETAILED, ViewMode.COMPACT, ViewMode.MINIMAL ->
            items(entries, key = key, contentType = { contentType }) {
                content(it, mode, Modifier.fillMaxWidth())
            }
        ViewMode.GRID2, ViewMode.GRID3, ViewMode.GRID4, ViewMode.SMALL -> {
            val cols = mode.columns
            items(
                entries.chunked(cols),
                key = { row -> row.joinToString("|") { key(it).toString() } },
                contentType = { contentType }
            ) { chunk ->
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    chunk.forEach { content(it, mode, Modifier.weight(1f)) }
                    repeat(cols - chunk.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }
        ViewMode.LARGE ->
            items(entries, key = key, contentType = { contentType }) {
                content(it, mode, Modifier.fillMaxWidth())
            }
        ViewMode.CAROUSEL -> {
            item(key = "carousel-$contentType") {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(horizontal = 4.dp)
                ) {
                    items(entries, key = { "spot-${key(it)}" }) {
                        content(it, ViewMode.CAROUSEL, Modifier.width(184.dp))
                    }
                }
            }
            items(entries, key = { "row-${key(it)}" }, contentType = { contentType }) {
                content(it, ViewMode.LIST, Modifier.fillMaxWidth())
            }
        }
        ViewMode.MASONRY ->
            items(
                entries.chunked(2),
                key = { row -> row.joinToString("|") { key(it).toString() } },
                contentType = { contentType }
            ) { chunk ->
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    chunk.forEach { content(it, mode, Modifier.weight(1f)) }
                    if (chunk.size == 1) Spacer(Modifier.weight(1f))
                }
            }
        ViewMode.CINEMA ->
            items(entries, key = key, contentType = { contentType }) {
                content(it, mode, Modifier.fillMaxWidth())
            }
    }
}

/** Chip-style picker for the 12 view modes (opened from the 3-dot menu). */
@Composable
fun ViewModeDialog(current: ViewMode, onPick: (ViewMode) -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("View mode") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                ViewMode.ALL.chunked(3).forEach { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        row.forEach { mode ->
                            FilterChip(
                                selected = current == mode,
                                onClick = { onPick(mode) },
                                label = {
                                    Text(
                                        mode.label, maxLines = 1, softWrap = false,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                },
                                modifier = Modifier.elementStyle(
                                    "chips", RoundedCornerShape(50)
                                )
                            )
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Done") } }
    )
}

// ---------------------------------------------------------------------------
// Folder representations
// ---------------------------------------------------------------------------

@Composable
fun FolderTile(
    folder: FolderItem,
    isPinned: Boolean,
    modifier: Modifier = Modifier,
    variant: Int = 0
) {
    val color = MaterialTheme.colorScheme
    val badgeSize = (44 + variant.mod(3) * 6).dp
    Column(
        modifier
            .padding(3.dp)
            .elementStyle("folder_rows", RoundedCornerShape(16.dp), extraPadding = 3.dp)
            .padding(horizontal = 8.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box {
            FolderBadge(size = badgeSize)
            if (isPinned) {
                Icon(
                    Icons.Default.Star, contentDescription = "Pinned",
                    tint = color.secondary,
                    modifier = Modifier.align(Alignment.TopEnd).size(14.dp)
                )
            }
        }
        Text(
            folder.name,
            style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp),
            fontWeight = FontWeight.SemiBold,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 8.dp)
        )
        Text(
            "${folder.itemCount} items",
            style = MaterialTheme.typography.labelSmall,
            color = color.onSurface.copy(alpha = 0.6f),
            maxLines = 1
        )
    }
}

@Composable
fun FolderHero(folder: FolderItem, modifier: Modifier = Modifier) {
    val color = MaterialTheme.colorScheme
    Row(
        modifier
            .padding(vertical = 3.dp)
            .elementStyle("folder_rows", RoundedCornerShape(18.dp), extraPadding = 4.dp)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        FolderBadge(size = 64.dp)
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(
                folder.name,
                style = MaterialTheme.typography.bodyLarge.copy(fontSize = 18.sp),
                fontWeight = FontWeight.SemiBold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                "${folder.itemCount} items • ${formatFileSize(folder.totalSize)} • ${formatFileDate(folder.newestTimestamp)}",
                style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp),
                color = color.onSurface.copy(alpha = 0.65f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Icon(
            Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null,
            tint = color.onSurface.copy(alpha = 0.35f), modifier = Modifier.size(22.dp)
        )
    }
}

@Composable
fun FolderCinema(folder: FolderItem, modifier: Modifier = Modifier) {
    val color = MaterialTheme.colorScheme
    Box(
        modifier
            .padding(vertical = 3.dp)
            .height(104.dp)
            .clip(RoundedCornerShape(18.dp))
            .elementStyle("cards", RoundedCornerShape(18.dp))
            .background(
                Brush.horizontalGradient(
                    listOf(color.secondary.copy(alpha = 0.35f), color.surface, color.background)
                )
            )
    ) {
        Row(
            Modifier.fillMaxSize().padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            FolderBadge(size = 52.dp)
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    folder.name,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    "${folder.itemCount} items • ${folder.videoCount}v ${folder.audioCount}a",
                    style = MaterialTheme.typography.bodySmall,
                    color = color.onSurface.copy(alpha = 0.65f),
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
fun FolderSpotlight(folder: FolderItem, modifier: Modifier = Modifier) {
    Column(
        modifier
            .padding(4.dp)
            .elementStyle("folder_rows", RoundedCornerShape(18.dp), extraPadding = 3.dp)
            .padding(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        FolderBadge(size = 56.dp)
        Text(
            folder.name,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 8.dp)
        )
        Text(
            "${folder.itemCount} items",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
        )
    }
}

// ---------------------------------------------------------------------------
// Media representations
// ---------------------------------------------------------------------------

@Composable
fun MediaMinimalRow(item: MediaItem, modifier: Modifier = Modifier) {
    Row(
        modifier.padding(horizontal = 14.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = if (item.kind == com.sajanrana.mrplayer.core.model.MediaKind.AUDIO)
                Icons.Default.MusicNote else Icons.Default.PlayArrow,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.secondary,
            modifier = Modifier.size(18.dp)
        )
        Spacer(Modifier.width(8.dp))
        Text(
            item.title,
            style = MaterialTheme.typography.bodyMedium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        if (item.durationMs > 0) {
            Text(
                formatDuration(item.durationMs),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.55f)
            )
        }
    }
}

@Composable
fun MediaCinemaCard(item: MediaItem, modifier: Modifier = Modifier) {
    Box(
        modifier
            .padding(vertical = 3.dp)
            .height(128.dp)
            .clip(RoundedCornerShape(16.dp))
    ) {
        MediaThumbnail(item = item, modifier = Modifier.fillMaxSize())
        Box(
            Modifier.fillMaxSize().background(
                Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.78f)))
            )
        )
        Column(Modifier.align(Alignment.BottomStart).padding(12.dp)) {
            Text(
                item.title,
                style = MaterialTheme.typography.titleMedium,
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                buildString {
                    if (item.folderName.isNotBlank()) append(item.folderName)
                    if (item.durationMs > 0) {
                        if (isNotEmpty()) append(" • ")
                        append(formatDuration(item.durationMs))
                    }
                    if (item.sizeBytes > 0) {
                        if (isNotEmpty()) append(" • ")
                        append(formatFileSize(item.sizeBytes))
                    }
                },
                style = MaterialTheme.typography.labelSmall,
                color = Color.White.copy(alpha = 0.85f),
                maxLines = 1
            )
        }
    }
}
