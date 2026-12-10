package com.catlaunta.model

/**
 * Persistent launcher settings (Fase 3, Paso 8).
 *
 * Pure data class with no Android dependencies, so its defaults and bounds can
 * be unit-tested on the JVM. In Paso 8 only [maxFavorites] is wired to the UI;
 * the remaining fields are defined and persisted now and consumed by the
 * Pasos 9–14 features that use them.
 */

/** Side of the screen where the category rail lives (Paso 9). */
enum class RailSide { LEFT, RIGHT }

/** Configurable home gestures (Paso 11). Persisted as String in DataStore. */
enum class GestureAction { SEARCH, APP_LIST, NONE }

/**
 * Category the drawer opens on (Paso 9). Persisted as String in DataStore;
 * LAST_USED delegates to [LauncherSettings.lastUsedCategory].
 */
enum class DefaultCategory {
    LAST_USED, GAMES, UTILITIES, INTERNET, SYSTEM, MULTIMEDIA, OTHER,
}

/** Text size preset (Paso 12). */
enum class FontScale { SMALL, MEDIUM, LARGE }

/** Single-token colour presets (Paso 12); CREAM is the only colour for now. */
enum class ColorPreset { CREAM, WHITE, AMBER, GREEN }

/** Web search row provider (Paso 10). */
enum class WebSearchProvider { DUCKDUCKGO, GOOGLE, OFF }

data class LauncherSettings(
    val maxFavorites: Int = DEFAULT_MAX_FAVORITES,
    val showClock: Boolean = true,
    val showDate: Boolean = true,
    val showBattery: Boolean = true,
    val showMusicWidget: Boolean = true,
    val clock24h: Boolean = true,
    val railSide: RailSide = RailSide.RIGHT,
    val edgeSlideEnabled: Boolean = true,
    val defaultCategory: DefaultCategory = DefaultCategory.LAST_USED,
    /** Last drawer category; null means "first category with apps" (Paso 9). */
    val lastUsedCategory: Category? = null,
    val showEmptyCategories: Boolean = true,
    val gestureSwipeUp: GestureAction = GestureAction.APP_LIST,
    val gestureSwipeDown: GestureAction = GestureAction.SEARCH,
    val gestureDoubleTap: GestureAction = GestureAction.NONE,
    val haptics: Boolean = true,
    val animations: Boolean = true,
    val scrimAlpha: Float = DEFAULT_SCRIM_ALPHA,
    val fontScale: FontScale = FontScale.MEDIUM,
    val colorPreset: ColorPreset = ColorPreset.CREAM,
    val webSearchProvider: WebSearchProvider = WebSearchProvider.DUCKDUCKGO,
    val searchContacts: Boolean = false,
    val autoOpenSingleResult: Boolean = false,
    val hiddenApps: Set<String> = emptySet(),
    val onboardingDone: Boolean = false,
) {
    /**
     * Clamps numeric fields to their valid ranges (also used to sanitize
     * whatever was read from DataStore, including corrupt values).
     */
    fun sanitized(): LauncherSettings = copy(
        maxFavorites = maxFavorites.coerceIn(MIN_MAX_FAVORITES, MAX_MAX_FAVORITES),
        scrimAlpha = if (scrimAlpha.isNaN()) {
            DEFAULT_SCRIM_ALPHA
        } else {
            scrimAlpha.coerceIn(0f, 1f)
        },
    )

    companion object {
        const val MIN_MAX_FAVORITES = 3
        const val MAX_MAX_FAVORITES = 8
        const val DEFAULT_MAX_FAVORITES = 8
        const val DEFAULT_SCRIM_ALPHA = 0.55f
    }
}
