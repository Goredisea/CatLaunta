package com.catlaunta.model

/**
 * Navigation model (Fase 3, Paso 8). Pure state + transitions, no Android
 * dependencies, so the Back behaviour is unit-testable on the JVM.
 *
 * Destinations: [Home], [Drawer] (category page; the category is only honoured
 * from Paso 9, the current stacked list ignores it) and [Search] (defined now,
 * its UI arrives in Paso 10). Overlays stack above the destination:
 * [LauncherOverlay.HOME_MENU] from a home long-press, then
 * [LauncherOverlay.EDIT_FAVORITES], then [LauncherOverlay.WIDGET_PICKER] above
 * the editor (or above the home when opened from the menu widgets entry).
 */
sealed interface LauncherDestination {

    data object Home : LauncherDestination

    data class Drawer(val category: Category? = null) : LauncherDestination

    /** [origin] must be Home or Drawer; Search never originates from Search. */
    data class Search(val origin: LauncherDestination) : LauncherDestination {
        init {
            require(origin is Home || origin is Drawer) {
                "Search origin must be Home or Drawer, was $origin"
            }
        }
    }
}

enum class LauncherOverlay {
    HOME_MENU,
    EDIT_FAVORITES,
    WIDGET_PICKER,
}

data class NavigationState(
    val destination: LauncherDestination = LauncherDestination.Home,
    val overlays: List<LauncherOverlay> = emptyList(),
) {

    val topOverlay: LauncherOverlay? get() = overlays.lastOrNull()

    fun pushOverlay(overlay: LauncherOverlay): NavigationState =
        if (overlays.lastOrNull() == overlay) this else copy(overlays = overlays + overlay)

    fun closeTopOverlay(): NavigationState =
        if (overlays.isEmpty()) this else copy(overlays = overlays.dropLast(1))

    /** Removes [overlay] and everything stacked above it. */
    fun closeOverlay(overlay: LauncherOverlay): NavigationState {
        val index = overlays.lastIndexOf(overlay)
        return if (index < 0) this else copy(overlays = overlays.take(index))
    }

    /** Opens the drawer, clearing any overlay. Category is used from Paso 9. */
    fun openDrawer(category: Category? = null): NavigationState =
        copy(destination = LauncherDestination.Drawer(category), overlays = emptyList())

    fun openSearch(origin: LauncherDestination): NavigationState =
        copy(destination = LauncherDestination.Search(origin), overlays = emptyList())

    /** Full reset: used on a system Home press (onNewIntent) and on demand. */
    fun goHome(): NavigationState = NavigationState()

    /**
     * System Back, Fase 3 rules:
     * overlay open -> close the top one; Search -> its origin;
     * Drawer -> Home; Home -> no-op (a launcher does not exit).
     */
    fun back(): NavigationState = when {
        overlays.isNotEmpty() -> closeTopOverlay()
        destination is LauncherDestination.Search -> copy(destination = destination.origin)
        destination is LauncherDestination.Drawer -> copy(destination = LauncherDestination.Home)
        else -> this
    }
}
