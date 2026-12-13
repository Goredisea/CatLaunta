package com.catlaunta.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.catlaunta.model.AppCategory
import com.catlaunta.model.AppFolder
import com.catlaunta.model.ClockStyle
import com.catlaunta.model.FontPreset
import com.catlaunta.model.GestureAction
import com.catlaunta.model.IconStyleMode
import com.catlaunta.model.LauncherColorPreset
import com.catlaunta.model.LauncherSettings
import com.catlaunta.model.WebSearchEngine
import com.catlaunta.model.WidgetPosition
import com.catlaunta.model.SideRailMode
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "catlaunta")

/** All persisted launcher state: appearance, favorites and hidden apps. */
class SettingsRepository(context: Context) {

    private val appContext: Context = context.applicationContext
    private val store: DataStore<Preferences> = appContext.dataStore

    val settingsFlow: Flow<LauncherSettings> = store.data
        .catch { error ->
            if (error is CancellationException) throw error
            emit(emptyPreferences())
        }
        .map { it.toLauncherSettings() }

    /** One ordered, comma-separated list so favorites keep their order. */
    val favouritePackageNamesFlow: Flow<List<String>> = store.data
        .catch { error ->
            if (error is CancellationException) throw error
            emit(emptyPreferences())
        }
        .map { preferences ->
            preferences[FAVOURITES_KEY]
                ?.split(",")
                ?.filter { it.isNotBlank() }
                ?: emptyList()
        }.map { it.distinct() }

    val hiddenPackageNamesFlow: Flow<Set<String>> = store.data
        .catch { error ->
            if (error is CancellationException) throw error
            emit(emptyPreferences())
        }
        .map { it[HIDDEN_APPS_KEY] ?: emptySet() }

    val appFoldersFlow: Flow<List<AppFolder>> = store.data
        .catch { error ->
            if (error is CancellationException) throw error
            emit(emptyPreferences())
        }
        .map { FolderCodec.decodeFolders(it[APP_FOLDERS_KEY]) }

    /** Manual category overrides per package (pop-up picker). */
    val appCategoryOverridesFlow: Flow<Map<String, AppCategory>> = store.data
        .catch { error ->
            if (error is CancellationException) throw error
            emit(emptyPreferences())
        }
        .map { preferences ->
            FolderCodec.decodeAliases(preferences[APP_CATEGORIES_KEY]).mapNotNull { (pkg, name) ->
                AppCategory.entries.firstOrNull { it.name == name }?.let { pkg to it }
            }.toMap()
        }

    /** Per-app icon override mode name (system/arcticons/letter/original). */
    val appIconOverridesFlow: Flow<Map<String, String>> = store.data
        .catch { error ->
            if (error is CancellationException) throw error
            emit(emptyPreferences())
        }
        .map { FolderCodec.decodeAliases(it[APP_ICON_OVERRIDES_KEY]) }

    /** Pop-up action row keys the user hid via Edit pop-up. */
    val popupHiddenRowsFlow: Flow<Set<String>> = store.data
        .catch { error ->
            if (error is CancellationException) throw error
            emit(emptyPreferences())
        }
        .map { it[POPUP_HIDDEN_ROWS_KEY] ?: emptySet() }

    /** Packages marked Set as music app (preferred media sessions). */
    val musicAppsFlow: Flow<Set<String>> = store.data
        .catch { error ->
            if (error is CancellationException) throw error
            emit(emptyPreferences())
        }
        .map { it[MUSIC_APPS_KEY] ?: emptySet() }

    /** Custom display names per package, keyed by package name. */
    val appAliasesFlow: Flow<Map<String, String>> = store.data
        .catch { error ->
            if (error is CancellationException) throw error
            emit(emptyPreferences())
        }
        .map { FolderCodec.decodeAliases(it[APP_ALIASES_KEY]) }

