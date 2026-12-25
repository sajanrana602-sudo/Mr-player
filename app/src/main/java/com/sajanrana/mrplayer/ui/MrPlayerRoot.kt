package com.sajanrana.mrplayer.ui
import com.sajanrana.mrplayer.theme.LavaIcon
import com.sajanrana.mrplayer.theme.lavaFilterChipColors
import com.sajanrana.mrplayer.theme.lavaPillSurface
import com.sajanrana.mrplayer.theme.isLavaHot
import com.sajanrana.mrplayer.theme.isNeonGlow
import com.sajanrana.mrplayer.theme.isLiquidGloss
import com.sajanrana.mrplayer.theme.isRealLiquidGlass
import com.sajanrana.mrplayer.theme.RealLiquidMenuContainer

import com.sajanrana.mrplayer.theme.themeMenuSurface

import androidx.compose.animation.core.animate
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items as gridItems
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.TextButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import coil.compose.AsyncImage
import com.sajanrana.mrplayer.R
import com.sajanrana.mrplayer.core.model.FolderItem
import com.sajanrana.mrplayer.core.model.MediaItem
import com.sajanrana.mrplayer.theme.NaughtyArt
import com.sajanrana.mrplayer.theme.elementStyle
import com.sajanrana.mrplayer.theme.folderAnim
import com.sajanrana.mrplayer.theme.frostyAlbumFrame
import com.sajanrana.mrplayer.theme.liquidAlbumFrame
import com.sajanrana.mrplayer.theme.neonAlbumFrame
import com.sajanrana.mrplayer.theme.lavaAlbumFrame
import com.sajanrana.mrplayer.theme.isFrostyGlass
import com.sajanrana.mrplayer.theme.frostyMenuSurface
import com.sajanrana.mrplayer.theme.frostyCardSurface
import com.sajanrana.mrplayer.theme.touchObserver
import com.sajanrana.mrplayer.ui.components.FolderCinema
import com.sajanrana.mrplayer.ui.components.FolderHero
import com.sajanrana.mrplayer.ui.components.FolderSpotlight
import com.sajanrana.mrplayer.ui.components.FolderTile
import com.sajanrana.mrplayer.ui.components.ViewMode
import com.sajanrana.mrplayer.ui.components.ViewModeDialog
import com.sajanrana.mrplayer.ui.components.viewModeItems

object Routes {
    const val HOME = "home"
    const val FOLDERS = "folders"
    const val MUSIC = "music"
    const val PLAYLISTS = "playlists"
    const val SETTINGS = "settings"
    const val STUDY = "study"
    const val ADMIN = "admin"
}

private fun navIconFor(route: String): Int = when (route) {
    Routes.HOME -> R.drawable.ic_nav_home
    Routes.FOLDERS -> R.drawable.ic_nav_folder
    Routes.MUSIC -> R.drawable.ic_nav_music
    Routes.PLAYLISTS -> R.drawable.ic_nav_playlist
    Routes.SETTINGS -> R.drawable.ic_nav_settings
    else -> R.drawable.ic_nav_home
}

