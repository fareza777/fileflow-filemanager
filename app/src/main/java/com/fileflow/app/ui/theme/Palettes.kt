package com.fileflow.app.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import com.fileflow.app.data.prefs.ColorTheme

/** The action colour and the neutral swatch, for the palette bands in Settings. */
data class PaletteColors(val primary: Color, val secondary: Color, val tertiary: Color)

private class PaletteSeed(val primary: Color)

private val Cobalt = Color(0xFF2442D8)
private val Petrol = Color(0xFF0F5C5C)
private val Forest = Color(0xFF2F6D46)
private val Oxide = Color(0xFFB23A2B)
private val Plum = Color(0xFF7A3E6E)
private val Ochre = Color(0xFF8A6A2F)

private val Seeds: Map<ColorTheme, PaletteSeed> = mapOf(
    ColorTheme.DEFAULT to PaletteSeed(Cobalt),
    ColorTheme.OCEAN to PaletteSeed(Petrol),
    ColorTheme.FOREST to PaletteSeed(Forest),
    ColorTheme.SUNSET to PaletteSeed(Oxide),
    ColorTheme.BERRY to PaletteSeed(Plum),
    ColorTheme.SAND to PaletteSeed(Ochre),
)

// The neutral ramp never moves with the accent. That is what makes six palettes
// feel like one product instead of six themes.
private val StoneCanvas = Color(0xFFEDECE7)
private val StoneRaised = Color(0xFFFAF9F5)
private val StoneLow = Color(0xFFF4F2ED)
private val StoneHigh = Color(0xFFE7E5DE)
private val StoneHighest = Color(0xFFE2E0D9)
private val Ink = Color(0xFF141517)
private val Muted = Color(0xFF5D6167)
private val Rule = Color(0xFFD4D2CA)

private val Graphite = Color(0xFF0F1112)
private val GraphiteLowest = Color(0xFF0B0D0E)
private val GraphiteLow = Color(0xFF141719)
private val GraphiteHigh = Color(0xFF1E2225)
private val GraphiteHighest = Color(0xFF262B2F)
private val Chalk = Color(0xFFE9E7E1)
private val DarkMuted = Color(0xFF9A9EA3)
private val DarkRule = Color(0xFF2A2E31)

private val NeutralSecondary = Color(0xFF5D6167)
private val NeutralSecondaryDark = Color(0xFF9A9EA3)
private val WarmTertiary = Color(0xFF8A6A2F)
private val WarmTertiaryDark = Color(0xFFC5A05B)

private val cache = mutableMapOf<Pair<ColorTheme, Boolean>, ColorScheme>()

/**
 * The scheme for a palette, or null for wallpaper colours, which the platform
 * derives and [FileFlowTheme] then re-brands with the same neutral ramp.
 */
fun paletteScheme(theme: ColorTheme, dark: Boolean): ColorScheme? {
    val seed = Seeds[theme] ?: return null
    return cache.getOrPut(theme to dark) {
        if (dark) darkScheme(seed) else lightScheme(seed)
    }
}

/** The three bands Settings draws for a palette. */
fun paletteColors(theme: ColorTheme): PaletteColors? = Seeds[theme]?.let {
    PaletteColors(it.primary, Color(0xFF5D6167), Ink)
}

private fun blend(from: Color, to: Color, amount: Float): Color = Color(
    red = from.red + (to.red - from.red) * amount,
    green = from.green + (to.green - from.green) * amount,
    blue = from.blue + (to.blue - from.blue) * amount,
)

private fun contentOn(color: Color): Color =
    if (color.luminance() > 0.179f) Ink else Color.White

