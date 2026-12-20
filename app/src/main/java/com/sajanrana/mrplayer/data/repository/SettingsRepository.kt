package com.sajanrana.mrplayer.data.repository

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Singleton

private val Context.settings: DataStore<Preferences> by preferencesDataStore(name = "mr_player_settings")

@Singleton
class SettingsRepository @Inject constructor(@ApplicationContext context: Context) {
    private val store = context.settings
    private val appPrefs = context.getSharedPreferences("mr_player_ambient", Context.MODE_PRIVATE)
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    val settings: StateFlow<AppSettings> = store.data
        .map { it.toSettings() }
        .stateIn(scope, SharingStarted.Eagerly, AppSettings())

    val current: AppSettings get() = settings.value

    val placements: StateFlow<List<FeaturePlacement>> = store.data
        .map { prefs ->
            (prefs[Keys.FEATURE_PLACEMENTS] ?: emptySet())
                .mapNotNull(FeaturePlacement.Companion::parse)
                .sortedBy { it.position }
        }
        .stateIn(scope, SharingStarted.Eagerly, emptyList())

    fun savePlacement(placement: FeaturePlacement) = edit { prefs ->
        val set = (prefs[Keys.FEATURE_PLACEMENTS] ?: emptySet()).toMutableSet()
        set.removeAll { it.startsWith(placement.featureId + "|") }
        set.add(placement.serialize())
        prefs[Keys.FEATURE_PLACEMENTS] = set
    }

    fun resetPlacement(featureId: String) = edit { prefs ->
        val set = (prefs[Keys.FEATURE_PLACEMENTS] ?: emptySet()).toMutableSet()
        set.removeAll { it.startsWith(featureId + "|") }
        prefs[Keys.FEATURE_PLACEMENTS] = set
    }

    /** Merges a single element style into the JSON config for the given theme. */
    fun setElementStyle(themeId: String, style: com.sajanrana.mrplayer.theme.ElementStyle) = edit { prefs ->
        val all = com.sajanrana.mrplayer.theme.parseElementConfig(prefs[Keys.ELEMENT_CONFIG] ?: "")
            .toMutableMap()
        val themeStyles = all[themeId]?.toMutableMap() ?: mutableMapOf()
        themeStyles[style.id] = style
        all[themeId] = themeStyles
        prefs[Keys.ELEMENT_CONFIG] = com.sajanrana.mrplayer.theme.serializeElementConfig(all)
    }

    fun resetElementStyles(themeId: String) = edit { prefs ->
        val all = com.sajanrana.mrplayer.theme.parseElementConfig(prefs[Keys.ELEMENT_CONFIG] ?: "")
            .toMutableMap()
        all.remove(themeId)
        prefs[Keys.ELEMENT_CONFIG] = com.sajanrana.mrplayer.theme.serializeElementConfig(all)
    }

    fun setNaughtyPageBg(value: Boolean) = edit { it[Keys.NAUGHTY_BG] = value }
    fun setNaughtyFolderMode(value: String) = edit { it[Keys.NAUGHTY_FOLDER_MODE] = value }
    fun setNaughtyFolderFixed(index: Int) = edit { it[Keys.NAUGHTY_FOLDER_FIXED] = index }
    fun setNaughtyFolderIcon(path: String, index: Int) = edit { prefs ->
        val set = (prefs[Keys.NAUGHTY_FOLDER_ICONS] ?: emptySet()).toMutableSet()
        set.removeAll { it.startsWith("$path=") }
        set.add("$path=$index")
        prefs[Keys.NAUGHTY_FOLDER_ICONS] = set
    }
    fun clearNaughtyFolderIcon(path: String) = edit { prefs ->
        val set = (prefs[Keys.NAUGHTY_FOLDER_ICONS] ?: emptySet()).toMutableSet()
        set.removeAll { it.startsWith("$path=") }
        prefs[Keys.NAUGHTY_FOLDER_ICONS] = set
    }

