package com.catlaunta.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.catlaunta.data.AppRepository
import com.catlaunta.data.MusicRepository
import com.catlaunta.data.SettingsRepository
import com.catlaunta.model.AppInfo
import com.catlaunta.model.Category
import com.catlaunta.model.LauncherOverlay
import com.catlaunta.model.LauncherSettings
import com.catlaunta.model.MusicState
import com.catlaunta.model.NavigationState
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch

/**
 * Single ViewModel for the launcher (manual instantiation in MainActivity, no
 * DI framework). Exposes navigation state (Fase 3 Paso 8), launcher settings,
 * the app list, favourites, music widget state and widget ids as StateFlows;
 * every write goes to DataStore via [SettingsRepository] and every app reload
 * re-reads overrides there.
 */
class LauncherViewModel(
    private val repository: AppRepository,
    private val preferences: SettingsRepository,
    private val musicRepository: MusicRepository,
) : ViewModel() {

    private val _navigation = MutableStateFlow(NavigationState())
    /** Home / Drawer / Search destination plus the overlay stack above it. */
    val navigation: StateFlow<NavigationState> = _navigation.asStateFlow()

    private val _settings = MutableStateFlow(LauncherSettings())
    /** Persistent launcher settings; Paso 8 wires only maxFavorites to the UI. */
    val settings: StateFlow<LauncherSettings> = _settings.asStateFlow()

    private val _apps = MutableStateFlow<List<AppInfo>>(emptyList())
    /** Every launchable app, sorted by label. Empty also means "still loading". */
    val apps: StateFlow<List<AppInfo>> = _apps.asStateFlow()

    private val _favouritePackageNames = MutableStateFlow<List<String>>(emptyList())
    val favouritePackageNames: StateFlow<List<String>> = _favouritePackageNames.asStateFlow()

    private val _favouriteApps = MutableStateFlow<List<AppInfo>>(emptyList())
    /** Favourite apps in their saved order, resolved against the current app list. */
    val favouriteApps: StateFlow<List<AppInfo>> = _favouriteApps.asStateFlow()

    val musicState: StateFlow<MusicState> = musicRepository.state

    private val _widgetIds = MutableStateFlow<List<Int>>(emptyList())
    val widgetIds: StateFlow<List<Int>> = _widgetIds.asStateFlow()

    private var reloadJob: Job? = null

    init {
        reload()

        viewModelScope.launch {
            preferences.settingsFlow.collect { _settings.value = it }
        }
        viewModelScope.launch {
            preferences.favouritePackageNamesFlow.collect { _favouritePackageNames.value = it }
        }
        viewModelScope.launch {
            combine(_apps, _favouritePackageNames) { loadedApps, favouriteIds ->
                favouriteIds.mapNotNull { packageName ->
                    loadedApps.firstOrNull { it.packageName == packageName }
                }
            }.collect { _favouriteApps.value = it }
        }
        viewModelScope.launch {
            preferences.widgetIdsFlow.collect { _widgetIds.value = it }
        }
    }

    // ---- Navigation (Fase 3 Paso 8): pure transitions live in NavigationState ----

    fun openDrawer(category: Category? = null) {
        _navigation.value = _navigation.value.openDrawer(category)
    }

    fun openHomeMenu() {
        _navigation.value = _navigation.value.pushOverlay(LauncherOverlay.HOME_MENU)
    }

    /** From the home menu: menu closes, favourites editor opens above Home. */
    fun openEditFavoritesFromMenu() {
        _navigation.value = _navigation.value
            .closeTopOverlay()
            .pushOverlay(LauncherOverlay.EDIT_FAVORITES)
    }

    /** From the home menu: menu closes, widget picker opens above Home. */
    fun openWidgetPickerFromMenu() {
        _navigation.value = _navigation.value
            .closeTopOverlay()
            .pushOverlay(LauncherOverlay.WIDGET_PICKER)
    }

    /** From the favourites editor: picker stacks above the editor. */
    fun openWidgetPicker() {
        _navigation.value = _navigation.value.pushOverlay(LauncherOverlay.WIDGET_PICKER)
    }

    fun dismissTopOverlay() {
        _navigation.value = _navigation.value.closeTopOverlay()
    }

    /** System Back: pure NavigationState.back() rules, consumed always. */
    fun handleBack() {
        _navigation.value = _navigation.value.back()
    }

    /** System Home press while CatLaunta is running: close everything to Home. */
    fun resetToHome() {
        _navigation.value = _navigation.value.goHome()
    }

    /** Called when a package is added/removed/changed (dynamic receiver). */
    fun onPackageChanged(packageName: String?) {
        if (!packageName.isNullOrBlank()) {
            repository.invalidateIcon(packageName)
        }
        reload()
    }

    fun reload() {
        // Package broadcasts can arrive in bursts (e.g. several CHANGED for one
        // install): cancel the previous load and start a fresh one.
        reloadJob?.cancel()
        reloadJob = viewModelScope.launch {
            _apps.value = repository.loadApps()
        }
    }

    // ---- Category overrides (Paso 2) ----

    fun setCategoryOverride(app: AppInfo, category: Category) {
        viewModelScope.launch {
            preferences.setCategoryOverride(app.packageName, category)
            reload()
        }
    }

    // ---- Favourites (Paso 3) ----

    fun toggleFavourite(packageName: String) {
        val current = _favouritePackageNames.value
        val updated = if (packageName in current) {
            current - packageName
        } else {
            // Adding is capped by the setting; lowering the cap never deletes
            // stored favourites, the home just shows the first N (Paso 8).
            if (current.size >= _settings.value.maxFavorites) return
            current + packageName
        }
        viewModelScope.launch { preferences.setFavouritePackageNames(updated) }
    }

    fun moveFavourite(packageName: String, direction: Int) {
        val current = _favouritePackageNames.value.toMutableList()
        val index = current.indexOf(packageName)
        val target = index + direction
        if (index < 0 || target !in current.indices) return
        val item = current.removeAt(index)
        current.add(target, item)
        viewModelScope.launch { preferences.setFavouritePackageNames(current) }
    }

    // ---- Music (Paso 6) ----

    fun refreshMusicSessions() = musicRepository.refreshSessions()
    fun playPauseMusic() = musicRepository.playPause()
    fun skipMusicToNext() = musicRepository.skipToNext()
    fun skipMusicToPrevious() = musicRepository.skipToPrevious()
    fun toggleMusicShuffle() = musicRepository.toggleShuffle()
    fun cycleMusicRepeat() = musicRepository.cycleRepeat()

    // ---- Widgets (Paso 7) ----

    fun addWidgetId(widgetId: Int) {
        viewModelScope.launch {
            preferences.setWidgetIds((_widgetIds.value + widgetId).distinct())
        }
    }

    fun removeWidgetId(widgetId: Int) {
        viewModelScope.launch {
            preferences.setWidgetIds(_widgetIds.value - widgetId)
        }
    }

    override fun onCleared() {
        musicRepository.close()
        super.onCleared()
    }
}

class LauncherViewModelFactory(
    private val repository: AppRepository,
    private val preferences: SettingsRepository,
    private val musicRepository: MusicRepository,
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(LauncherViewModel::class.java)) {
            return LauncherViewModel(repository, preferences, musicRepository) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
    }
}