@Composable
fun MrPlayerRoot(viewModel: MainViewModel = hiltViewModel(), nav: androidx.navigation.NavHostController = rememberNavController()) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val backStack by nav.currentBackStackEntryAsState()
    val current = backStack?.destination
    val folders by viewModel.allFolders.collectAsStateWithLifecycle()

    // Persistent mini-player bound to the media session (survives tab navigation).
    val appContext = LocalContext.current
    var miniController by remember {
        mutableStateOf<androidx.media3.session.MediaController?>(null)
    }
    DisposableEffect(Unit) {
        val token = androidx.media3.session.SessionToken(
            appContext,
            android.content.ComponentName(
                appContext, com.sajanrana.mrplayer.playback.PlaybackService::class.java
            )
        )
        val future = androidx.media3.session.MediaController.Builder(appContext, token).buildAsync()
        future.addListener({
            runCatching { miniController = future.get() }
        }, com.google.common.util.concurrent.MoreExecutors.directExecutor())
        onDispose {
            runCatching { if (future.isDone) future.get().release() }
            miniController = null
        }
    }

    val tabs = buildList {
        if (settings.foldersTabVisible) add(Routes.FOLDERS to "Folders")
        if (settings.musicTabVisible) add(Routes.MUSIC to "Music")
        add(Routes.SETTINGS to "Settings")
    }

    fun openAdmin() {
        nav.navigate(Routes.ADMIN)
    }

    // Animation-showcase theme: nav icons follow the chosen folder animation.
    var navAnimKind = if (settings.themeId == "animation_showcase") {
        com.sajanrana.mrplayer.theme.ThemeExtras.forTheme(
            com.sajanrana.mrplayer.theme.ThemeExtras.parse(settings.themeExtrasJson),
            settings.themeId ?: ""
        )["folderAnim"] as? String ?: "PULSE"
    } else "OFF"
    if (navAnimKind == "OFF" && settings.folderFlicker) navAnimKind = "PULSE"
    val navAnimSpeed = ((
        com.sajanrana.mrplayer.theme.ThemeExtras.forTheme(
            com.sajanrana.mrplayer.theme.ThemeExtras.parse(settings.themeExtrasJson),
            settings.themeId ?: ""
        )["speed"] as? Double ?: 1.0
        ) * 2.0).toFloat()

    val snackbarHostState = remember { androidx.compose.material3.SnackbarHostState() }
    androidx.compose.runtime.LaunchedEffect(Unit) {
        viewModel.message.collect { snackbarHostState.showSnackbar(it) }
    }

    val rootTheme = com.sajanrana.mrplayer.ui.theme.LocalResolvedTheme.current
    val touchFx = remember { com.sajanrana.mrplayer.theme.TouchFx() }
    Box(Modifier.fillMaxSize()) {
    // Edge-to-edge: the backdrop is drawn OUTSIDE the Scaffold content padding
    // so it runs under the status and navigation bars (no black seams).
    com.sajanrana.mrplayer.theme.ThemeBackdrop(current?.route, touchFx)
    Scaffold(
        containerColor = if (
            com.sajanrana.mrplayer.ui.theme.LocalResolvedTheme.current.isFrostyGlass() ||
            com.sajanrana.mrplayer.ui.theme.LocalResolvedTheme.current.isLiquidGloss() ||
            com.sajanrana.mrplayer.ui.theme.LocalResolvedTheme.current.isNeonGlow() ||
            com.sajanrana.mrplayer.ui.theme.LocalResolvedTheme.current.isLavaHot() ||
            com.sajanrana.mrplayer.ui.theme.LocalResolvedTheme.current.isRealLiquidGlass()
        ) androidx.compose.ui.graphics.Color.Transparent
        else MaterialTheme.colorScheme.background,
        snackbarHost = { androidx.compose.material3.SnackbarHost(snackbarHostState) },
        bottomBar = {
            // Scaffold's bottomBar slot measures every child placed directly in
            // it at the SAME y. MiniPlayer + AppBottomNav must be wrapped in a
            // Column or they overlap (the "No title" over nav-icons bug).
            androidx.compose.foundation.layout.Column {
                com.sajanrana.mrplayer.ui.components.MiniPlayer(miniController) {
                    appContext.startActivity(
                        android.content.Intent(
                            appContext, com.sajanrana.mrplayer.ui.player.PlayerActivity::class.java
                        ).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
                    )
                }
                com.sajanrana.mrplayer.ui.components.AppBottomNav(
                    tabs = tabs,
                    isRouteSelected = { route -> current?.hierarchy?.any { it.route == route } == true },
                    iconFor = ::navIconFor,
                    settingsRoute = Routes.SETTINGS,
                    animKind = navAnimKind,
                    animSpeed = navAnimSpeed,
                    reduceMotion = settings.reduceMotion,
                    onAdminHold = { openAdmin() },
                    onNavigate = { route ->
                        val selected = current?.hierarchy?.any { it.route == route } == true
                        if (selected) {
                            // Re-tap: return to tab root (e.g. folder detail -> Folders).
                            nav.popBackStack(route, inclusive = false)
                        } else {
                            nav.navigate(route) {
                                popUpTo(Routes.FOLDERS) { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        }
                    }
                )
            }
        }) { padding ->
        val touchActive = settings.themeId == "touch_responsive"
        Box(
            Modifier.padding(padding).fillMaxSize()
                .touchObserver(touchFx, touchActive)
        ) {
            NavHost(nav, startDestination = Routes.FOLDERS, Modifier.fillMaxSize()) {
                composable(Routes.HOME) { HomeScreen(viewModel) }
                composable(Routes.FOLDERS) { FoldersScreen(viewModel, nav) }
                composable(Routes.MUSIC) { MusicScreen(viewModel) }
                composable(Routes.PLAYLISTS) {
                    com.sajanrana.mrplayer.ui.screens.PlaylistsScreen(
                        viewModel = viewModel,
                        onBack = { nav.popBackStack() }
                    )
                }
                composable(
                    "folder/{path}",
                    arguments = listOf(
                        androidx.navigation.navArgument("path") {
                            type = androidx.navigation.NavType.StringType
                        }
                    )
                ) { entry ->
                    com.sajanrana.mrplayer.ui.screens.FolderDetailScreen(
                        viewModel = viewModel,
                        folderPath = entry.arguments?.getString("path") ?: "",
                        onBack = { nav.popBackStack() },
                        onOpenFolder = { path ->
                            nav.navigate("folder/${android.net.Uri.encode(path)}")
                        }
                    )
                }
                composable(Routes.SETTINGS) {
                    com.sajanrana.mrplayer.ui.screens.SettingsScreen(
                        viewModel = viewModel,
                        onAdminHold = { openAdmin() },
                        onOpenStudy = { nav.navigate(Routes.STUDY) },
                        onOpenPlaylists = { nav.navigate(Routes.PLAYLISTS) },
                        onOpenDiagnostics = { nav.navigate("diagnostics") },
                        onOpenFullDiagnosis = { nav.navigate("full_diagnosis") }
                    )
                }
                composable("full_diagnosis") {
                    com.sajanrana.mrplayer.ui.screens.FullDiagnosisScreen(
                        onBack = { nav.popBackStack() }
                    )
                }
                composable("playback_lab") {
                    com.sajanrana.mrplayer.ui.player.PlaybackEngineLab(
                        onBack = { nav.popBackStack() }
                    )
                }
                composable("diagnostics") {
                    com.sajanrana.mrplayer.ui.screens.DiagnosticsScreen(
                        viewModel = viewModel,
                        onBack = { nav.popBackStack() },
                        onOpenPlaybackLab = { nav.navigate("playback_lab") }
                    )
                }
                composable(Routes.STUDY) {
                    com.sajanrana.mrplayer.ui.screens.StudyScreen(
                        viewModel = viewModel,
                        onOpenFolder = { path -> nav.navigate("folder/${android.net.Uri.encode(path)}") }
                    )
                }
                composable(Routes.ADMIN) {
                    com.sajanrana.mrplayer.ui.screens.AdminLoginScreen(
                        onSuccess = { nav.navigate("admin_panel") },
                        onBack = { nav.popBackStack() }
                    )
                }
                composable("admin_panel") {
                    com.sajanrana.mrplayer.ui.screens.AdminScreen(
                        folders = folders,
                        onBack = { nav.popBackStack() }
                    )
                }
            }
        }
    }
    }
}

@Composable
fun HomeScreen(viewModel: MainViewModel) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val videos by viewModel.allVideos.collectAsStateWithLifecycle()
    val recent by viewModel.recent.collectAsStateWithLifecycle()
    val favorites by viewModel.favorites.collectAsStateWithLifecycle()
    val playlists by viewModel.playlists.collectAsStateWithLifecycle()
    val homePlacements by viewModel.settingsRepository.placements.collectAsStateWithLifecycle()
    val homeHiddenFeatures = homePlacements
        .filter { it.slot == "THREE_DOT_MENU" && !it.visible }.map { it.featureId }.toSet()
    var query by rememberSaveable { mutableStateOf("") }
    var filter by rememberSaveable { mutableStateOf("All") }
    var selectionMode by remember { mutableStateOf(false) }
    var selection by remember { mutableStateOf<Set<String>>(emptySet()) }
    var renameSuffix by remember { mutableStateOf("") }
    var showRename by remember { mutableStateOf(false) }
    val filters = listOf("All", "In-Progress", "Completed", "Unwatched", "HD", "4K", "Audio")
    val list = videos.filter { item ->
        val matchesQuery = query.isBlank() || item.title.contains(query, true) || item.folderName.contains(query, true)
        val matchesFilter = when (filter) {
            "In-Progress" -> item.lastPositionMs in 1L..item.durationMs && item.durationMs > 0
            "Completed" -> item.durationMs > 0 && item.lastPositionMs >= item.durationMs * 95 / 100
            "Unwatched" -> item.lastPositionMs == 0L
            "HD" -> item.width >= 720
            "4K" -> item.width >= 3840
            "Audio" -> item.kind == com.sajanrana.mrplayer.core.model.MediaKind.AUDIO
            else -> true
        }
        matchesQuery && matchesFilter
    }

    Box(Modifier.fillMaxSize()) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if ("smart_filters" !in homeHiddenFeatures) item {
            androidx.compose.foundation.lazy.LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(filters, key = { it }) { chip ->
                    androidx.compose.material3.FilterChip(
                        selected = filter == chip,
                        onClick = { filter = chip },
                        label = { Text(chip, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis) },
                        modifier = Modifier.elementStyle("chips", RoundedCornerShape(44))
                            .then(if (com.sajanrana.mrplayer.ui.theme.LocalResolvedTheme.current.isLavaHot())
                                Modifier.lavaPillSurface(RoundedCornerShape(44), filter == chip) else Modifier),
                        colors = if (com.sajanrana.mrplayer.ui.theme.LocalResolvedTheme.current.isLavaHot())
                            com.sajanrana.mrplayer.theme.lavaFilterChipColors()
                        else androidx.compose.material3.FilterChipDefaults.filterChipColors()
                    )
                }
            }
        }
        item {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                label = { Text("Search media") },
                modifier = Modifier.fillMaxWidth().elementStyle("search_bar", RoundedCornerShape(16.dp)),
                singleLine = true
            )
        }
        if (recent.isNotEmpty() && "watch_history" !in homeHiddenFeatures) {
            item { SectionTitle("Continue watching") }
            item { MediaStrip(recent.take(8)) }
        }
        if (favorites.isNotEmpty()) {
            item { SectionTitle("Favorites") }
            item { MediaStrip(favorites.take(8)) }
        }
        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                SectionTitle("All videos (${list.size})")
                Row {
                    TextButton(onClick = { viewModel.refreshLibrary() }, modifier = Modifier.elementStyle("buttons")) { Text("Scan") }
                    TextButton(onClick = {
                        selectionMode = !selectionMode
                        if (!selectionMode) selection = emptySet()
                    }) {
                        Text(if (selectionMode) "Done" else "Select")
                    }
                }
            }
        }
        if (list.isEmpty()) {
            item {
                Column(Modifier.fillMaxWidth().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("No media found", style = MaterialTheme.typography.titleMedium)
                    Text("Tap Scan after allowing storage permission.", style = MaterialTheme.typography.bodySmall)
                }
            }
        }
        if (settings.viewMode == "GRID") {
            items(list.chunked(2), key = { row -> row.joinToString("|") { it.id } }, contentType = { "gridrow" }) { rowItems ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    rowItems.forEach { item ->
                        MediaCard(
                            item = item,
                            modifier = Modifier.weight(1f),
                            showDuration = settings.displayLengthOverThumbnail,
                            selected = item.id in selection,
                            selectionMode = selectionMode,
                            onClick = {
                                if (selectionMode) {
                                    selection = if (item.id in selection) selection - item.id else selection + item.id
                                } else {
                                    com.sajanrana.mrplayer.ui.player.PlayerLauncher.play(context, list, list.indexOf(item))
                                }
                            },
                            onLongClick = {
                                selectionMode = true
                                selection = setOf(item.id)
                            }
                        )
                    }
                    if (rowItems.size == 1) Spacer(Modifier.weight(1f))
                }
            }
        } else {
            items(list, key = { it.id }, contentType = { "video" }) { item ->
                MediaRow(
                    item = item,
                    selected = item.id in selection,
                    selectionMode = selectionMode,
                    fileFields = settings.fileFields,
                    layoutMode = settings.layoutMode,
                    showLengthOnThumb = settings.displayLengthOverThumbnail,
                    onClick = {
                        if (selectionMode) {
                            selection = if (item.id in selection) selection - item.id else selection + item.id
                        } else {
                            com.sajanrana.mrplayer.ui.player.PlayerLauncher.play(context, list, list.indexOf(item))
                        }
                    },
                    onLongClick = {
                        selectionMode = true
                        selection = setOf(item.id)
                    }
                )
            }
        }
    }
    androidx.compose.animation.AnimatedVisibility(
        visible = selectionMode && "batch_actions" !in homeHiddenFeatures,
        modifier = Modifier.align(Alignment.BottomCenter),
        enter = androidx.compose.animation.fadeIn(),
        exit = androidx.compose.animation.fadeOut()
    ) {
        Column(
            Modifier.fillMaxWidth().padding(10.dp)
                .elementStyle("selection_bar", RoundedCornerShape(16.dp), extraPadding = 8.dp)
        ) {
            Text("${selection.size} selected", style = MaterialTheme.typography.titleMedium)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                TextButton(onClick = {
                    viewModel.batchFavorite(list.filter { it.id in selection }, true)
                    selectionMode = false; selection = emptySet()
                }) { Text("Favorite", maxLines = 1, softWrap = false) }
                TextButton(onClick = {
                    val selected = list.filter { it.id in selection }
                    if (playlists.isNotEmpty()) {
                        viewModel.batchAddToPlaylist(playlists.first().id, selected)
                    } else {
                        viewModel.createPlaylistAndAdd(
                            "Batch ${System.currentTimeMillis() / 1000}", selected
                        )
                    }
                    selectionMode = false; selection = emptySet()
                }) { Text("Playlist", maxLines = 1, softWrap = false) }
                TextButton(onClick = { renameSuffix = ""; showRename = true }) {
                    Text("Rename", maxLines = 1, softWrap = false)
                }
                TextButton(onClick = { selectionMode = false; selection = emptySet() }) {
                    Text("Done", maxLines = 1, softWrap = false)
                }
            }
        }
    }
    }

    if (showRename) {
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { showRename = false },
            title = { Text("Rename selected") },
            text = {
                Column {
                    Text("Suffix appended to each file name (one time):")
                    OutlinedTextField(
                        value = renameSuffix,
                        onValueChange = { renameSuffix = it },
                        label = { Text("Suffix, e.g.  (HD)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    if (renameSuffix.isNotBlank()) {
                        viewModel.batchRename(list.filter { it.id in selection }, renameSuffix)
                    }
                    showRename = false
                    selectionMode = false; selection = emptySet(); renameSuffix = ""
                }) { Text("Apply") }
            },
            dismissButton = { TextButton(onClick = { showRename = false }) { Text("Cancel") } }
        )
    }
}

