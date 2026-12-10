package com.catlaunta.data

import android.content.ComponentName
import android.content.Context
import android.provider.Settings
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.catlaunta.model.Category
import java.io.IOException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "catlaunta")

/**
 * All DataStore (Preferences) persistence for CatLaunta:
 * category overrides (Paso 2), favourites (Paso 3), the notification-access
 * "already asked" flag (Paso 6) and widget ids (Paso 7).
 */
class CatLauntaPreferences(context: Context) {

    private val appContext: Context = context.applicationContext
    private val store: DataStore<Preferences> = appContext.dataStore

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

    // ---- Favourites (Paso 3): one ordered comma-separated string (max 8, order matters) ----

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
        val cleaned = packageNames.filter { it.isNotBlank() }.take(MAX_FAVOURITES)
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

    // ---- Widget ids (Paso 7) ----

    // Widget ids are stored as one comma-separated string: Preferences has no
    // IntSet key type (only primitives, String, String-set and ByteArray).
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

    companion object {
        const val MAX_FAVOURITES = 8

        private const val OVERRIDE_PREFIX = "category_override_"
        private val FAVOURITES_KEY = stringPreferencesKey("favourite_packages")
        private val NOTIFICATION_ACCESS_ASKED_KEY = booleanPreferencesKey("notification_access_asked")
        private val WIDGET_IDS_KEY = stringPreferencesKey("widget_ids")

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
