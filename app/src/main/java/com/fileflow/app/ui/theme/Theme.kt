package com.fileflow.app.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import com.fileflow.app.data.prefs.ColorTheme
import com.fileflow.app.data.prefs.ThemeMode

private val LightScheme = lightColorScheme(
    primary = PrimaryLight,
    onPrimary = OnPrimaryLight,
    primaryContainer = PrimaryContainerLight,
    onPrimaryContainer = OnPrimaryContainerLight,
    secondary = SecondaryLight,
    onSecondary = OnSecondaryLight,
    secondaryContainer = SecondaryContainerLight,
    onSecondaryContainer = OnSecondaryContainerLight,
    tertiary = TertiaryLight,
    onTertiary = OnTertiaryLight,
    tertiaryContainer = TertiaryContainerLight,
    onTertiaryContainer = OnTertiaryContainerLight,
    background = BackgroundLight,
    onBackground = OnBackgroundLight,
    surface = SurfaceLight,
    onSurface = OnSurfaceLight,
    surfaceVariant = SurfaceVariantLight,
    onSurfaceVariant = OnSurfaceVariantLight,
    surfaceContainerLowest = SurfaceContainerLowestLight,
    surfaceContainerLow = SurfaceContainerLowLight,
    surfaceContainer = SurfaceContainerLight,
    surfaceContainerHigh = SurfaceContainerHighLight,
    surfaceContainerHighest = SurfaceContainerHighestLight,
    outline = OutlineLight,
    outlineVariant = OutlineVariantLight,
    error = ErrorLight,
    onError = OnErrorLight,
    errorContainer = ErrorContainerLight,
    onErrorContainer = OnErrorContainerLight,
)

private val DarkScheme = darkColorScheme(
    primary = PrimaryDark,
    onPrimary = OnPrimaryDark,
    primaryContainer = PrimaryContainerDark,
    onPrimaryContainer = OnPrimaryContainerDark,
    secondary = SecondaryDark,
    onSecondary = OnSecondaryDark,
    secondaryContainer = SecondaryContainerDark,
    onSecondaryContainer = OnSecondaryContainerDark,
    tertiary = TertiaryDark,
    onTertiary = OnTertiaryDark,
    tertiaryContainer = TertiaryContainerDark,
    onTertiaryContainer = OnTertiaryContainerDark,
    background = BackgroundDark,
    onBackground = OnBackgroundDark,
    surface = SurfaceDark,
    onSurface = OnSurfaceDark,
    surfaceVariant = SurfaceVariantDark,
    onSurfaceVariant = OnSurfaceVariantDark,
    surfaceContainerLowest = SurfaceContainerLowestDark,
    surfaceContainerLow = SurfaceContainerLowDark,
    surfaceContainer = SurfaceContainerDark,
    surfaceContainerHigh = SurfaceContainerHighDark,
    surfaceContainerHighest = SurfaceContainerHighestDark,
    outline = OutlineDark,
    outlineVariant = OutlineVariantDark,
    error = ErrorDark,
    onError = OnErrorDark,
    errorContainer = ErrorContainerDark,
    onErrorContainer = OnErrorContainerDark,
)

@Immutable
data class DockColors(
    val background: Color,
    val content: Color,
    val muted: Color,
    val rule: Color,
)

val LocalMonoFamily = staticCompositionLocalOf<FontFamily> { FontFamily.Monospace }
val LocalIsDark = staticCompositionLocalOf { false }
val LocalDockColors = staticCompositionLocalOf {
    DockColors(
        background = Color(0xFF141517),
        content = Color(0xFFEDECE7),
        muted = Color(0xFF8B9298),
        rule = Color(0xFF2A2E31),
    )
}

@Composable
fun FileFlowTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    colorTheme: ColorTheme = ColorTheme.DEFAULT,
    // Defaults to the platform family; the provider swaps it in once loaded.
    fontFamily: FontFamily = FontFamily.Default,
    monoFamily: FontFamily = FontFamily.Monospace,
    content: @Composable () -> Unit,
) {
    val dark = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }
    val context = LocalContext.current
    val wallpaper = colorTheme == ColorTheme.DYNAMIC && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    val scheme = when {
        wallpaper -> brandedDynamic(
            if (dark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context),
            dark,
        )
        else -> paletteScheme(colorTheme, dark) ?: if (dark) DarkScheme else LightScheme
    }

    val accents = if (dark) DarkAccents else LightAccents
    val dock = if (dark) {
        DockColors(
            background = Color(0xFF141719),
            content = Color(0xFFE9E7E1),
            muted = Color(0xFF777D84),
            rule = Color(0xFF2A2E31),
        )
    } else {
        DockColors(
            background = Color(0xFF141517),
            content = Color(0xFFEDECE7),
            muted = Color(0xFF8B9298),
            rule = Color(0xFF2A2E31),
        )
    }

    MaterialTheme(
        colorScheme = scheme,
        typography = remember(fontFamily) { fileFlowTypography(fontFamily) },
        shapes = FileFlowShapes,
    ) {
        CompositionLocalProvider(
            LocalAccents provides accents,
            LocalMonoFamily provides monoFamily,
            LocalIsDark provides dark,
            LocalDockColors provides dock,
            content = content,
        )
    }
}
