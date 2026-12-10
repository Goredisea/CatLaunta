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
    }
}

val LocalLauncherFonts = staticCompositionLocalOf { LauncherFonts.Pixel }

@Composable
fun rememberLauncherFonts(settings: LauncherSettings): LauncherFonts {
    val context = LocalContext.current
    return remember(
        settings.fontPreset,
        settings.customFontFileName,
        settings.customFontDisplayName,
    ) {
        resolveLauncherFonts(context, settings)
    }
}

fun resolveLauncherFonts(context: Context, settings: LauncherSettings): LauncherFonts {
    if (settings.fontPreset == FontPreset.CUSTOM) {
        val file = settings.customFontFileName
            ?.takeIf { it.isNotBlank() }
            ?.let { File(File(context.filesDir, "fonts"), it) }
        if (file != null && file.isFile && file.length() > 0L) {
            val font = runCatching { Font(file) }.getOrNull()
            if (font != null) {
                val family = FontFamily(font)
                return LauncherFonts(clock = family, body = family)
            }
        }
        // A missing or broken import falls back to the bundled pixel font.
        return LauncherFonts.Pixel
    }

    return when (settings.fontPreset) {
        FontPreset.VT323 -> LauncherFonts.Alternative
        else -> LauncherFonts.Pixel
    }
}
