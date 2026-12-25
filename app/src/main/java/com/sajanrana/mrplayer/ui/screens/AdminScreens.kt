package com.sajanrana.mrplayer.ui.screens
import com.sajanrana.mrplayer.theme.isLavaHot
import com.sajanrana.mrplayer.theme.isNeonGlow
import com.sajanrana.mrplayer.theme.isLiquidGloss
import com.sajanrana.mrplayer.theme.isRealLiquidGlass
import com.sajanrana.mrplayer.theme.RealLiquidMenuContainer

import com.sajanrana.mrplayer.theme.themeMenuSurface

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sajanrana.mrplayer.core.model.FolderItem
import com.sajanrana.mrplayer.core.util.canUseBiometrics
import com.sajanrana.mrplayer.core.util.showBiometricPrompt
import com.sajanrana.mrplayer.data.repository.AdminAuthRepository
import com.sajanrana.mrplayer.data.repository.FeatureCatalog
import com.sajanrana.mrplayer.data.repository.FeaturePlacement
import com.sajanrana.mrplayer.data.repository.FeatureSlots
import com.sajanrana.mrplayer.data.repository.SettingsRepository
import com.sajanrana.mrplayer.theme.isFrostyGlass
import com.sajanrana.mrplayer.theme.frostyMenuSurface
import com.sajanrana.mrplayer.theme.ElementCatalog
import com.sajanrana.mrplayer.theme.ElementStyle
import com.sajanrana.mrplayer.theme.NaughtyArt
import com.sajanrana.mrplayer.theme.elementStyle
import com.sajanrana.mrplayer.theme.parseElementConfig
import com.sajanrana.mrplayer.theme.stylesForTheme
import com.sajanrana.mrplayer.ui.AdminAuthViewModel
import kotlinx.coroutines.launch

private val CUSTOM_THEMES = setOf(
    "neon_glow_custom", "glass_frosty_custom", "naughty_custom",
    "animation_showcase", "touch_responsive", "watery_glass", "ambiance_match"
)
private val BEHAVIOR_THEMES =
    setOf("animation_showcase", "touch_responsive", "watery_glass", "ambiance_match")

/** Swatch colors offered for per-element color adjustment (0 = theme default). */
private val COLOR_SWATCHES = listOf(
    0L,
    0xFF00FFF0L,
    0xFFFF00E5L,
    0xFFFFFFFFL,
    0xFFFF2D78L,
    0xFF39FF14L,
    0xFFFFD166L,
    0xFF7C4DFFL
)

