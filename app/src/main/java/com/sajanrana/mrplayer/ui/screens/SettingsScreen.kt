package com.sajanrana.mrplayer.ui.screens
import com.sajanrana.mrplayer.theme.lavaCardSurface
import com.sajanrana.mrplayer.theme.LavaSwitch
import com.sajanrana.mrplayer.theme.lavaFilterChipColors
import com.sajanrana.mrplayer.theme.lavaPillSurface
import com.sajanrana.mrplayer.theme.isLavaHot
import com.sajanrana.mrplayer.theme.isNeonGlow
import com.sajanrana.mrplayer.theme.isLiquidGloss

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sajanrana.mrplayer.theme.elementStyle
import com.sajanrana.mrplayer.theme.frostyCardSurface
import com.sajanrana.mrplayer.theme.liquidCardSurface
import com.sajanrana.mrplayer.theme.neonCardSurface
import com.sajanrana.mrplayer.theme.isFrostyGlass
import com.sajanrana.mrplayer.theme.THEMES
import com.sajanrana.mrplayer.ui.MainViewModel
import com.sajanrana.mrplayer.ui.components.GlassSurface
import com.sajanrana.mrplayer.ui.components.ShimmerProgress
import com.sajanrana.mrplayer.ui.components.SpringButton

@Composable
fun SettingsScreen(
    viewModel: MainViewModel = hiltViewModel(),
    onAdminHold: () -> Unit = {},
    onOpenStudy: () -> Unit = {},
    onOpenPlaylists: () -> Unit = {},
    onOpenDiagnostics: () -> Unit = {},
    onOpenFullDiagnosis: () -> Unit = {}
) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val placements by viewModel.settingsRepository.placements.collectAsStateWithLifecycle()
    val hiddenFeatures = placements
        .filter { it.slot == "THREE_DOT_MENU" && !it.visible }.map { it.featureId }.toSet()
    var expanded by remember { mutableStateOf(false) }
    var showDecoderManager by remember { mutableStateOf(false) }

    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text(
                "Settings",
                style = MaterialTheme.typography.headlineLarge,
                modifier = Modifier.elementStyle("headings").pointerInput(Unit) {
                    detectTapGestures(onPress = {
                        val start = System.currentTimeMillis()
                        tryAwaitRelease()
                        if (System.currentTimeMillis() - start >= 3000) onAdminHold()
                    })
                }
            )
            Text(
                "Hold the Settings tab (or this title) for 3 seconds to open the Admin panel",
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.elementStyle("body_text")
            )
        }

        // ---- Privacy & security ----
        item {
            Column(Modifier.fillMaxWidth()
                .then(
                    when {
                        com.sajanrana.mrplayer.ui.theme.LocalResolvedTheme.current.isLavaHot() ->
                            Modifier.lavaCardSurface(RoundedCornerShape(20.dp))
                        com.sajanrana.mrplayer.ui.theme.LocalResolvedTheme.current.isNeonGlow() ->
                            Modifier.neonCardSurface(RoundedCornerShape(20.dp))
                        com.sajanrana.mrplayer.ui.theme.LocalResolvedTheme.current.isLiquidGloss() ->
                            Modifier.liquidCardSurface(RoundedCornerShape(20.dp))
                        com.sajanrana.mrplayer.ui.theme.LocalResolvedTheme.current.isFrostyGlass() ->
                            Modifier.frostyCardSurface(RoundedCornerShape(20.dp))
                        else -> Modifier
                    }
                )
                .padding(16.dp)) {
                Text("Privacy & security", style = MaterialTheme.typography.titleLarge)
                SwitchRow("Show hidden items", settings.showHiddenGlobally, viewModel::setShowHiddenGlobally)
                SwitchRow("Require biometric to unhide", settings.requireUnhideBiometric, viewModel::setRequireUnhideBiometric)
                SwitchRow("Study biometric unlock", settings.studyBiometric, viewModel::setStudyBiometric)
                SwitchRow("Truly hidden (overrides Show hidden)", settings.trulyHidden, viewModel::setTrulyHidden)
            }
        }

        // ---- 6 realtime visual engines ----
        item {
            Column(Modifier.fillMaxWidth()
                .then(
                    when {
                        com.sajanrana.mrplayer.ui.theme.LocalResolvedTheme.current.isLavaHot() ->
                            Modifier.lavaCardSurface(RoundedCornerShape(20.dp))
                        com.sajanrana.mrplayer.ui.theme.LocalResolvedTheme.current.isNeonGlow() ->
                            Modifier.neonCardSurface(RoundedCornerShape(20.dp))
                        com.sajanrana.mrplayer.ui.theme.LocalResolvedTheme.current.isLiquidGloss() ->
                            Modifier.liquidCardSurface(RoundedCornerShape(20.dp))
                        com.sajanrana.mrplayer.ui.theme.LocalResolvedTheme.current.isFrostyGlass() ->
                            Modifier.frostyCardSurface(RoundedCornerShape(20.dp))
                        else -> Modifier
                    }
                )
                .padding(horizontal = 16.dp)) {
                Text("Visual engine", style = MaterialTheme.typography.titleLarge)
                val currentEngine = settings.visualEngine?.let(com.sajanrana.mrplayer.theme.VisualEngine::byId)
                    ?: com.sajanrana.mrplayer.theme.VisualEngine.fromTheme(settings.themeId)
                androidx.compose.foundation.lazy.LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(com.sajanrana.mrplayer.theme.VisualEngine.ALL, key = { it.id }) { engine ->
                        com.sajanrana.mrplayer.ui.components.ThemeChip(
                            label = engine.label,
                            selected = currentEngine == engine,
                            onClick = { viewModel.selectEngine(engine.id) }
                        )
                    }
                }
                Text(currentEngine.description, style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(top = 2.dp))
                Text("Accent color", style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(top = 8.dp))
                androidx.compose.foundation.lazy.LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(com.sajanrana.mrplayer.theme.AccentPalette.ALL, key = { it.first }) { (label, argb) ->
                        com.sajanrana.mrplayer.ui.components.ThemeChip(
                            label = label,
                            selected = settings.customAccent == argb,
                            swatch = androidx.compose.ui.graphics.Color(argb),
                            onClick = { viewModel.setAccentColor(argb) }
                        )
                    }
                }
            }
        }

        item { SliderSetting("Glass density", settings.glassDensity, 0f, 1f, viewModel::setGlassDensity) }
        item { SliderSetting("Blur strength", settings.blurStrength, 0f, 1f, viewModel::setBlur) }
        item { SliderSetting("Neon intensity", settings.neonIntensity, 0f, 2f, viewModel::setNeon) }
        item { SliderSetting("Animation speed", settings.animationSpeed, 0.25f, 2.5f, viewModel::setAnimationSpeed) }
        item { SliderSetting("UI density", settings.density, 0.85f, 1.2f, viewModel::setDensity) }
        if ("gesture_sensitivity" !in hiddenFeatures) {
            item {
                val sensitivity by viewModel.featureState.gestureSensitivity.collectAsStateWithLifecycle()
                SliderSetting("Gesture sensitivity", sensitivity, 0.5f, 2f) {
                    viewModel.featureState.setGestureSensitivity(it)
                }
            }
        }
        item {
            SwitchRow("Glass effects", settings.glassEnabled, viewModel::setGlassEnabled)
            SpringButton(
                onClick = { viewModel.resetVisualDefaults() },
                modifier = Modifier.fillMaxWidth().padding(top = 4.dp).elementStyle("buttons")
            ) { Text("Reset defaults") }
        }

        // ---- Study shelf & playlists ----
        item {
            Column(Modifier.fillMaxWidth().padding(16.dp)) {
                Text("Study Shelf & Playlists", style = MaterialTheme.typography.titleLarge)
                if (settings.studyButtonVisible) {
                    Button(onClick = onOpenStudy,
                        modifier = Modifier.fillMaxWidth().padding(top = 6.dp).elementStyle("buttons")) {
                        Text("Study Shelf (hidden media)")
                    }
                }
                if (settings.listsTabVisible) {
                    Button(onClick = onOpenPlaylists,
                        modifier = Modifier.fillMaxWidth().padding(top = 6.dp).elementStyle("buttons")) {
                        Text("Playlists")
                    }
                }
                SwitchRow("Show Playlists entry", settings.listsTabVisible, viewModel::setListsTabVisible)
                SwitchRow("Show Study button here", settings.studyButtonVisible, viewModel::setStudyButtonVisible)
            }
        }

        item { AdvancedColorsRow(settings, viewModel) }

        item {
            SwitchRow("Neon accent", settings.neonAccent, viewModel::setNeonAccent)
            SwitchRow("Reduce motion", settings.reduceMotion, viewModel::setReduceMotion)
            SwitchRow("Dynamic ambiance", settings.dynamicAmbiance, viewModel::setDynamicAmbiance)
            SwitchRow("Background playback", settings.backgroundPlay, viewModel::setBackgroundPlay)
            SwitchRow("Resume playback", settings.resumePlayback, viewModel::setResumePlayback)
        }

        item {
            val context = androidx.compose.ui.platform.LocalContext.current
            val scope = androidx.compose.runtime.rememberCoroutineScope()
            val wallpaperLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
                androidx.activity.result.contract.ActivityResultContracts.OpenDocument()
            ) { uri ->
                if (uri != null) {
                    runCatching {
                        context.contentResolver.takePersistableUriPermission(
                            uri, android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION
                        )
                    }
                    viewModel.setWallpaper(uri.toString())
                    viewModel.setWallpaperMode("FILL")
                }
            }
            Column(Modifier.fillMaxWidth().padding(12.dp)) {
                Text("Wallpaper (in-app background)", style = MaterialTheme.typography.titleMedium)
                Text(
                    "Current: ${settings.wallpaperUri?.substringAfterLast('/') ?: "none"} (${settings.wallpaperMode})",
                    style = MaterialTheme.typography.bodySmall
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SpringButton(onClick = { wallpaperLauncher.launch(arrayOf("image/*")) }) { Text("Pick image") }
                    SpringButton(onClick = {
                        viewModel.setWallpaper(null)
                        viewModel.setWallpaperMode("NONE")
                    }) { Text("Clear") }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("FIT", "FILL").forEach { mode ->
                        SpringButton(
                            onClick = { viewModel.setWallpaperMode(mode) },
                            enabled = settings.wallpaperMode != mode
                        ) { Text(mode) }
                    }
                }
            }
        }

        if ("backup_restore" !in hiddenFeatures) item {
            val context = androidx.compose.ui.platform.LocalContext.current
            val scope = androidx.compose.runtime.rememberCoroutineScope()
            val exportLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
                androidx.activity.result.contract.ActivityResultContracts.CreateDocument("application/json")
            ) { uri ->
                if (uri != null) {
                    scope.launch(kotlinx.coroutines.Dispatchers.IO) {
                        runCatching {
                            val json = viewModel.buildBackupJson()
                            context.contentResolver.openOutputStream(uri)?.use { it.write(json.toByteArray()) }
                        }
                    }
                }
            }
            val importLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
                androidx.activity.result.contract.ActivityResultContracts.OpenDocument()
            ) { uri ->
                if (uri != null) {
                    scope.launch(kotlinx.coroutines.Dispatchers.IO) {
                        runCatching {
                            val text = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                            text?.let { viewModel.restoreBackupJson(it) }
                        }
                    }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SpringButton(onClick = { exportLauncher.launch("mrplayer-backup.json") }) { Text("Export backup") }
                SpringButton(onClick = { importLauncher.launch(arrayOf("application/json")) }) { Text("Restore backup") }
            }
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("Decoder mode: ${settings.decoderMode}", style = MaterialTheme.typography.bodyLarge)
                listOf("AUTO", "HW", "SW").forEach { mode ->
                    SpringButton(onClick = { viewModel.setDecoderMode(mode) }) { Text(mode) }
                }
                SpringButton(
                    onClick = { showDecoderManager = true },
                    modifier = Modifier.padding(top = 4.dp).elementStyle("buttons")
                ) { Text("Decoder manager (1000 profiles)") }
                Text(
                    "AUTO = FFmpeg audio + hardware fallback, HW = hardware only, SW = software (FFmpeg). Applies on next playback.",
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }

        item {
            val context = androidx.compose.ui.platform.LocalContext.current
            val version = remember {
                runCatching {
                    context.packageManager.getPackageInfo(context.packageName, 0).versionName
                }.getOrNull() ?: "?"
            }
            Column(Modifier.fillMaxWidth().padding(16.dp)) {
                Text("About", style = MaterialTheme.typography.titleLarge)
                Text("Mr Player $version", style = MaterialTheme.typography.bodyLarge)
                Text(
                    "MX-style player with visual-engine themes, admin A-Z customization, " +
                        "FFmpeg + MediaCodec decoding (E-AC-3/AC-3/DTS/TrueHD), Room v3 library.",
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        }

        // In-app updater — visible only when GitHub has a newer release.
        item { com.sajanrana.mrplayer.ui.components.UpdateCard() }
    }

    com.sajanrana.mrplayer.ui.components.DecoderManagerDialog(
        open = showDecoderManager,
        onClose = { showDecoderManager = false },
        settings = settings,
        onQuickMode = viewModel::setDecoderQuickMode,
        onToggleProfile = viewModel::setDecoderProfileEnabled,
        onEnableAll = { viewModel.setAllDecoderProfilesEnabled(true) },
        onDisableAll = { viewModel.setAllDecoderProfilesEnabled(false) },
        activeLabel = settings.decoderMode
    )
}

/** Visual theme preview: 4-color palette strip + name + active check. */
@Composable
private fun ThemePreviewRow(
    spec: com.sajanrana.mrplayer.theme.ThemeSpec,
    active: Boolean,
    onClick: () -> Unit
) {
    androidx.compose.foundation.layout.Row(
        Modifier.fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp)
            .elementStyle("settings_rows", RoundedCornerShape(12.dp), extraPadding = 3.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        androidx.compose.foundation.layout.Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
            listOf(spec.primary, spec.accent, spec.surface, spec.background).forEach { argb ->
                androidx.compose.foundation.layout.Box(
                    Modifier.size(14.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(androidx.compose.ui.graphics.Color(argb))
                )
            }
        }
        Text(
            spec.name,
            Modifier.weight(1f).padding(start = 10.dp),
            maxLines = 1,
            softWrap = false,
            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
        )
        if (active) {
            androidx.compose.material3.Icon(
                Icons.Default.Check,
                contentDescription = "Active",
                tint = MaterialTheme.colorScheme.secondary,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
private fun AdvancedColorsRow(
    settings: com.sajanrana.mrplayer.data.repository.AppSettings,
    viewModel: MainViewModel
) {
    var open by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
        androidx.compose.material3.TextButton(onClick = { open = !open }) {
            Text(if (open) "Hide advanced colors" else "Advanced colors (primary / background)")
        }
        if (open) {
            val swatches = listOf(
                0L to "Theme", 0xFF7C9CFFL to "Blue", 0xFF00E5FFL to "Cyan",
                0xFFFF2D78L to "Pink", 0xFF39FF14L to "Green", 0xFFFFC400L to "Amber",
                0xFFFFFFFFL to "White", 0xFF000000L to "Black"
            )
            listOf(
                "primary" to settings.customPrimary,
                "background" to settings.customBackground
            ).forEach { (kind, current) ->
                Text(kind.replaceFirstChar { it.uppercase() },
                    style = MaterialTheme.typography.bodyMedium)
                androidx.compose.foundation.lazy.LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(swatches, key = { "$kind-${it.first}" }) { (argb, label) ->
                        androidx.compose.material3.FilterChip(
                            selected = current == argb,
                            onClick = {
                                viewModel.setCustomColor(
                                    com.sajanrana.mrplayer.data.repository.CustomColor(kind, argb)
                                )
                            },
                            label = {
                                Text(label, maxLines = 1, softWrap = false,
                                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
                            },
                            modifier = Modifier.elementStyle("chips", RoundedCornerShape(50))
            .then(if (com.sajanrana.mrplayer.ui.theme.LocalResolvedTheme.current.isLavaHot())
                Modifier.lavaPillSurface(RoundedCornerShape(50), current == argb) else Modifier),
        colors = if (com.sajanrana.mrplayer.ui.theme.LocalResolvedTheme.current.isLavaHot())
            lavaFilterChipColors() else androidx.compose.material3.FilterChipDefaults.filterChipColors(),
                        border = if (com.sajanrana.mrplayer.ui.theme.LocalResolvedTheme.current.isLavaHot())
                            com.sajanrana.mrplayer.theme.lavaChipBorder(current == argb) else null,
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun SliderSetting(label: String, value: Float, from: Float, to: Float, onChange: (Float) -> Unit) {
    Column(
        Modifier.fillMaxWidth().padding(vertical = 4.dp)
            .elementStyle("settings_rows", RoundedCornerShape(10.dp), extraPadding = 3.dp)
    ) {
        com.sajanrana.mrplayer.ui.components.AccentSlider(
            label = label,
            value = value,
            range = from..to,
            onChange = onChange
        )
    }
}

@Composable
fun SwitchRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(vertical = 4.dp)
            .elementStyle("settings_rows", RoundedCornerShape(10.dp), extraPadding = 3.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, Modifier.weight(1f).elementStyle("body_text"))
        val frosty = com.sajanrana.mrplayer.ui.theme.LocalResolvedTheme.current.isFrostyGlass()
        val lava = com.sajanrana.mrplayer.ui.theme.LocalResolvedTheme.current.isLavaHot()
        if (lava) {
            LavaSwitch(checked, onChange, Modifier.elementStyle("switches"))
            return@Row
        }
        Switch(
            checked = checked,
            onCheckedChange = onChange,
            modifier = Modifier.elementStyle("switches"),
            colors = if (frosty) androidx.compose.material3.SwitchDefaults.colors(
                checkedTrackColor = androidx.compose.ui.graphics.Color(0xFF37B6D8).copy(alpha = 0.85f),
                checkedThumbColor = androidx.compose.ui.graphics.Color.White,
                uncheckedTrackColor = androidx.compose.ui.graphics.Color.White.copy(alpha = 0.22f),
                uncheckedThumbColor = androidx.compose.ui.graphics.Color.White.copy(alpha = 0.75f)
            ) else androidx.compose.material3.SwitchDefaults.colors()
        )
    }
}

@Composable
fun ChipChoiceRow(
    options: List<String>,
    current: String,
    labels: Map<String, String> = emptyMap(),
    onSelect: (String) -> Unit
) {
    androidx.compose.foundation.lazy.LazyRow(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier.padding(vertical = 4.dp)
    ) {
        items(options, key = { it }) { opt ->
            androidx.compose.material3.FilterChip(
                selected = current == opt,
                onClick = { onSelect(opt) },
                label = { Text(labels[opt] ?: opt.lowercase().replaceFirstChar { c -> c.uppercase() }, maxLines = 1, softWrap = false, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis) },
                modifier = Modifier.elementStyle("chips", RoundedCornerShape(44))
            .then(if (com.sajanrana.mrplayer.ui.theme.LocalResolvedTheme.current.isLavaHot())
                Modifier.lavaPillSurface(RoundedCornerShape(44), current == opt) else Modifier),
        colors = if (com.sajanrana.mrplayer.ui.theme.LocalResolvedTheme.current.isLavaHot())
            lavaFilterChipColors() else androidx.compose.material3.FilterChipDefaults.filterChipColors(),
                        border = if (com.sajanrana.mrplayer.ui.theme.LocalResolvedTheme.current.isLavaHot())
                            com.sajanrana.mrplayer.theme.lavaChipBorder(current == opt) else null,
            )
        }
    }
}

@Composable
fun FieldToggleRow(
    options: List<Pair<String, String>>,
    selected: Set<String>,
    onToggle: (String, Boolean) -> Unit
) {
    androidx.compose.foundation.lazy.LazyRow(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier.padding(vertical = 4.dp)
    ) {
        items(options, key = { it.first }) { (key, label) ->
            androidx.compose.material3.FilterChip(
                selected = key in selected,
                onClick = { onToggle(key, key !in selected) },
                label = { Text(label, maxLines = 1, softWrap = false, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis) },
                modifier = Modifier.elementStyle("chips", RoundedCornerShape(44))
            .then(if (com.sajanrana.mrplayer.ui.theme.LocalResolvedTheme.current.isLavaHot())
                Modifier.lavaPillSurface(RoundedCornerShape(44), key in selected) else Modifier),
        colors = if (com.sajanrana.mrplayer.ui.theme.LocalResolvedTheme.current.isLavaHot())
            lavaFilterChipColors() else androidx.compose.material3.FilterChipDefaults.filterChipColors(),
                        border = if (com.sajanrana.mrplayer.ui.theme.LocalResolvedTheme.current.isLavaHot())
                            com.sajanrana.mrplayer.theme.lavaChipBorder(key in selected) else null,
            )
        }
    }
}