    /** Merges extra settings for a theme (animation / touch / glass / ambiance knobs). */
    fun setThemeExtras(themeId: String, values: Map<String, Any>) = edit { prefs ->
        val all = com.sajanrana.mrplayer.theme.ThemeExtras.parse(prefs[Keys.THEME_EXTRAS] ?: "")
            .toMutableMap()
        all[themeId] = (all[themeId] ?: emptyMap()) + values
        prefs[Keys.THEME_EXTRAS] = com.sajanrana.mrplayer.theme.ThemeExtras.serialize(all)
    }

    /** Last extracted media ambiance (for the Color Ambiance theme), persisted. */
    fun saveAmbient(colors: com.sajanrana.mrplayer.theme.AmbientColors) {
        appPrefs.edit().putString(
            "ambient",
            "${colors.primary},${colors.accent},${colors.surface},${colors.background},${if (colors.available) 1 else 0}"
        ).apply()
    }

    fun loadAmbient(): com.sajanrana.mrplayer.theme.AmbientColors? {
        val raw = appPrefs.getString("ambient", null) ?: return null
        val parts = raw.split(',')
        if (parts.size < 5) return null
        val primary = parts[0].toLongOrNull() ?: return null
        val accent = parts[1].toLongOrNull() ?: return null
        val surface = parts[2].toLongOrNull() ?: return null
        val background = parts[3].toLongOrNull() ?: return null
        return com.sajanrana.mrplayer.theme.AmbientColors(
            primary, accent, surface, background, available = parts[4] == "1"
        )
    }

