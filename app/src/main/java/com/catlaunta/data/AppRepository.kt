package com.catlaunta.data

import android.content.Context
import android.content.Intent
import com.catlaunta.model.AppInfo
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Loads launchable apps with PackageManager, off the main thread.
 *
 * Paso 1 scope: flat list of every activity answering ACTION_MAIN +
 * CATEGORY_LAUNCHER, sorted by label. Categorization is Paso 2, so
 * [AppInfo.category] stays at its provisional default here.
 */
class AppRepository(
    context: Context,
    private val iconCache: IconCache = IconCache(),
) {

    private val appContext: Context = context.applicationContext

    suspend fun loadApps(): List<AppInfo> = withContext(Dispatchers.Default) {
        val packageManager = appContext.packageManager
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)

        // Flag 0 exactly as written in the spec. The ResolveInfoFlags overload
        // exists since API 33; the int overload still works on all levels.
        @Suppress("DEPRECATION")
        val resolveInfos = packageManager.queryIntentActivities(intent, 0)

        resolveInfos
            .mapNotNull { resolveInfo ->
                val activityInfo = resolveInfo.activityInfo ?: return@mapNotNull null
                val packageName = activityInfo.packageName
                val activityName = activityInfo.name ?: return@mapNotNull null
                val label = resolveInfo.loadLabel(packageManager)?.toString()
                    ?.takeIf { it.isNotBlank() }
                    ?: packageName
                val icon = loadIcon(packageName) {
                    resolveInfo.loadIcon(packageManager)
                } ?: return@mapNotNull null

                AppInfo(
                    label = label,
                    icon = icon,
                    packageName = packageName,
                    activityName = activityName,
                )
            }
            .sortedBy { it.label.lowercase(Locale.ROOT) }
    }

    fun invalidateIcon(packageName: String) {
        iconCache.invalidate(packageName)
    }

    private fun loadIcon(packageName: String, loader: () -> android.graphics.drawable.Drawable?): android.graphics.drawable.Drawable? {
        iconCache.get(packageName)?.let { return it }
        val icon = loader() ?: return null
        iconCache.put(packageName, icon)
        return icon
    }
}
