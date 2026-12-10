package com.catlaunta.ui.theme

import androidx.compose.runtime.Composable

/**
 * CatLaunta theme (Paso 1 provisional).
 *
 * The window background is the system wallpaper (see values/themes.xml) and
 * Compose paints nothing behind the content: no opaque background, no cards,
 * no elevation. The pixel font arrives in Paso 4 via Typography.
 */
@Composable
fun CatLauntaTheme(content: @Composable () -> Unit) {
    content()
}