private fun lightScheme(seed: PaletteSeed): ColorScheme = lightColorScheme(
    primary = seed.primary,
    onPrimary = contentOn(seed.primary),
    primaryContainer = blend(StoneRaised, seed.primary, 0.14f),
    onPrimaryContainer = blend(seed.primary, Color.Black, 0.62f),
    secondary = NeutralSecondary,
    onSecondary = Color.White,
    secondaryContainer = StoneHighest,
    onSecondaryContainer = Ink,
    tertiary = WarmTertiary,
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFF0E4C9),
    onTertiaryContainer = Color(0xFF2B210C),
    background = StoneCanvas,
    onBackground = Ink,
    surface = StoneCanvas,
    onSurface = Ink,
    surfaceVariant = StoneHighest,
    onSurfaceVariant = Muted,
    surfaceContainerLowest = StoneRaised,
    surfaceContainerLow = StoneLow,
    surfaceContainer = StoneCanvas,
    surfaceContainerHigh = StoneHigh,
    surfaceContainerHighest = StoneHighest,
    outline = Color(0xFF767A80),
    outlineVariant = Rule,
    inverseSurface = Graphite,
    inverseOnSurface = Chalk,
    inversePrimary = blend(seed.primary, Color.White, 0.55f),
    surfaceTint = seed.primary,
    scrim = Color.Black,
    error = ErrorLight,
    onError = OnErrorLight,
    errorContainer = ErrorContainerLight,
    onErrorContainer = OnErrorContainerLight,
)

private fun darkScheme(seed: PaletteSeed): ColorScheme = darkColorScheme(
    primary = blend(seed.primary, Color.White, 0.55f),
    onPrimary = blend(seed.primary, Color.Black, 0.78f),
    primaryContainer = blend(Graphite, seed.primary, 0.30f),
    onPrimaryContainer = blend(seed.primary, Color.White, 0.72f),
    secondary = NeutralSecondaryDark,
    onSecondary = Graphite,
    secondaryContainer = GraphiteHighest,
    onSecondaryContainer = Chalk,
    tertiary = WarmTertiaryDark,
    onTertiary = Color(0xFF2B210C),
    tertiaryContainer = Color(0xFF3A2E12),
    onTertiaryContainer = Color(0xFFF0DCA8),
    background = Graphite,
    onBackground = Chalk,
    surface = Graphite,
    onSurface = Chalk,
    surfaceVariant = GraphiteHighest,
    onSurfaceVariant = DarkMuted,
    surfaceContainerLowest = GraphiteLowest,
    surfaceContainerLow = GraphiteLow,
    surfaceContainer = GraphiteHigh,
    surfaceContainerHigh = GraphiteHighest,
    surfaceContainerHighest = Color(0xFF2E3337),
    outline = Color(0xFF8A9099),
    outlineVariant = DarkRule,
    inverseSurface = Chalk,
    inverseOnSurface = Graphite,
    inversePrimary = seed.primary,
    surfaceTint = blend(seed.primary, Color.White, 0.55f),
    scrim = Color.Black,
    error = ErrorDark,
    onError = OnErrorDark,
    errorContainer = ErrorContainerDark,
    onErrorContainer = OnErrorContainerDark,
)

/**
 * Wallpaper colours keep their accent but adopt the app's neutral ramp, so a
 * Material You phone still looks like FileFlow rather than like every other
 * Android app.
 */
fun brandedDynamic(scheme: ColorScheme, dark: Boolean): ColorScheme = if (dark) {
    scheme.copy(
        background = Graphite,
        onBackground = Chalk,
        surface = Graphite,
        onSurface = Chalk,
        surfaceVariant = GraphiteHighest,
        onSurfaceVariant = DarkMuted,
        surfaceContainerLowest = GraphiteLowest,
        surfaceContainerLow = GraphiteLow,
        surfaceContainer = GraphiteHigh,
        surfaceContainerHigh = GraphiteHighest,
        surfaceContainerHighest = Color(0xFF2E3337),
        outline = Color(0xFF8A9099),
        outlineVariant = DarkRule,
        inverseSurface = Chalk,
        inverseOnSurface = Graphite,
        error = ErrorDark,
        onError = OnErrorDark,
        errorContainer = ErrorContainerDark,
        onErrorContainer = OnErrorContainerDark,
    )
} else {
    scheme.copy(
        background = StoneCanvas,
        onBackground = Ink,
        surface = StoneCanvas,
        onSurface = Ink,
        surfaceVariant = StoneHighest,
        onSurfaceVariant = Muted,
        surfaceContainerLowest = StoneRaised,
        surfaceContainerLow = StoneLow,
        surfaceContainer = StoneCanvas,
        surfaceContainerHigh = StoneHigh,
        surfaceContainerHighest = StoneHighest,
        outline = Color(0xFF767A80),
        outlineVariant = Rule,
        inverseSurface = Graphite,
        inverseOnSurface = Chalk,
        error = ErrorLight,
        onError = OnErrorLight,
        errorContainer = ErrorContainerLight,
        onErrorContainer = OnErrorContainerLight,
    )
}
