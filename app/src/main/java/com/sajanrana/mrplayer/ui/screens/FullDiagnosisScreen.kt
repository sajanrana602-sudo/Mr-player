package com.sajanrana.mrplayer.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sajanrana.mrplayer.diagnostics.DiagCategory
import com.sajanrana.mrplayer.diagnostics.DiagEvent
import com.sajanrana.mrplayer.diagnostics.Diagnostics
import java.io.File

private val FILTERS = listOf("5m" to 5L, "15min" to 15L, "1h" to 60L,
    "6h" to 360L, "12h" to 720L, "24h" to 1440L)
private val CATEGORIES = listOf("All", "Video", "Audio", "Playback", "Seek", "Volume",
    "Brightness", "Orientation", "Library", "Storage", "Errors", "Warnings", "Performance", "UI")

@Composable
fun FullDiagnosisScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val live by Diagnostics.recent.collectAsStateWithLifecycle()
    var minutes by remember { mutableStateOf(60L) }
    var category by remember { mutableStateOf("All") }
    var events by remember { mutableStateOf<List<DiagEvent>>(emptyList()) }
    var expanded by remember { mutableStateOf<Long?>(null) }

    LaunchedEffect(minutes) {
        events = Diagnostics.query(System.currentTimeMillis() - minutes * 60_000L, System.currentTimeMillis(), 2000)
    }
    val shown = if (category == "All") events else events.filter {
        when (category) {
            "Errors" -> it.severity.name == "ERROR"
            "Warnings" -> it.severity.name == "WARN"
            else -> it.category.name.equals(category, ignoreCase = true)
        }
    }

    fun reportText(list: List<DiagEvent>) = buildString {
        append("MR PLAYER FULL DIAGNOSIS\n")
        append("Generated: ${java.text.DateFormat.getDateTimeInstance().format(java.util.Date())}\n")
        append("Events: ${list.size} | dropped: ${Diagnostics.dropped}\n\n")
        list.forEach { append(it.toText()).append('\n') }
    }
    fun copy(text: String) {
        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        cm.setPrimaryClip(ClipData.newPlainText("MR Player Diagnosis", text))
    }
    fun export(list: List<DiagEvent>, ext: String, mime: String) {
        val text = if (ext == "json") {
            "[" + list.joinToString(",\n") { it.toJson() } + "]"
        } else if (ext == "csv") {
            "id,timestamp,category,severity,title,detail,source,thread,operationId\n" +
                list.joinToString("\n") { it.toCsv() }
        } else reportText(list)
        val file = File(context.cacheDir, "MR_PLAYER_FULL_DIAGNOSIS_24H.$ext")
        file.writeText(text)
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        context.startActivity(Intent(Intent.ACTION_SEND).apply {
            type = mime; putExtra(Intent.EXTRA_STREAM, uri); addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        })
    }

    Column(Modifier.fillMaxSize().padding(12.dp)) {
        Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
            Button(onClick = onBack) { Text("Back") }
            Text("  FULL DIAGNOSIS", style = MaterialTheme.typography.titleLarge)
        }
        Text("Live events: ${live.size} | History: ${events.size} | Dropped: ${Diagnostics.dropped}",
            style = MaterialTheme.typography.labelMedium)
        // Horizontally scrollable single-line chips — never squeezed,
        // so labels never wrap vertically.
        androidx.compose.foundation.lazy.LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp)
        ) {
            items(FILTERS) { (label, value) ->
                androidx.compose.material3.FilterChip(
                    selected = minutes == value,
                    onClick = { minutes = value },
                    label = { Text(label, maxLines = 1, softWrap = false) }
                )
            }
        }
        androidx.compose.foundation.lazy.LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)
        ) {
            items(CATEGORIES) { c ->
                androidx.compose.material3.FilterChip(
                    selected = category == c,
                    onClick = { category = c },
                    label = { Text(c, maxLines = 1, softWrap = false) }
                )
            }
        }
        androidx.compose.foundation.lazy.LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)
        ) {
            item {
                androidx.compose.material3.Button(onClick = { copy(reportText(shown)) }) {
                    Text("Copy full diagnosis", maxLines = 1, softWrap = false)
                }
            }
            item {
                androidx.compose.material3.Button(
                    onClick = { copy(reportText(events.filter { it.severity.name == "ERROR" })) }
                ) { Text("Copy errors", maxLines = 1, softWrap = false) }
            }
            item {
                androidx.compose.material3.Button(onClick = { export(shown, "txt", "text/plain") }) {
                    Text("TXT", maxLines = 1, softWrap = false)
                }
            }
            item {
                androidx.compose.material3.Button(onClick = { export(shown, "json", "application/json") }) {
                    Text("JSON", maxLines = 1, softWrap = false)
                }
            }
            item {
                androidx.compose.material3.Button(onClick = { export(shown, "csv", "text/csv") }) {
                    Text("CSV", maxLines = 1, softWrap = false)
                }
            }
        }
        LazyColumn(Modifier.fillMaxSize()) {
            items(shown, key = { it.id }) { e ->
                Column(Modifier.fillMaxWidth().clickable { expanded = if (expanded == e.id) null else e.id }
                    .padding(8.dp)) {
                    Text("${e.severity.name}/${e.category.name}: ${e.title}",
                        color = if (e.severity == com.sajanrana.mrplayer.diagnostics.DiagSeverity.ERROR)
                            MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface)
                    Text(e.detail, maxLines = if (expanded == e.id) Int.MAX_VALUE else 2,
                        style = MaterialTheme.typography.labelSmall)
                    if (expanded == e.id) Text("src=${e.source} thread=${e.thread} op=${e.operationId}",
                        style = MaterialTheme.typography.labelSmall)
                }
            }
        }
    }
}
