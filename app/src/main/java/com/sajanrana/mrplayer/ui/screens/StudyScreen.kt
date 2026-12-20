package com.sajanrana.mrplayer.ui.screens

import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.fragment.app.FragmentActivity
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sajanrana.mrplayer.core.util.canUseBiometrics
import com.sajanrana.mrplayer.core.util.showBiometricPrompt
import com.sajanrana.mrplayer.theme.elementStyle
import com.sajanrana.mrplayer.ui.MainViewModel

/**
 * Study Shelf: hidden (dot / .nomedia / user-hidden) media behind a lock.
 * Biometric unlock honors Settings (studyBiometric / requireUnhideBiometric);
 * folder rows open the folder, media rows play directly.
 */
@Composable
fun StudyScreen(
    viewModel: MainViewModel = hiltViewModel(),
    onOpenFolder: (String) -> Unit = {}
) {
    val context = LocalContext.current
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val hidden by viewModel.hidden.collectAsStateWithLifecycle()
    val hiddenFolders by viewModel.hiddenFolders.collectAsStateWithLifecycle()
    var unlocked by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    val hasBiometric = canUseBiometrics(context)
    val useBiometric = hasBiometric && settings.studyBiometric
    val plainUnlockAllowed = !settings.requireUnhideBiometric || !useBiometric

    if (!unlocked) {
        Column(Modifier.fillMaxSize().padding(24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("Study Shelf", style = MaterialTheme.typography.headlineMedium,
                modifier = Modifier.elementStyle("headings"))
            Text("Hidden media is locked. Verify to view it.",
                modifier = Modifier.elementStyle("body_text"))
            error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            if (useBiometric) {
                Button(onClick = {
                    val activity = context as? FragmentActivity
                    if (activity != null) {
                        showBiometricPrompt(
                            activity, "Unlock Study Shelf",
                            onSuccess = { unlocked = true },
                            onError = { error = it }
                        )
                    } else {
                        error = "Biometric unavailable on this screen"
                    }
                }, modifier = Modifier.elementStyle("buttons")) { Text("Unlock with biometric") }
            }
            if (plainUnlockAllowed) {
                Button(onClick = { unlocked = true },
                    modifier = Modifier.elementStyle("buttons")) { Text("Unlock") }
            }
            if (!useBiometric && !plainUnlockAllowed) {
                Text(
                    "Biometric unlock is required but no biometric is enrolled on this device.",
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }
        return
    }

    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        item { Text("Hidden folders", style = MaterialTheme.typography.titleLarge,
            modifier = Modifier.elementStyle("section_titles")) }
        if (hiddenFolders.isEmpty()) {
            item {
                Text(
                    "No hidden folders found. Hide a folder from Folders → ⋮ → Hide in Study, or keep media in a dot folder.",
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(8.dp)
                )
            }
        }
        items(hiddenFolders, key = { it.path }) { folder ->
            Row(
                Modifier.fillMaxWidth()
                    .clickable { onOpenFolder(folder.path) }
                    .padding(horizontal = 12.dp, vertical = 8.dp)
                    .elementStyle("folder_rows", androidx.compose.foundation.shape.RoundedCornerShape(12.dp), extraPadding = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                com.sajanrana.mrplayer.ui.FolderBadge(
                    size = 48.dp,
                    modifier = Modifier.elementStyle("folder_icons")
                )
                Column(Modifier.padding(start = 12.dp)) {
                    Text(folder.name, style = MaterialTheme.typography.bodyLarge, maxLines = 1,
                        modifier = Modifier.elementStyle("folder_names"))
                    Text("${folder.itemCount} items", style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.elementStyle("body_text"))
                }
            }
        }
        item { Text("Hidden media", style = MaterialTheme.typography.titleLarge,
            modifier = Modifier.padding(top = 10.dp).elementStyle("section_titles")) }
        if (hidden.isEmpty()) {
            item {
                Text(
                    "No hidden media. Tap Scan in Folders after hiding a folder.",
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(8.dp)
                )
            }
        }
        items(hidden, key = { it.id }) { item ->
            com.sajanrana.mrplayer.ui.MediaRow(
                item = item,
                fileFields = settings.fileFields,
                layoutMode = settings.layoutMode,
                showLengthOnThumb = settings.displayLengthOverThumbnail,
                onClick = {
                    com.sajanrana.mrplayer.ui.player.PlayerLauncher.play(
                        context, hidden, hidden.indexOf(item)
                    )
                }
            )
        }
    }
}
