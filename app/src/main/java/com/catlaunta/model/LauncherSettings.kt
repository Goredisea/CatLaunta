package com.catlaunta.model

import androidx.compose.runtime.Immutable

/**
 * Everything the home screen needs to draw itself. Defaults match the retro
 * pixel look: cream text-on-wallpaper, pixel clock and silhouetted icons.
 */
@Immutable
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
    val fontScale: Float = 1f,
    val iconSizeDp: Float = 32f,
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
    val clockTopOffsetDp: Float = 136f,
    val clockHorizontalOffsetDp: Float = 0f,
    val favoritesTopSpacingDp: Float = 12f,
    val favoriteItemSpacingDp: Float = 6f,
    /** Vertical padding inside each app row (Templates → Icons → App spacing). */
    val appItemSpacingDp: Float = 4f,
    val mediaWidgetPosition: WidgetPosition = WidgetPosition.BELOW_CLOCK,
    val showSearchFab: Boolean = true,
    val webSuggestionsEnabled: Boolean = true,
    val webSearchEngine: WebSearchEngine = WebSearchEngine.GOOGLE,
    val contactsEnabled: Boolean = false,
    val smartSuggestionsEnabled: Boolean = true,
    val calculatorEnabled: Boolean = true,
)
