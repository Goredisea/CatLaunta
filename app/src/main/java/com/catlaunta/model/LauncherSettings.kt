package com.catlaunta.model

/**
 * Everything the home screen needs to draw itself. Defaults match the look of
 * the first milestone: dark text-on-wallpaper palette, 24-hour clock inherited
 * from the system when [clock24h] is null.
 */
data class LauncherSettings(
    val showClock: Boolean = true,
    val showDate: Boolean = true,
    val showBattery: Boolean = true,
    val clock24h: Boolean? = null,
    val lightTheme: Boolean = false,
    val monochromeIcons: Boolean = false,
    val dim: Float = 0.55f,
)