    /** Recently launched-from-search packages, most recent first. */
    val searchRecentFlow: Flow<List<String>> = store.data
        .catch { error ->
            if (error is CancellationException) throw error
            emit(emptyPreferences())
        }
        .map { preferences ->
            preferences[SEARCH_RECENT_KEY]
                ?.split(",")
                ?.filter { it.isNotBlank() }
                ?.distinct()
                .orEmpty()
        }

    /** Launch-from-search counts per package. */
    val searchCountsFlow: Flow<Map<String, Int>> = store.data
        .catch { error ->
            if (error is CancellationException) throw error
            emit(emptyPreferences())
        }
        .map { preferences ->
            preferences[SEARCH_COUNTS_KEY]
                ?.split(";")
                ?.mapNotNull { entry ->
                    val parts = entry.split(":")
                    val pkg = parts.getOrNull(0)?.trim()?.takeIf { it.isNotBlank() }
                        ?: return@mapNotNull null
                    val count = parts.getOrNull(1)?.toIntOrNull()?.takeIf { it > 0 }
                        ?: return@mapNotNull null
                    pkg to count
                }?.toMap().orEmpty()
        }

    suspend fun currentSettings(): LauncherSettings = settingsFlow.first()

    /** Last drawer scroll position (item index to scroll offset px), if any. */
    val drawerScrollFlow: Flow<Pair<Int, Int>?> = store.data
        .catch { error ->
            if (error is CancellationException) throw error
            emit(emptyPreferences())
        }
        .map { preferences ->
            val index = preferences[DRAWER_SCROLL_INDEX_KEY]
            val offset = preferences[DRAWER_SCROLL_OFFSET_KEY]
            if (index != null && offset != null && index > 0) index to offset else null
        }

    suspend fun setDrawerScroll(index: Int, offset: Int) {
        if (index <= 0) return
        store.edit { preferences ->
            preferences[DRAWER_SCROLL_INDEX_KEY] = index
            preferences[DRAWER_SCROLL_OFFSET_KEY] = offset
        }
    }

    /** Local JSON snapshot of every persisted launcher setting and list. */
    suspend fun exportBackup(): LauncherBackup {
        val prefs = store.data.first()
        return prefs.toBackup()
    }

    suspend fun exportBackupJson(): String = BackupCodec.encode(exportBackup())

    /** Applies a decoded backup, replacing current persisted state. Returns false if invalid. */
    suspend fun importBackupJson(json: String): Boolean {
        val backup = BackupCodec.decode(json) ?: return false
        applyBackup(backup)
        return true
    }

    suspend fun applyBackup(backup: LauncherBackup) {
        updateSettings { backup.settings }
        setFavouritePackageNames(backup.favorites)
        setHiddenPackageNames(backup.hidden)
        setAppFolders(backup.folders)
        setAppAliases(backup.aliases)
        setAppCategoryOverrides(backup.categoryOverrides)
        setAppIconOverrides(backup.iconOverrides)
        setPopupHiddenRows(backup.popupHiddenRows)
        setMusicApps(backup.musicApps)
        setSearchRecent(backup.searchRecent)
        setSearchCounts(backup.searchCounts)
    }