    private fun Preferences.toSettings() = AppSettings(
        themeId = this[Keys.THEME],
        visualEngine = this[Keys.VISUAL_ENGINE],
        customPrimary = this[Keys.CUSTOM_PRIMARY] ?: 0,
        customAccent = this[Keys.CUSTOM_ACCENT] ?: 0,
        customBackground = this[Keys.CUSTOM_BACKGROUND] ?: 0,
        glassDensity = this[Keys.GLASS] ?: 0f,
        blurStrength = this[Keys.BLUR] ?: 0f,
        neonIntensity = this[Keys.NEON] ?: 0f,
        animationSpeed = this[Keys.ANIMATION] ?: 0f,
        wallpaperUri = this[Keys.WALLPAPER],
        hiddenFolders = this[Keys.HIDDEN] ?: emptySet(),
        hiddenTreeUri = this[Keys.HIDDEN_TREE],
        showHiddenGlobally = this[Keys.SHOW_HIDDEN] ?: false,
        studyButtonVisible = this[Keys.STUDY_BUTTON] ?: true,
        studyBiometric = this[Keys.STUDY_BIOMETRIC] ?: true,
        appIcon = this[Keys.APP_ICON],
        backgroundPlay = this[Keys.BACKGROUND_PLAY] ?: false,
        resumePlayback = this[Keys.RESUME] ?: false,
        autoScan = this[Keys.AUTO_SCAN] ?: true,
        dynamicAmbiance = this[Keys.AMBIANCE] ?: false,
        folderFlicker = this[Keys.FLICKER] ?: false,
        sortOrder = this[Keys.SORT] ?: "TITLE",
        sortAscending = this[Keys.SORT_ASC] ?: true,
        decoderMode = this[Keys.DECODER] ?: "AUTO",
        decoderProfilesDisabled = this[Keys.DECODER_DISABLED] ?: emptySet(),
        decoderQuickMode = this[Keys.DECODER_QUICK] ?: "AUTO_SMART",
        foldersViewMode = this[Keys.FOLDERS_VIEW] ?: "LIST",
        filesViewMode = this[Keys.FILES_VIEW] ?: "GRID2",
        playerOrientationMode = this[Keys.PLAYER_ORIENTATION] ?: "AUTO_VIDEO",
        subtitleSize = this[Keys.SUB_SIZE] ?: 0f,
        subtitleColor = this[Keys.SUB_COLOR] ?: 0,
        subtitleBackground = this[Keys.SUB_BG] ?: 0f,
        subtitleOutline = this[Keys.SUB_OUTLINE] ?: false,
        lastScanAt = this[Keys.LAST_SCAN] ?: 0,
        foldersTabVisible = this[Keys.FOLDERS_TAB_VISIBLE] ?: true,
        musicTabVisible = this[Keys.MUSIC_TAB_VISIBLE] ?: true,
        listsTabVisible = this[Keys.LISTS_TAB_VISIBLE] ?: true,
        hideFromHomeOnly = this[Keys.HIDE_FROM_HOME_ONLY] ?: false,
        trulyHidden = this[Keys.TRULY_HIDDEN] ?: false,
        requireUnhideBiometric = this[Keys.REQUIRE_UNHIDE_BIOMETRIC] ?: false,
        glassEnabled = this[Keys.GLASS_ENABLED] ?: true,
        neonAccent = this[Keys.NEON_ACCENT] ?: true,
        reduceMotion = this[Keys.REDUCE_MOTION] ?: false,
        wallpaperMode = this[Keys.WALLPAPER_MODE] ?: "NONE",
        density = this[Keys.DENSITY] ?: 1f,
        customAppTitle = this[Keys.CUSTOM_APP_TITLE],
        folderColors = (this[Keys.FOLDER_COLORS] ?: emptySet()).associate { encoded ->
            val split = encoded.indexOf('=')
            if (split > 0) encoded.substring(0, split) to (encoded.substring(split + 1).toLongOrNull() ?: 0L)
            else encoded to 0L
        },
        deepScanEnabled = this[Keys.DEEP_SCAN] ?: true,
        viewMode = this[Keys.VIEW_MODE] ?: "GRID",
        layoutMode = this[Keys.LAYOUT_MODE] ?: "COMFORTABLE",
        fileFields = FileFieldConfig.from(this[Keys.FILE_FIELDS] ?: emptySet()),
        folderFields = FolderFieldConfig.from(this[Keys.FOLDER_FIELDS] ?: emptySet()),
        displayLengthOverThumbnail = this[Keys.LENGTH_OVER_THUMB] ?: false,
        recognizeNomedia = this[Keys.RECOGNIZE_NOMEDIA] ?: false,
        elementConfigJson = this[Keys.ELEMENT_CONFIG] ?: "",
        naughtyPageBg = this[Keys.NAUGHTY_BG] ?: true,
        naughtyFolderMode = this[Keys.NAUGHTY_FOLDER_MODE] ?: "VARIED",
        naughtyFolderFixed = this[Keys.NAUGHTY_FOLDER_FIXED] ?: 1,
        naughtyFolderIcons = (this[Keys.NAUGHTY_FOLDER_ICONS] ?: emptySet()).associate { encoded ->
            val split = encoded.lastIndexOf('=')
            if (split > 0) encoded.substring(0, split) to (encoded.substring(split + 1).toIntOrNull() ?: 0)
            else encoded to 0
        },
        themeExtrasJson = this[Keys.THEME_EXTRAS] ?: ""
    )

    fun edit(block: suspend (MutablePreferences) -> Unit) {
        scope.launch { store.edit { block(it) } }
    }

    fun setThemeId(value: String) = edit { it[Keys.THEME] = value }

