package com.catlaunta.data

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.drawable.AdaptiveIconDrawable
import android.graphics.drawable.Drawable
import android.os.Build
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import com.catlaunta.model.AppInfo
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Loads every launchable activity off the main thread. Icons are rendered once
 * to bitmaps and cached. Monochrome mode silhouettes the icon and tints it white.
 */
class AppRepository(context: Context) {

    private val appContext: Context = context.applicationContext
    private val iconCache = IconCache()

    suspend fun loadApps(monochrome: Boolean): List<AppInfo> = withContext(Dispatchers.Default) {
        val packageManager = appContext.packageManager
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)

        @Suppress("DEPRECATION")
        val resolveInfos = packageManager.queryIntentActivities(intent, 0)

        resolveInfos
            .filter { it.activityInfo?.packageName != appContext.packageName }
            .mapNotNull { resolveInfo ->
                val activityInfo = resolveInfo.activityInfo ?: return@mapNotNull null
                val packageName = activityInfo.packageName ?: return@mapNotNull null
                val activityName = activityInfo.name ?: return@mapNotNull null
                val label = resolveInfo.loadLabel(packageManager)?.toString()
                    ?.takeIf { it.isNotBlank() }
                    ?: packageName

                val icon = loadIcon(packageName, monochrome) {
                    resolveInfo.loadIcon(packageManager)
                } ?: return@mapNotNull null

                AppInfo(
                    label = label.trim(),
                    packageName = packageName,
                    activityName = activityName,
                    icon = icon,
                )
            }
            .sortedBy { it.label.lowercase(Locale.ROOT) }
            .distinctBy { it.packageName }
    }

    fun invalidateIcon(packageName: String) {
        iconCache.invalidate(packageName)
    }

    private fun loadIcon(
        packageName: String,
        monochrome: Boolean,
        loader: () -> Drawable?,
    ): ImageBitmap? {
        val key = "$packageName|${if (monochrome) "mono" else "color"}"
        iconCache.get(key)?.let { return it }

        val original = loader() ?: return null
        val processed = if (monochrome) {
            monochromeBitmap(packageName, original)
        } else {
            IconCache.rasterize(original)
        }
        iconCache.put(key, processed)
        return processed
    }

    private fun monochromeBitmap(packageName: String, original: Drawable): ImageBitmap {
        val source: Drawable = if (
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            original is AdaptiveIconDrawable
        ) {
            runCatching { original.monochrome }.getOrNull() ?: original
        } else {
            original
        }

        val size = 192
        val sourceBitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val sourceCanvas = Canvas(sourceBitmap)
        source.setBounds(0, 0, size, size)
        source.draw(sourceCanvas)

        val tinted = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(tinted)
        canvas.drawBitmap(sourceBitmap, 0f, 0f, null)
        val paint = Paint().apply {
            color = 0xFFFFFFFF.toInt()
            xfermode = PorterDuffXfermode(PorterDuff.Mode.SRC_IN)
        }
        canvas.drawRect(0f, 0f, size.toFloat(), size.toFloat(), paint)
        sourceBitmap.recycle()
        return tinted.asImageBitmap()
    }
}