@Composable
fun AdminLoginScreen(onSuccess: () -> Unit, onBack: () -> Unit) {
    val auth: AdminAuthRepository = hiltViewModel<AdminAuthViewModel>().auth
    val context = LocalContext.current
    val activity = context as? androidx.fragment.app.FragmentActivity
    var username by remember { mutableStateOf(auth.getUsername()) }
    var password by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    var info by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }
    var showReset by remember { mutableStateOf(false) }
    var answer by remember { mutableStateOf("") }
    var newUser by remember { mutableStateOf("") }
    var newPass by remember { mutableStateOf("") }
    val scope = androidx.compose.runtime.rememberCoroutineScope()

    LazyColumn(
        Modifier.fillMaxSize().padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text(
                "Admin login",
                style = MaterialTheme.typography.headlineMedium,
                modifier = Modifier.elementStyle("headings")
            )
        }
        item {
            OutlinedTextField(
                value = username, onValueChange = { username = it },
                label = { Text("Username / Email") }, singleLine = true,
                modifier = Modifier.fillMaxWidth().elementStyle("search_bar", RoundedCornerShape(12.dp))
            )
        }
        item {
            OutlinedTextField(
                value = password, onValueChange = { password = it },
                label = { Text("Password") }, singleLine = true,
                modifier = Modifier.fillMaxWidth().elementStyle("search_bar", RoundedCornerShape(12.dp))
            )
        }
        item { error?.let { Text(it, color = MaterialTheme.colorScheme.error) } }
        item { info?.let { Text(it, color = MaterialTheme.colorScheme.primary) } }
        item {
            Button(
                onClick = {
                    busy = true
                    scope.launch {
                        val ok = auth.verify(username, password)
                        busy = false
                        if (ok) onSuccess() else error = "Incorrect username or password"
                    }
                },
                enabled = !busy && password.isNotEmpty(),
                modifier = Modifier.elementStyle("buttons")
            ) { Text("Sign in") }
        }
        item {
            if (activity != null && canUseBiometrics(context)) {
                Button(
                    onClick = {
                        showBiometricPrompt(
                            activity, "Admin biometric login",
                            onSuccess = { onSuccess() },
                            onError = { error = it }
                        )
                    },
                    modifier = Modifier.elementStyle("buttons")
                ) { Text("Login with biometric") }
            }
        }
        item {
            TextButton(onClick = { showReset = !showReset }) {
                Text("Forgot password? Reset with security question")
            }
        }
        if (showReset) {
            item {
                Text(
                    "Security question: ${AdminAuthRepository.SECURITY_QUESTION}",
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.elementStyle("body_text")
                )
            }
            item {
                OutlinedTextField(
                    value = answer, onValueChange = { answer = it },
                    label = { Text("Answer") }, singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
            item {
                OutlinedTextField(
                    value = newUser, onValueChange = { newUser = it },
                    label = { Text("New username (leave blank to keep current)") },
                    singleLine = true, modifier = Modifier.fillMaxWidth()
                )
            }
            item {
                OutlinedTextField(
                    value = newPass, onValueChange = { newPass = it },
                    label = { Text("New password (leave blank to reset to default)") },
                    singleLine = true, modifier = Modifier.fillMaxWidth()
                )
            }
            item {
                Button(
                    onClick = {
                        busy = true
                        scope.launch {
                            val targetUser = newUser.ifBlank { auth.getUsername() }
                            val targetPass = newPass.ifBlank { AdminAuthRepository.DEFAULT_PASSWORD }
                            val ok = auth.resetPasswordWithSecurityAnswer(answer, targetUser, targetPass)
                            busy = false
                            if (ok) {
                                info = "Password reset successful. Please sign in."
                                error = null
                                showReset = false
                                username = targetUser
                                password = ""
                                answer = ""; newUser = ""; newPass = ""
                            } else error = "Wrong answer or invalid new credentials"
                        }
                    },
                    enabled = !busy,
                    modifier = Modifier.elementStyle("buttons")
                ) { Text("Reset password") }
            }
        }
        item { Button(onClick = onBack, modifier = Modifier.elementStyle("buttons")) { Text("Back") } }
    }
}

