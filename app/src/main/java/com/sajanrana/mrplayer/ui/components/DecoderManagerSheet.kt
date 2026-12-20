package com.sajanrana.mrplayer.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.sajanrana.mrplayer.data.repository.AppSettings
import com.sajanrana.mrplayer.playback.DecoderQuickModes
import com.sajanrana.mrplayer.playback.DecoderRegistry1000
import com.sajanrana.mrplayer.theme.elementStyle

/**
 * Full-screen Decoder Manager for the 1000-profile registry.
 * Quick modes drive the real renderer strategy; individual toggles persist and
 * "Enable all 1000 / Reset" restores the default all-on state.
 */
@Composable
fun DecoderManagerDialog(
    open: Boolean,
    onClose: () -> Unit,
    settings: AppSettings,
    onQuickMode: (String) -> Unit,
    onToggleProfile: (String, Boolean) -> Unit,
    onEnableAll: () -> Unit,
    onDisableAll: () -> Unit,
    activeLabel: String = ""
) {
    if (!open) return
    var query by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("ALL") }
    val disabled = settings.decoderProfilesDisabled
    val filtered = remember(query, category, disabled) {
        DecoderRegistry1000.PROFILES.filter { profile ->
            val matchesCategory = when (category) {
                "ALL" -> true
                "ENABLED" -> profile.id !in disabled
                "DISABLED" -> profile.id in disabled
                else -> profile.category == category
            }
            val matchesQuery = query.isBlank() ||
                profile.id.contains(query, ignoreCase = true) ||
                profile.name.contains(query, ignoreCase = true) ||
                profile.detail.contains(query, ignoreCase = true)
            matchesCategory && matchesQuery
        }
    }

    Dialog(
        onDismissRequest = onClose,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.background
        ) {
            Column(Modifier.fillMaxSize().padding(horizontal = 12.dp, vertical = 8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        "Decoder Manager",
                        style = MaterialTheme.typography.titleLarge,
                        modifier = Modifier.weight(1f).elementStyle("headings")
                    )
                    IconButton(onClick = onClose) {
                        Icon(Icons.Default.Close, contentDescription = "Close")
                    }
                }
                Text(
                    "${DecoderRegistry1000.COUNT - disabled.size} / ${DecoderRegistry1000.COUNT} profiles enabled" +
                        (if (activeLabel.isNotBlank()) " • Active: $activeLabel" else ""),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
                )
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    label = { Text("Search DEC_0001, HEVC, DTS, MKV…") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().padding(top = 6.dp)
                )
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.padding(top = 6.dp)
                ) {
                    items(DecoderQuickModes.ALL, key = { it.id }) { mode ->
                        FilterChip(
                            selected = settings.decoderQuickMode == mode.id,
                            onClick = { onQuickMode(mode.id) },
                            label = {
                                Text(
                                    mode.label, maxLines = 1, softWrap = false,
                                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                                )
                            },
                            modifier = Modifier.elementStyle("chips", RoundedCornerShape(50))
                        )
                    }
                }
                Text(
                    DecoderQuickModes.ALL.firstOrNull { it.id == settings.decoderQuickMode }?.detail
                        ?: "",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                )
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.padding(top = 4.dp)
                ) {
                    items(DecoderRegistry1000.CATEGORIES, key = { it }) { cat ->
                        FilterChip(
                            selected = category == cat,
                            onClick = { category = cat },
                            label = {
                                Text(
                                    cat, maxLines = 1, softWrap = false,
                                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                                )
                            },
                            modifier = Modifier.elementStyle("chips", RoundedCornerShape(50))
                        )
                    }
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.padding(vertical = 4.dp)
                ) {
                    Button(onClick = onEnableAll) { Text("Enable all 1000") }
                    Button(onClick = onEnableAll) { Text("Reset (All On)") }
                    Button(onClick = onDisableAll) { Text("Disable all") }
                }
                LazyColumn(Modifier.fillMaxSize()) {
                    items(filtered, key = { it.id }) { profile ->
                        Row(
                            Modifier.fillMaxWidth().padding(vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text(
                                    "${profile.id}  ${profile.name}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    maxLines = 1,
                                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                                )
                                Text(
                                    profile.detail,
                                    style = MaterialTheme.typography.bodySmall,
                                    maxLines = 1,
                                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                                )
                            }
                            Switch(
                                checked = profile.id !in disabled,
                                onCheckedChange = { onToggleProfile(profile.id, it) }
                            )
                        }
                    }
                }
            }
        }
    }
}