    /** Explicit engine selection (null clears it and returns to legacy themes). */
    fun setVisualEngine(value: String?) = edit {
        if (value.isNullOrBlank()) it.remove(Keys.VISUAL_ENGINE)
        else it[Keys.VISUAL_ENGINE] = value
    }
    fun setCustomColor(color: CustomColor) = edit {
        val key = when (color.kind) {
            "primary" -> Keys.CUSTOM_PRIMARY
            "accent" -> Keys.CUSTOM_ACCENT
            else -> Keys.CUSTOM_BACKGROUND
        }
        it[key] = color.argb
    }
    fun setGlassDensity(value: Float) = edit { it[Keys.GLASS] = value }
    fun setBlurStrength(value: Float) = edit { it[Keys.BLUR] = value }
    fun setNeonIntensity(value: Float) = edit { it[Keys.NEON] = value }
    fun setAnimationSpeed(value: Float) = edit { it[Keys.ANIMATION] = value }
    fun setWallpaper(uri: String?) = edit {
        if (uri == null) it.remove(Keys.WALLPAPER) else it[Keys.WALLPAPER] = uri
    }
    fun setHiddenFolders(paths: Set<String>) = edit { it[Keys.HIDDEN] = paths }
    fun setHiddenTreeUri(uri: String?) = edit {
        if (uri.isNullOrBlank()) it.remove(Keys.HIDDEN_TREE) else it[Keys.HIDDEN_TREE] = uri
    }
    fun toggleHiddenFolder(path: String) = edit {
        val set = (it[Keys.HIDDEN] ?: emptySet()).toMutableSet()
        if (!set.add(path)) set.remove(path)
        it[Keys.HIDDEN] = set
    }
    fun setShowHiddenGlobally(value: Boolean) = edit { it[Keys.SHOW_HIDDEN] = value }
    fun setStudyButtonVisible(value: Boolean) = edit { it[Keys.STUDY_BUTTON] = value }
    fun setStudyBiometric(value: Boolean) = edit { it[Keys.STUDY_BIOMETRIC] = value }
    fun setAppIcon(value: String) = edit { it[Keys.APP_ICON] = value }
    fun setBackgroundPlay(value: Boolean) = edit { it[Keys.BACKGROUND_PLAY] = value }
    fun setResumePlayback(value: Boolean) = edit { it[Keys.RESUME] = value }
    fun setAutoScan(value: Boolean) = edit { it[Keys.AUTO_SCAN] = value }
    fun setDynamicAmbiance(value: Boolean) = edit { it[Keys.AMBIANCE] = value }
    fun setFolderFlicker(value: Boolean) = edit { it[Keys.FLICKER] = value }
    fun setSortOrder(field: String, ascending: Boolean) = edit {
        it[Keys.SORT] = field
        it[Keys.SORT_ASC] = ascending
    }
    fun setDecoderMode(value: String) = edit { it[Keys.DECODER] = value }
    fun setDecoderQuickMode(value: String) = edit { it[Keys.DECODER_QUICK] = value }
    fun setDecoderProfileEnabled(id: String, enabled: Boolean) = edit { prefs ->
        val set = (prefs[Keys.DECODER_DISABLED] ?: emptySet()).toMutableSet()
        if (enabled) set.remove(id) else set.add(id)
        prefs[Keys.DECODER_DISABLED] = set
    }
    fun setAllDecoderProfilesEnabled(enabled: Boolean) = edit { prefs ->
        if (enabled) prefs.remove(Keys.DECODER_DISABLED)
        else prefs[Keys.DECODER_DISABLED] =
            com.sajanrana.mrplayer.playback.DecoderRegistry1000.PROFILES.map { it.id }.toSet()
    }
    fun setFoldersViewMode(value: String) = edit { it[Keys.FOLDERS_VIEW] = value }
    fun setFilesViewMode(value: String) = edit { it[Keys.FILES_VIEW] = value }
    fun setPlayerOrientationMode(value: String) = edit { it[Keys.PLAYER_ORIENTATION] = value }
    fun setSubtitleSize(value: Float) = edit { it[Keys.SUB_SIZE] = value }
    fun setSubtitleColor(value: Long) = edit { it[Keys.SUB_COLOR] = value }
    fun setSubtitleBackground(value: Float) = edit { it[Keys.SUB_BG] = value }
    fun setSubtitleOutline(value: Boolean) = edit { it[Keys.SUB_OUTLINE] = value }
    fun setLastScanAt(value: Long) = edit { it[Keys.LAST_SCAN] = value }
    fun setFoldersTabVisible(value: Boolean) = edit { it[Keys.FOLDERS_TAB_VISIBLE] = value }
    fun setMusicTabVisible(value: Boolean) = edit { it[Keys.MUSIC_TAB_VISIBLE] = value }
    fun setListsTabVisible(value: Boolean) = edit { it[Keys.LISTS_TAB_VISIBLE] = value }
    fun setHideFromHomeOnly(value: Boolean) = edit { it[Keys.HIDE_FROM_HOME_ONLY] = value }
    fun setTrulyHidden(value: Boolean) = edit { it[Keys.TRULY_HIDDEN] = value }
    fun setRequireUnhideBiometric(value: Boolean) = edit { it[Keys.REQUIRE_UNHIDE_BIOMETRIC] = value }
    fun setGlassEnabled(value: Boolean) = edit { it[Keys.GLASS_ENABLED] = value }
    fun setNeonAccent(value: Boolean) = edit { it[Keys.NEON_ACCENT] = value }
    fun setReduceMotion(value: Boolean) = edit { it[Keys.REDUCE_MOTION] = value }
    fun setWallpaperMode(value: String) = edit { it[Keys.WALLPAPER_MODE] = value }
    fun setDensity(value: Float) = edit { it[Keys.DENSITY] = value }
    fun setCustomAppTitle(value: String?) = edit {
        if (value == null) it.remove(Keys.CUSTOM_APP_TITLE) else it[Keys.CUSTOM_APP_TITLE] = value
    }
    fun setFolderColor(path: String, argb: Long) = edit {
        val set = (it[Keys.FOLDER_COLORS] ?: emptySet()).toMutableSet()
        set.removeAll { it.startsWith(path + "=") }
        set.add("$path=$argb")
        it[Keys.FOLDER_COLORS] = set
    }
    fun clearFolderColor(path: String) = edit {
        val set = (it[Keys.FOLDER_COLORS] ?: emptySet()).toMutableSet()
        set.removeAll { it.startsWith(path + "=") }
        it[Keys.FOLDER_COLORS] = set
    }
    fun setDeepScanEnabled(value: Boolean) = edit { it[Keys.DEEP_SCAN] = value }
    fun saveViewConfig(config: ViewConfig) = edit {
        it[Keys.VIEW_MODE] = config.viewMode
        it[Keys.LAYOUT_MODE] = config.layoutMode
        it[Keys.SORT] = config.sortOrder
        it[Keys.SORT_ASC] = config.sortAscending
        it[Keys.FILE_FIELDS] = FileFieldConfig.keys(config.fileFields)
        it[Keys.FOLDER_FIELDS] = FolderFieldConfig.keys(config.folderFields)
        it[Keys.LENGTH_OVER_THUMB] = config.displayLengthOverThumbnail
        it[Keys.RECOGNIZE_NOMEDIA] = config.recognizeNomedia
    }