@Composable
fun SectionTitle(text: String) {
    Text(text, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold,
        modifier = Modifier.padding(vertical = 8.dp).elementStyle("section_titles"))
}

@Composable
fun MediaStrip(items: List<MediaItem>) {
    LazyHorizontalRows(items = items)
}

@Composable
fun LazyHorizontalRows(items: List<MediaItem>) {
    androidx.compose.foundation.lazy.LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items(items, key = { it.id }) { MediaCard(it, Modifier.width(168.dp)) }
    }
}

/** In-memory thumbnail cache (video frame / embedded art), path-keyed. */
object MediaThumbCache {
    private val cache = object : LinkedHashMap<String, android.graphics.Bitmap?>(16, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, android.graphics.Bitmap?>): Boolean =
            size > 80
    }
    private val attempted = LinkedHashSet<String>()

    fun get(path: String): android.graphics.Bitmap? = synchronized(cache) { cache[path] }
    fun wasAttempted(path: String): Boolean = synchronized(attempted) { path in attempted }
    fun put(path: String, bitmap: android.graphics.Bitmap?) {
        synchronized(cache) { cache[path] = bitmap }
        synchronized(attempted) {
            attempted.add(path)
            while (attempted.size > 300) attempted.remove(attempted.first())
        }
    }
}

/** Extracts a small thumbnail bitmap for [item] (video frame or album art). */
fun loadMediaThumbnail(context: android.content.Context, item: MediaItem): android.graphics.Bitmap? {
    MediaThumbCache.get(item.path)?.let { return it }
    val retriever = android.media.MediaMetadataRetriever()
    val bitmap = runCatching {
        retriever.setDataSource(context, android.net.Uri.parse(item.uri))
        // Many files start with a black fade; sample several timestamps and
        // keep the first frame that is not (near-)black.
        fun isNearBlack(b: android.graphics.Bitmap?): Boolean {
            if (b == null) return true
            val w = b.width.coerceAtMost(32); val h = b.height.coerceAtMost(32)
            if (w <= 0 || h <= 0) return true
            var dark = 0; var total = 0
            for (y in 0 until h step 4) for (x in 0 until w step 4) {
                val px = b.getPixel(x * b.width / w.coerceAtLeast(1), y * b.height / h.coerceAtLeast(1))
                val lum = (android.graphics.Color.red(px) + android.graphics.Color.green(px) + android.graphics.Color.blue(px)) / 3
                if (lum < 14) dark++; total++
            }
            return total == 0 || dark * 100 / total > 92
        }
        var frame: android.graphics.Bitmap? = null
        val durationUs = runCatching { retriever.extractMetadata(android.media.MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L }.getOrNull() ?: 0L
        val candidates = listOf(1_000_000L, 5_000_000L, 15_000_000L)
            .filter { durationUs <= 0L || it < durationUs * 1000L } +
            if (durationUs > 20_000L) listOf(durationUs * 1000L / 4) else emptyList()
        for (t in candidates) {
            val f = runCatching {
                retriever.getFrameAtTime(t, android.media.MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
            }.getOrNull()
            if (f != null && !isNearBlack(f)) { frame = f; break }
        }
        val art = if (frame == null) {
            runCatching {
                retriever.embeddedPicture?.let { bytes ->
                    android.graphics.BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
                }
            }.getOrNull()
        } else null
        val src = frame ?: art
        if (src != null && src.width > 320) {
            val scaled = android.graphics.Bitmap.createScaledBitmap(
                src, 320, (320f * src.height / src.width).toInt().coerceAtLeast(1), true
            )
            if (scaled !== src) src.recycle()
            scaled
        } else src
    }.getOrNull().also { runCatching { retriever.release() } }
    MediaThumbCache.put(item.path, bitmap)
    return bitmap
}

@Composable
fun MediaThumbnail(
    item: MediaItem,
    modifier: Modifier = Modifier,
    showDuration: Boolean = false
) {
    val context = LocalContext.current
    val bitmap by androidx.compose.runtime.produceState<android.graphics.Bitmap?>(
        initialValue = MediaThumbCache.get(item.path),
        item.path
    ) {
        value = MediaThumbCache.get(item.path)
            ?: if (MediaThumbCache.wasAttempted(item.path)) null
            else kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                loadMediaThumbnail(context, item)
            }
    }
    val thumbTheme = com.sajanrana.mrplayer.ui.theme.LocalResolvedTheme.current
    val frostyThumb = thumbTheme.isFrostyGlass()
    val liquidThumb = thumbTheme.isLiquidGloss()
    val neonThumb = thumbTheme.isNeonGlow()
    val lavaThumb = thumbTheme.isLavaHot()
    Box(modifier.background(MaterialTheme.colorScheme.surface)
        .then(
            when {
                lavaThumb -> Modifier.lavaAlbumFrame()
                neonThumb -> Modifier.neonAlbumFrame()
                liquidThumb -> Modifier.liquidAlbumFrame()
                frostyThumb -> Modifier.frostyAlbumFrame()
                else -> Modifier
            }
        )) {
        val bmp = bitmap
        if (bmp != null) {
            Image(
                bitmap = bmp.asImageBitmap(),
                contentDescription = item.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Box(
                Modifier.fillMaxSize().background(
                    androidx.compose.ui.graphics.Brush.linearGradient(
                        listOf(
                            MaterialTheme.colorScheme.surface,
                            MaterialTheme.colorScheme.secondary.copy(alpha = 0.14f)
                        )
                    )
                ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (item.kind == com.sajanrana.mrplayer.core.model.MediaKind.AUDIO)
                        Icons.Default.MusicNote else Icons.Default.PlayArrow,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.55f),
                    modifier = Modifier.size(36.dp)
                )
            }
        }
        if (showDuration && item.durationMs > 0) {
            val badgeTheme = com.sajanrana.mrplayer.ui.theme.LocalResolvedTheme.current
            Text(
                formatDuration(item.durationMs),
                style = MaterialTheme.typography.labelSmall,
                color = badgeTheme.onSurface,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(4.dp)
                    .background(badgeTheme.surface.copy(alpha = 0.85f), RoundedCornerShape(badgeTheme.cornerRadius.coerceIn(8.dp, 24.dp)))
                    .padding(horizontal = 4.dp, vertical = 1.dp)
            )
        }
    }
}

fun formatDuration(ms: Long): String {
    val total = (ms / 1000).coerceAtLeast(0)
    val h = total / 3600
    val m = (total % 3600) / 60
    val s = total % 60
    return if (h > 0) "%d:%02d:%02d".format(h, m, s) else "%02d:%02d".format(m, s)
}

fun formatFileSize(bytes: Long): String = when {
    bytes <= 0 -> "0 B"
    bytes < 1024 -> "$bytes B"
    bytes < 1024 * 1024 -> "%.1f KB".format(bytes / 1024.0)
    bytes < 1024L * 1024 * 1024 -> "%.1f MB".format(bytes / (1024.0 * 1024))
    else -> "%.2f GB".format(bytes / (1024.0 * 1024 * 1024))
}

fun formatFileDate(ms: Long): String =
    java.text.SimpleDateFormat("dd MMM yyyy", java.util.Locale.getDefault()).format(java.util.Date(ms))

@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
fun MediaCard(
    item: MediaItem,
    modifier: Modifier = Modifier,
    showDuration: Boolean = false,
    selected: Boolean = false,
    selectionMode: Boolean = false,
    onClick: (() -> Unit)? = null,
    onLongClick: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val theme = com.sajanrana.mrplayer.ui.theme.LocalResolvedTheme.current
    var animKind = if (theme.spec.id == "animation_showcase") {
        com.sajanrana.mrplayer.theme.ThemeExtras.string(theme.themeExtras, "folderAnim", "PULSE")
    } else "OFF"
    if (animKind == "OFF" && theme.folderFlicker) animKind = "PULSE"
    val animSpeed = (com.sajanrana.mrplayer.theme.ThemeExtras.double(theme.themeExtras, "speed", 1.0) * 2.0).toFloat()
    Column(
        modifier
            .padding(8.dp)
            .combinedClickable(
                onClick = onClick ?: {
                    com.sajanrana.mrplayer.ui.player.PlayerLauncher.play(context, listOf(item), 0)
                },
                onLongClick = onLongClick
            )
    ) {
        Box {
            androidx.compose.material3.Card(
                modifier = Modifier.elementStyle(
                    "cards", RoundedCornerShape(theme.cornerRadius.coerceIn(10.dp, 24.dp))
                ).folderAnim(animKind, animSpeed, theme.reduceMotion)
            ) {
                MediaThumbnail(
                    item = item,
                    showDuration = showDuration,
                    modifier = Modifier.fillMaxWidth().aspectRatio(16f / 9f)
                )
            }
            if (selectionMode && selected) {
                Icon(
                    Icons.Default.Check,
                    contentDescription = "Selected",
                    tint = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.align(Alignment.TopEnd).size(32.dp)
                )
            }
        }
        Text(item.title, maxLines = 2, overflow = TextOverflow.Ellipsis,
            style = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.sp),
            modifier = Modifier.padding(top = 6.dp))
    }
}

