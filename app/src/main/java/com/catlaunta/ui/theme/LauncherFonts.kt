package com.catlaunta.ui.theme

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import com.catlaunta.R
import com.catlaunta.model.ClockStyle
import com.catlaunta.model.FontPreset
import com.catlaunta.model.LauncherSettings
import java.io.File

@Immutable
data class LauncherFonts(
    val clock: FontFamily,
    val body: FontFamily,
) {
    companion object {
        val Pixel = LauncherFonts(
            clock = FontFamily(Font(R.font.press_start_2p_regular)),
            body = FontFamily(Font(R.font.pixelify_sans)),
        )

        val Alternative = LauncherFonts(
            clock = FontFamily(Font(R.font.press_start_2p_regular)),
            body = FontFamily(Font(R.font.vt323_regular)),
        )

        /** Press Start 2P also as body font (the Aa tab choice). */
        val PressStart = LauncherFonts(
            clock = FontFamily(Font(R.font.press_start_2p_regular)),
            body = FontFamily(Font(R.font.press_start_2p_regular)),
        )
    }
}

val LocalLauncherFonts = staticCompositionLocalOf { LauncherFonts.Pixel }

@Composable
fun rememberLauncherFonts(settings: LauncherSettings): LauncherFonts {
    val context = LocalContext.current
    return remember(
        settings.fontPreset,
        settings.clockStyle,
        settings.customFontFileName,
        settings.customFontDisplayName,
    ) {
        resolveLauncherFonts(context, settings)
    }
}

fun resolveLauncherFonts(context: Context, settings: LauncherSettings): LauncherFonts {
    // A custom import becomes both clock and body, whatever the style says.
    val customFamily = if (settings.fontPreset == FontPreset.CUSTOM) {
        settings.customFontFileName
            ?.takeIf { it.isNotBlank() }
            ?.let { File(File(context.filesDir, "fonts"), it) }
            ?.takeIf { it.isFile && it.length() > 0L }
            ?.let { file -> runCatching { FontFamily(Font(file)) }.getOrNull() }
    } else {
        null
    }
    if (customFamily != null) {
        return LauncherFonts(clock = customFamily, body = customFamily)
    }

    val body = when (settings.fontPreset) {
        FontPreset.VT323 -> FontFamily(Font(R.font.vt323_regular))
        FontPreset.PRESS_START_2P -> FontFamily(Font(R.font.press_start_2p_regular))
        FontPreset.PIXELAR -> FontFamily(Font(R.font.pixelar_regular))
        // PIXELIFY, and a missing/broken custom import: bundled pixel font.
        else -> FontFamily(Font(R.font.pixelify_sans))
    }
    val clock = when (settings.clockStyle) {
        ClockStyle.MINIMAL -> FontFamily.Default
        ClockStyle.PIXEL_LEGIBLE -> FontFamily(Font(R.font.pixelar_regular))
        ClockStyle.PIXEL_8BIT -> FontFamily(Font(R.font.press_start_2p_regular))
    }
    return LauncherFonts(clock = clock, body = body)
}
