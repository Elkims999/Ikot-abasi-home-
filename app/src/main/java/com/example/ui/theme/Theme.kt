package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

enum class ThemeMode(val value: String, val label: String) {
    AUTO("auto", "Auto"),
    LIGHT("light", "Light"),
    DARK("dark", "Dark");

    companion object {
        fun fromRaw(raw: String): ThemeMode =
            entries.firstOrNull { it.value == raw } ?: AUTO
    }
}

@Immutable
data class IkotGlassTokens(
    val isDark: Boolean = false,
    val glassFill: Color = LightGlassFill,
    val glassFillElevated: Color = LightGlassFillElevated,
    val glassHighlight: Color = LightGlassHighlight,
    val glassBorder: Color = LightGlassBorder,
    val hairline: Color = SilverHairline,
    val badgeBg: Color = Obsidian,
    val badgeFg: Color = PureWhite,
    val scrim: Color = Color(0x88000000)
)

val LocalIkotGlassTokens = staticCompositionLocalOf { IkotGlassTokens() }
val LocalReducedMotion = staticCompositionLocalOf { false }

private val IkotDarkColorScheme = darkColorScheme(
    primary = PureWhite,
    onPrimary = PureBlack,
    primaryContainer = ElevatedCharcoal,
    onPrimaryContainer = PureWhite,
    secondary = AshGrey,
    onSecondary = PureBlack,
    secondaryContainer = CharcoalSurface,
    onSecondaryContainer = MistGrey,
    tertiary = MistGrey,
    onTertiary = PureBlack,
    background = Obsidian,
    onBackground = PureWhite,
    surface = DeepCharcoal,
    onSurface = PureWhite,
    surfaceVariant = CharcoalSurface,
    onSurfaceVariant = AshGrey,
    outline = DarkHairline,
    outlineVariant = SlateGrey,
    error = PureWhite,
    onError = PureBlack,
    errorContainer = ElevatedCharcoal,
    onErrorContainer = PureWhite
)

private val IkotLightColorScheme = lightColorScheme(
    primary = Obsidian,
    onPrimary = PureWhite,
    primaryContainer = MistGrey,
    onPrimaryContainer = PureBlack,
    secondary = Graphite,
    onSecondary = PureWhite,
    secondaryContainer = Alabaster,
    onSecondaryContainer = Obsidian,
    tertiary = SlateGrey,
    onTertiary = PureWhite,
    background = Alabaster,
    onBackground = Obsidian,
    surface = LightSurface,
    onSurface = Obsidian,
    surfaceVariant = MistGrey,
    onSurfaceVariant = Graphite,
    outline = SilverHairline,
    outlineVariant = Graphite,
    error = PureBlack,
    onError = PureWhite,
    errorContainer = MistGrey,
    onErrorContainer = PureBlack
)

val IkotShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(30.dp)
)

@Composable
fun IkotHomesTheme(
    themeMode: ThemeMode = ThemeMode.AUTO,
    reducedMotion: Boolean = false,
    highContrast: Boolean = false,
    content: @Composable () -> Unit
) {
    val systemDark = isSystemInDarkTheme()
    val useDark = when (themeMode) {
        ThemeMode.AUTO -> systemDark
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }

    val colorScheme = if (useDark) {
        if (highContrast) IkotDarkColorScheme.copy(
            background = PureBlack,
            surface = PureBlack,
            outline = PureWhite
        ) else IkotDarkColorScheme
    } else {
        if (highContrast) IkotLightColorScheme.copy(
            background = PureWhite,
            surface = PureWhite,
            outline = PureBlack
        ) else IkotLightColorScheme
    }

    val glassTokens = if (useDark) {
        IkotGlassTokens(
            isDark = true,
            glassFill = if (highContrast) CharcoalSurface else DarkGlassFill,
            glassFillElevated = if (highContrast) ElevatedCharcoal else DarkGlassFillElevated,
            glassHighlight = DarkGlassHighlight,
            glassBorder = if (highContrast) PureWhite.copy(alpha = 0.6f) else DarkGlassBorder,
            hairline = if (highContrast) PureWhite.copy(alpha = 0.5f) else DarkHairline,
            badgeBg = PureWhite,
            badgeFg = PureBlack
        )
    } else {
        IkotGlassTokens(
            isDark = false,
            glassFill = if (highContrast) PureWhite else LightGlassFill,
            glassFillElevated = if (highContrast) PureWhite else LightGlassFillElevated,
            glassHighlight = LightGlassHighlight,
            glassBorder = if (highContrast) PureBlack.copy(alpha = 0.5f) else LightGlassBorder,
            hairline = if (highContrast) PureBlack.copy(alpha = 0.4f) else SilverHairline,
            badgeBg = Obsidian,
            badgeFg = PureWhite
        )
    }

    CompositionLocalProvider(
        LocalIkotGlassTokens provides glassTokens,
        LocalReducedMotion provides reducedMotion
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = IkotTypography,
            shapes = IkotShapes,
            content = content
        )
    }
}
