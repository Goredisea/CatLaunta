package com.catlaunta.data

import android.content.Context
import android.content.pm.LauncherApps
import android.content.pm.ShortcutInfo
import android.os.Process
import androidx.compose.ui.graphics.ImageBitmap
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** One app shortcut as shown in the pop-up, with the host app's rasterized icon. */
data class ShortcutUi(
    val id: String,
    val label: String,
    val icon: ImageBitmap?,
    val info: ShortcutInfo,
)

/**
 * Reads dynamic/manifest/pinned shortcuts through [LauncherApps]. Every entry
 * point is guarded: without shortcut host permission (we are not the default
 * launcher) the pop-up simply hides the section instead of crashing.
 */
class ShortcutRepository(context: Context) {

    private val appContext: Context = context.applicationContext
    private val launcherApps: LauncherApps? =
        appContext.getSystemService(LauncherApps::class.java)

    fun hasHostPermission(): Boolean = runCatching {
        launcherApps?.hasShortcutHostPermission() ?: false
    }.getOrDefault(false)

    suspend fun loadShortcuts(packageName: String): List<ShortcutUi> =
        withContext(Dispatchers.IO) {
            runCatching { loadShortcutsInternal(packageName) }.getOrDefault(emptyList())
        }

    private fun loadShortcutsInternal(packageName: String): List<ShortcutUi> {
            if (packageName.isBlank() || !hasHostPermission()) return emptyList()

            val query = LauncherApps.ShortcutQuery().apply {
                setPackage(packageName)
                setQueryFlags(
                    LauncherApps.ShortcutQuery.FLAG_MATCH_DYNAMIC or
                        LauncherApps.ShortcutQuery.FLAG_MATCH_MANIFEST or
                        LauncherApps.ShortcutQuery.FLAG_MATCH_PINNED,
                )
            }
            val infos: List<ShortcutInfo> = runCatching {
                launcherApps?.getShortcuts(query, Process.myUserHandle()).orEmpty()
            }.getOrDefault(emptyList())

            return infos.mapNotNull { info: ShortcutInfo ->
                val label = info.shortLabel ?: info.longLabel ?: info.id
                if (label.isNullOrBlank()) return@mapNotNull null
                // ShortcutInfo exposes no public icon; the host app's icon
                // identifies the row just as well.
                val icon = runCatching {
                    appContext.packageManager.getApplicationIcon(packageName)
                        ?.let { IconCache.asImage(IconCache.rasterize(it)) }
                }.getOrNull()
                ShortcutUi(id = info.id, label = label.toString(), icon = icon, info = info)
            }
                .distinctBy { it.id }
                .sortedBy { it.label.lowercase(Locale.ROOT) }
        }

    fun start(shortcut: ShortcutUi): Boolean = runCatching {
        if (!hasHostPermission()) return false
        launcherApps?.startShortcut(shortcut.info, null, null)
        true
    }.getOrDefault(false)
}
