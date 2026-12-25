package com.sajanrana.mrplayer.ui.theme
import androidx.compose.material3.LocalContentColor

import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sajanrana.mrplayer.theme.ResolvedTheme
import com.sajanrana.mrplayer.theme.ThemeBackdrop
import com.sajanrana.mrplayer.theme.isFrostyGlass
import com.sajanrana.mrplayer.theme.isLiquidGloss
import com.sajanrana.mrplayer.theme.isNeonGlow
import com.sajanrana.mrplayer.theme.isLavaHot
import com.sajanrana.mrplayer.theme.isRealLiquidGlass
import com.sajanrana.mrplayer.theme.LavaText
import com.sajanrana.mrplayer.theme.LavaMuted
import com.sajanrana.mrplayer.theme.VisualEngine

val LocalResolvedTheme = compositionLocalOf<ResolvedTheme> {
    error("ResolvedTheme not provided")
}

/** Design tokens: tuned type scale (tight display tracking, readable body). */
private fun mrTypography(): Typography {
    val base = Typography()
    return base.copy(
        headlineLarge = base.headlineLarge.copy(
            fontWeight = FontWeight.SemiBold, letterSpacing = (-0.5).sp
        ),
        headlineMedium = base.headlineMedium.copy(
            fontWeight = FontWeight.SemiBold, letterSpacing = (-0.4).sp
        ),
        titleLarge = base.titleLarge.copy(
            fontWeight = FontWeight.SemiBold, letterSpacing = (-0.2).sp
        ),
        titleMedium = base.titleMedium.copy(
            fontWeight = FontWeight.Medium, letterSpacing = 0.1.sp
        ),
        bodyLarge = base.bodyLarge.copy(letterSpacing = 0.1.sp),
        bodyMedium = base.bodyMedium.copy(letterSpacing = 0.15.sp),
        bodySmall = base.bodySmall.copy(letterSpacing = 0.2.sp),
        labelLarge = base.labelLarge.copy(fontWeight = FontWeight.Medium),
        labelMedium = base.labelMedium.copy(letterSpacing = 0.4.sp)
    )
}

/** Design tokens: engine-derived shape scale (sharp obsidian → fluid liquid). */
private fun mrShapes(corner: androidx.compose.ui.unit.Dp): Shapes = Shapes(
    extraSmall = RoundedCornerShape((corner * 0.5f).coerceAtLeast(4.dp)),
    small = RoundedCornerShape(corner),
    medium = RoundedCornerShape(corner + 4.dp),
    large = RoundedCornerShape(corner + 8.dp),
    extraLarge = RoundedCornerShape(corner + 14.dp)
)

