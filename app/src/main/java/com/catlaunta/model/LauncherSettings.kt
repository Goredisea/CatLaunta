package com.catlaunta.model

/**
 * Everything the home screen needs to draw itself. Defaults match the retro
 * pixel look: cream text-on-wallpaper, pixel clock and silhouetted icons.
 */
data class LauncherSettings(
    val showClock: Boolean = true,
    val showDate: Boolean = true,
    val showBattery: Boolean = true,
    val clock24h: Boolean? = null,
    val clockStyle: ClockStyle = ClockStyle.PIXEL_8BIT,
    val swipeUpAction: GestureAction = GestureAction.OPEN_SEARCH,
    val swipeDownAction: GestureAction = GestureAction.EXPAND_NOTIFICATIONS,
    val doubleTapAction: GestureAction = GestureAction.NONE,
    val sideRailMode: SideRailMode = SideRailMode.WAVE,
    val showMediaWidget: Boolean = true,
    val textShadowEnabled: Boolean = true,
    val uiScale: Float = 1f,
    val textColorPreset: LauncherColorPreset = LauncherColorPreset.PURE_WHITE,
    val iconPackPackage: String? = null,
    val iconStyleMode: IconStyleMode = IconStyleMode.OUTLINE,
    val tintIconPack: Boolean = false,
    val fontPreset: FontPreset = FontPreset.PIXELAR,
    val customFontFileName: String? = null,
    val customFontDisplayName: String? = null,
    val dim: Float = 0.25f,
    val hideStatusBar: Boolean = false,
    val hideAlphabet: Boolean = false,
    val hideFavoriteNames: Boolean = false,
    val drawerDim: Boolean = false,
)