@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
fun MediaRow(
    item: MediaItem,
    modifier: Modifier = Modifier,
    selected: Boolean = false,
    selectionMode: Boolean = false,
    fileFields: com.sajanrana.mrplayer.data.repository.FileFieldConfig =
        com.sajanrana.mrplayer.data.repository.FileFieldConfig(
            com.sajanrana.mrplayer.data.repository.FileFieldConfig.ALL
        ),
    layoutMode: String = "COMFORTABLE",
    showLengthOnThumb: Boolean = false,
    onClick: () -> Unit = {},
    onLongClick: () -> Unit = {}
) {
    val compact = layoutMode == "COMPACT"
    val detailed = layoutMode == "DETAILED"
    val corner = com.sajanrana.mrplayer.ui.theme.LocalResolvedTheme.current.cornerRadius
        .coerceIn(10.dp, 24.dp)
    val thumbSize = if (compact) 56.dp else 72.dp
    val rowMinHeight = if (compact) 64.dp else 78.dp
    val subtitle = buildList {
        if (item.folderName.isNotBlank()) add(item.folderName)
        if (fileFields.mask and com.sajanrana.mrplayer.data.repository.FileFieldConfig.DURATION != 0 &&
            item.durationMs > 0
        ) add(formatDuration(item.durationMs))
        if (fileFields.mask and com.sajanrana.mrplayer.data.repository.FileFieldConfig.SIZE != 0 &&
            item.sizeBytes > 0
        ) add(formatFileSize(item.sizeBytes))
        if (fileFields.mask and com.sajanrana.mrplayer.data.repository.FileFieldConfig.DATE != 0 &&
            item.dateModified > 0
        ) add(formatFileDate(item.dateModified))
        if (fileFields.mask and com.sajanrana.mrplayer.data.repository.FileFieldConfig.RESOLUTION != 0 &&
            item.width > 0 && item.height > 0
        ) add("${item.width}x${item.height}")
        if (fileFields.mask and com.sajanrana.mrplayer.data.repository.FileFieldConfig.FPS != 0 &&
            item.fps > 0f
        ) add("%.0ffps".format(item.fps))
        if (fileFields.mask and com.sajanrana.mrplayer.data.repository.FileFieldConfig.EXTENSION != 0 &&
            item.extension.isNotBlank()
        ) add(item.extension.uppercase())
        if (fileFields.mask and com.sajanrana.mrplayer.data.repository.FileFieldConfig.PATH != 0) {
            add(item.folderPath)
        }
    }.joinToString(" • ")
    Row(
        modifier
            .fillMaxWidth()
            .elementStyle("list_rows", RoundedCornerShape(corner), extraPadding = 4.dp)
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
            .heightIn(min = rowMinHeight)
            .padding(horizontal = 14.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (selectionMode) {
            androidx.compose.material3.Checkbox(checked = selected, onCheckedChange = null)
        }
        MediaThumbnail(
            item = item,
            showDuration = showLengthOnThumb,
            modifier = Modifier.size(if (compact) 56.dp else 72.dp)
                .clip(RoundedCornerShape(corner))
                .elementStyle("thumbnails", RoundedCornerShape(corner))
        )
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(
                item.title,
                style = if (compact) MaterialTheme.typography.bodyMedium
                else MaterialTheme.typography.bodyLarge.copy(fontSize = 16.sp),
                fontWeight = FontWeight.SemiBold,
                maxLines = if (compact) 1 else 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.elementStyle("body_text")
            )
            if (subtitle.isNotEmpty()) {
                Text(
                    subtitle,
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp),
                    maxLines = if (detailed) 3 else 1,
                    overflow = TextOverflow.Ellipsis,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.65f),
                    modifier = Modifier.elementStyle("body_text")
                )
            }
        }
        if (selected) {
            Icon(
                Icons.Default.Check,
                contentDescription = "Selected",
                tint = MaterialTheme.colorScheme.secondary,
                modifier = Modifier.size(28.dp)
            )
        }
    }
}