    private fun Preferences.toBackup(): LauncherBackup = LauncherBackup(
        settings = toLauncherSettings(),
        favorites = this[FAVOURITES_KEY]?.split(",")?.filter { it.isNotBlank() }?.distinct().orEmpty(),
        hidden = this[HIDDEN_APPS_KEY] ?: emptySet(),
        folders = FolderCodec.decodeFolders(this[APP_FOLDERS_KEY]),
        aliases = FolderCodec.decodeAliases(this[APP_ALIASES_KEY]),
        categoryOverrides = FolderCodec.decodeAliases(this[APP_CATEGORIES_KEY]).mapNotNull { (pkg, name) ->
            AppCategory.entries.firstOrNull { it.name == name }?.let { pkg to it }
        }.toMap(),
        iconOverrides = FolderCodec.decodeAliases(this[APP_ICON_OVERRIDES_KEY]),
        popupHiddenRows = this[POPUP_HIDDEN_ROWS_KEY] ?: emptySet(),
        musicApps = this[MUSIC_APPS_KEY] ?: emptySet(),
        searchRecent = this[SEARCH_RECENT_KEY]?.split(",")?.filter { it.isNotBlank() }
            ?.distinct().orEmpty(),
        searchCounts = this[SEARCH_COUNTS_KEY]?.split(";")?.mapNotNull { entry ->
            val parts = entry.split(":")
            val pkg = parts.getOrNull(0)?.trim()?.takeIf { it.isNotBlank() }
                ?: return@mapNotNull null
            val count = parts.getOrNull(1)?.toIntOrNull()?.takeIf { it > 0 }
                ?: return@mapNotNull null
            pkg to count
        }?.toMap().orEmpty(),
    )

    suspend fun isMikuThemeMigrated(): Boolean =
        store.data.first()[MIKU_MIGRATED_KEY] ?: false

    suspend fun setMikuThemeMigrated(migrated: Boolean = true) {
        store.edit { it[MIKU_MIGRATED_KEY] = migrated }
    }

    suspend fun isArcticonsAutoApplied(): Boolean =
        store.data.first()[ARCTICONS_AUTO_KEY] ?: false

    suspend fun setArcticonsAutoApplied(applied: Boolean = true) {
        store.edit { it[ARCTICONS_AUTO_KEY] = applied }
    }

    suspend fun updateSettings(transform: (LauncherSettings) -> LauncherSettings) {
        store.edit { preferences ->
            preferences.writeSettings(transform(preferences.toLauncherSettings()))
        }
    }

    suspend fun setFavouritePackageNames(packageNames: List<String>) {
        val cleaned = packageNames.filter { it.isNotBlank() }.distinct()
        store.edit { preferences ->
            if (cleaned.isEmpty()) {
                preferences.remove(FAVOURITES_KEY)
            } else {
                preferences[FAVOURITES_KEY] = cleaned.joinToString(",")
            }
        }
    }

    suspend fun setAppFolders(folders: List<AppFolder>) {
        store.edit { preferences ->
            preferences[APP_FOLDERS_KEY] = FolderCodec.encodeFolders(folders)
        }
    }

    suspend fun setSearchRecent(packageNames: List<String>) {
        store.edit { preferences ->
            val cleaned = packageNames.filter { it.isNotBlank() }.distinct().take(24)
            if (cleaned.isEmpty()) {
                preferences.remove(SEARCH_RECENT_KEY)
            } else {
                preferences[SEARCH_RECENT_KEY] = cleaned.joinToString(",")
            }
        }
    }

    suspend fun setSearchCounts(counts: Map<String, Int>) {
        store.edit { preferences ->
            val encoded = counts.entries
                .filter { (pkg, count) -> pkg.isNotBlank() && count > 0 }
                .joinToString(";") { (pkg, count) -> "$pkg:$count" }
            if (encoded.isEmpty()) {
                preferences.remove(SEARCH_COUNTS_KEY)
            } else {
                preferences[SEARCH_COUNTS_KEY] = encoded
            }
        }
    }

    suspend fun setAppIconOverrides(overrides: Map<String, String>) {
        store.edit { preferences ->
            preferences[APP_ICON_OVERRIDES_KEY] = FolderCodec.encodeAliases(overrides)
        }
    }

    suspend fun setPopupHiddenRows(rows: Set<String>) {
        val cleaned = rows.filter { it.isNotBlank() }.toSet()
        store.edit { preferences ->
            if (cleaned.isEmpty()) {
                preferences.remove(POPUP_HIDDEN_ROWS_KEY)
            } else {
                preferences[POPUP_HIDDEN_ROWS_KEY] = cleaned
            }
        }
    }

