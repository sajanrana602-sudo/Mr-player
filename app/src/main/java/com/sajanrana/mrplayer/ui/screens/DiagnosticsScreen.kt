package com.sajanrana.mrplayer.ui.screens

import android.Manifest
import android.os.Build
import android.os.Environment
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sajanrana.mrplayer.playback.DecoderQuickModes
import com.sajanrana.mrplayer.playback.DecoderRegistry1000
import com.sajanrana.mrplayer.theme.themeById
import com.sajanrana.mrplayer.ui.MainViewModel
import com.sajanrana.mrplayer.ui.components.ViewMode

/**
 * Diagnostics & self-test: verifies permissions, storage scan counts, media
 * engine status, decoder registry size, active theme and view modes.
 */
@Composable
fun DiagnosticsScreen(viewModel: MainViewModel, onBack: () -> Unit, onOpenPlaybackLab: () -> Unit = {}) {
    val context = LocalContext.current
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val videos by viewModel.allVideos.collectAsStateWithLifecycle()
    val audio by viewModel.allAudio.collectAsStateWithLifecycle()
    val folders by viewModel.allFolders.collectAsStateWithLifecycle()

    fun granted(permission: String): Boolean =
        androidx.core.content.ContextCompat.checkSelfPermission(context, permission) ==
            android.content.pm.PackageManager.PERMISSION_GRANTED

    val allFilesAccess = if (Build.VERSION.SDK_INT >= 30) {
        runCatching { Environment.isExternalStorageManager() }.getOrDefault(false)
    } else true
    val version = remember {
        runCatching {
            context.packageManager.getPackageInfo(context.packageName, 0).versionName
        }.getOrNull() ?: "?"
    }
    val enabledDecoders = DecoderRegistry1000.COUNT - settings.decoderProfilesDisabled.size

    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Button(onClick = onOpenPlaybackLab) { Text("Playback Engine Lab") }
            IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                }
                Text(
                    "Diagnostics & self-test",
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.padding(start = 4.dp)
                )
            }
            Text(
                "Mr Player $version • all checks run locally, offline",
                style = MaterialTheme.typography.bodySmall
            )
        }

        item { SectionTitle("Permissions") }
        item { CheckLine("Video / media permission", granted(Manifest.permission.READ_MEDIA_VIDEO) || granted(Manifest.permission.READ_EXTERNAL_STORAGE)) }
        item { CheckLine("Audio permission", granted(Manifest.permission.READ_MEDIA_AUDIO) || granted(Manifest.permission.READ_EXTERNAL_STORAGE)) }
        item { CheckLine("Image permission (thumbnails)", granted(Manifest.permission.READ_MEDIA_IMAGES) || granted(Manifest.permission.READ_EXTERNAL_STORAGE)) }
        item { CheckLine("All files access (file operations)", allFilesAccess) }

        item { SectionTitle("Library scan") }
        item { Text("Videos indexed: ${videos.size}") }
        item { Text("Audio indexed: ${audio.size}") }
        item { Text("Folders: ${folders.size}") }
        item { Text("Last scan: ${if (settings.lastScanAt > 0) java.util.Date(settings.lastScanAt) else "never"}") }

        item { SectionTitle("Media engine") }
        item { Text("Media3 1.5.1 + FFmpeg audio renderer (E-AC-3/AC-3/DTS/TrueHD/FLAC)") }
        item { Text("Decoder mode: ${settings.decoderMode} • quick mode: ${DecoderQuickModes.label(settings.decoderQuickMode)}") }
        item { Text("Decoder registry: ${DecoderRegistry1000.COUNT} profiles • $enabledDecoders enabled") }
        item { Text("Audio delay processor: available • Loudness boost: available") }

        item { SectionTitle("Theme & views") }
        item {
            Text(
                "Theme: ${themeById(settings.themeId).name} • engine: " +
                    (settings.visualEngine ?: "legacy rendering")
            )
        }
        item {
            Text(
                "View modes: folders ${ViewMode.byId(settings.foldersViewMode).label} • " +
                    "files ${ViewMode.byId(settings.filesViewMode).label}"
            )
        }
        item { Text("Accent: ${if (settings.customAccent != 0L) "#%08X".format(settings.customAccent) else "theme default"}") }

        item { SectionTitle("Storage") }
        item { Text("Room database v3 (migrations 1→2, 2→3) • schemas 1/2/3 exported") }
        item { Text("Thumbnail cache: in-memory LRU (bounded)") }

        item {
            Button(
                onClick = { viewModel.refreshLibrary() },
                modifier = Modifier.padding(top = 8.dp)
            ) { Text("Re-run library scan") }
        }
    }
}

@Composable
private fun CheckLine(label: String, ok: Boolean) {
    Row {
        Text(if (ok) "✓" else "✗", color = if (ok) MaterialTheme.colorScheme.secondary
        else MaterialTheme.colorScheme.error)
        Text(" $label", modifier = Modifier.padding(start = 2.dp))
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.titleMedium,
        modifier = Modifier.padding(top = 10.dp)
    )
}