@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
fun FoldersScreen(viewModel: MainViewModel, nav: androidx.navigation.NavHostController) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val folders by viewModel.allFolders.collectAsStateWithLifecycle()
    val pinned by viewModel.pinnedFolders.collectAsStateWithLifecycle()
    val hiddenFolders by viewModel.hiddenFolders.collectAsStateWithLifecycle()
    val recent by viewModel.featureState.recentFolders.collectAsStateWithLifecycle()
    val placements by viewModel.settingsRepository.placements.collectAsStateWithLifecycle()
    val hiddenFeatures = placements
        .filter { it.slot == "THREE_DOT_MENU" && !it.visible }.map { it.featureId }.toSet()
    var selectionMode by remember { mutableStateOf(false) }
    var selection by remember { mutableStateOf<Set<String>>(emptySet()) }
    var menuOpen by remember { mutableStateOf(false) }
    var showCopy by remember { mutableStateOf(false) }
    var showMove by remember { mutableStateOf(false) }
    var showFieldsDialog by remember { mutableStateOf(false) }
    var showDelete by remember { mutableStateOf(false) }
    var showRename by remember { mutableStateOf(false) }
    var showNewFolder by remember { mutableStateOf(false) }
    var showViewMode by remember { mutableStateOf(false) }
    var newFolderName by remember { mutableStateOf("") }
    var destPath by remember { mutableStateOf("/storage/emulated/0/") }
    var renameName by remember { mutableStateOf("") }

    // Pinned folders first; the sort within each group stays the user's Settings order
    // (already applied by MediaRepository) because this sort is stable.
    val ordered = folders.sortedByDescending { it.path in pinned }
    val selectedFolders = ordered.filter { it.path in selection }
    val allPinned = selectedFolders.isNotEmpty() && selectedFolders.all { it.path in pinned }
    val folderMode = ViewMode.byId(settings.foldersViewMode)

    Column(Modifier.fillMaxSize()) {
        // ---- Header: title + Select + 3-dot menu (all file actions live here) ----
        Row(
            Modifier.fillMaxWidth().padding(start = 14.dp, end = 6.dp, top = 6.dp, bottom = 2.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    settings.customAppTitle?.trim()?.takeIf { it.isNotEmpty() } ?: "All files",
                    style = MaterialTheme.typography.titleLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.elementStyle("section_titles")
                )
                Text(
                    "${folders.size} folders",
                    style = MaterialTheme.typography.bodySmall,
                    maxLines = 1,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                )
            }
            TextButton(onClick = {
                selectionMode = !selectionMode
                if (!selectionMode) selection = emptySet()
            }) {
                Text(if (selectionMode) "Done" else "Select", maxLines = 1, softWrap = false)
            }
            androidx.compose.material3.IconButton(onClick = {
                newFolderName = ""
                showNewFolder = true
            }) {
                if (com.sajanrana.mrplayer.ui.theme.LocalResolvedTheme.current.isLavaHot()) {
                    LavaIcon(com.sajanrana.mrplayer.R.drawable.lava_ember_ic_add, 24.dp)
                } else Icon(
                    Icons.Default.Add,
                    contentDescription = "New folder",
                    tint = MaterialTheme.colorScheme.onSurface
                )
            }
            androidx.compose.material3.IconButton(onClick = {
                nav.navigate(Routes.HOME) { launchSingleTop = true }
            }) {
                if (com.sajanrana.mrplayer.ui.theme.LocalResolvedTheme.current.isLavaHot()) {
                    LavaIcon(com.sajanrana.mrplayer.R.drawable.lava_ember_ic_search, 24.dp)
                } else Icon(
                    Icons.Default.Search,
                    contentDescription = "Search media",
                    tint = MaterialTheme.colorScheme.onSurface
                )
            }
            androidx.compose.material3.IconButton(onClick = { menuOpen = true }) {
                if (com.sajanrana.mrplayer.ui.theme.LocalResolvedTheme.current.isLavaHot()) {
                    LavaIcon(com.sajanrana.mrplayer.R.drawable.lava_ember_ic_more, 24.dp)
                } else Icon(
                    Icons.Default.MoreVert,
                    contentDescription = "More options",
                    tint = MaterialTheme.colorScheme.onSurface
                )
            }
            androidx.compose.material3.DropdownMenu(
                expanded = menuOpen, onDismissRequest = { menuOpen = false },
                containerColor = if (com.sajanrana.mrplayer.ui.theme.LocalResolvedTheme.current.isFrostyGlass())
                    androidx.compose.ui.graphics.Color(0xFFD6EEFA).copy(alpha = 0.86f)
                else if (com.sajanrana.mrplayer.ui.theme.LocalResolvedTheme.current.isRealLiquidGlass())
                    com.sajanrana.mrplayer.theme.RealLiquidMenuContainer
                else if (com.sajanrana.mrplayer.ui.theme.LocalResolvedTheme.current.isLiquidGloss())
                    com.sajanrana.mrplayer.theme.LiquidMenuContainer
                else if (com.sajanrana.mrplayer.ui.theme.LocalResolvedTheme.current.isNeonGlow())
                    com.sajanrana.mrplayer.theme.NeonMenuContainer
                else if (com.sajanrana.mrplayer.ui.theme.LocalResolvedTheme.current.isLavaHot())
                    com.sajanrana.mrplayer.theme.LavaMenuContainer
                else MaterialTheme.colorScheme.surface,
                modifier = Modifier.themeMenuSurface()
            ) {
                androidx.compose.material3.DropdownMenuItem(
                    text = { Text(if (selectionMode) "Exit select" else "Select") },
                    onClick = {
                        selectionMode = !selectionMode
                        if (!selectionMode) selection = emptySet()
                        menuOpen = false
                    }
                )
                if ("pin_folders" !in hiddenFeatures) androidx.compose.material3.DropdownMenuItem(
                    text = { Text(if (allPinned) "Unpin selected" else "Pin selected") },
                    enabled = selectedFolders.isNotEmpty(),
                    onClick = {
                        val makePinned = !allPinned
                        selectedFolders.forEach { f ->
                            if (makePinned && f.path !in pinned) viewModel.featureState.togglePin(f.path)
                            if (!makePinned && f.path in pinned) viewModel.featureState.togglePin(f.path)
                        }
                        menuOpen = false
                    }
                )
                androidx.compose.material3.DropdownMenuItem(
                    text = { Text("Copy") },
                    enabled = selectedFolders.isNotEmpty(),
                    onClick = { menuOpen = false; showCopy = true }
                )
                androidx.compose.material3.DropdownMenuItem(
                    text = { Text("Move") },
                    enabled = selectedFolders.isNotEmpty(),
                    onClick = { menuOpen = false; showMove = true }
                )
                androidx.compose.material3.DropdownMenuItem(
                    text = { Text("Delete") },
                    enabled = selectedFolders.isNotEmpty(),
                    onClick = { menuOpen = false; showDelete = true }
                )
                androidx.compose.material3.DropdownMenuItem(
                    text = { Text("Rename") },
                    enabled = selectedFolders.size == 1,
                    onClick = {
                        menuOpen = false
                        renameName = selectedFolders.firstOrNull()?.name ?: ""
                        showRename = true
                    }
                )
                androidx.compose.material3.DropdownMenuItem(
                    text = { Text("View mode: ${folderMode.label}") },
                    onClick = { menuOpen = false; showViewMode = true }
                )
                androidx.compose.material3.DropdownMenuItem(
                    text = { Text("Select folder details") },
                    onClick = { menuOpen = false; showFieldsDialog = true }
                )
                androidx.compose.material3.DropdownMenuItem(
                    text = { Text(if (settings.showHiddenGlobally) "Hide dot-folders" else "Show dot-folders") },
                    onClick = {
                        menuOpen = false
                        viewModel.setShowHiddenGlobally(!settings.showHiddenGlobally)
                    }
                )
                androidx.compose.material3.DropdownMenuItem(
                    text = {
                        val label = com.sajanrana.mrplayer.data.repository.MediaSorter
                            .labels()[settings.sortOrder] ?: settings.sortOrder
                        Text("Sort: $label")
                    },
                    onClick = {
                        menuOpen = false
                        val orders = com.sajanrana.mrplayer.data.repository.MediaSorter.ORDERS
                        val next = orders[((orders.indexOf(settings.sortOrder)) + 1).mod(orders.size)]
                        viewModel.saveViewConfig(settings.toViewConfig().copy(sortOrder = next))
                    }
                )
                androidx.compose.material3.DropdownMenuItem(
                    text = { Text(if (settings.sortAscending) "Direction: ascending" else "Direction: descending") },
                    onClick = {
                        menuOpen = false
                        viewModel.saveViewConfig(
                            settings.toViewConfig().copy(sortAscending = !settings.sortAscending)
                        )
                    }
                )
                androidx.compose.material3.DropdownMenuItem(
                    text = { Text("New folder") },
                    onClick = { menuOpen = false; newFolderName = ""; showNewFolder = true }
                )
                androidx.compose.material3.DropdownMenuItem(
                    text = {
                        val first = selectedFolders.firstOrNull()
                        Text(
                            if (first != null && first.path in settings.hiddenFolders)
                                "Unhide from Study" else "Hide in Study"
                        )
                    },
                    enabled = selectedFolders.size == 1,
                    onClick = {
                        menuOpen = false
                        selectedFolders.firstOrNull()?.let { folder ->
                            viewModel.toggleHiddenFolder(folder.path)
                            viewModel.refreshLibrary()
                        }
                    }
                )
                androidx.compose.material3.DropdownMenuItem(
                    text = { Text("Next folder color") },
                    enabled = selectedFolders.size == 1,
                    onClick = {
                        menuOpen = false
                        selectedFolders.firstOrNull()?.let { folder ->
                            val palette = listOf(
                                0xFF66BB6AL, 0xFFFFD54FL, 0xFF42A5F5L, 0xFFEC407AL, 0xFFAB47BCL, 0L
                            )
                            val current = settings.folderColors[folder.path] ?: 0L
                            val idx = palette.indexOf(current)
                            val next = palette[(idx + 1).mod(palette.size)]
                            if (next == 0L) viewModel.clearFolderColor(folder.path)
                            else viewModel.setFolderColor(folder.path, next)
                        }
                    }
                )
            }
        }
        if (selectionMode) {
            Text(
                "${selection.size} selected",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.secondary,
                modifier = Modifier.padding(start = 14.dp, bottom = 4.dp)
            )
        }

        LazyColumn(
            Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (recent.isNotEmpty() && "recent_folders" !in hiddenFeatures) {
                item {
                    androidx.compose.foundation.lazy.LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(recent, key = { it }) { path ->
                            androidx.compose.material3.FilterChip(
                                selected = false,
                                onClick = {
                                    viewModel.featureState.recordFolderOpen(path)
                                    nav.navigate("folder/${android.net.Uri.encode(path)}")
                                },
                                label = { Text(path.substringAfterLast('/', path).take(18)) }
                            )
                        }
                    }
                }
            }
            if (ordered.isEmpty()) {
                item {
                    Column(
                        Modifier.fillMaxWidth().padding(top = 56.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            painter = painterResource(com.sajanrana.mrplayer.R.drawable.ic_nav_folder),
                            contentDescription = null,
                            modifier = Modifier.size(64.dp),
                            tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.35f)
                        )
                        Text(
                            "No folders found",
                            style = MaterialTheme.typography.titleMedium,
                            modifier = Modifier.padding(top = 14.dp)
                        )
                        Text(
                            "Scanning this device for videos & audio automatically…",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                        )
                    }
                }
            }
            // Only folders that actually contain supported video/audio produce
            // rows in the hidden scan -> no empty/zero-count dot folders.
            val mergedHidden = hiddenFolders
            val hiddenPaths = mergedHidden.map { it.path }.toSet()
            if (!settings.showHiddenGlobally || settings.trulyHidden || mergedHidden.isEmpty()) {
                item(key = "hidden-status") {
                    Column(Modifier.fillMaxWidth().padding(16.dp)) {
                        Text("Hidden folders (dot folders)", style = MaterialTheme.typography.titleMedium)
                        val reason = when {
                            settings.trulyHidden -> "Truly hidden is ON — turn it off to see hidden media."
                            !settings.showHiddenGlobally -> "Show hidden items is OFF — turn it on."
                            else -> "No dot folder with video/audio found yet. Scan runs automatically at app open; all-files access may also be required."
                        }
                        Text(reason, style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.75f))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.padding(top = 8.dp)) {
                            if (settings.trulyHidden) {
                                androidx.compose.material3.Button(onClick = { viewModel.setTrulyHidden(false) }) { Text("Turn off Truly hidden") }
                            }
                            if (!settings.showHiddenGlobally) {
                                androidx.compose.material3.Button(onClick = { viewModel.setShowHiddenGlobally(true) }) { Text("Show hidden items") }
                            }
                            val foldersCtx = androidx.compose.ui.platform.LocalContext.current
                            val allFilesGranted = android.os.Build.VERSION.SDK_INT < 30 ||
                                runCatching { android.os.Environment.isExternalStorageManager() }.getOrDefault(false)
                            if (!allFilesGranted) {
                                androidx.compose.material3.Button(onClick = {
                                    runCatching {
                                        foldersCtx.startActivity(
                                            android.content.Intent(
                                                android.provider.Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION,
                                                android.net.Uri.parse("package:" + foldersCtx.packageName)
                                            )
                                        )
                                    }
                                }) { Text("Allow all files access") }
                            }
                        }
                    }
                }
            }
            if (settings.showHiddenGlobally && mergedHidden.isNotEmpty()) {
                item(key = "header-hidden") { SectionTitle("Hidden folders") }
                viewModeItems(folderMode, mergedHidden, key = { it.path }) { folder, effectiveMode, slot ->
                    FolderRow(
                        folder = folder,
                        selected = folder.path in selection,
                        selectionMode = selectionMode,
                        isPinned = folder.path in pinned,
                        folderFields = settings.folderFields,
                        modifier = slot,
                        style = effectiveMode,
                        onTap = {
                            viewModel.featureState.recordFolderOpen(folder.path)
                            nav.navigate("folder/${android.net.Uri.encode(folder.path)}")
                        },
                        onLongTap = {
                            selectionMode = true
                            selection = if (folder.path in selection) selection - folder.path
                            else selection + folder.path
                        }
                    )
                }
            }
            val pinnedList = ordered.filter { it.path in pinned && it.path !in hiddenPaths }
            val otherList = ordered.filter { it.path !in pinned && it.path !in hiddenPaths }
            listOf(pinnedList to "Pinned", otherList to "All folders").forEach { (group, title) ->
                if (group.isNotEmpty()) {
                    item(key = "header-$title") { SectionTitle(title) }
                    viewModeItems(folderMode, group, key = { it.path }) { folder, effectiveMode, slot ->
                        val onTap: () -> Unit = {
                            if (selectionMode) {
                                selection = if (folder.path in selection) selection - folder.path
                                else selection + folder.path
                            } else {
                                viewModel.featureState.recordFolderOpen(folder.path)
                                nav.navigate("folder/${android.net.Uri.encode(folder.path)}")
                            }
                        }
                        val onLongTap: () -> Unit = {
                            selectionMode = true
                            selection = if (folder.path in selection) selection - folder.path
                            else selection + folder.path
                        }
                        when (effectiveMode) {
                            ViewMode.GRID2, ViewMode.GRID3, ViewMode.GRID4,
                            ViewMode.SMALL, ViewMode.MASONRY ->
                                FolderTile(
                                    folder, folder.path in pinned, slot,
                                    variant = folder.path.hashCode()
                                )
                            ViewMode.LARGE -> FolderHero(folder, slot)
                            ViewMode.CINEMA -> FolderCinema(folder, slot)
                            ViewMode.CAROUSEL -> FolderSpotlight(folder, slot)
                            else -> FolderRow(
                                folder = folder,
                                selected = folder.path in selection,
                                selectionMode = selectionMode,
                                isPinned = folder.path in pinned,
                                folderFields = settings.folderFields,
                                modifier = slot,
                                style = effectiveMode,
                                onTap = onTap,
                                onLongTap = onLongTap
                            )
                        }
                    }
                }
            }
        }
    }

    // ---- File operation dialogs (wired to real handlers) ----
    if (showCopy || showMove) {
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { showCopy = false; showMove = false },
            title = { Text(if (showCopy) "Copy selected" else "Move selected") },
            text = {
                androidx.compose.material3.OutlinedTextField(
                    value = destPath,
                    onValueChange = { destPath = it },
                    label = { Text("Destination folder path") },
                    singleLine = true
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    val paths = selectedFolders.map { it.path }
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
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { showDelete = false },
            title = { Text("Delete selected") },
            text = { Text("Delete ${selectedFolders.size} folder(s) and everything inside them?") },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.deletePaths(selectedFolders.map { it.path })
                    showDelete = false
                    selection = emptySet(); selectionMode = false
                }) { Text("Delete") }
            },
            dismissButton = { TextButton(onClick = { showDelete = false }) { Text("Cancel") } }
        )
    }
    if (showRename) {
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { showRename = false },
            title = { Text("Rename folder") },
            text = {
                androidx.compose.material3.OutlinedTextField(
                    value = renameName,
                    onValueChange = { renameName = it },
                    label = { Text("New name") },
                    singleLine = true
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    val target = selectedFolders.firstOrNull()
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
    if (showNewFolder) {
        val parent = selectedFolders.firstOrNull()?.path ?: "/storage/emulated/0"
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { showNewFolder = false },
            title = { Text("New folder") },
            text = {
                Column {
                    Text("Inside: $parent", style = MaterialTheme.typography.bodySmall)
                    OutlinedTextField(
                        value = newFolderName,
                        onValueChange = { newFolderName = it },
                        label = { Text("Folder name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    if (newFolderName.isNotBlank()) viewModel.createFolder(parent, newFolderName.trim())
                    showNewFolder = false
                    newFolderName = ""
                }) { Text("Create") }
            },
            dismissButton = { TextButton(onClick = { showNewFolder = false }) { Text("Cancel") } }
        )
    }
    if (showViewMode) {
        ViewModeDialog(
            current = folderMode,
            onPick = { viewModel.setFoldersViewMode(it.id) },
            onDismiss = { showViewMode = false }
        )
    }
    if (showFieldsDialog) {
        val ffc = com.sajanrana.mrplayer.data.repository.FolderFieldConfig
        val labels = listOf("name" to "Name", "itemCount" to "Item count", "videoCount" to "Video count",
            "audioCount" to "Audio count", "size" to "Size", "newest" to "Newest", "path" to "Root path")
        val picked = ffc.keys(settings.folderFields).toMutableSet()
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { showFieldsDialog = false },
            title = { Text("Select folder details") },
            text = {
                Column {
                    labels.forEach { (key, label) ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            androidx.compose.material3.Checkbox(
                                checked = key in picked,
                                onCheckedChange = { checked ->
                                    if (checked) picked.add(key) else picked.remove(key)
                                }
                            )
                            Text(label)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.saveViewConfig(settings.toViewConfig().copy(
                        folderFields = ffc.from(picked)
                    ))
                    showFieldsDialog = false
                }) { Text("Apply") }
            },
            dismissButton = { TextButton(onClick = { showFieldsDialog = false }) { Text("Cancel") } }
        )
    }
}

/** Premium folder icon: rounded accent tile + white folder glyph (engine-radius aware). */
@Composable
fun FolderBadge(
    modifier: Modifier = Modifier,
    size: androidx.compose.ui.unit.Dp = 44.dp,
    accent: Color = MaterialTheme.colorScheme.secondary
) {
    val theme = com.sajanrana.mrplayer.ui.theme.LocalResolvedTheme.current
    val corner = theme.cornerRadius.coerceAtMost(size / 3)
    val frosty = theme.isFrostyGlass()
    Box(
        modifier.size(size)
            .clip(RoundedCornerShape(corner)).background(
            if (frosty) {
                // Reference: translucent icy tile, cyan glow — never a solid block.
                androidx.compose.ui.graphics.Brush.linearGradient(
                    listOf(Color(0xFF7FC8E8).copy(alpha = 0.55f), Color(0xFF37B6D8).copy(alpha = 0.38f))
                )
            } else {
                androidx.compose.ui.graphics.Brush.linearGradient(
                    listOf(accent.copy(alpha = 0.95f), accent.copy(alpha = 0.55f))
                )
            }
        ),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            painter = painterResource(com.sajanrana.mrplayer.R.drawable.ic_nav_folder),
            contentDescription = null,
            tint = if (frosty) Color.White else MaterialTheme.colorScheme.onSecondary,
            modifier = Modifier.size(size * 0.55f)
        )
    }
}

@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
fun FolderRow(
    folder: FolderItem,
    selected: Boolean,
    selectionMode: Boolean,
    isPinned: Boolean = false,
    modifier: Modifier = Modifier,
    style: ViewMode = ViewMode.LIST,
    folderFields: com.sajanrana.mrplayer.data.repository.FolderFieldConfig =
        com.sajanrana.mrplayer.data.repository.FolderFieldConfig(
            com.sajanrana.mrplayer.data.repository.FolderFieldConfig.ALL
        ),
    onTap: () -> Unit,
    onLongTap: () -> Unit
) {
    val context = LocalContext.current
    val theme = com.sajanrana.mrplayer.ui.theme.LocalResolvedTheme.current
    val detailed = style == ViewMode.DETAILED
    val effectiveFolderFields = if (detailed)
        com.sajanrana.mrplayer.data.repository.FolderFieldConfig(
            com.sajanrana.mrplayer.data.repository.FolderFieldConfig.ALL
        ) else folderFields
    val corner = theme.cornerRadius.coerceIn(10.dp, 24.dp)
    val naughtyActive = theme.spec.id == "naughty_custom"
    var animKind = if (theme.spec.id == "animation_showcase") {
        com.sajanrana.mrplayer.theme.ThemeExtras.string(theme.themeExtras, "folderAnim", "PULSE")
    } else "OFF"
    if (animKind == "OFF" && theme.folderFlicker) animKind = "PULSE"
    val animSpeed = (com.sajanrana.mrplayer.theme.ThemeExtras.double(theme.themeExtras, "speed", 1.0) * 2.0).toFloat()
    val naughtyIcon = if (naughtyActive) {
        remember(folder.path, theme.naughtyFolderMode, theme.naughtyFolderFixed, theme.naughtyFolderIcons) {
            runCatching {
                NaughtyArt.folderIcon(
                    context, folder.path, theme.naughtyFolderMode,
                    theme.naughtyFolderFixed, theme.naughtyFolderIcons
                )
            }.getOrNull()
        }
    } else null
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val pressScale by animateFloatAsState(if (pressed) 0.975f else 1f, label = "folder_press")
    val compactRow = style == ViewMode.COMPACT
    val minimalRow = style == ViewMode.MINIMAL
    val badgeSize = when {
        minimalRow -> 32.dp
        compactRow -> 40.dp
        else -> 48.dp
    }
    Row(
        modifier.fillMaxWidth()
            .graphicsLayer { scaleX = pressScale; scaleY = pressScale }
            .elementStyle("folder_rows", RoundedCornerShape(16.dp), extraPadding = 4.dp)
            .combinedClickable(
                interactionSource = interaction,
                indication = LocalIndication.current,
                onClick = onTap,
                onLongClick = onLongTap
            )
            .heightIn(min = if (minimalRow) 52.dp else if (compactRow) 60.dp else 72.dp)
            .padding(horizontal = 16.dp, vertical = if (compactRow || minimalRow) 4.dp else 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (naughtyIcon != null) {
            Image(
                bitmap = naughtyIcon.asImageBitmap(),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.size(64.dp).clip(RoundedCornerShape(corner))
                    .elementStyle("folder_icons", RoundedCornerShape(corner))
                    .folderAnim(animKind, animSpeed, theme.reduceMotion)
            )
        } else {
            val iconTint = if (theme.spec.id == "folder") {
                com.sajanrana.mrplayer.theme.folderThemeColor(
                    theme.primary, theme.folderColors[folder.path], folder.path.hashCode()
                )
            } else {
                MaterialTheme.colorScheme.secondary
            }
            if (theme.isLavaHot()) {
                com.sajanrana.mrplayer.theme.LavaIcon(
                    com.sajanrana.mrplayer.R.drawable.lava_ember_ic_folder,
                    badgeSize,
                    Modifier.elementStyle("folder_icons")
                        .folderAnim(animKind, animSpeed, theme.reduceMotion)
                )
            } else {
                FolderBadge(
                    size = badgeSize,
                    accent = iconTint,
                    modifier = Modifier.elementStyle("folder_icons")
                        .folderAnim(animKind, animSpeed, theme.reduceMotion)
                )
            }
        }
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(
                folder.name,
                fontWeight = FontWeight.SemiBold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                style = MaterialTheme.typography.bodyLarge.copy(
                    fontSize = if (minimalRow || compactRow) 15.sp else 17.sp
                ),
                modifier = Modifier.elementStyle("folder_names")
            )
            val subtitle = buildList {
                val ff = com.sajanrana.mrplayer.data.repository.FolderFieldConfig
                if (detailed) {
                    add("${folder.itemCount} files • ${folder.videoCount} video • ${folder.audioCount} audio")
                    add("Size ${formatFileSize(folder.totalSize)}")
                    add("Root ${folder.path}")
                } else {
                    if (effectiveFolderFields.mask and ff.ITEM_COUNT != 0) add("${folder.itemCount} items")
                    if (effectiveFolderFields.mask and ff.VIDEO_COUNT != 0) add("${folder.videoCount}v")
                    if (effectiveFolderFields.mask and ff.AUDIO_COUNT != 0) add("${folder.audioCount}a")
                    if (effectiveFolderFields.mask and ff.TOTAL_SIZE != 0 && folder.totalSize > 0) {
                        add(formatFileSize(folder.totalSize))
                    }
                    if (effectiveFolderFields.mask and ff.NEWEST != 0 && folder.newestTimestamp > 0) {
                        add(formatFileDate(folder.newestTimestamp))
                    }
                    if (effectiveFolderFields.mask and ff.PATH != 0) add(folder.path)
                }
            }.joinToString(" • ")
            if (subtitle.isNotEmpty() && !minimalRow) {
                Text(
                    subtitle,
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontSize = 13.sp
                    ),
                    maxLines = if (detailed) 3 else 2,
                    overflow = TextOverflow.Ellipsis,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.85f),
                    modifier = Modifier.elementStyle("body_text")
                )
            }
        }
        if (theme.isFrostyGlass() && !selectionMode) {
            com.sajanrana.mrplayer.theme.FrostySnowflake(
                size = 18.dp, alpha = 0.5f,
                modifier = Modifier.padding(horizontal = 4.dp)
            )
        }
        if (theme.isLiquidGloss() && !selectionMode) {
            com.sajanrana.mrplayer.theme.LiquidDroplet(
                size = 18.dp,
                modifier = Modifier.padding(horizontal = 4.dp)
            )
        }
        if (theme.isNeonGlow() && !selectionMode) {
            com.sajanrana.mrplayer.theme.NeonSpark(
                size = 18.dp,
                modifier = Modifier.padding(horizontal = 4.dp)
            )
        }
        if (isPinned && !selected) {
            Icon(
                Icons.Default.Star,
                contentDescription = "Pinned",
                tint = MaterialTheme.colorScheme.secondary,
                modifier = Modifier.size(20.dp)
            )
        }
        if (selected) {
            Icon(
                Icons.Default.Check,
                contentDescription = "Selected",
                tint = MaterialTheme.colorScheme.secondary,
                modifier = Modifier.size(24.dp)
            )
        } else if (!isPinned) {
            Icon(
                Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.35f),
                modifier = Modifier.size(22.dp)
            )
        }
    }
}

