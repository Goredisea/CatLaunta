package com.catlaunta.data

import android.content.ComponentName
import android.content.Context
import android.provider.Settings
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
import com.catlaunta.model.Category
import com.catlaunta.model.LauncherSettings
import java.io.IOException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

// Single DataStore instance for the whole app (Fase 3 warns a second delegate
// for the same file crashes). MainActivity and SettingsActivity both reach
// this same store through SettingsRepository instances.
private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "catlaunta")

/**
 * All DataStore (Preferences) persistence for CatLaunta, in one place:
 * launcher settings (Fase 3 Paso 8), category overrides (Paso 2), favourites
 * (Paso 3), the notification-access "already asked" flag (Paso 6) and widget
 * ids (Paso 7). Existing keys/files are preserved from CatLauntaPreferences.
 */
class SettingsRepository(context: Context) {

    private val appContext: Context = context.applicationContext
    private val store: DataStore<Preferences> = appContext.dataStore

    // ---- Launcher settings (Fase 3 Paso 8) ----

    val settingsFlow: Flow<LauncherSettings> = store.data
        .catch { error ->
            if (error is IOException) emit(emptyPreferences()) else throw error
        }
        .map { preferences -> preferences.toLauncherSettings() }

    suspend fun currentSettings(): LauncherSettings = settingsFlow.first()

    /** Applies [transform] to the current settings and persists the result sanitized. */
    suspend fun updateSettings(transform: (LauncherSettings) -> LauncherSettings) {
        store.edit { preferences ->
            preferences.writeSettings(transform(preferences.toLauncherSettings()))
        }
    }

    suspend fun setMaxFavorites(maxFavorites: Int) {
        store.edit { it[MAX_FAVORITES_KEY] = maxFavorites.coerceIn(
            LauncherSettings.MIN_MAX_FAVORITES,
            LauncherSettings.MAX_MAX_FAVORITES,
        ) }
    }

    suspend fun setLastUsedCategory(category: Category) {
        store.edit { it[LAST_USED_CATEGORY_KEY] = category.name }
    }

    // ---- Category overrides (Paso 2): key = "category_override_<packageName>" ----

    val categoryOverridesFlow: Flow<Map<String, Category>> = store.data
        .catch { error ->
            if (error is IOException) emit(emptyPreferences()) else throw error
        }
        .map { preferences ->
            preferences.asMap().entries
                .filter { (key, _) -> key.name.startsWith(OVERRIDE_PREFIX) }
                .mapNotNull { (key, value) ->
                    val packageName = key.name.removePrefix(OVERRIDE_PREFIX)
                    val category = (value as? String)?.let { runCatching { Category.valueOf(it) }.getOrNull() }
                    if (packageName.isNotBlank() && category != null) packageName to category else null
                }
                .toMap()
        }

    suspend fun currentCategoryOverrides(): Map<String, Category> = categoryOverridesFlow.first()

    suspend fun setCategoryOverride(packageName: String, category: Category) {
        store.edit { it[stringPreferencesKey(OVERRIDE_PREFIX + packageName)] = category.name }
    }

    // ---- Favourites (Paso 3): one ordered comma-separated string (order matters) ----
    // Stored list is never truncated here: when maxFavorites is lowered the
    // saved favourites stay intact and only the first N are shown (Paso 8).

    val favouritePackageNamesFlow: Flow<List<String>> = store.data
        .catch { error ->
            if (error is IOException) emit(emptyPreferences()) else throw error
        }
        .map { preferences ->
            preferences[FAVOURITES_KEY]
                ?.split(",")
                ?.filter { it.isNotBlank() }
                ?: emptyList()
        }

    suspend fun setFavouritePackageNames(packageNames: List<String>) {
        val cleaned = packageNames.filter { it.isNotBlank() }
        store.edit { preferences ->
            if (cleaned.isEmpty()) {
                preferences.remove(FAVOURITES_KEY)
            } else {
                preferences[FAVOURITES_KEY] = cleaned.joinToString(",")
            }
        }
    }

    // ---- Notification listener permission asked flag (Paso 6) ----

    /**
     * Returns true (and records that we asked) only the first time the access
     * has not been granted, so the settings screen is never reopened on every
     * launch. The home edit mode keeps a manual way to ask again.
     */
    suspend fun consumeNotificationAccessRequest(): Boolean {
        if (isOurNotificationListenerEnabled(appContext)) return false
        val alreadyAsked = store.data.first()[NOTIFICATION_ACCESS_ASKED_KEY] ?: false
        if (alreadyAsked) return false
        store.edit { it[NOTIFICATION_ACCESS_ASKED_KEY] = true }
        return true
    }

    // ---- Widget ids (Paso 7): one comma-separated string (no IntSet key type) ----