    suspend fun setMusicApps(packages: Set<String>) {
        val cleaned = packages.filter { it.isNotBlank() }.toSet()
        store.edit { preferences ->
            if (cleaned.isEmpty()) {
                preferences.remove(MUSIC_APPS_KEY)
            } else {
                preferences[MUSIC_APPS_KEY] = cleaned
            }
        }
    }

    suspend fun setAppCategoryOverrides(overrides: Map<String, AppCategory>) {
        store.edit { preferences ->
            preferences[APP_CATEGORIES_KEY] = FolderCodec.encodeAliases(
                overrides.mapValues { it.value.name },
            )
        }
    }

    suspend fun setAppAliases(aliases: Map<String, String>) {
        store.edit { preferences ->
            preferences[APP_ALIASES_KEY] = FolderCodec.encodeAliases(aliases)
        }
    }

    suspend fun setHiddenPackageNames(packageNames: Set<String>) {
        store.edit { preferences ->
            val cleaned = packageNames.filter { it.isNotBlank() }.toSet()
            if (cleaned.isEmpty()) {
                preferences.remove(HIDDEN_APPS_KEY)
            } else {
                preferences[HIDDEN_APPS_KEY] = cleaned
            }
        }
    }

    private fun Preferences.toLauncherSettings(): LauncherSettings {
        val defaults = LauncherSettings()
        return LauncherSettings(
            showClock = this[SHOW_CLOCK_KEY] ?: defaults.showClock,
            showDate = this[SHOW_DATE_KEY] ?: defaults.showDate,
            showBattery = this[SHOW_BATTERY_KEY] ?: defaults.showBattery,
            clock24h = if (contains(CLOCK_24H_KEY)) this[CLOCK_24H_KEY] else null,
            clockStyle = this[CLOCK_STYLE_KEY]
                ?.let { name -> ClockStyle.entries.firstOrNull { it.name == name } }
                ?: defaults.clockStyle,
            swipeUpAction = this[SWIPE_UP_KEY]
                ?.let { name -> GestureAction.entries.firstOrNull { it.name == name } }
                ?: defaults.swipeUpAction,
            swipeDownAction = this[SWIPE_DOWN_KEY]
                ?.let { name -> GestureAction.entries.firstOrNull { it.name == name } }
                ?: defaults.swipeDownAction,
            doubleTapAction = this[DOUBLE_TAP_KEY]
                ?.let { name -> GestureAction.entries.firstOrNull { it.name == name } }
                ?: defaults.doubleTapAction,
            sideRailMode = this[SIDE_RAIL_MODE_KEY]
                ?.let { name -> SideRailMode.entries.firstOrNull { it.name == name } }
                ?: defaults.sideRailMode,
            showMediaWidget = this[SHOW_MEDIA_WIDGET_KEY] ?: defaults.showMediaWidget,
            hideStatusBar = this[HIDE_STATUS_BAR_KEY] ?: defaults.hideStatusBar,
            lockWallpaperOrientation = this[LOCK_WALLPAPER_KEY] ?: defaults.lockWallpaperOrientation,
            hideAlphabet = this[HIDE_ALPHABET_KEY] ?: defaults.hideAlphabet,
            hideFavoriteNames = this[HIDE_FAVORITE_NAMES_KEY] ?: defaults.hideFavoriteNames,
            clockTopOffsetDp = (this[CLOCK_TOP_OFFSET_KEY] ?: defaults.clockTopOffsetDp).coerceIn(-40f, 240f),
            clockHorizontalOffsetDp = (this[CLOCK_H_OFFSET_KEY] ?: defaults.clockHorizontalOffsetDp).coerceIn(-28f, 80f),
            favoritesTopSpacingDp = (this[FAVORITES_TOP_SPACING_KEY] ?: defaults.favoritesTopSpacingDp).coerceIn(0f, 80f),
            favoriteItemSpacingDp = (this[FAVORITE_ITEM_SPACING_KEY] ?: defaults.favoriteItemSpacingDp).coerceIn(0f, 20f),
            appItemSpacingDp = (this[APP_ITEM_SPACING_KEY] ?: defaults.appItemSpacingDp).coerceIn(0f, 12f),
            mediaWidgetPosition = this[MEDIA_WIDGET_POSITION_KEY]
                ?.let { name -> WidgetPosition.entries.firstOrNull { it.name == name } }
                ?: defaults.mediaWidgetPosition,
            showSearchFab = this[SHOW_SEARCH_FAB_KEY] ?: defaults.showSearchFab,
            webSuggestionsEnabled = this[WEB_SUGGESTIONS_KEY] ?: defaults.webSuggestionsEnabled,
            webSearchEngine = this[WEB_SEARCH_ENGINE_KEY]
                ?.let { name -> WebSearchEngine.entries.firstOrNull { it.name == name } }
                ?: defaults.webSearchEngine,
            contactsEnabled = this[CONTACTS_ENABLED_KEY] ?: defaults.contactsEnabled,
            smartSuggestionsEnabled = this[SMART_SUGGESTIONS_KEY] ?: defaults.smartSuggestionsEnabled,
            calculatorEnabled = this[CALCULATOR_ENABLED_KEY] ?: defaults.calculatorEnabled,
            textShadowEnabled = this[TEXT_SHADOW_KEY] ?: defaults.textShadowEnabled,
            uiScale = (this[UI_SCALE_KEY] ?: defaults.uiScale).coerceIn(0.85f, 1.3f),
            fontScale = (this[FONT_SCALE_KEY] ?: defaults.fontScale).coerceIn(0.75f, 1.4f),
            iconSizeDp = (this[ICON_SIZE_DP_KEY] ?: defaults.iconSizeDp).coerceIn(24f, 52f),
            textColorPreset = this[TEXT_COLOR_KEY]
                ?.let { name -> LauncherColorPreset.entries.firstOrNull { it.name == name } }
                ?: defaults.textColorPreset,
            iconPackPackage = this[ICON_PACK_KEY]?.takeIf { it.isNotBlank() },
            iconStyleMode = this[ICON_STYLE_MODE_KEY]
                ?.let { name -> IconStyleMode.entries.firstOrNull { it.name == name } }
                ?: defaults.iconStyleMode,
            tintIconPack = this[TINT_ICON_PACK_KEY] ?: defaults.tintIconPack,
            fontPreset = this[FONT_PRESET_KEY]
                ?.let { name -> FontPreset.entries.firstOrNull { it.name == name } }
                ?: defaults.fontPreset,
            customFontFileName = this[CUSTOM_FONT_FILE_KEY],
            customFontDisplayName = this[CUSTOM_FONT_NAME_KEY],
            dim = (this[DIM_KEY] ?: defaults.dim).coerceIn(0f, 1f),
        )
    }

