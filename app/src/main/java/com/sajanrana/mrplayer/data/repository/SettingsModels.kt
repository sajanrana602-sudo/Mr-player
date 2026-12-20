package com.sajanrana.mrplayer.data.repository

@JvmInline
value class FileFieldConfig(val mask: Int) {
    companion object {
        const val NAME = 1
        const val DURATION = 2
        const val SIZE = 4
        const val DATE = 8
        const val RESOLUTION = 16
        const val FPS = 32
        const val PATH = 64
        const val EXTENSION = 128
        const val ALL = NAME or DURATION or SIZE or DATE or RESOLUTION or FPS or PATH or EXTENSION

        fun from(keys: Set<String>): FileFieldConfig {
            var mask = 0
            if ("name" in keys) mask = mask or NAME
            if ("duration" in keys) mask = mask or DURATION
            if ("size" in keys) mask = mask or SIZE
            if ("date" in keys) mask = mask or DATE
            if ("resolution" in keys) mask = mask or RESOLUTION
            if ("fps" in keys) mask = mask or FPS
            if ("path" in keys) mask = mask or PATH
            if ("extension" in keys) mask = mask or EXTENSION
            return FileFieldConfig(mask)
        }

        fun keys(config: FileFieldConfig): Set<String> = buildSet {
            if (config.mask and NAME != 0) add("name")
            if (config.mask and DURATION != 0) add("duration")
            if (config.mask and SIZE != 0) add("size")
            if (config.mask and DATE != 0) add("date")
            if (config.mask and RESOLUTION != 0) add("resolution")
            if (config.mask and FPS != 0) add("fps")
            if (config.mask and PATH != 0) add("path")
            if (config.mask and EXTENSION != 0) add("extension")
        }
    }
}

@JvmInline
value class FolderFieldConfig(val mask: Int) {
    companion object {
        const val NAME = 1
        const val ITEM_COUNT = 2
        const val VIDEO_COUNT = 4
        const val AUDIO_COUNT = 8
        const val TOTAL_SIZE = 16
        const val NEWEST = 32
        const val PATH = 64
        const val ALL = NAME or ITEM_COUNT or VIDEO_COUNT or AUDIO_COUNT or TOTAL_SIZE or NEWEST or PATH

        fun from(keys: Set<String>): FolderFieldConfig {
            var mask = 0
            if ("name" in keys) mask = mask or NAME
            if ("itemCount" in keys) mask = mask or ITEM_COUNT
            if ("videoCount" in keys) mask = mask or VIDEO_COUNT
            if ("audioCount" in keys) mask = mask or AUDIO_COUNT
            if ("size" in keys) mask = mask or TOTAL_SIZE
            if ("newest" in keys) mask = mask or NEWEST
            if ("path" in keys) mask = mask or PATH
            return FolderFieldConfig(mask)
        }

        fun keys(config: FolderFieldConfig): Set<String> = buildSet {
            if (config.mask and NAME != 0) add("name")
            if (config.mask and ITEM_COUNT != 0) add("itemCount")
            if (config.mask and VIDEO_COUNT != 0) add("videoCount")
            if (config.mask and AUDIO_COUNT != 0) add("audioCount")
            if (config.mask and TOTAL_SIZE != 0) add("size")
            if (config.mask and NEWEST != 0) add("newest")
            if (config.mask and PATH != 0) add("path")
        }
    }
}

data class ViewConfig(
    val viewMode: String = "GRID",
    val layoutMode: String = "COMFORTABLE",
    val sortOrder: String = "TITLE",
    val sortAscending: Boolean = true,
    val fileFields: FileFieldConfig = FileFieldConfig(FileFieldConfig.ALL),
    val folderFields: FolderFieldConfig = FolderFieldConfig(FolderFieldConfig.ALL),
    val displayLengthOverThumbnail: Boolean = false,
    val recognizeNomedia: Boolean = false
)

data class CustomColor(val kind: String, val argb: Long)