    private object Keys {
        val THEME = stringPreferencesKey("theme_id")
        val VISUAL_ENGINE = stringPreferencesKey("visual_engine")
        val CUSTOM_PRIMARY = longPreferencesKey("custom_primary")
        val CUSTOM_ACCENT = longPreferencesKey("custom_accent")
        val CUSTOM_BACKGROUND = longPreferencesKey("custom_background")
        val GLASS = floatPreferencesKey("glass_density")
        val BLUR = floatPreferencesKey("blur_strength")
        val NEON = floatPreferencesKey("neon_intensity")
        val ANIMATION = floatPreferencesKey("animation_speed")
        val WALLPAPER = stringPreferencesKey("wallpaper_uri")
        val HIDDEN = stringSetPreferencesKey("hidden_folders")
        val HIDDEN_TREE = stringPreferencesKey("hidden_tree_uri")
        val SHOW_HIDDEN = booleanPreferencesKey("show_hidden_globally")
        val STUDY_BUTTON = booleanPreferencesKey("study_button")
        val STUDY_BIOMETRIC = booleanPreferencesKey("study_biometric")
        val APP_ICON = stringPreferencesKey("app_icon")
        val BACKGROUND_PLAY = booleanPreferencesKey("background_play")
        val RESUME = booleanPreferencesKey("resume_playback")
        val AUTO_SCAN = booleanPreferencesKey("auto_scan")
        val AMBIANCE = booleanPreferencesKey("dynamic_ambiance")
        val FLICKER = booleanPreferencesKey("folder_flicker")
        val SORT = stringPreferencesKey("sort_order")
        val SORT_ASC = booleanPreferencesKey("sort_ascending")
        val DECODER = stringPreferencesKey("decoder_mode")
        val DECODER_DISABLED = stringSetPreferencesKey("decoder_profiles_disabled")
        val DECODER_QUICK = stringPreferencesKey("decoder_quick_mode")
        val FOLDERS_VIEW = stringPreferencesKey("folders_view_mode")
        val FILES_VIEW = stringPreferencesKey("files_view_mode")
        val PLAYER_ORIENTATION = stringPreferencesKey("player_orientation_mode")
        val SUB_SIZE = floatPreferencesKey("subtitle_size")
        val SUB_COLOR = longPreferencesKey("subtitle_color")
        val SUB_BG = floatPreferencesKey("subtitle_bg")
        val SUB_OUTLINE = booleanPreferencesKey("subtitle_outline")
        val LAST_SCAN = longPreferencesKey("last_scan")
        val FOLDERS_TAB_VISIBLE = booleanPreferencesKey("folders_tab_visible")
        val MUSIC_TAB_VISIBLE = booleanPreferencesKey("music_tab_visible")
        val LISTS_TAB_VISIBLE = booleanPreferencesKey("lists_tab_visible")
        val HIDE_FROM_HOME_ONLY = booleanPreferencesKey("hide_from_home_only")
        val TRULY_HIDDEN = booleanPreferencesKey("truly_hidden")
        val REQUIRE_UNHIDE_BIOMETRIC = booleanPreferencesKey("require_unhide_biometric")
        val GLASS_ENABLED = booleanPreferencesKey("glass_enabled")
        val NEON_ACCENT = booleanPreferencesKey("neon_accent")
        val REDUCE_MOTION = booleanPreferencesKey("reduce_motion")
        val WALLPAPER_MODE = stringPreferencesKey("wallpaper_mode")
        val DENSITY = floatPreferencesKey("density")
        val CUSTOM_APP_TITLE = stringPreferencesKey("custom_app_title")
        val FOLDER_COLORS = stringSetPreferencesKey("folder_colors")
        val DEEP_SCAN = booleanPreferencesKey("deep_scan_enabled")
        val VIEW_MODE = stringPreferencesKey("view_mode")
        val LAYOUT_MODE = stringPreferencesKey("layout_mode")
        val FILE_FIELDS = stringSetPreferencesKey("file_fields")
        val FOLDER_FIELDS = stringSetPreferencesKey("folder_fields")
        val LENGTH_OVER_THUMB = booleanPreferencesKey("length_over_thumbnail")
        val RECOGNIZE_NOMEDIA = booleanPreferencesKey("recognize_nomedia")
        val FEATURE_PLACEMENTS = stringSetPreferencesKey("feature_placements")
        val ELEMENT_CONFIG = stringPreferencesKey("element_config_json")
        val NAUGHTY_BG = booleanPreferencesKey("naughty_page_bg")
        val NAUGHTY_FOLDER_MODE = stringPreferencesKey("naughty_folder_mode")
        val NAUGHTY_FOLDER_FIXED = androidx.datastore.preferences.core.intPreferencesKey("naughty_folder_fixed")
        val NAUGHTY_FOLDER_ICONS = stringSetPreferencesKey("naughty_folder_icons")
        val THEME_EXTRAS = stringPreferencesKey("theme_extras_json")
    }
}