@Composable
fun MrPlayerTheme(
    theme: ResolvedTheme,
    content: @Composable () -> Unit
) {
    val colors = darkColorScheme(
        primary = theme.primary,
        onPrimary = theme.onPrimary,
        primaryContainer = theme.primary.copy(alpha = 0.22f),
        onPrimaryContainer = theme.primary,
        secondary = theme.accent,
        onSecondary = theme.onPrimary,
        secondaryContainer = theme.accent.copy(alpha = 0.22f),
        onSecondaryContainer = theme.accent,
        tertiary = theme.accent,
        onTertiary = theme.onPrimary,
        surface = theme.surface,
        onSurface = theme.onSurface,
        surfaceVariant = theme.surface,
        onSurfaceVariant = theme.onSurface.copy(alpha = 0.75f),
        surfaceContainerLowest = theme.background,
        surfaceContainerLow = theme.background,
        surfaceContainer = theme.surface,
        surfaceContainerHigh = theme.surface,
        surfaceContainerHighest = theme.surface,
        background = theme.background,
        onBackground = theme.onBackground,
        outline = theme.onSurface.copy(alpha = 0.4f),
        outlineVariant = theme.onSurface.copy(alpha = 0.2f),
        error = Color(0xFFCF6679)
    )
    // Daylight themes (e.g. Arctic Slate Light) override the dark scheme roles.
    val frosty = theme.isFrostyGlass()
    val liquid = theme.isLiquidGloss()
    val neon = theme.isNeonGlow()
    val lava = theme.isLavaHot()
    val scheme = if (frosty) {
        // Reference frosty roles: white text on translucent blue-grey glass.
        colors.copy(
            primary = theme.primary,
            onPrimary = Color.White,
            secondary = theme.accent,
            onSecondary = Color.White,
            background = theme.background,
            onBackground = Color.White,
            surface = theme.surface.copy(alpha = 0.42f),
            onSurface = Color.White,
            surfaceVariant = theme.surface.copy(alpha = 0.30f),
            onSurfaceVariant = Color.White.copy(alpha = 0.82f),
            surfaceContainerLowest = theme.background.copy(alpha = 0.30f),
            surfaceContainerLow = theme.background.copy(alpha = 0.38f),
            surfaceContainer = theme.surface.copy(alpha = 0.42f),
            surfaceContainerHigh = theme.surface.copy(alpha = 0.50f),
            surfaceContainerHighest = theme.surface.copy(alpha = 0.58f),
            outline = Color(0xFFBFE6F7).copy(alpha = 0.55f),
            outlineVariant = Color(0xFFBFE6F7).copy(alpha = 0.28f)
        )
    } else if (liquid) {
        // Liquid Gloss: white titles + aqua metadata on translucent teal gel.
        colors.copy(
            primary = theme.primary,
            onPrimary = Color.White,
            secondary = theme.accent,
            onSecondary = Color.White,
            background = theme.background,
            onBackground = Color.White,
            surface = theme.surface.copy(alpha = 0.55f),
            onSurface = Color.White,
            surfaceVariant = theme.surface.copy(alpha = 0.45f),
            onSurfaceVariant = Color(0xFFB2EBF2),
            surfaceContainerLowest = theme.background.copy(alpha = 0.32f),
            surfaceContainerLow = theme.background.copy(alpha = 0.40f),
            surfaceContainer = theme.surface.copy(alpha = 0.52f),
            surfaceContainerHigh = theme.surface.copy(alpha = 0.60f),
            surfaceContainerHighest = theme.surface.copy(alpha = 0.68f),
            outline = Color(0xFF14E3EA).copy(alpha = 0.60f),
            outlineVariant = Color(0xFFB2EBF2).copy(alpha = 0.30f)
        )
    } else if (neon) {
        // Neon Glow: crisp white text on dark obsidian glass with cyan rim.
        colors.copy(
            primary = Color(0xFF00F0FF),
            onPrimary = Color.Black,
            secondary = Color(0xFFFF1E9E),
            onSecondary = Color.White,
            background = theme.background,
            onBackground = Color.White,
            surface = theme.surface.copy(alpha = 0.82f),
            onSurface = Color.White,
            surfaceVariant = theme.surface.copy(alpha = 0.72f),
            onSurfaceVariant = Color(0xFFB9E9F2),
            surfaceContainerLowest = theme.background.copy(alpha = 0.55f),
            surfaceContainerLow = theme.background.copy(alpha = 0.62f),
            surfaceContainer = theme.surface.copy(alpha = 0.82f),
            surfaceContainerHigh = theme.surface.copy(alpha = 0.88f),
            surfaceContainerHighest = theme.surface.copy(alpha = 0.92f),
            outline = Color(0xFF00F0FF).copy(alpha = 0.70f),
            outlineVariant = Color(0xFFFF1E9E).copy(alpha = 0.30f)
        )
    } else if (lava) {
        // Lava Hot: warm white text on basalt, molten orange accents.
        colors.copy(
            primary = Color(0xFFFF7A00),
            onPrimary = Color.Black,
            secondary = Color(0xFFFF3D00),
            onSecondary = Color.White,
            background = theme.background,
            onBackground = LavaText,
            surface = theme.surface.copy(alpha = 0.88f),
            onSurface = LavaText,
            surfaceVariant = theme.surface.copy(alpha = 0.78f),
            onSurfaceVariant = LavaMuted,
            surfaceContainerLowest = theme.background.copy(alpha = 0.55f),
            surfaceContainerLow = theme.background.copy(alpha = 0.65f),
            surfaceContainer = theme.surface.copy(alpha = 0.88f),
            surfaceContainerHigh = theme.surface.copy(alpha = 0.92f),
            surfaceContainerHighest = theme.surface.copy(alpha = 0.96f),
            outline = Color(0xFFFF7A00).copy(alpha = 0.70f),
            outlineVariant = Color(0xFFFF3D00).copy(alpha = 0.35f)
        )
    } else if (theme.spec.light) colors.copy(
        background = theme.background,
        onBackground = theme.onBackground,
        surface = theme.surface,
        onSurface = theme.onSurface,
        surfaceVariant = theme.surface,
        onSurfaceVariant = theme.onSurface.copy(alpha = 0.75f),
        surfaceContainerLowest = theme.background,
        surfaceContainerLow = theme.background,
        surfaceContainer = theme.surface,
        surfaceContainerHigh = theme.surface,
        surfaceContainerHighest = theme.surface,
        outline = theme.onSurface.copy(alpha = 0.4f),
        outlineVariant = theme.onSurface.copy(alpha = 0.2f)
    ) else colors
    // Scale the SYSTEM density/fontScale by the user's density factor.
    // Providing an absolute Density(1.0f) would make 1dp = 1px and shrink
    // the whole UI on high-density screens.
    val systemDensity = LocalDensity.current
    val factor = theme.density.coerceIn(0.75f, 1.5f)
    val engine = theme.visualEngine
    val corner = theme.cornerRadius
    CompositionLocalProvider(
        LocalResolvedTheme provides theme,
        LocalDensity provides Density(
            systemDensity.density * factor,
            systemDensity.fontScale
        ),
        LocalIndication provides ripple(
            color = when (engine) {
                VisualEngine.NEON_GLOW, VisualEngine.CUSTOM_LIVE ->
                    theme.accent.copy(alpha = 0.45f)
                VisualEngine.FROSTED_GLASS, VisualEngine.LIQUID_GLOSS, VisualEngine.LAVA_HOT ->
                    Color.White.copy(alpha = 0.30f)
                else -> theme.accent.copy(alpha = 0.25f)
            }
        )
    ) {
        MaterialTheme(
            colorScheme = scheme,
            typography = mrTypography(),
            shapes = mrShapes(corner)
        ) {
            // One ambient environment behind every screen (all 32 themes).
            // PNG-backed themes (Frosty / Liquid / Neon) draw their own
            // route-aware backdrop in MrPlayerRoot, so the gradient layer is
            // skipped here — otherwise two backdrops stack and muddy the glow.
            Box(Modifier.fillMaxSize()) {
                if (!theme.isFrostyGlass() && !theme.isLiquidGloss() &&
                    !theme.isNeonGlow() && !theme.isLavaHot() && !theme.isRealLiquidGlass()
                ) {
                    ThemeBackdrop(theme)
                }
                // Keep content() in a stable composition slot so theme switches
                // don't reset navigation/back stack (structural identity preserved).
                val contentColor = if (lava) LavaText else LocalContentColor.current
                CompositionLocalProvider(LocalContentColor provides contentColor) {
                    content()
                }
            }
        }
    }
}