data class AppSettings(
    val themeId: String? = null,
    /** Explicit realtime visual engine id (null = legacy theme rendering). */
    val visualEngine: String? = null,
    val customPrimary: Long = 0,
    val customAccent: Long = 0,
    val customBackground: Long = 0,
    val glassDensity: Float = 0f,
    val blurStrength: Float = 0f,
    val neonIntensity: Float = 0f,
    val animationSpeed: Float = 0f,
    val wallpaperUri: String? = null,
    val hiddenFolders: Set<String> = emptySet(),
    /** Persisted SAF tree URI granting access to hidden/dot folders. */
    val hiddenTreeUri: String? = null,
    val showHiddenGlobally: Boolean = false,
    val studyButtonVisible: Boolean = false,
    val studyBiometric: Boolean = false,
    val appIcon: String? = null,
    val backgroundPlay: Boolean = false,
    val resumePlayback: Boolean = false,
    val autoScan: Boolean = true,
    val dynamicAmbiance: Boolean = false,
    val folderFlicker: Boolean = false,
    val sortOrder: String = "TITLE",
    val sortAscending: Boolean = true,
    val decoderMode: String = "AUTO",
    /** Disabled decoder profile ids (empty = all 1000 enabled). */
    val decoderProfilesDisabled: Set<String> = emptySet(),
    /** Decoder Manager quick mode id (AUTO_SMART / HARDWARE / SOFTWARE / LOW_POWER / HIGH_BITRATE). */
    val decoderQuickMode: String = "AUTO_SMART",
    /** 3-dot view mode for the Folders page. */
    val foldersViewMode: String = "LIST",
    /** 3-dot view mode for files / inside-folder / music lists. */
    val filesViewMode: String = "GRID2",
    /** Player orientation mode (AUTO_VIDEO / PORTRAIT / LANDSCAPE / SENSOR). */
    val playerOrientationMode: String = "AUTO_VIDEO",
    val subtitleSize: Float = 0f,
    val subtitleColor: Long = 0,
    val subtitleBackground: Float = 0f,
    val subtitleOutline: Boolean = false,
    val lastScanAt: Long = 0,
    val foldersTabVisible: Boolean = true,
    val musicTabVisible: Boolean = true,
    val listsTabVisible: Boolean = true,
    val hideFromHomeOnly: Boolean = false,
    val trulyHidden: Boolean = false,
    val requireUnhideBiometric: Boolean = false,
    val glassEnabled: Boolean = true,
    val neonAccent: Boolean = true,
    val reduceMotion: Boolean = false,
    val wallpaperMode: String = "NONE",
    val density: Float = 1f,
    val customAppTitle: String? = null,
    val folderColors: Map<String, Long> = emptyMap(),
    val deepScanEnabled: Boolean = true,
    val viewMode: String = "GRID",
    val layoutMode: String = "COMFORTABLE",
    val fileFields: FileFieldConfig = FileFieldConfig(FileFieldConfig.ALL),
    val folderFields: FolderFieldConfig = FolderFieldConfig(FolderFieldConfig.ALL),
    val displayLengthOverThumbnail: Boolean = false,
    val recognizeNomedia: Boolean = false,
    /** JSON of per-element A-Z customization for the 3 custom themes. */
    val elementConfigJson: String = "",
    /** Naughty theme: show a different bundled image background per page. */
    val naughtyPageBg: Boolean = true,
    /** Naughty theme folder icon imagery: OFF / VARIED / FIXED. */
    val naughtyFolderMode: String = "VARIED",
    /** Naughty theme gallery image used when mode == FIXED. */
    val naughtyFolderFixed: Int = 1,
    /** Naughty theme per-folder gallery image overrides (path -> index). */
    val naughtyFolderIcons: Map<String, Int> = emptyMap(),
    /** JSON of per-theme extra settings (animation/touch/glass/ambiance knobs). */
    val themeExtrasJson: String = "",
) {
    fun toViewConfig() = ViewConfig(
        viewMode, layoutMode, sortOrder, sortAscending, fileFields, folderFields,
        displayLengthOverThumbnail, recognizeNomedia
    )
}
