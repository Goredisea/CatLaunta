package com.catlaunta.ui.theme

import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.catlaunta.model.LauncherColorPreset
import com.catlaunta.model.LauncherSettings

@Immutable
data class LauncherPalette(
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
    val pinkAccent: Color,
    val cyanAccent: Color,
)

/** The exact retro drop shadow used by every text in the launcher. */
val LauncherShadow = Shadow(
    color = Color.Black.copy(alpha = 0.65f),
    offset = Offset(3f, 3f),
    blurRadius = 4f,
)

fun LauncherColorPreset.color(): Color = Color(argb)

fun launcherPalette(preset: LauncherColorPreset): LauncherPalette {
    val text = preset.color()
    return LauncherPalette(
        text = text,
        secondary = text.copy(alpha = 0.82f),
        tertiary = text.copy(alpha = 0.58f),
        scrim = Color.Black,
        sheet = Color(0xFF0E101A),
        sheetBorder = text.copy(alpha = 0.18f),
        accent = text,
        rowPressed = text.copy(alpha = 0.10f),
        shadow = Color.Black.copy(alpha = 0.65f),
        glass = text.copy(alpha = 0.12f),
        pinkAccent = Color(0xFFE588B8),
        cyanAccent = Color(0xFF5CE1E6),
    )
}

val LocalLauncherPalette = staticCompositionLocalOf {
    launcherPalette(LauncherColorPreset.CREAM)
}

/** Global text shadow, or null when the user turned shadows off (More tab). */
val LocalLauncherShadow = staticCompositionLocalOf<Shadow?> { LauncherShadow }

@Composable
fun CatLauntaTheme(
    settings: LauncherSettings,
    content: @Composable () -> Unit,
) {
    val palette = remember(settings.textColorPreset) {
        launcherPalette(settings.textColorPreset)
    }
    val fonts = rememberLauncherFonts(settings)

    val density = LocalDensity.current
    val densityShadow = if (settings.textShadowEnabled) {
        with(density) {
            Shadow(
                color = Color.Black.copy(alpha = 0.85f),
                offset = Offset(1.5.dp.toPx(), 1.5.dp.toPx()),
                blurRadius = 3.dp.toPx(),
            )
        }
    } else {
        null
    }
    val base = TextStyle(
        fontFamily = fonts.body,
        shadow = densityShadow,
    )
    val typography = Typography(
        displayLarge = base.copy(fontSize = 38.sp, lineHeight = 46.sp, fontWeight = FontWeight.Normal),
        displayMedium = base.copy(fontSize = 32.sp, lineHeight = 40.sp),
        displaySmall = base.copy(fontSize = 28.sp, lineHeight = 34.sp),
        headlineLarge = base.copy(fontSize = 26.sp, lineHeight = 32.sp),
        headlineMedium = base.copy(fontSize = 23.sp, lineHeight = 29.sp),
        headlineSmall = base.copy(fontSize = 21.sp, lineHeight = 27.sp),
        titleLarge = base.copy(fontSize = 19.sp, lineHeight = 25.sp),
        titleMedium = base.copy(fontSize = 17.sp, lineHeight = 22.sp),
        titleSmall = base.copy(fontSize = 15.sp, lineHeight = 20.sp),
        bodyLarge = base.copy(fontSize = 18.sp, lineHeight = 24.sp),
        bodyMedium = base.copy(fontSize = 15.sp, lineHeight = 20.sp),
        bodySmall = base.copy(fontSize = 13.sp, lineHeight = 18.sp),
        labelLarge = base.copy(fontSize = 14.sp, lineHeight = 19.sp),
        labelMedium = base.copy(fontSize = 12.sp, lineHeight = 16.sp),
        labelSmall = base.copy(fontSize = 11.sp, lineHeight = 15.sp),
    )

    val scheme = darkColorScheme(
        primary = palette.accent,
        onPrimary = palette.sheet,
        background = Color.Transparent,
        onBackground = palette.text,
        surface = palette.sheet,
        onSurface = palette.text,
        surfaceVariant = Color(0xFF232A31),
        onSurfaceVariant = palette.secondary,
    )

    MaterialTheme(
        colorScheme = scheme,
        typography = typography,
    ) {
        CompositionLocalProvider(
            LocalLauncherPalette provides palette,
            LocalLauncherFonts provides fonts,
            LocalLauncherShadow provides densityShadow,
            LocalDensity provides Density(density.density, settings.fontScale),
            LocalTextStyle provides typography.bodyLarge,
        ) {
            content()
        }
    }
}
