package com.catlaunta.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.catlaunta.data.AppRepository
import com.catlaunta.data.FolderLogic
import com.catlaunta.data.IconStyle
import com.catlaunta.data.IconPackRepository
import com.catlaunta.data.MediaRepository
import com.catlaunta.data.NotificationDetail
import com.catlaunta.data.NotificationDetailStore
import com.catlaunta.data.NotificationPreviewStore
import com.catlaunta.data.SettingsRepository
import com.catlaunta.data.ShortcutRepository
import com.catlaunta.data.ShortcutUi
import com.catlaunta.data.toIconStyle
import com.catlaunta.model.AppCategory
import com.catlaunta.model.AppFolder
import com.catlaunta.model.FontPreset
import com.catlaunta.model.AppInfo
import com.catlaunta.model.IconPackInfo
import com.catlaunta.model.LauncherColorPreset
import com.catlaunta.model.LauncherSettings
import com.catlaunta.model.MediaState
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
 * persisted through [SettingsRepository]; icons are rerendered whenever the
 * color preset, icon pack or tint toggle changes.
 */
class LauncherViewModel(
    private val repository: AppRepository,
    private val preferences: SettingsRepository,
    private val mediaRepository: MediaRepository,
    private val shortcutRepository: ShortcutRepository,
) : ViewModel() {

    private val _settings = MutableStateFlow(LauncherSettings())
    val settings: StateFlow<LauncherSettings> = _settings.asStateFlow()

    private val _apps = MutableStateFlow<List<AppInfo>>(emptyList())
    val apps: StateFlow<List<AppInfo>> = _apps.asStateFlow()

    private val _isLoading = MutableStateFlow(true)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _iconPacks = MutableStateFlow<List<IconPackInfo>>(emptyList())
    val iconPacks: StateFlow<List<IconPackInfo>> = _iconPacks.asStateFlow()

    /** Icons rendered with a Theme Editor draft style, for the live preview. */
    private val _previewApps = MutableStateFlow<List<AppInfo>>(emptyList())
    val previewApps: StateFlow<List<AppInfo>> = _previewApps.asStateFlow()

    private val _favoritePackageNames = MutableStateFlow<List<String>>(emptyList())
    val favoritePackageNames: StateFlow<List<String>> = _favoritePackageNames.asStateFlow()

    private val _hiddenPackageNames = MutableStateFlow<Set<String>>(emptySet())
    val hiddenPackageNames: StateFlow<Set<String>> = _hiddenPackageNames.asStateFlow()

    private val _appFolders = MutableStateFlow<List<AppFolder>>(emptyList())
    val appFolders: StateFlow<List<AppFolder>> = _appFolders.asStateFlow()

    /** Custom display names per package (renames from the app pop-up). */
    private val _appAliases = MutableStateFlow<Map<String, String>>(emptyMap())
    val appAliases: StateFlow<Map<String, String>> = _appAliases.asStateFlow()

    /** Manual category overrides per package (pop-up picker). */
    private val _appCategoryOverrides = MutableStateFlow<Map<String, AppCategory>>(emptyMap())
    val appCategoryOverrides: StateFlow<Map<String, AppCategory>> =
        _appCategoryOverrides.asStateFlow()

    private val _searchRecent = MutableStateFlow<List<String>>(emptyList())
    val searchRecent: StateFlow<List<String>> = _searchRecent.asStateFlow()

    private val _searchCounts = MutableStateFlow<Map<String, Int>>(emptyMap())
    val searchCounts: StateFlow<Map<String, Int>> = _searchCounts.asStateFlow()

    private val _drawerScroll = MutableStateFlow<Pair<Int, Int>?>(null)
    val drawerScroll: StateFlow<Pair<Int, Int>?> = _drawerScroll.asStateFlow()

    fun saveDrawerScroll(index: Int, offset: Int) {
        if (index <= 0) return
        val position = index to offset
        if (_drawerScroll.value == position) return
        _drawerScroll.value = position
        viewModelScope.launch { preferences.setDrawerScroll(index, offset) }
    }

    private val _appIconOverrides = MutableStateFlow<Map<String, String>>(emptyMap())
    val appIconOverrides: StateFlow<Map<String, String>> = _appIconOverrides.asStateFlow()

    private val _popupHiddenRows = MutableStateFlow<Set<String>>(emptySet())
    val popupHiddenRows: StateFlow<Set<String>> = _popupHiddenRows.asStateFlow()

    private val _musicApps = MutableStateFlow<Set<String>>(emptySet())
    val musicApps: StateFlow<Set<String>> = _musicApps.asStateFlow()

    private val _accessibilityEnabled = MutableStateFlow(false)
    val accessibilityEnabled: StateFlow<Boolean> = _accessibilityEnabled.asStateFlow()

    private val _homeResetTick = MutableStateFlow(0)
    /** Incremented when the system Home intent asks the launcher to reset. */
    val homeResetTick: StateFlow<Int> = _homeResetTick.asStateFlow()

    /** Best active media session, or null when nothing is playing/paused. */
    val mediaState: StateFlow<MediaState?> = mediaRepository.state

    /** Latest notification preview per package (memory only, never persisted). */
    val notificationPreviews: StateFlow<Map<String, String>> =
        NotificationPreviewStore.previews

    /** Full latest notification per package, for the app pop-up (memory only). */
    val notificationDetails: StateFlow<Map<String, NotificationDetail>> =
        NotificationDetailStore.details

    private val _notificationAccessEnabled = MutableStateFlow(false)
    val notificationAccessEnabled: StateFlow<Boolean> =
        _notificationAccessEnabled.asStateFlow()

    val favoriteApps: StateFlow<List<AppInfo>> = combine(
        _apps,
        _favoritePackageNames,
        _hiddenPackageNames,
    ) { apps, favouriteNames, hidden ->
        favouriteNames
            .mapNotNull { packageName -> apps.firstOrNull { it.packageName == packageName } }
            .filterNot { it.packageName in hidden }
            .distinctBy { it.packageName }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    private var reloadJob: Job? = null
    private var iconPackJob: Job? = null
    private var previewJob: Job? = null
    private var lastIconStyle: IconStyle = _settings.value.toIconStyle()

    init {
        // The calibrated backup configuration is now the built-in default
        // theme (LauncherSettings defaults); no one-time migration runs, so
        // fresh installs keep it exactly and stored user settings win.
        viewModelScope.launch {
            preferences.settingsFlow.collect { newSettings ->
                val newStyle = newSettings.toIconStyle()
                val styleChanged = lastIconStyle != newStyle
                _settings.value = newSettings
                if (styleChanged) {
                    lastIconStyle = newStyle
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
        viewModelScope.launch {
            preferences.appFoldersFlow.collect { _appFolders.value = it }
        }
        viewModelScope.launch {
            preferences.appAliasesFlow.collect { _appAliases.value = it }
        }
        viewModelScope.launch {
            preferences.appCategoryOverridesFlow.collect { _appCategoryOverrides.value = it }
        }
        viewModelScope.launch {
            preferences.searchRecentFlow.collect { _searchRecent.value = it }
        }
        viewModelScope.launch {
            preferences.searchCountsFlow.collect { _searchCounts.value = it }
        }
        viewModelScope.launch {
            preferences.drawerScrollFlow.collect { _drawerScroll.value = it }
        }
        viewModelScope.launch {
            preferences.appIconOverridesFlow.collect { _appIconOverrides.value = it }
        }
        viewModelScope.launch {
            preferences.popupHiddenRowsFlow.collect { _popupHiddenRows.value = it }
        }
        viewModelScope.launch {
            preferences.musicAppsFlow.collect { packages ->
                _musicApps.value = packages
                mediaRepository.setPreferredMusicPackages(packages)
            }
        }
        reload()
        refreshIconPacks()
        mediaRepository.start()
        refreshNotificationAccess()
        refreshAccessibilityAccess()
    }

    /** Re-reads media sessions; call on resume so a fresh session shows up. */
    fun refreshMedia() {
        mediaRepository.refresh()
    }

    /** Re-checks the notification-listener grant (changed in system settings). */
    fun refreshNotificationAccess() {
        _notificationAccessEnabled.value = mediaRepository.isNotificationAccessEnabled()
        if (_notificationAccessEnabled.value) {
            mediaRepository.refresh()
        }
    }

    fun togglePlayPause() = mediaRepository.togglePlayPause()

    fun skipToNext() = mediaRepository.skipToNext()

    fun skipToPrevious() = mediaRepository.skipToPrevious()

    fun cyclePlaybackMode() = mediaRepository.cycleMode()

    fun openMediaPlayer() = mediaRepository.openPlayer()

    override fun onCleared() {
        mediaRepository.close()
        super.onCleared()
    }

    private var lastReloadStyle: IconStyle? = null

    /**
     * Reloads the catalog only when something actually changed: a repeated
     * call with the already-loaded style (e.g. returning to the launcher)
     * is a no-op instead of re-scanning PackageManager and re-emitting the
     * whole list. Package changes, icon overrides and imports pass force.
     */
    fun reload(force: Boolean = false) {
        val style = _settings.value.toIconStyle().copy(iconOverrides = _appIconOverrides.value)
        if (!force && style == lastReloadStyle && _apps.value.isNotEmpty()) return
        lastReloadStyle = style
        reloadJob?.cancel()
        reloadJob = viewModelScope.launch {
            // Phase 1: disk caches only (apps index + rendered icons) so the
            // catalog is on screen immediately, with no empty state.
            val cached = runCatching { repository.loadCachedApps(style) }.getOrNull()
            if (!cached.isNullOrEmpty()) {
                _apps.value = cached
                _isLoading.value = false
            } else {
                _isLoading.value = true
            }
            // Pre-warm the memory icon cache (favorites first) so Home/drawer
            // scrolling and the alphabet wave are smooth from the first frame.
            runCatching {
                repository.prewarmIcons(style, _favoritePackageNames.value)
            }
            // Phase 2: PackageManager sync; rewrites the disk index only if
            // the catalog changed (install / uninstall / update).
            val loaded = runCatching { repository.loadApps(style) }.getOrDefault(_apps.value)
            _apps.value = loaded
            _isLoading.value = false
        }
    }

    suspend fun initialSettings(): LauncherSettings = preferences.currentSettings()

    /** Renders every app icon with [style] (Theme Editor draft) off the main thread. */
    fun refreshPreviewIcons(style: IconStyle) {
        previewJob?.cancel()
        previewJob = viewModelScope.launch {
            val loaded = runCatching { repository.loadApps(style) }.getOrDefault(emptyList())
            _previewApps.value = loaded
        }
    }

    /** Reads installed ADW/Nova/AndDoes icon packs off the main thread. */
    fun refreshIconPacks() {
        iconPackJob?.cancel()
        iconPackJob = viewModelScope.launch {
            val packs = runCatching { repository.loadIconPacks() }.getOrDefault(emptyList())
            _iconPacks.value = packs
            maybeAutoSelectArcticons(packs)
        }
    }

    /**
     * First discovery only: if Arcticons is installed and the user has not
     * chosen a pack, select it (its glyphs are tinted in the renderer).
     * The applied flag makes this run exactly once.
     */
    private suspend fun maybeAutoSelectArcticons(packs: List<IconPackInfo>) {
        if (preferences.isArcticonsAutoApplied()) return
        preferences.setArcticonsAutoApplied(true)
        val arcticon = packs.firstOrNull {
            it.packageName in IconPackRepository.ARCTICONS_PACKAGES
        } ?: return
        if (_settings.value.iconPackPackage == null) {
            preferences.updateSettings { it.copy(iconPackPackage = arcticon.packageName) }
        }
    }

    fun onPackageChanged(packageName: String?) {
        if (!packageName.isNullOrBlank()) {
            repository.invalidateIcon(packageName)
        }
        reload(force = true)
        refreshIconPacks()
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

    fun setAppAlias(packageName: String, alias: String?) {
        val cleaned = alias?.trim()?.takeIf { it.isNotEmpty() }
        val updated = if (cleaned == null) {
            _appAliases.value - packageName
        } else {
            _appAliases.value + (packageName to cleaned)
        }
        viewModelScope.launch { preferences.setAppAliases(updated) }
    }

    fun createFolder(name: String, packageName: String? = null) {
        val updated = FolderLogic.create(_appFolders.value, name, packageName)
        viewModelScope.launch { preferences.setAppFolders(updated) }
    }

    fun toggleAppInFolder(folderId: String, packageName: String) {
        val updated = FolderLogic.toggleApp(_appFolders.value, folderId, packageName)
        viewModelScope.launch { preferences.setAppFolders(updated) }
    }

    fun removeAppFromFolder(folderId: String, packageName: String) {
        val updated = FolderLogic.removeApp(_appFolders.value, folderId, packageName)
        viewModelScope.launch { preferences.setAppFolders(updated) }
    }

    fun renameFolder(folderId: String, newName: String) {
        val updated = FolderLogic.rename(_appFolders.value, folderId, newName)
        viewModelScope.launch { preferences.setAppFolders(updated) }
    }

    fun deleteFolder(folderId: String) {
        val updated = FolderLogic.delete(_appFolders.value, folderId)
        viewModelScope.launch { preferences.setAppFolders(updated) }
    }

    fun refreshAccessibilityAccess() {
        _accessibilityEnabled.value = mediaRepository.isLockAccessibilityEnabled()
    }

    fun expandNotifications(): Boolean = mediaRepository.expandNotifications()

    fun lockScreen(): Boolean = mediaRepository.lockScreen()

    fun setAppIconOverride(packageName: String, override: String?) {
        val updated = if (override.isNullOrBlank()) {
            _appIconOverrides.value - packageName
        } else {
            _appIconOverrides.value + (packageName to override)
        }
        _appIconOverrides.value = updated
        viewModelScope.launch { preferences.setAppIconOverrides(updated) }
        reload(force = true)
    }

    fun setPopupRowVisible(rowKey: String, visible: Boolean) {
        val updated = if (visible) {
            _popupHiddenRows.value - rowKey
        } else {
            _popupHiddenRows.value + rowKey
        }
        viewModelScope.launch { preferences.setPopupHiddenRows(updated) }
    }

    fun setMusicApp(packageName: String, isMusic: Boolean) {
        val updated = if (isMusic) {
            _musicApps.value + packageName
        } else {
            _musicApps.value - packageName
        }
        _musicApps.value = updated
        mediaRepository.setPreferredMusicPackages(updated)
        viewModelScope.launch { preferences.setMusicApps(updated) }
    }

    fun setFavoriteOrder(packages: List<String>) {
        viewModelScope.launch { preferences.setFavouritePackageNames(packages) }
    }

    /** Orders favorites by how often they were launched from Search (stable). */
    fun sortFavoritesByUsage() {
        val counts = _searchCounts.value
        val sorted = _favoritePackageNames.value.sortedByDescending { counts[it] ?: 0 }
        if (sorted != _favoritePackageNames.value) {
            viewModelScope.launch { preferences.setFavouritePackageNames(sorted) }
        }
    }

    suspend fun exportBackupJson(): String = preferences.exportBackupJson()

    fun importBackupJson(json: String, onResult: (Boolean) -> Unit = {}) {
        viewModelScope.launch {
            val ok = runCatching { preferences.importBackupJson(json) }.getOrDefault(false)
            if (ok) {
                // Icon overrides/settings may change rendering; reload app icons.
                reload(force = true)
            }
            onResult(ok)
        }
    }

    fun setAppCategory(packageName: String, category: AppCategory?) {
        val updated = if (category == null) {
            _appCategoryOverrides.value - packageName
        } else {
            _appCategoryOverrides.value + (packageName to category)
        }
        viewModelScope.launch { preferences.setAppCategoryOverrides(updated) }
    }

    fun applyMikuWallpaper(): Boolean = mediaRepository.applyMikuWallpaper()

    suspend fun hasPackIconFor(app: AppInfo, packPackage: String?): Boolean =
        repository.hasPackIcon(app, packPackage)

    /** Records a launch that started from Search (for smart suggestions). */
    fun recordSearchLaunch(packageName: String) {
        if (packageName.isBlank()) return
        val recent = (listOf(packageName) + _searchRecent.value).distinct().take(12)
        val counts = _searchCounts.value + (packageName to ((_searchCounts.value[packageName] ?: 0) + 1))
        _searchRecent.value = recent
        _searchCounts.value = counts
        viewModelScope.launch {
            preferences.setSearchRecent(recent)
            preferences.setSearchCounts(counts)
        }
    }

    fun dismissNotification(key: String) = NotificationDetailStore.cancel(key)

    fun openNotification(key: String): Boolean = NotificationDetailStore.openNotification(key)

    fun replyToNotification(key: String, text: String): Boolean =
        NotificationDetailStore.reply(key, text)

    suspend fun loadShortcuts(packageName: String): List<ShortcutUi> =
        shortcutRepository.loadShortcuts(packageName)

    fun startShortcut(shortcut: ShortcutUi): Boolean = shortcutRepository.start(shortcut)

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
    private val mediaRepository: MediaRepository,
    private val shortcutRepository: ShortcutRepository,
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(LauncherViewModel::class.java)) {
            return LauncherViewModel(repository, preferences, mediaRepository, shortcutRepository) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
    }
}
