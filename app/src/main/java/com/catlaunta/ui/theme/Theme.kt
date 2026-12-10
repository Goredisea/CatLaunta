package com.catlaunta.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

@Immutable
data class LauncherPalette(
    val isLight: Boolean,
    val text: Color,
    val secondary: Color,
    val tertiary: Color,
    val scrim: Color,
    val sheet: Color,
    val sheetBorder: Color,
    val accent: Color,
    val rowPressed: Color,
    val shadow: Color,
    val glass: Color,
)

private val DarkPalette = LauncherPalette(
    isLight = false,
    text = Color(0xFFF7F8FA),
    secondary = Color(0xCCF7F8FA),
    tertiary = Color(0x8AF7F8FA),
    scrim = Color(0xFF000000),
    sheet = Color(0xFF14181E),
    sheetBorder = Color(0x1FFFFFFF),
    accent = Color(0xFF8BD0FF),
    rowPressed = Color(0x16FFFFFF),
    shadow = Color(0xB3000000),
    glass = Color(0x1FFFFFFF),
)

private val LightPalette = LauncherPalette(
    isLight = true,
    text = Color(0xFF0E1116),
    secondary = Color(0xB30E1116),
    tertiary = Color(0x800E1116),
    scrim = Color(0xFFFFFFFF),
    sheet = Color(0xFFF4F6F8),
    sheetBorder = Color(0x14000000),
    accent = Color(0xFF0B6BCB),
    rowPressed = Color(0x14000000),
    shadow = Color(0xB3FFFFFF),
    glass = Color(0x38FFFFFF),
)

val LocalLauncherPalette = staticCompositionLocalOf { DarkPalette }

fun launcherPalette(light: Boolean): LauncherPalette =
    if (light) LightPalette else DarkPalette

@Composable
fun CatLauntaTheme(
    light: Boolean = false,
    content: @Composable () -> Unit,
) {
    val palette = launcherPalette(light)
    val scheme = if (light) {
        lightColorScheme(
            primary = palette.accent,
            onPrimary = Color.White,
            background = Color.Transparent,
            onBackground = palette.text,
            surface = palette.sheet,
            onSurface = palette.text,
            surfaceVariant = Color(0xFFE6E9ED),
            onSurfaceVariant = palette.secondary,
        )
    } else {
        darkColorScheme(
            primary = palette.accent,
            onPrimary = Color(0xFF04243A),
            background = Color.Transparent,
            onBackground = palette.text,
            surface = palette.sheet,
            onSurface = palette.text,
            surfaceVariant = Color(0xFF232A31),
            onSurfaceVariant = palette.secondary,
        )
    }

    CompositionLocalProvider(LocalLauncherPalette provides palette) {
        MaterialTheme(
            colorScheme = scheme,
            content = content,
        )
    }
}
