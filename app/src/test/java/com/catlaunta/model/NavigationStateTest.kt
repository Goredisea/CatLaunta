package com.catlaunta.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** JVM tests for the pure navigation transitions and Back rules (Paso 8). */
class NavigationStateTest {

    private val home = LauncherDestination.Home
    private val drawer = LauncherDestination.Drawer(Category.GAMES)

    @Test
    fun `back on Home does nothing`() {
        val state = NavigationState()
        assertEquals(state, state.back())
    }

    @Test
    fun `back from Drawer returns Home`() {
        val state = NavigationState(destination = drawer)
        assertEquals(home, state.back().destination)
    }

    @Test
    fun `back from Search returns to its origin`() {
        val fromHome = NavigationState(destination = LauncherDestination.Search(home))
        assertEquals(home, fromHome.back().destination)

        val fromDrawer = NavigationState(destination = LauncherDestination.Search(drawer))
        assertEquals(drawer, fromDrawer.back().destination)
    }

    @Test
    fun `back closes only the top overlay`() {
        val state = NavigationState(
            destination = home,
            overlays = listOf(
                LauncherOverlay.HOME_MENU,
                LauncherOverlay.EDIT_FAVORITES,
                LauncherOverlay.WIDGET_PICKER,
            ),
        )
        assertEquals(
            listOf(LauncherOverlay.HOME_MENU, LauncherOverlay.EDIT_FAVORITES),
            state.back().overlays,
        )
        assertEquals(
            listOf(LauncherOverlay.HOME_MENU),
            state.back().back().overlays,
        )
        val cleared = state.back().back().back()
        assertEquals(emptyList<LauncherOverlay>(), cleared.overlays)
        assertEquals(home, cleared.destination)
    }

    @Test
    fun `back with overlay over Drawer closes overlay and stays in Drawer`() {
        val state = NavigationState(
            destination = drawer,
            overlays = listOf(LauncherOverlay.EDIT_FAVORITES),
        )
        val afterBack = state.back()
        assertEquals(drawer, afterBack.destination)
        assertTrue(afterBack.overlays.isEmpty())
    }

    @Test
    fun `pushOverlay does not duplicate the top overlay`() {
        val state = NavigationState().pushOverlay(LauncherOverlay.HOME_MENU)
        assertEquals(state, state.pushOverlay(LauncherOverlay.HOME_MENU))
    }

    @Test
    fun `closeOverlay removes it and everything above`() {
        val state = NavigationState(
            overlays = listOf(
                LauncherOverlay.HOME_MENU,
                LauncherOverlay.EDIT_FAVORITES,
                LauncherOverlay.WIDGET_PICKER,
            ),
        )
        assertEquals(
            listOf(LauncherOverlay.HOME_MENU),
            state.closeOverlay(LauncherOverlay.EDIT_FAVORITES).overlays,
        )
        // Closing the top one keeps everything underneath intact.
        assertEquals(
            listOf(LauncherOverlay.HOME_MENU, LauncherOverlay.EDIT_FAVORITES),
            state.closeOverlay(LauncherOverlay.WIDGET_PICKER).overlays,
        )
    }

    @Test
    fun `openDrawer clears overlays and sets destination`() {
        val state = NavigationState(
            destination = home,
            overlays = listOf(LauncherOverlay.HOME_MENU),
        )
        val opened = state.openDrawer(Category.INTERNET)
        assertEquals(LauncherDestination.Drawer(Category.INTERNET), opened.destination)
        assertTrue(opened.overlays.isEmpty())
    }

    @Test
    fun `goHome resets destination and overlays`() {
        val state = NavigationState(
            destination = LauncherDestination.Search(drawer),
            overlays = listOf(LauncherOverlay.HOME_MENU, LauncherOverlay.EDIT_FAVORITES),
        )
        assertEquals(NavigationState(), state.goHome())
    }

    @Test
    fun `search cannot originate from search`() {
        val illegal = runCatching {
            LauncherDestination.Search(LauncherDestination.Search(home))
        }
        assertTrue(illegal.isFailure)
    }
}
