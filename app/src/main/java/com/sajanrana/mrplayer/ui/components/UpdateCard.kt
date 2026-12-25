package com.sajanrana.mrplayer.ui.components

import android.widget.Toast
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.sajanrana.mrplayer.theme.elementStyle
import com.sajanrana.mrplayer.updates.UpdateManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Shown at the very bottom of Settings only when a newer GitHub release exists.
 * Failing/offline checks simply render nothing — the app stays fully usable.
 */
@Composable
fun UpdateCard() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val progressFlow = remember { MutableStateFlow(0f) }
    val progress by progressFlow.collectAsState()
    var release by remember { mutableStateOf<UpdateManager.Release?>(null) }
    var downloading by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        val latest = UpdateManager.check()
        if (latest != null && UpdateManager.isNewer(latest) &&
            !UpdateManager.isPostponed(context, latest.tag)
        ) {
            release = latest
        }
    }

    val current = release ?: return

    Column(
        Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp)
            .elementStyle("cards", RoundedCornerShape(16.dp))
            .padding(16.dp)
    ) {
        Text(
            "Update available",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
        Spacer(Modifier.height(4.dp))
        Text(
            "${current.name.ifBlank { current.tag }}  •  installed ${UpdateManager.currentVersionLabel()}",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.75f),
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(Modifier.height(10.dp))
        if (downloading) {
            ShimmerProgress(
                progress = progress,
                modifier = Modifier.fillMaxWidth(),
                height = 4.dp
            )
            Spacer(Modifier.height(6.dp))
            Text(
                "Downloading ${(progress * 100).toInt()}%",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
            )
        } else {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Button(
                    onClick = {
                        if (!UpdateManager.canInstall(context)) {
                            runCatching {
                                context.startActivity(UpdateManager.permissionIntent(context))
                            }.onFailure {
                                Toast.makeText(
                                    context, "Allow install unknown apps in Settings", Toast.LENGTH_LONG
                                ).show()
                            }
                        } else {
                            downloading = true
                            progressFlow.value = 0f
                            scope.launch {
                                val file = withContext(Dispatchers.IO) {
                                    runCatching {
                                        UpdateManager.download(context, current) { p ->
                                            progressFlow.tryEmit(p)
                                        }
                                    }.getOrNull()
                                }
                                downloading = false
                                if (file != null) {
                                    runCatching { UpdateManager.install(context, file) }
                                } else {
                                    Toast.makeText(
                                        context, "Download failed — check your connection", Toast.LENGTH_LONG
                                    ).show()
                                }
                            }
                        }
                    },
                    modifier = Modifier.weight(1f)
                ) { Text("Update Now") }
                TextButton(
                    onClick = {
                        UpdateManager.postpone(context, current.tag)
                        release = null
                    },
                    modifier = Modifier.padding(start = 8.dp)
                ) { Text("Update Later") }
            }
        }
    }
}