@Composable
fun AdminScreen(
    settingsRepository: SettingsRepository = hiltViewModel<AdminAuthViewModel>().settings,
    folders: List<FolderItem> = emptyList(),
    onBack: () -> Unit
) {
    val settings by settingsRepository.settings.collectAsStateWithLifecycle()
    val placements by settingsRepository.placements.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var selected by remember { mutableStateOf(FeatureCatalog.ALL.first()) }
    var expanded by remember { mutableStateOf(false) }
    var expandedFolder by remember { mutableStateOf<String?>(null) }
    var appTitle by remember(settings.customAppTitle) { mutableStateOf(settings.customAppTitle ?: "") }
    var credCurrent by remember { mutableStateOf("") }
    var credNewUser by remember { mutableStateOf("") }
    var credNewPass by remember { mutableStateOf("") }
    var credMessage by remember { mutableStateOf<String?>(null) }
    val adminAuth = hiltViewModel<AdminAuthViewModel>().auth
    val adminScope = androidx.compose.runtime.rememberCoroutineScope()
    val activeTheme = settings.themeId ?: "midnight"
    val galleryCount = remember(activeTheme) {
        runCatching { NaughtyArt.galleryCount(context) }.getOrDefault(0)
    }
    val currentStyles = remember(settings.elementConfigJson, activeTheme) {
        stylesForTheme(parseElementConfig(settings.elementConfigJson), activeTheme)
    }
    val themeExtrasRaw = remember(settings.themeExtrasJson) {
        com.sajanrana.mrplayer.theme.ThemeExtras.parse(settings.themeExtrasJson)
    }
    fun exDouble(key: String, d: Double): Double =
        com.sajanrana.mrplayer.theme.ThemeExtras.double(
            com.sajanrana.mrplayer.theme.ThemeExtras.forTheme(themeExtrasRaw, activeTheme), key, d
        )
    fun exBool(key: String, d: Boolean): Boolean =
        com.sajanrana.mrplayer.theme.ThemeExtras.bool(
            com.sajanrana.mrplayer.theme.ThemeExtras.forTheme(themeExtrasRaw, activeTheme), key, d
        )
    fun exString(key: String, d: String): String =
        com.sajanrana.mrplayer.theme.ThemeExtras.string(
            com.sajanrana.mrplayer.theme.ThemeExtras.forTheme(themeExtrasRaw, activeTheme), key, d
        )
    fun setExtra(key: String, value: Any) =
        settingsRepository.setThemeExtras(activeTheme, mapOf(key to value))

    LazyColumn(
        Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp)
    ) {
        item {
            Text(
                "Admin Panel",
                style = MaterialTheme.typography.headlineMedium,
                modifier = Modifier.elementStyle("admin_panel")
            )
        }
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Hidden folders globally", Modifier.weight(1f).elementStyle("body_text"))
                Switch(settings.showHiddenGlobally, { settingsRepository.setShowHiddenGlobally(it) })
            }
        }
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Dynamic ambiance", Modifier.weight(1f).elementStyle("body_text"))
                Switch(settings.dynamicAmbiance, { settingsRepository.setDynamicAmbiance(it) })
            }
        }
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Reduce motion", Modifier.weight(1f).elementStyle("body_text"))
                Switch(settings.reduceMotion, { settingsRepository.setReduceMotion(it) })
            }
        }

        item { Text("Themes", style = MaterialTheme.typography.titleLarge) }
        item {
            ThemeCard(
                "Liquid Gloss", "watery_glass",
                "Glossy fluid glass rows, cards, pills and menus from the bundled liquid assets.",
                settings.themeId, settingsRepository
            )
        }
        item {
            ThemeCard(
                "Lava Hot", "lava_hot",
                "Volcanic cracked-lava backdrop with glowing magma cards, pills, switches and molten sliders from the bundled lava assets.",
                settings.themeId, settingsRepository
            )
        }
        item {
            Text(
                "9-10. Reserved slots (coming next): AMOLED Black, Ocean",
                style = MaterialTheme.typography.bodySmall
            )
        }

        // ---------- Per-element A-Z customization ----------
        if (activeTheme in CUSTOM_THEMES) {
            item {
                Text(
                    "Element customization (A-Z) — ${themeDisplayName(activeTheme)}",
                    style = MaterialTheme.typography.titleLarge
                )
            }
            item {
                Text(
                    "Enable/disable any element and adjust its intensity (0–2) and color. Changes apply instantly.",
                    style = MaterialTheme.typography.bodySmall
                )
            }
            items(ElementCatalog.ALL, key = { it.first }) { (id, label) ->
                val style = currentStyles[id] ?: ElementStyle(id)
                ElementEditorRow(
                    label = label,
                    style = style,
                    onChange = { settingsRepository.setElementStyle(activeTheme, it) }
                )
            }
            item {
                Button(onClick = { settingsRepository.resetElementStyles(activeTheme) }) {
                    Text("Reset all elements to theme default")
                }
            }
        } else {
            item {
                Text(
                    "Enable one of the 7 custom themes above to unlock full A-Z element customization.",
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }

        // ---------- Per-theme behavior controls (A-Z knobs for the new themes) ----------
        if (activeTheme in BEHAVIOR_THEMES) {
            item {
                Text(
                    "Theme behavior — ${themeDisplayName(activeTheme)}",
                    style = MaterialTheme.typography.titleLarge
                )
            }
            when (activeTheme) {
                "animation_showcase" -> {
                    item {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("Animated page background", Modifier.weight(1f).elementStyle("body_text"))
                            Switch(exBool("background", true), { setExtra("background", it) })
                        }
                    }
                    item {
                        ChoiceRow(
                            "Background animation",
                            listOf("FIREFLY", "STARS", "LIGHT_SHOW", "BOKEH", "RAIN", "SNOW", "SPARKS"),
                            exString("particles", "FIREFLY")
                        ) { setExtra("particles", it) }
                    }
                    item {
                        ChoiceRow(
                            "Folder / icon animation",
                            listOf("OFF", "PULSE", "SPIN", "BOUNCE", "GLOW", "BREATH"),
                            exString("folderAnim", "PULSE")
                        ) { setExtra("folderAnim", it) }
                    }
                    item {
                        SliderRow("Animation speed", exDouble("speed", 1.0).toFloat(), 0.2f..4f) {
                            setExtra("speed", it.toDouble())
                        }
                    }
                    item {
                        SliderRow("Particle density", exDouble("density", 1.0).toFloat(), 0.2f..3f) {
                            setExtra("density", it.toDouble())
                        }
                    }
                }
                "touch_responsive" -> {
                    item {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("Animated page background", Modifier.weight(1f).elementStyle("body_text"))
                            Switch(exBool("background", true), { setExtra("background", it) })
                        }
                    }
                    item {
                        ChoiceRow(
                            "Touch effect",
                            listOf("RIPPLE", "WATER", "FLAME", "METEOR", "GLASS", "FIREFLY"),
                            exString("effect", "RIPPLE")
                        ) { setExtra("effect", it) }
                    }
                    item {
                        ChoiceRow(
                            "Particles move",
                            listOf("ATTRACT", "FLEE"),
                            exString("force", "ATTRACT")
                        ) { setExtra("force", it) }
                    }
                    item {
                        SliderRow("Effect speed", exDouble("speed", 1.0).toFloat(), 0.2f..4f) {
                            setExtra("speed", it.toDouble())
                        }
                    }
                    item {
                        SliderRow("Particle density", exDouble("density", 1.0).toFloat(), 0.2f..3f) {
                            setExtra("density", it.toDouble())
                        }
                    }
                    item {
                        SliderRow("Glow strength", exDouble("glow", 1.0).toFloat(), 0f..3f) {
                            setExtra("glow", it.toDouble())
                        }
                    }
                }
                "watery_glass" -> {
                    item {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("Animated page background", Modifier.weight(1f).elementStyle("body_text"))
                            Switch(exBool("backgroundOn", true), { setExtra("backgroundOn", it) })
                        }
                    }
                    item {
                        ChoiceRow(
                            "Background",
                            listOf("WATER", "SKY", "NEON"),
                            exString("background", "WATER")
                        ) { setExtra("background", it) }
                    }
                    item {
                        SliderRow("Wave speed", exDouble("waveSpeed", 1.0).toFloat(), 0.2f..4f) {
                            setExtra("waveSpeed", it.toDouble())
                        }
                    }
                    item {
                        SliderRow("Gloss / glossiness", exDouble("gloss", 1.0).toFloat(), 0f..2f) {
                            setExtra("gloss", it.toDouble())
                        }
                    }
                }
                "ambiance_match" -> {
                    item {
                        Text(
                            "Start playing any video or song — the whole app (colors, glow, lights, animation) " +
                                "re-matches itself to that media automatically.",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                    item {
                        SliderRow("Match strength", exDouble("strength", 1.5).toFloat(), 0f..2f) {
                            setExtra("strength", it.toDouble())
                        }
                    }
                    item {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("Pulse glow with the music", Modifier.weight(1f).elementStyle("body_text"))
                            Switch(exBool("pulse", true), { setExtra("pulse", it) })
                        }
                    }
                    item {
                        SliderRow("Ambiance speed", exDouble("speed", 1.0).toFloat(), 0.2f..4f) {
                            setExtra("speed", it.toDouble())
                        }
                    }
                }
            }
        }

        // ---------- Naughty theme controls ----------
        if (activeTheme == "naughty_custom") {
            item { Text("Naughty theme controls", style = MaterialTheme.typography.titleLarge) }
            item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Page backgrounds (different image per page)", Modifier.weight(1f).elementStyle("body_text"))
                    Switch(settings.naughtyPageBg, { settingsRepository.setNaughtyPageBg(it) })
                }
            }
            item {
                Text("Folder icon imagery", style = MaterialTheme.typography.titleMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("OFF", "VARIED", "FIXED").forEach { mode ->
                        Button(
                            onClick = { settingsRepository.setNaughtyFolderMode(mode) },
                            enabled = settings.naughtyFolderMode != mode
                        ) { Text(mode) }
                    }
                }
            }
            if (settings.naughtyFolderMode == "FIXED" && galleryCount > 0) {
                item {
                    Text("Gallery image: ${settings.naughtyFolderFixed} / $galleryCount")
                    Slider(
                        value = settings.naughtyFolderFixed.toFloat(),
                        onValueChange = { settingsRepository.setNaughtyFolderFixed(it.toInt().coerceIn(1, galleryCount)) },
                        valueRange = 1f..galleryCount.toFloat()
                    )
                }
            }
            if (galleryCount > 0) {
                item {
                    Text("Gallery preview (tap an image to use it as FIXED)", style = MaterialTheme.typography.titleMedium)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items((1..galleryCount).toList()) { index ->
                            val bmp = remember(index) {
                                runCatching { NaughtyArt.loadGallery(context, index) }.getOrNull()
                            }
                            if (bmp != null) {
                                Image(
                                    bitmap = bmp.asImageBitmap(),
                                    contentDescription = "Gallery $index",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(72.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .elementStyle("thumbnails", RoundedCornerShape(10.dp))
                                        .clickable {
                                            settingsRepository.setNaughtyFolderMode("FIXED")
                                            settingsRepository.setNaughtyFolderFixed(index)
                                        }
                                )
                            }
                        }
                    }
                }
                item {
                    TextButton(onClick = {
                        settingsRepository.setNaughtyFolderMode("FIXED")
                        settingsRepository.setNaughtyFolderFixed(1)
                    }) { Text("Use image 1 for all folders") }
                }
            }
            item {
                Text(
                    "Per-folder imagery: pick a different gallery image for each folder below (A-Z control).",
                    style = MaterialTheme.typography.bodySmall
                )
            }
            items(folders.take(300), key = { it.path }) { folder ->
                Row(
                    Modifier.fillMaxWidth().padding(vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(folder.name, Modifier.weight(1f), maxLines = 1, style = MaterialTheme.typography.bodyMedium)
                    val current = settings.naughtyFolderIcons[folder.path]
                    Button(onClick = { expandedFolder = if (expandedFolder == folder.path) null else folder.path }) {
                        Text(if (current != null) "Image $current" else "Auto")
                    }
                    DropdownMenu(
                        expanded = expandedFolder == folder.path,
                        onDismissRequest = { expandedFolder = null }
                    ) {
                        DropdownMenuItem(text = { Text("Auto (${settings.naughtyFolderMode})") }, onClick = {
                            settingsRepository.clearNaughtyFolderIcon(folder.path)
                            expandedFolder = null
                        })
                        (1..galleryCount).forEach { index ->
                            DropdownMenuItem(text = { Text("Image $index") }, onClick = {
                                settingsRepository.setNaughtyFolderIcon(folder.path, index)
                                expandedFolder = null
                            })
                        }
                    }
                }
            }
            item {
                Text(
                    "Artwork ships inside the APK. To use your own pictures, drop images named " +
                        "page_home.jpg / page_folders.jpg / page_music.jpg / page_files.jpg / " +
                        "page_settings.jpg / page_playlists.jpg (backgrounds) and gallery_1.jpg, " +
                        "gallery_2.jpg ... (folder icons) into ${NaughtyArt.USER_DIR} — no rebuild needed.",
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }

        // ---------- Global theme sliders ----------
        item { Text("Theme customization", style = MaterialTheme.typography.titleLarge) }
        item { Text("Neon intensity: ${"%.2f".format(settings.neonIntensity)}") }
        item { Slider(value = settings.neonIntensity, onValueChange = { settingsRepository.setNeonIntensity(it) }, valueRange = 0f..2f, modifier = Modifier.elementStyle("sliders")) }
        item { Text("Glow (glass density): ${"%.2f".format(settings.glassDensity)}") }
        item { Slider(value = settings.glassDensity, onValueChange = { settingsRepository.setGlassDensity(it) }, valueRange = 0f..2f, modifier = Modifier.elementStyle("sliders")) }
        item { Text("Blur strength: ${"%.2f".format(settings.blurStrength)}") }
        item { Slider(value = settings.blurStrength, onValueChange = { settingsRepository.setBlurStrength(it) }, valueRange = 0f..2f, modifier = Modifier.elementStyle("sliders")) }
        item { Text("Animation speed: ${"%.2f".format(settings.animationSpeed)}") }
        item { Slider(value = settings.animationSpeed, onValueChange = { settingsRepository.setAnimationSpeed(it) }, valueRange = 0f..2f, modifier = Modifier.elementStyle("sliders")) }
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Neon accent enabled", Modifier.weight(1f))
                Switch(settings.neonAccent, { settingsRepository.setNeonAccent(it) })
            }
        }
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Glass effect enabled", Modifier.weight(1f))
                Switch(settings.glassEnabled, { settingsRepository.setGlassEnabled(it) })
            }
        }
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Folder flicker / animated icons", Modifier.weight(1f))
                Switch(settings.folderFlicker, { settingsRepository.setFolderFlicker(it) })
            }
        }

        // ---------- Feature Placement / Color Studio ----------
        item { Text("Feature Placement / Color Studio", style = MaterialTheme.typography.titleLarge) }
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Feature: $selected", Modifier.weight(1f))
                Button(onClick = { expanded = true }) { Text("Choose") }
                DropdownMenu(expanded, { expanded = false }, containerColor = if (com.sajanrana.mrplayer.ui.theme.LocalResolvedTheme.current.isFrostyGlass()) androidx.compose.ui.graphics.Color(0xFFD6EEFA).copy(alpha = 0.86f)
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
                    FeatureCatalog.ALL.forEach { feature ->
                        DropdownMenuItem(text = { Text(feature) }, onClick = { selected = feature; expanded = false })
                    }
                }
            }
        }
        items(FeatureSlots.ALL) { slot ->
            val current = placements.firstOrNull { it.featureId == selected && it.slot == slot }
            Row(Modifier.fillMaxWidth().padding(4.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(slot, Modifier.weight(1f))
                Switch(
                    checked = current?.visible ?: (slot == "THREE_DOT_MENU"),
                    onCheckedChange = { enabled ->
                        settingsRepository.savePlacement(
                            FeaturePlacement(selected, slot, current?.position ?: 0, enabled, current?.colorArgb)
                        )
                    }
                )
            }
        }
        item {
            Button(onClick = { settingsRepository.resetPlacement(selected) }) {
                Text("Reset $selected to default")
            }
        }
        item { Button(onClick = onBack) { Text("Back") } }

        // ---------- App icon / title ----------
        item { Text("App icon & title", style = MaterialTheme.typography.titleLarge) }
        item {
            Text("Launcher icon", style = MaterialTheme.typography.bodyMedium)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                com.sajanrana.mrplayer.theme.AppIconManager.ICONS.forEach { (id, label) ->
                    Button(
                        onClick = {
                            settingsRepository.setAppIcon(id)
                            com.sajanrana.mrplayer.theme.AppIconManager.applyIcon(context, id)
                        },
                        enabled = (settings.appIcon ?: "default") != id,
                        modifier = Modifier.elementStyle("buttons")
                    ) { Text(label) }
                }
            }
        }
        item {
            OutlinedTextField(
                value = appTitle, onValueChange = { appTitle = it },
                label = { Text("Custom app title (blank = default)") }, singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = {
                    settingsRepository.setCustomAppTitle(appTitle.trim().ifEmpty { null })
                }) { Text("Save title") }
                Button(onClick = {
                    appTitle = ""
                    settingsRepository.setCustomAppTitle(null)
                }) { Text("Reset title") }
            }
        }

        // ---------- Admin credentials ----------
        item { Text("Admin credentials", style = MaterialTheme.typography.titleLarge) }
        item {
            Text(
                "Current username: ${adminAuth.getUsername()}",
                style = MaterialTheme.typography.bodySmall
            )
            OutlinedTextField(
                value = credCurrent, onValueChange = { credCurrent = it },
                label = { Text("Current password") }, singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = credNewUser, onValueChange = { credNewUser = it },
                label = { Text("New username") }, singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = credNewPass, onValueChange = { credNewPass = it },
                label = { Text("New password (min 6 chars)") }, singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            credMessage?.let {
                Text(it, style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.secondary)
            }
            Button(onClick = {
                adminScope.launch {
                    val ok = adminAuth.changeCredentials(
                        credCurrent, credNewUser.trim(), credNewPass
                    )
                    credMessage = if (ok) {
                        credCurrent = ""; credNewPass = ""
                        "Credentials updated"
                    } else {
                        "Wrong current password, or new credentials invalid (password needs 6+ chars)"
                    }
                }
            }, modifier = Modifier.elementStyle("buttons")) { Text("Update credentials") }
        }
    }
}

