package com.sajanrana.mrplayer.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.sajanrana.mrplayer.data.repository.AppSettings

enum class ThemeFamily { MIDNIGHT, GLASS, NEON, MATTE, LIQUID, AMBIANCE, FOLDER, CUSTOM, CYCLE, ONLINE }

data class ThemeSpec(
    val id: String,
    val name: String,
    val family: ThemeFamily,
    val primary: Long,
    val accent: Long,
    val surface: Long,
    val background: Long,
    val animated: Boolean = false,
    val onlinePack: Boolean = false,
    /** Light daylight theme (uses a light Material color scheme). */
    val light: Boolean = false
)

data class ResolvedTheme(
    val spec: ThemeSpec,
    val primary: Color,
    val accent: Color,
    val surface: Color,
    val background: Color,
    val onPrimary: Color,
    val onSurface: Color,
    /** Text color on the app background (may differ from surface with custom colors). */
    val onBackground: Color = Color.White,
    val glassEnabled: Boolean,
    val glassDensity: Float,
    val neonAccent: Boolean,
    val neonIntensity: Float,
    val blurStrength: Float,
    val animationSpeed: Float,
    val reduceMotion: Boolean,
    val density: Float,
    /** Per-element A-Z customization for the three inbuilt custom themes. */
    val elementStyles: Map<String, ElementStyle> = emptyMap(),
    /** Naughty theme page backgrounds (different bundled image per page). */
    val naughtyPageBg: Boolean = true,
    /** Naughty theme folder icon imagery: OFF / VARIED / FIXED. */
    val naughtyFolderMode: String = "VARIED",
    /** Gallery image index used when naughtyFolderMode == FIXED. */
    val naughtyFolderFixed: Int = 1,
    /** Per-folder gallery image overrides (path -> gallery index). */
    val naughtyFolderIcons: Map<String, Int> = emptyMap(),
    /** Per-theme extra knobs (animation type, touch effect, glass background, ambiance strength). */
    val themeExtras: Map<String, Any> = emptyMap(),
    /** Global "folder flicker" toggle from Admin (animated folder icons in any theme). */
    val folderFlicker: Boolean = false,
    /** In-app wallpaper image uri (picked in Settings → Wallpaper), null = none. */
    val wallpaperUri: String? = null,
    /** Wallpaper scaling: FIT or "FILL" (crop). */
    val wallpaperMode: String = "NONE",
    /** Per-folder icon color overrides (path -> ARGB) for the Folder theme. */
    val folderColors: Map<String, Long> = emptyMap(),
    /** Explicit realtime visual engine (null = legacy theme rendering). */
    val visualEngine: VisualEngine? = null,
    /** Engine the selector should highlight (explicit engine or best match for the theme). */
    val engineForDisplay: VisualEngine = VisualEngine.OBSIDIAN_CLEAN,
    /** Engine-derived corner radius token used by rows/cards/nav. */
    val cornerRadius: androidx.compose.ui.unit.Dp = 12.dp
)

private fun rgb(argb: Long): Color = Color(argb)

/** Linear blend of two ARGB colors. */
private fun mix(a: Long, b: Long, t: Float): Long {
    val tt = t.coerceIn(0f, 1f)
    val ar = (a shr 16 and 0xFF); val ag = (a shr 8 and 0xFF); val ab = (a and 0xFF)
    val br = (b shr 16 and 0xFF); val bg = (b shr 8 and 0xFF); val bb = (b and 0xFF)
    val r = (ar + (br - ar) * tt).toInt().coerceIn(0, 255)
    val g = (ag + (bg - ag) * tt).toInt().coerceIn(0, 255)
    val bl = (ab + (bb - ab) * tt).toInt().coerceIn(0, 255)
    return 0xFF000000L or (r.toLong() shl 16) or (g.toLong() shl 8) or bl.toLong()
}

val THEMES: List<ThemeSpec> = listOf(
    ThemeSpec("fully_custom", "Fully Custom", ThemeFamily.CUSTOM, 0xFF607D8B, 0xFFFFFFFF, 0xFF121212, 0xFF000000),
    // --- The three inbuilt custom themes (10-theme system, 3 active now) ---
    // --- Slots 4-7 of the 10-theme system ---
    ThemeSpec("watery_glass", "Liquid Gloss", ThemeFamily.LIQUID, 0xFF14E3EA, 0xFF00E5FF, 0xFF0B2530, 0xFF02121A, animated = true),
    // --- 8 studio inbuilt themes ---
    // Real Liquid Glass — native Compose refraction/glass theme.
    ThemeSpec("real_liquid_glass", "Real Liquid Glass", ThemeFamily.LIQUID, 0xFF8BE7FF, 0xFF7C8CFF, 0xFF102636, 0xFF08131D, animated = true),
    // Lava Hot — isolated theme, drawable-backed, all assets under lava_ember_*
    ThemeSpec("lava_hot", "Lava Hot", ThemeFamily.CUSTOM, 0xFFFF7A00, 0xFFFF3D00, 0xFF140A06, 0xFF050201, animated = true)
)

fun themeById(id: String?): ThemeSpec =
    THEMES.firstOrNull { it.id == id } ?: THEMES.first()