    private fun MutablePreferences.writeSettings(settings: LauncherSettings) {
        this[SHOW_CLOCK_KEY] = settings.showClock
        this[SHOW_DATE_KEY] = settings.showDate
        this[SHOW_BATTERY_KEY] = settings.showBattery
        settings.clock24h?.let { this[CLOCK_24H_KEY] = it } ?: remove(CLOCK_24H_KEY)
        this[CLOCK_STYLE_KEY] = settings.clockStyle.name
        this[SWIPE_UP_KEY] = settings.swipeUpAction.name
        this[SWIPE_DOWN_KEY] = settings.swipeDownAction.name
        this[DOUBLE_TAP_KEY] = settings.doubleTapAction.name
        this[SIDE_RAIL_MODE_KEY] = settings.sideRailMode.name
        this[SHOW_MEDIA_WIDGET_KEY] = settings.showMediaWidget
        this[HIDE_STATUS_BAR_KEY] = settings.hideStatusBar
        this[LOCK_WALLPAPER_KEY] = settings.lockWallpaperOrientation
        this[HIDE_ALPHABET_KEY] = settings.hideAlphabet
        this[HIDE_FAVORITE_NAMES_KEY] = settings.hideFavoriteNames
        this[CLOCK_TOP_OFFSET_KEY] = settings.clockTopOffsetDp.coerceIn(-40f, 240f)
        this[CLOCK_H_OFFSET_KEY] = settings.clockHorizontalOffsetDp.coerceIn(-28f, 80f)
        this[FAVORITES_TOP_SPACING_KEY] = settings.favoritesTopSpacingDp.coerceIn(0f, 80f)
        this[FAVORITE_ITEM_SPACING_KEY] = settings.favoriteItemSpacingDp.coerceIn(0f, 20f)
        this[APP_ITEM_SPACING_KEY] = settings.appItemSpacingDp.coerceIn(0f, 12f)
        this[MEDIA_WIDGET_POSITION_KEY] = settings.mediaWidgetPosition.name
        this[SHOW_SEARCH_FAB_KEY] = settings.showSearchFab
        this[WEB_SUGGESTIONS_KEY] = settings.webSuggestionsEnabled
        this[WEB_SEARCH_ENGINE_KEY] = settings.webSearchEngine.name
        this[CONTACTS_ENABLED_KEY] = settings.contactsEnabled
        this[SMART_SUGGESTIONS_KEY] = settings.smartSuggestionsEnabled
        this[CALCULATOR_ENABLED_KEY] = settings.calculatorEnabled
        this[TEXT_SHADOW_KEY] = settings.textShadowEnabled
        this[UI_SCALE_KEY] = settings.uiScale.coerceIn(0.85f, 1.3f)
        this[FONT_SCALE_KEY] = settings.fontScale.coerceIn(0.75f, 1.4f)
        this[ICON_SIZE_DP_KEY] = settings.iconSizeDp.coerceIn(24f, 52f)

        this[TEXT_COLOR_KEY] = settings.textColorPreset.name
        settings.iconPackPackage?.let { this[ICON_PACK_KEY] = it } ?: remove(ICON_PACK_KEY)
        this[ICON_STYLE_MODE_KEY] = settings.iconStyleMode.name
        this[TINT_ICON_PACK_KEY] = settings.tintIconPack
        this[FONT_PRESET_KEY] = settings.fontPreset.name
        settings.customFontFileName
            ?.let { this[CUSTOM_FONT_FILE_KEY] = it }
            ?: remove(CUSTOM_FONT_FILE_KEY)
        settings.customFontDisplayName
            ?.let { this[CUSTOM_FONT_NAME_KEY] = it }
            ?: remove(CUSTOM_FONT_NAME_KEY)

        this[DIM_KEY] = settings.dim.coerceIn(0f, 1f)
    }