    val widgetIdsFlow: Flow<List<Int>> = store.data
        .catch { error ->
            if (error is IOException) emit(emptyPreferences()) else throw error
        }
        .map { preferences ->
            preferences[WIDGET_IDS_KEY]
                ?.split(",")
                ?.mapNotNull { it.toIntOrNull() }
                ?: emptyList()
        }

    suspend fun setWidgetIds(widgetIds: Collection<Int>) {
        store.edit { preferences ->
            val cleaned = widgetIds.distinct()
            if (cleaned.isEmpty()) {
                preferences.remove(WIDGET_IDS_KEY)
            } else {
                preferences[WIDGET_IDS_KEY] = cleaned.joinToString(",")
            }
        }
    }

    // ---- Settings mapping helpers ----

    private fun Preferences.toLauncherSettings(): LauncherSettings {
        val defaults = LauncherSettings()
        return LauncherSettings(
            maxFavorites = this[MAX_FAVORITES_KEY] ?: defaults.maxFavorites,
            showClock = this[SHOW_CLOCK_KEY] ?: defaults.showClock,
            showDate = this[SHOW_DATE_KEY] ?: defaults.showDate,
            showBattery = this[SHOW_BATTERY_KEY] ?: defaults.showBattery,
            showMusicWidget = this[SHOW_MUSIC_WIDGET_KEY] ?: defaults.showMusicWidget,
            clock24h = this[CLOCK_24H_KEY] ?: defaults.clock24h,
            railSide = enumOrDefault(this[RAIL_SIDE_KEY], defaults.railSide),
            edgeSlideEnabled = this[EDGE_SLIDE_ENABLED_KEY] ?: defaults.edgeSlideEnabled,
            defaultCategory = enumOrDefault(this[DEFAULT_CATEGORY_KEY], defaults.defaultCategory),
            lastUsedCategory = this[LAST_USED_CATEGORY_KEY]
                ?.let { runCatching { Category.valueOf(it) }.getOrNull() },
            showEmptyCategories = this[SHOW_EMPTY_CATEGORIES_KEY] ?: defaults.showEmptyCategories,
            gestureSwipeUp = enumOrDefault(this[GESTURE_SWIPE_UP_KEY], defaults.gestureSwipeUp),
            gestureSwipeDown = enumOrDefault(this[GESTURE_SWIPE_DOWN_KEY], defaults.gestureSwipeDown),
            gestureDoubleTap = enumOrDefault(this[GESTURE_DOUBLE_TAP_KEY], defaults.gestureDoubleTap),
            haptics = this[HAPTICS_KEY] ?: defaults.haptics,
            animations = this[ANIMATIONS_KEY] ?: defaults.animations,
            scrimAlpha = this[SCRIM_ALPHA_KEY] ?: defaults.scrimAlpha,
            fontScale = enumOrDefault(this[FONT_SCALE_KEY], defaults.fontScale),
            colorPreset = enumOrDefault(this[COLOR_PRESET_KEY], defaults.colorPreset),
            webSearchProvider = enumOrDefault(this[WEB_SEARCH_PROVIDER_KEY], defaults.webSearchProvider),
            searchContacts = this[SEARCH_CONTACTS_KEY] ?: defaults.searchContacts,
            autoOpenSingleResult = this[AUTO_OPEN_SINGLE_RESULT_KEY] ?: defaults.autoOpenSingleResult,
            hiddenApps = this[HIDDEN_APPS_KEY] ?: defaults.hiddenApps,
            onboardingDone = this[ONBOARDING_DONE_KEY] ?: defaults.onboardingDone,
        ).sanitized()
    }

    private fun MutablePreferences.writeSettings(settings: LauncherSettings) {
        val clean = settings.sanitized()
        this[MAX_FAVORITES_KEY] = clean.maxFavorites
        this[SHOW_CLOCK_KEY] = clean.showClock
        this[SHOW_DATE_KEY] = clean.showDate
        this[SHOW_BATTERY_KEY] = clean.showBattery
        this[SHOW_MUSIC_WIDGET_KEY] = clean.showMusicWidget
        this[CLOCK_24H_KEY] = clean.clock24h
        this[RAIL_SIDE_KEY] = clean.railSide.name
        this[EDGE_SLIDE_ENABLED_KEY] = clean.edgeSlideEnabled
        this[DEFAULT_CATEGORY_KEY] = clean.defaultCategory.name
        if (clean.lastUsedCategory == null) {
            remove(LAST_USED_CATEGORY_KEY)
        } else {
            this[LAST_USED_CATEGORY_KEY] = clean.lastUsedCategory.name
        }
        this[SHOW_EMPTY_CATEGORIES_KEY] = clean.showEmptyCategories
        this[GESTURE_SWIPE_UP_KEY] = clean.gestureSwipeUp.name
        this[GESTURE_SWIPE_DOWN_KEY] = clean.gestureSwipeDown.name
        this[GESTURE_DOUBLE_TAP_KEY] = clean.gestureDoubleTap.name
        this[HAPTICS_KEY] = clean.haptics
        this[ANIMATIONS_KEY] = clean.animations
        this[SCRIM_ALPHA_KEY] = clean.scrimAlpha
        this[FONT_SCALE_KEY] = clean.fontScale.name
        this[COLOR_PRESET_KEY] = clean.colorPreset.name
        this[WEB_SEARCH_PROVIDER_KEY] = clean.webSearchProvider.name
        this[SEARCH_CONTACTS_KEY] = clean.searchContacts
        this[AUTO_OPEN_SINGLE_RESULT_KEY] = clean.autoOpenSingleResult
        this[HIDDEN_APPS_KEY] = clean.hiddenApps
        this[ONBOARDING_DONE_KEY] = clean.onboardingDone
    }

