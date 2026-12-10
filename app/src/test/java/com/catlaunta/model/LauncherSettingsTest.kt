package com.catlaunta.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** JVM tests for the pure [LauncherSettings] defaults and bounds (Paso 8). */
class LauncherSettingsTest {

    @Test
    fun `defaults match the Fase 3 Paso 8 table`() {
        val settings = LauncherSettings()

        assertEquals(8, settings.maxFavorites)
        assertTrue(settings.showClock)
        assertTrue(settings.showDate)
        assertTrue(settings.showBattery)
        assertTrue(settings.showMusicWidget)
        assertTrue(settings.clock24h)
        assertEquals(RailSide.RIGHT, settings.railSide)
        assertTrue(settings.edgeSlideEnabled)
        assertEquals(DefaultCategory.LAST_USED, settings.defaultCategory)
        assertNull(settings.lastUsedCategory)
        assertTrue(settings.showEmptyCategories)
        assertEquals(GestureAction.APP_LIST, settings.gestureSwipeUp)
        assertEquals(GestureAction.SEARCH, settings.gestureSwipeDown)
        assertEquals(GestureAction.NONE, settings.gestureDoubleTap)
        assertTrue(settings.haptics)
        assertTrue(settings.animations)
        assertEquals(0.55f, settings.scrimAlpha, 0f)
        assertEquals(FontScale.MEDIUM, settings.fontScale)
        assertEquals(ColorPreset.CREAM, settings.colorPreset)
        assertEquals(WebSearchProvider.DUCKDUCKGO, settings.webSearchProvider)
        assertFalse(settings.searchContacts)
        assertFalse(settings.autoOpenSingleResult)
        assertTrue(settings.hiddenApps.isEmpty())
        assertFalse(settings.onboardingDone)
    }

    @Test
    fun `maxFavorites is clamped to the 3 to 8 range`() {
        assertEquals(3, LauncherSettings(maxFavorites = 1).sanitized().maxFavorites)
        assertEquals(3, LauncherSettings(maxFavorites = 3).sanitized().maxFavorites)
        assertEquals(5, LauncherSettings(maxFavorites = 5).sanitized().maxFavorites)
        assertEquals(8, LauncherSettings(maxFavorites = 8).sanitized().maxFavorites)
        assertEquals(8, LauncherSettings(maxFavorites = 99).sanitized().maxFavorites)
    }

    @Test
    fun `scrimAlpha is clamped to 0 to 1 and NaN falls back to default`() {
        assertEquals(0f, LauncherSettings(scrimAlpha = -0.5f).sanitized().scrimAlpha, 0f)
        assertEquals(1f, LauncherSettings(scrimAlpha = 1.5f).sanitized().scrimAlpha, 0f)
        assertEquals(0.55f, LauncherSettings(scrimAlpha = Float.NaN).sanitized().scrimAlpha, 0f)
        assertEquals(0.55f, LauncherSettings().sanitized().scrimAlpha, 0f)
    }

    @Test
    fun `sanitized keeps in-range values untouched`() {
        val settings = LauncherSettings(
            maxFavorites = 5,
            scrimAlpha = 0.25f,
            lastUsedCategory = Category.GAMES,
            hiddenApps = setOf("com.example.hidden"),
        )
        assertEquals(settings, settings.sanitized())
    }
}