    private companion object {
        val FAVOURITES_KEY = stringPreferencesKey("favourite_packages")
        val HIDDEN_APPS_KEY = stringSetPreferencesKey("hidden_apps")
        val SHOW_CLOCK_KEY = booleanPreferencesKey("showClock")
        val SHOW_DATE_KEY = booleanPreferencesKey("showDate")
        val SHOW_BATTERY_KEY = booleanPreferencesKey("showBattery")
        val CLOCK_24H_KEY = booleanPreferencesKey("clock24h")
        val CLOCK_STYLE_KEY = stringPreferencesKey("clockStyle")
        val SHOW_MEDIA_WIDGET_KEY = booleanPreferencesKey("showMediaWidget")
        val TEXT_SHADOW_KEY = booleanPreferencesKey("textShadowEnabled")
        val UI_SCALE_KEY = floatPreferencesKey("uiScale")
        val FONT_SCALE_KEY = floatPreferencesKey("font_scale")
        val ICON_SIZE_DP_KEY = floatPreferencesKey("icon_size_dp")
        val TEXT_COLOR_KEY = stringPreferencesKey("textColorPreset")
        val ICON_PACK_KEY = stringPreferencesKey("iconPackPackage")
        val ICON_STYLE_MODE_KEY = stringPreferencesKey("iconStyleMode")
        val TINT_ICON_PACK_KEY = booleanPreferencesKey("tintIconPack")
        val FONT_PRESET_KEY = stringPreferencesKey("fontPreset")
        val CUSTOM_FONT_FILE_KEY = stringPreferencesKey("customFontFileName")
        val CUSTOM_FONT_NAME_KEY = stringPreferencesKey("customFontDisplayName")
        val DIM_KEY = floatPreferencesKey("wallpaperDim")
        val APP_FOLDERS_KEY = stringPreferencesKey("app_folders")
        val APP_ALIASES_KEY = stringPreferencesKey("app_aliases")
        val APP_CATEGORIES_KEY = stringPreferencesKey("app_categories")
        val SWIPE_UP_KEY = stringPreferencesKey("gestureSwipeUp")
        val SWIPE_DOWN_KEY = stringPreferencesKey("gestureSwipeDown")
        val DOUBLE_TAP_KEY = stringPreferencesKey("gestureDoubleTap")
        val SIDE_RAIL_MODE_KEY = stringPreferencesKey("sideRailMode")
        val HIDE_STATUS_BAR_KEY = booleanPreferencesKey("hideStatusBar")
        val LOCK_WALLPAPER_KEY = booleanPreferencesKey("lockWallpaperOrientation")
        val HIDE_ALPHABET_KEY = booleanPreferencesKey("hideAlphabet")
        val HIDE_FAVORITE_NAMES_KEY = booleanPreferencesKey("hideFavoriteNames")
        val CLOCK_TOP_OFFSET_KEY = floatPreferencesKey("clockTopOffsetDp")
        val CLOCK_H_OFFSET_KEY = floatPreferencesKey("clockHorizontalOffsetDp")
        val FAVORITES_TOP_SPACING_KEY = floatPreferencesKey("favoritesTopSpacingDp")
        val FAVORITE_ITEM_SPACING_KEY = floatPreferencesKey("favoriteItemSpacingDp")
        val APP_ITEM_SPACING_KEY = floatPreferencesKey("app_item_spacing_dp")
        val MEDIA_WIDGET_POSITION_KEY = stringPreferencesKey("mediaWidgetPosition")
        val SHOW_SEARCH_FAB_KEY = booleanPreferencesKey("showSearchFab")
        val WEB_SUGGESTIONS_KEY = booleanPreferencesKey("webSuggestionsEnabled")
        val WEB_SEARCH_ENGINE_KEY = stringPreferencesKey("webSearchEngine")
        val CONTACTS_ENABLED_KEY = booleanPreferencesKey("contactsEnabled")
        val SMART_SUGGESTIONS_KEY = booleanPreferencesKey("smartSuggestionsEnabled")
        val CALCULATOR_ENABLED_KEY = booleanPreferencesKey("calculatorEnabled")
        val DRAWER_SCROLL_INDEX_KEY = intPreferencesKey("drawer_scroll_index")
        val DRAWER_SCROLL_OFFSET_KEY = intPreferencesKey("drawer_scroll_offset")
        val SEARCH_RECENT_KEY = stringPreferencesKey("search_recent")
        val SEARCH_COUNTS_KEY = stringPreferencesKey("search_counts")
        val APP_ICON_OVERRIDES_KEY = stringPreferencesKey("app_icon_overrides")
        val POPUP_HIDDEN_ROWS_KEY = stringSetPreferencesKey("popup_hidden_rows")
        val MUSIC_APPS_KEY = stringSetPreferencesKey("music_app_packages")
        val MIKU_MIGRATED_KEY = booleanPreferencesKey("miku_theme_v4_migrated")
        val ARCTICONS_AUTO_KEY = booleanPreferencesKey("arcticons_auto_applied")
    }
}