fun resolveTheme(settings: AppSettings, ambient: AmbientColors? = null): ResolvedTheme {
    var spec = themeById(settings.themeId)
    var primary = spec.primary
    var accent = spec.accent
    var surface = spec.surface
    var background = spec.background

    if (settings.customPrimary != 0L) primary = settings.customPrimary
    if (settings.customAccent != 0L) accent = settings.customAccent
    if (settings.customBackground != 0L) background = settings.customBackground

    val useAmbiance = ambient != null && ambient.available &&
        (settings.dynamicAmbiance || spec.id == "ambiance_match") &&
        spec.family != ThemeFamily.CUSTOM && spec.family != ThemeFamily.FOLDER

    if (useAmbiance && ambient != null) {
        val extras = ThemeExtras.forTheme(ThemeExtras.parse(settings.themeExtrasJson), settings.themeId ?: "")
        if (spec.id == "ambiance_match") {
            // Color Ambiance theme: blend the media colors into the palette.
            val strength = (ThemeExtras.double(extras, "strength", 1.5)).coerceIn(0.0, 2.0).toFloat() / 2f
            primary = mix(primary, ambient.primary, strength)
            accent = mix(accent, ambient.accent, strength)
            surface = mix(surface, ambient.surface, strength)
            background = mix(background, ambient.background, strength)
        } else {
            primary = ambient.primary
            accent = ambient.accent
            surface = ambient.surface
            background = ambient.background
        }
    }

    val reduce = settings.reduceMotion
    val elementStyles = stylesForTheme(parseElementConfig(settings.elementConfigJson), settings.themeId ?: "")
    val themeExtras = ThemeExtras.forTheme(ThemeExtras.parse(settings.themeExtrasJson), settings.themeId ?: "")
    val engine = VisualEngine.byId(settings.visualEngine)
    if (engine != null) {
        // Engine tints the surface so the 6 modes are visibly distinct.
        surface = engineSurface(surface, accent, engine)
        background = engineSurface(background, accent, engine)
    }
    // FROSTY GLASS ONLY (reference design): deep blue-grey translucent palette
    // with pale ice-blue accents. Other themes keep their palette untouched.
    val frostyEngine = engine == VisualEngine.FROSTED_GLASS
    val frostyTheme = spec.id == "glass_frosty_custom" || spec.id == "studio_frosted_pro"
    if (frostyEngine || frostyTheme) {
        primary = 0xFF7FB6D9
        accent = 0xFF6AD4EA
        surface = 0xFF5E7E9E
        background = 0xFF425E7A
    }
    return ResolvedTheme(
        spec = spec,
        elementStyles = elementStyles,
        themeExtras = themeExtras,
        naughtyPageBg = settings.naughtyPageBg,
        naughtyFolderMode = settings.naughtyFolderMode,
        naughtyFolderFixed = settings.naughtyFolderFixed,
        naughtyFolderIcons = settings.naughtyFolderIcons,
        primary = rgb(primary),
        accent = rgb(accent),
        surface = rgb(surface),
        background = rgb(background),
        onPrimary = if (isLight(primary)) Color(0xFF000000) else Color(0xFFFFFFFF),
        onSurface = if (isLight(surface)) Color(0xFF000000) else Color(0xFFFFFFFF),
        onBackground = if (isLight(background)) Color(0xFF000000) else Color(0xFFFFFFFF),
        glassEnabled = settings.glassEnabled,
        glassDensity = settings.glassDensity,
        neonAccent = settings.neonAccent,
        neonIntensity = settings.neonIntensity,
        blurStrength = settings.blurStrength,
        animationSpeed = if (reduce) 0f else 2.0f,  // global 0.5x duration (2x speed) per product spec
        reduceMotion = reduce,
        density = settings.density,
        folderFlicker = settings.folderFlicker,
        wallpaperUri = settings.wallpaperUri?.takeIf { it.isNotBlank() },
        wallpaperMode = settings.wallpaperMode,
        folderColors = settings.folderColors,
        visualEngine = engine,
        engineForDisplay = engine ?: VisualEngine.fromTheme(settings.themeId),
        cornerRadius = if (settings.themeId == "lava_hot") 16.dp else when (engine) {
            VisualEngine.OBSIDIAN_CLEAN -> 8.dp
            VisualEngine.FROSTED_GLASS -> 18.dp
            VisualEngine.LIQUID_GLOSS -> 22.dp
            VisualEngine.REAL_LIQUID_GLASS -> 24.dp
            VisualEngine.LAVA_HOT -> 16.dp
            VisualEngine.NEON_GLOW -> 14.dp
            VisualEngine.CUSTOM_LIVE -> 16.dp
            null -> 12.dp
        }
    )
}

private fun isLight(argb: Long): Boolean {
    val r = (argb shr 16) and 0xFF
    val g = (argb shr 8) and 0xFF
    val b = argb and 0xFF
    return (r * 299 + g * 587 + b * 114) / 1000 > 160
}

fun folderThemeColor(base: Color, override: Long?, index: Int): Color {
    if (override != null && override != 0L) return rgb(override)
    val shift = (index % 6) * 0.07f
    return Color(
        red = (base.red + shift).coerceIn(0f, 1f),
        green = (base.green + shift * 0.5f).coerceIn(0f, 1f),
        blue = (base.blue + shift).coerceIn(0f, 1f),
        alpha = base.alpha
    )
}
