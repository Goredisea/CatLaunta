package com.catlaunta.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.catlaunta.model.LauncherSettings
import java.io.IOException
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
            if (error is IOException) emit(emptyPreferences()) else throw error
        }
        .map { it.toLauncherSettings() }

    /** One ordered, comma-separated list so favorites keep their order. */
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

    val hiddenPackageNamesFlow: Flow<Set<String>> = store.data
        .catch { error ->
            if (error is IOException) emit(emptyPreferences()) else throw error
        }
        .map { it[HIDDEN_APPS_KEY] ?: emptySet() }

    suspend fun currentSettings(): LauncherSettings = settingsFlow.first()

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
            lightTheme = this[LIGHT_THEME_KEY] ?: defaults.lightTheme,
            monochromeIcons = this[MONOCHROME_ICONS_KEY] ?: defaults.monochromeIcons,
            dim = (this[DIM_KEY] ?: defaults.dim).coerceIn(0f, 1f),
        )
    }

    private fun MutablePreferences.writeSettings(settings: LauncherSettings) {
        this[SHOW_CLOCK_KEY] = settings.showClock
        this[SHOW_DATE_KEY] = settings.showDate
        this[SHOW_BATTERY_KEY] = settings.showBattery
        settings.clock24h?.let { this[CLOCK_24H_KEY] = it } ?: remove(CLOCK_24H_KEY)
        this[LIGHT_THEME_KEY] = settings.lightTheme
        this[MONOCHROME_ICONS_KEY] = settings.monochromeIcons
        this[DIM_KEY] = settings.dim.coerceIn(0f, 1f)
    }

    private companion object {
        val FAVOURITES_KEY = stringPreferencesKey("favourite_packages")
        val HIDDEN_APPS_KEY = stringSetPreferencesKey("hidden_apps")
        val SHOW_CLOCK_KEY = booleanPreferencesKey("showClock")
        val SHOW_DATE_KEY = booleanPreferencesKey("showDate")
        val SHOW_BATTERY_KEY = booleanPreferencesKey("showBattery")
        val CLOCK_24H_KEY = booleanPreferencesKey("clock24h")
        val LIGHT_THEME_KEY = booleanPreferencesKey("lightTheme")
        val MONOCHROME_ICONS_KEY = booleanPreferencesKey("monochromeIcons")
        val DIM_KEY = floatPreferencesKey("wallpaperDim")
    }
}