@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
fun MusicScreen(viewModel: MainViewModel) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val audio by viewModel.allAudio.collectAsStateWithLifecycle()
    val favorites by viewModel.favorites.collectAsStateWithLifecycle()
    var folderFilter by rememberSaveable { mutableStateOf("All") }
    val favoriteSongs = remember(favorites) {
        favorites.filter { it.kind == com.sajanrana.mrplayer.core.model.MediaKind.AUDIO }
    }
    val folderNames = remember(audio) {
        audio.map { it.folderName }.filter { it.isNotBlank() }.distinct().sorted()
    }
    val shownSongs = remember(audio, folderFilter) {
        if (folderFilter == "All") audio else audio.filter { it.folderName == folderFilter }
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
    val musicMode = ViewMode.byId(settings.filesViewMode)
    val selectedItems = audio.filter { it.id in selection }
    val musicRowContent: @Composable (MediaItem, ViewMode, Modifier) -> Unit =
        { item, effectiveMode, slot ->
            val onClick: () -> Unit = {
                if (selectionMode) {
                    selection = if (item.id in selection) selection - item.id else selection + item.id
                } else {
                    com.sajanrana.mrplayer.ui.player.PlayerLauncher.play(
                        context, audio, audio.indexOf(item)
                    )
                }
            }
            val onLongClick: () -> Unit = {
                selectionMode = true
                selection = if (item.id in selection) selection - item.id else selection + item.id
            }
            when (effectiveMode) {
                ViewMode.GRID2, ViewMode.GRID3, ViewMode.GRID4,
                ViewMode.SMALL, ViewMode.LARGE, ViewMode.CAROUSEL, ViewMode.MASONRY ->
                    MediaCard(
                        item = item,
                        modifier = slot,
                        showDuration = true,
                        selected = item.id in selection,
                        selectionMode = selectionMode,
                        onClick = onClick,
                        onLongClick = onLongClick
                    )
                ViewMode.CINEMA -> com.sajanrana.mrplayer.ui.components.MediaCinemaCard(item, slot)
                ViewMode.MINIMAL -> com.sajanrana.mrplayer.ui.components.MediaMinimalRow(
                    item, slot.clickable(onClick = onClick)
                )
                ViewMode.COMPACT -> MediaRow(
                    item = item, modifier = slot,
                    selected = item.id in selection, selectionMode = selectionMode,
                    layoutMode = "COMPACT",
                    showLengthOnThumb = settings.displayLengthOverThumbnail,
                    onClick = onClick, onLongClick = onLongClick
                )
                ViewMode.DETAILED -> MediaRow(
                    item = item, modifier = slot,
                    selected = item.id in selection, selectionMode = selectionMode,
                    fileFields = com.sajanrana.mrplayer.data.repository.FileFieldConfig(
                        com.sajanrana.mrplayer.data.repository.FileFieldConfig.ALL
                    ),
                    layoutMode = "DETAILED",
                    showLengthOnThumb = settings.displayLengthOverThumbnail,
                    onClick = onClick, onLongClick = onLongClick
                )
                else -> MediaRow(
                    item = item, modifier = slot,
                    selected = item.id in selection, selectionMode = selectionMode,
                    fileFields = settings.fileFields,
                    layoutMode = settings.layoutMode,
                    showLengthOnThumb = settings.displayLengthOverThumbnail,
                    onClick = onClick, onLongClick = onLongClick
                )
            }
        }

    Column(Modifier.fillMaxSize()) {
        Row(
            Modifier.fillMaxWidth().padding(start = 14.dp, end = 6.dp, top = 6.dp, bottom = 2.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                "Music (${audio.size})",
                style = MaterialTheme.typography.titleLarge,
                maxLines = 1,
                modifier = Modifier.weight(1f).elementStyle("section_titles")
            )
            TextButton(onClick = {
                selectionMode = !selectionMode
                if (!selectionMode) selection = emptySet()
            }) {
                Text(if (selectionMode) "Done" else "Select")
            }
            androidx.compose.material3.IconButton(onClick = { menuOpen = true }) {
                if (com.sajanrana.mrplayer.ui.theme.LocalResolvedTheme.current.isLavaHot()) {
                    LavaIcon(com.sajanrana.mrplayer.R.drawable.lava_ember_ic_more, 24.dp)
                } else Icon(Icons.Default.MoreVert, contentDescription = "More options",
                    tint = MaterialTheme.colorScheme.onSurface)
            }
            androidx.compose.material3.DropdownMenu(
                expanded = menuOpen, onDismissRequest = { menuOpen = false },
                containerColor = if (com.sajanrana.mrplayer.ui.theme.LocalResolvedTheme.current.isFrostyGlass())
                    androidx.compose.ui.graphics.Color(0xFFD6EEFA).copy(alpha = 0.86f)
                else if (com.sajanrana.mrplayer.ui.theme.LocalResolvedTheme.current.isRealLiquidGlass())
                    com.sajanrana.mrplayer.theme.RealLiquidMenuContainer
                else if (com.sajanrana.mrplayer.ui.theme.LocalResolvedTheme.current.isLiquidGloss())
                    com.sajanrana.mrplayer.theme.LiquidMenuContainer
                else if (com.sajanrana.mrplayer.ui.theme.LocalResolvedTheme.current.isNeonGlow())
                    com.sajanrana.mrplayer.theme.NeonMenuContainer
                else if (com.sajanrana.mrplayer.ui.theme.LocalResolvedTheme.current.isLavaHot())
                    com.sajanrana.mrplayer.theme.LavaMenuContainer
                else MaterialTheme.colorScheme.surface,
                modifier = Modifier.themeMenuSurface()
            ) {
                androidx.compose.material3.DropdownMenuItem(
                    text = { Text(if (selectionMode) "Exit select" else "Select") },
                    onClick = {
                        selectionMode = !selectionMode
                        if (!selectionMode) selection = emptySet()
                        menuOpen = false
                    }
                )
                androidx.compose.material3.DropdownMenuItem(
                    text = { Text("Copy") }, enabled = selectedItems.isNotEmpty(),
                    onClick = { menuOpen = false; showCopy = true }
                )
                androidx.compose.material3.DropdownMenuItem(
                    text = { Text("Move") }, enabled = selectedItems.isNotEmpty(),
                    onClick = { menuOpen = false; showMove = true }
                )
                androidx.compose.material3.DropdownMenuItem(
                    text = { Text("Delete") }, enabled = selectedItems.isNotEmpty(),
                    onClick = { menuOpen = false; showDelete = true }
                )
                androidx.compose.material3.DropdownMenuItem(
                    text = { Text("Rename") }, enabled = selectedItems.size == 1,
                    onClick = {
                        menuOpen = false
                        renameName = selectedItems.firstOrNull()?.title ?: ""
                        showRename = true
                    }
                )
                androidx.compose.material3.DropdownMenuItem(
                    text = { Text("View mode: ${musicMode.label}") },
                    onClick = { menuOpen = false; showViewMode = true }
                )
            }
        }
        // Instant playback + folder organization chips (single-line).
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            TextButton(
                onClick = {
                    if (shownSongs.isNotEmpty()) {
                        com.sajanrana.mrplayer.ui.player.PlayerLauncher.play(context, shownSongs, 0)
                    }
                },
                modifier = Modifier.elementStyle("buttons")
                    .then(if (com.sajanrana.mrplayer.ui.theme.LocalResolvedTheme.current.isLavaHot())
                        Modifier.lavaPillSurface(RoundedCornerShape(12.dp), true) else Modifier)
            ) { Text("Play all", maxLines = 1, softWrap = false) }
            TextButton(
                onClick = {
                    if (shownSongs.isNotEmpty()) {
                        val shuffled = shownSongs.shuffled()
                        com.sajanrana.mrplayer.ui.player.PlayerLauncher.play(context, shuffled, 0)
                    }
                },
                modifier = Modifier.elementStyle("buttons")
                    .then(if (com.sajanrana.mrplayer.ui.theme.LocalResolvedTheme.current.isLavaHot())
                        Modifier.lavaPillSurface(RoundedCornerShape(12.dp), false) else Modifier)
            ) { Text("Shuffle", maxLines = 1, softWrap = false) }
        }
        val folderCounts = remember(audio) { audio.groupingBy { it.folderName }.eachCount() }
        val chipItems = remember(audio, folderNames, folderCounts) {
            listOf("All" to audio.size) + folderNames.map { it to (folderCounts[it] ?: 0) }
        }
        androidx.compose.foundation.lazy.LazyRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            contentPadding = PaddingValues(horizontal = 10.dp)
        ) {
            items(chipItems, key = { it.first }) { (name, count) ->
                androidx.compose.material3.FilterChip(
                    selected = folderFilter == name,
                    onClick = { folderFilter = name },
                    label = {
                        Text("$name ($count)", maxLines = 1, softWrap = false,
                            overflow = TextOverflow.Ellipsis)
                    },
                    modifier = Modifier.elementStyle("chips", RoundedCornerShape(50))
                        .then(if (com.sajanrana.mrplayer.ui.theme.LocalResolvedTheme.current.isLavaHot())
                            Modifier.lavaPillSurface(RoundedCornerShape(50), folderFilter == name) else Modifier),
                    colors = if (com.sajanrana.mrplayer.ui.theme.LocalResolvedTheme.current.isLavaHot())
                        com.sajanrana.mrplayer.theme.lavaFilterChipColors()
                    else androidx.compose.material3.FilterChipDefaults.filterChipColors()
                )
            }
        }
        if (selectionMode) {
            Text(
                "${selection.size} selected",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.secondary,
                modifier = Modifier.padding(start = 14.dp, bottom = 4.dp)
            )
        }
        LazyColumn(
            Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (audio.isEmpty()) {
                item {
                    Column(
                        Modifier.fillMaxWidth().padding(top = 56.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            painter = painterResource(com.sajanrana.mrplayer.R.drawable.ic_nav_music),
                            contentDescription = null,
                            modifier = Modifier.size(64.dp),
                            tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.35f)
                        )
                        Text("No audio found", style = MaterialTheme.typography.titleMedium,
                            modifier = Modifier.padding(top = 14.dp))
                        Text("Tap Scan after allowing permission.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f))
                    }
                }
            }
            if (favoriteSongs.isNotEmpty()) {
                item { SectionTitle("Favourite songs") }
                viewModeItems(musicMode, favoriteSongs, key = { "fav-${it.id}" }, contentType = "fav") { item, m, slot ->
                    musicRowContent(item, m, slot)
                }
                item { SectionTitle("All songs") }
            }
            viewModeItems(musicMode, shownSongs, key = { "all-${it.id}" }, contentType = "all") { item, m, slot ->
                musicRowContent(item, m, slot)
            }
        }
    }

    if (showCopy || showMove) {
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { showCopy = false; showMove = false },
            title = { Text(if (showCopy) "Copy selected" else "Move selected") },
            text = {
                OutlinedTextField(
                    value = destPath, onValueChange = { destPath = it },
                    label = { Text("Destination folder path") }, singleLine = true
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
        androidx.compose.material3.AlertDialog(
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
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { showRename = false },
            title = { Text("Rename file") },
            text = {
                OutlinedTextField(
                    value = renameName, onValueChange = { renameName = it },
                    label = { Text("New name") }, singleLine = true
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
            current = musicMode,
            onPick = { viewModel.setFilesViewMode(it.id) },
            onDismiss = { showViewMode = false }
        )
    }
}