    private inline fun <reified T : Enum<T>> enumOrDefault(value: String?, fallback: T): T =
        value?.let { runCatching { enumValueOf<T>(it) }.getOrNull() } ?: fallback

    companion object {
        private const val OVERRIDE_PREFIX = "category_override_"

        // Keys preserved from CatLauntaPreferences (Paso 2/3/6/7).
        private val FAVOURITES_KEY = stringPreferencesKey("favourite_packages")
        private val NOTIFICATION_ACCESS_ASKED_KEY = booleanPreferencesKey("notification_access_asked")
        private val WIDGET_IDS_KEY = stringPreferencesKey("widget_ids")

        // Fase 3 Paso 8 settings keys (names as in the spec table).
        private val MAX_FAVORITES_KEY = intPreferencesKey("maxFavorites")
        private val SHOW_CLOCK_KEY = booleanPreferencesKey("showClock")
        private val SHOW_DATE_KEY = booleanPreferencesKey("showDate")
        private val SHOW_BATTERY_KEY = booleanPreferencesKey("showBattery")
        private val SHOW_MUSIC_WIDGET_KEY = booleanPreferencesKey("showMusicWidget")
        private val CLOCK_24H_KEY = booleanPreferencesKey("clock24h")
        private val RAIL_SIDE_KEY = stringPreferencesKey("railSide")
        private val EDGE_SLIDE_ENABLED_KEY = booleanPreferencesKey("edgeSlideEnabled")
        private val DEFAULT_CATEGORY_KEY = stringPreferencesKey("defaultCategory")
        private val LAST_USED_CATEGORY_KEY = stringPreferencesKey("lastUsedCategory")
        private val SHOW_EMPTY_CATEGORIES_KEY = booleanPreferencesKey("showEmptyCategories")
        private val GESTURE_SWIPE_UP_KEY = stringPreferencesKey("gestureSwipeUp")
        private val GESTURE_SWIPE_DOWN_KEY = stringPreferencesKey("gestureSwipeDown")
        private val GESTURE_DOUBLE_TAP_KEY = stringPreferencesKey("gestureDoubleTap")
        private val HAPTICS_KEY = booleanPreferencesKey("haptics")
        private val ANIMATIONS_KEY = booleanPreferencesKey("animations")
        private val SCRIM_ALPHA_KEY = floatPreferencesKey("scrimAlpha")
        private val FONT_SCALE_KEY = stringPreferencesKey("fontScale")
        private val COLOR_PRESET_KEY = stringPreferencesKey("colorPreset")
        private val WEB_SEARCH_PROVIDER_KEY = stringPreferencesKey("webSearchProvider")
        private val SEARCH_CONTACTS_KEY = booleanPreferencesKey("searchContacts")
        private val AUTO_OPEN_SINGLE_RESULT_KEY = booleanPreferencesKey("autoOpenSingleResult")
        private val HIDDEN_APPS_KEY = stringSetPreferencesKey("hiddenApps")
        private val ONBOARDING_DONE_KEY = booleanPreferencesKey("onboardingDone")

        // Value of the secure setting holding enabled notification listeners
        // (there is no public Settings.Secure constant for it in the SDK stub).
        private const val ENABLED_NOTIFICATION_LISTENERS = "enabled_notification_listeners"

        /** True when our MusicNotificationListenerService is enabled by the user. */
        fun isOurNotificationListenerEnabled(context: Context): Boolean {
            val enabled = Settings.Secure.getString(
                context.contentResolver,
                ENABLED_NOTIFICATION_LISTENERS,
            ) ?: return false
            val ours = ComponentName(context, MusicNotificationListenerService::class.java)
            return enabled.split(':').any { entry ->
                ComponentName.unflattenFromString(entry) == ours
            }
        }
    }
}
