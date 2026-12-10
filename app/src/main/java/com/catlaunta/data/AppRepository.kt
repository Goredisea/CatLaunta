package com.catlaunta.data

import android.content.Context
import android.content.Intent
import com.catlaunta.model.AppInfo
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Loads launchable apps with PackageManager, off the main thread, resolves
 * their category (Paso 2) and their final icon (Paso 5).
 *
 * Manual category overrides are read through [categoryOverridesProvider] on
 * every load, so a change made from the UI takes effect on the next refresh.
 */
class AppRepository(
    context: Context,
    private val iconCache: IconCache = IconCache(),
    private val categoryOverridesProvider: suspend () -> Map<String, com.catlaunta.model.Category> = { emptyMap() },
) {

    private val appContext: Context = context.applicationContext
    private val iconProcessor = IconProcessor(appContext)

    suspend fun loadApps(): List<AppInfo> = withContext(Dispatchers.Default) {
        val packageManager = appContext.packageManager
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)

        // Flag 0 exactly as written in the spec. The ResolveInfoFlags overload
        // exists since API 33; the int overload still works on all levels.
        @Suppress("DEPRECATION")
        val resolveInfos = packageManager.queryIntentActivities(intent, 0)
        val overrides = runCatching { categoryOverridesProvider() }.getOrDefault(emptyMap())

        resolveInfos
            // Fase 3 Paso 8: never list CatLaunta itself (SettingsActivity is
            // LAUNCHER and would otherwise show up in drawer/search/favourites).
            .filter { it.activityInfo?.packageName != appContext.packageName }
            .mapNotNull { resolveInfo ->
                val activityInfo = resolveInfo.activityInfo ?: return@mapNotNull null
                val packageName = activityInfo.packageName
                val activityName = activityInfo.name ?: return@mapNotNull null
                val label = resolveInfo.loadLabel(packageManager)?.toString()
                    ?.takeIf { it.isNotBlank() }
                    ?: packageName

                // ApplicationInfo.category exists since API 26 (= minSdk), safe to read.
                val androidCategory = activityInfo.applicationInfo?.category
                    ?: CategoryResolver.ANDROID_CATEGORY_UNDEFINED
                val category = CategoryResolver.resolve(androidCategory, packageName, overrides)

                val icon = loadIcon(packageName, category) {
                    resolveInfo.loadIcon(packageManager)
                } ?: return@mapNotNull null

                AppInfo(
                    label = label,
                    icon = icon,
                    packageName = packageName,
                    activityName = activityName,
                    category = category,
                )
            }
            .sortedBy { it.label.lowercase(Locale.ROOT) }
    }

    fun invalidateIcon(packageName: String) {
        iconCache.invalidate(packageName)
    }

    private fun loadIcon(
        packageName: String,
        category: com.catlaunta.model.Category,
        loader: () -> android.graphics.drawable.Drawable?,
    ): android.graphics.drawable.Drawable? {
        iconCache.get(packageName)?.let { return it }
        val original = loader() ?: return null
        val processed = iconProcessor.process(packageName, category, original)
        iconCache.put(packageName, processed)
        return processed
    }
}
