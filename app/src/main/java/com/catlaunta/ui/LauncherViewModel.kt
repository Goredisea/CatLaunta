package com.catlaunta.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.catlaunta.data.AppRepository
import com.catlaunta.model.AppInfo
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * Holds the flat list of launchable apps for Paso 1.
 *
 * Manual instantiation only (MainActivity + [LauncherViewModelFactory]); no DI
 * framework. Reloads are launched in [viewModelScope] and the actual query runs
 * off the main thread inside [AppRepository].
 */
class LauncherViewModel(
    private val repository: AppRepository,
) : ViewModel() {

    private val _apps = MutableStateFlow<List<AppInfo>>(emptyList())

    /** Full app list. Empty also means "still loading" in this provisional step. */
    val apps: StateFlow<List<AppInfo>> = _apps.asStateFlow()

    private var reloadJob: Job? = null

    init {
        reload()
    }

    /**
     * Called when a package is added/removed/changed. Invalidates the cached
     * icon for that package (if known) and reloads the list.
     */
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
}

class LauncherViewModelFactory(
    private val repository: AppRepository,
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(LauncherViewModel::class.java)) {
            return LauncherViewModel(repository) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
    }
}