private fun themeDisplayName(id: String): String = when (id) {
    "neon_glow_custom" -> "Full Neon Glow"
    "glass_frosty_custom" -> "Glass Frosty"
    "naughty_custom" -> "Naughty"
    "animation_showcase" -> "Animation Show"
    "touch_responsive" -> "Touch Reactive"
    "watery_glass" -> "Liquid Gloss"
    "ambiance_match" -> "Color Ambiance"
    else -> id
}

@Composable
private fun ChoiceRow(
    label: String,
    options: List<String>,
    current: String,
    onSelect: (String) -> Unit
) {
    Column(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
        Text(label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.elementStyle("body_text"))
        Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.padding(top = 4.dp)
        ) {
            options.forEach { opt ->
                Button(
                    onClick = { onSelect(opt) },
                    enabled = current != opt,
                    modifier = Modifier.elementStyle("buttons")
                ) { Text(opt, maxLines = 1, softWrap = false,
                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis) }
            }
        }
    }
}

@Composable
private fun SliderRow(
    label: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onChange: (Float) -> Unit
) {
    Column(Modifier.fillMaxWidth().padding(vertical = 2.dp)) {
        Text(label, style = MaterialTheme.typography.bodySmall, modifier = Modifier.elementStyle("body_text"))
        Slider(
            value = value,
            onValueChange = onChange,
            valueRange = range,
            modifier = Modifier.elementStyle("sliders")
        )
    }
}

