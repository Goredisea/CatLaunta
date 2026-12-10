package com.catlaunta.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.catlaunta.data.AppRepository
import com.catlaunta.data.SettingsRepository
import com.catlaunta.model.AppInfo
import com.catlaunta.model.LauncherSettings
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * Owns the app list, favorites, hidden apps and settings. Everything is
 * persisted through [SettingsRepository]; app icons are reloaded when the
 * monochrome appearance changes.
 */
class LauncherViewModel(
    private val repository: AppRepository,
    private val preferences: SettingsRepository,
) : ViewModel() {

    private val _settings = MutableStateFlow(LauncherSettings())
    val settings: StateFlow<LauncherSettings> = _settings.asStateFlow()

    private val _apps = MutableStateFlow<List<AppInfo>>(emptyList())
    val apps: StateFlow<List<AppInfo>> = _apps.asStateFlow()

    private val _isLoading = MutableStateFlow(true)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _favoritePackageNames = MutableStateFlow<List<String>>(emptyList())
    val favoritePackageNames: StateFlow<List<String>> = _favoritePackageNames.asStateFlow()

    private val _hiddenPackageNames = MutableStateFlow<Set<String>>(emptySet())
    val hiddenPackageNames: StateFlow<Set<String>> = _hiddenPackageNames.asStateFlow()

    private val _homeResetTick = MutableStateFlow(0)
    /** Incremented when the system Home intent asks the launcher to reset. */
    val homeResetTick: StateFlow<Int> = _homeResetTick.asStateFlow()

    val favoriteApps: StateFlow<List<AppInfo>> = combine(
        _apps,
        _favoritePackageNames,
        _hiddenPackageNames,
    ) { apps, favouriteNames, hidden ->
        favouriteNames
            .mapNotNull { packageName -> apps.firstOrNull { it.packageName == packageName } }
            .filterNot { it.packageName in hidden }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    private var reloadJob: Job? = null
    private var lastMonochrome: Boolean? = null

    init {
        viewModelScope.launch {
            preferences.settingsFlow.collect { newSettings ->
                val monochromeChanged = lastMonochrome != newSettings.monochromeIcons
                _settings.value = newSettings
                if (monochromeChanged) {
                    lastMonochrome = newSettings.monochromeIcons
                    reload()
                }
            }
        }
        viewModelScope.launch {
            preferences.favouritePackageNamesFlow.collect { _favoritePackageNames.value = it }
        }
        viewModelScope.launch {
            preferences.hiddenPackageNamesFlow.collect { _hiddenPackageNames.value = it }
        }
        reload()
    }

    fun reload() {
        reloadJob?.cancel()
        reloadJob = viewModelScope.launch {
            _isLoading.value = true
            val monochrome = _settings.value.monochromeIcons
            val loaded = runCatching { repository.loadApps(monochrome) }.getOrDefault(_apps.value)
            _apps.value = loaded
            _isLoading.value = false
        }
    }

    fun onPackageChanged(packageName: String?) {
        if (!packageName.isNullOrBlank()) {
            repository.invalidateIcon(packageName)
        }
        reload()
    }

    fun toggleFavorite(packageName: String) {
        val current = _favoritePackageNames.value
        val updated = if (packageName in current) current - packageName else current + packageName
        viewModelScope.launch { preferences.setFavouritePackageNames(updated) }
    }

    fun moveFavorite(packageName: String, direction: Int) {
        val current = _favoritePackageNames.value.toMutableList()
        val index = current.indexOf(packageName)
        val target = index + direction
        if (index < 0 || target !in current.indices) return
        val item = current.removeAt(index)
        current.add(target, item)
        viewModelScope.launch { preferences.setFavouritePackageNames(current) }
    }

    fun hideApp(packageName: String) {
        viewModelScope.launch {
            preferences.setHiddenPackageNames(_hiddenPackageNames.value + packageName)
        }
    }

    fun unhideApp(packageName: String) {
        viewModelScope.launch {
            preferences.setHiddenPackageNames(_hiddenPackageNames.value - packageName)
        }
    }

    fun updateSettings(transform: (LauncherSettings) -> LauncherSettings) {
        viewModelScope.launch { preferences.updateSettings(transform) }
    }

    /** Pressing Home while CatLaunta is already the foreground app. */
    fun resetToHome() {
        _homeResetTick.value = _homeResetTick.value + 1
    }
}

class LauncherViewModelFactory(
    private val repository: AppRepository,
    private val preferences: SettingsRepository,
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(LauncherViewModel::class.java)) {
            return LauncherViewModel(repository, preferences) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
    }
}
