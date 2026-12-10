package com.catlaunta.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import com.catlaunta.R

/**
 * Pixel font for ALL launcher text (Paso 4). VT323 TTF lives in res/font/vt323.ttf.
 * Every BasicText in the UI uses [CatPixelFontFamily] through its TextStyle.
 */
val CatPixelFontFamily: FontFamily = FontFamily(Font(R.font.vt323))

/**
 * CatLaunta theme.
 *
 * The window background is the system wallpaper (see values/themes.xml) and
 * Compose paints nothing behind the content: no opaque background, no cards,
 * no elevation, no shadows. Single colour: cream on transparent.
 */
@Composable
fun CatLauntaTheme(content: @Composable () -> Unit) {
    content()
}