@Composable
private fun ElementEditorRow(
    label: String,
    style: ElementStyle,
    onChange: (ElementStyle) -> Unit
) {
    Column(
        Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
            .elementStyle("settings_rows", RoundedCornerShape(10.dp), extraPadding = 4.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(label, Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
            Switch(
                checked = style.enabled,
                onCheckedChange = { onChange(style.copy(enabled = it)) }
            )
        }
        if (style.enabled) {
            Text("Intensity: ${"%.2f".format(style.intensity)}", style = MaterialTheme.typography.bodySmall)
            Slider(
                value = style.intensity.coerceIn(0f, 2f),
                onValueChange = { onChange(style.copy(intensity = it)) },
                valueRange = 0f..2f,
                modifier = Modifier.fillMaxWidth()
            )
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("Color:", style = MaterialTheme.typography.bodySmall)
                COLOR_SWATCHES.forEach { argb ->
                    val swatch = if (argb == 0L) MaterialTheme.colorScheme.primary else Color(argb)
                    val selected = style.color == argb
                    Box(
                        Modifier
                            .size(26.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(swatch)
                            .border(
                                width = if (selected) 3.dp else 1.dp,
                                color = if (selected) Color.White else Color.White.copy(alpha = 0.4f),
                                shape = RoundedCornerShape(6.dp)
                            )
                            .clickable { onChange(style.copy(color = argb)) }
                    )
                }
            }
        }
    }
}

@Composable
private fun ThemeCard(
    title: String,
    themeId: String,
    desc: String,
    activeThemeId: String?,
    settingsRepository: SettingsRepository
) {
    Column(Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
        Text(title, style = MaterialTheme.typography.titleMedium, modifier = Modifier.elementStyle("headings"))
        Text(desc, style = MaterialTheme.typography.bodySmall, modifier = Modifier.elementStyle("body_text"))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            Button(onClick = {
                settingsRepository.setThemeId(themeId)
                // One-tap enable with sensible defaults for the element engine.
                when (themeId) {
                    "neon_glow_custom" -> {
                        settingsRepository.setNeonAccent(true)
                        settingsRepository.setNeonIntensity(1.2f)
                    }
                    "glass_frosty_custom" -> {
                        settingsRepository.setGlassEnabled(true)
                        settingsRepository.setGlassDensity(1.2f)
                        settingsRepository.setBlurStrength(1.2f)
                    }
                    "naughty_custom" -> settingsRepository.setNaughtyPageBg(true)
                }
            }, modifier = Modifier.elementStyle("buttons")) {
                Text(if (activeThemeId == themeId) "Enabled" else "Enable")
            }
            if (activeThemeId == themeId) Text("Active", color = MaterialTheme.colorScheme.primary)
        }
    }
}
