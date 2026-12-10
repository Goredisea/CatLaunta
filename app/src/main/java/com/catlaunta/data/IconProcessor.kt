package com.catlaunta.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.drawable.AdaptiveIconDrawable
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.os.Build
import androidx.core.content.ContextCompat
import com.catlaunta.R
import com.catlaunta.model.Category

/**
 * Paso 5: resolves the final icon for each app, in this order:
 * 1. Our own outline vector for common apps, matched by known package/keywords
 *    (music, gallery, files, store, camera, settings, browser).
 * 2. The adaptive-icon monochrome layer (API 33+, guarded with SDK_INT), tinted cream.
 * 3. Fallback: the original icon as a cream silhouette.
 *
 * The result is always a [BitmapDrawable] normalized to [SIZE_PX]; [AppRepository]
 * stores this processed result in the Paso 1 cache.
 */
class IconProcessor(context: Context) {

    private val appContext: Context = context.applicationContext

    fun process(packageName: String, category: Category, original: Drawable): Drawable {
        ownVectorRes(packageName)?.let { resId ->
            ContextCompat.getDrawable(appContext, resId)?.let { vector ->
                return BitmapDrawable(appContext.resources, bitmapFromDrawable(vector))
            }
        }

        val source: Drawable = if (
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            original is AdaptiveIconDrawable
        ) {
            runCatching { original.getMonochrome() }.getOrNull() ?: original
        } else {
            original
        }

        val bitmap = bitmapFromDrawable(source)
        return BitmapDrawable(appContext.resources, tintSilhouette(bitmap))
    }

    private fun ownVectorRes(packageName: String): Int? {
        val pkg = packageName.lowercase()
        return when {
            containsAny(pkg, "settings") -> R.drawable.category_system
            containsAny(pkg, "browser", "chrome", "firefox", "opera") -> R.drawable.category_internet
            containsAny(pkg, "camera") -> R.drawable.appicon_camera
            containsAny(pkg, "gallery", "photos", ".photo", "aves") -> R.drawable.appicon_gallery
            containsAny(pkg, "files", "filemanager", "explorer", "zhanghai") -> R.drawable.appicon_files
            containsAny(pkg, "aurora", "droidify", "fdroid", "vending", "appstore", "playstore") ->
                R.drawable.appicon_store
            containsAny(pkg, "poweramp", "maxmpz", "music", "audioplayer", "spotify") ->
                R.drawable.appicon_music
            else -> null
        }
    }

    private fun containsAny(pkg: String, vararg keywords: String): Boolean =
        keywords.any { pkg.contains(it) }

    private fun bitmapFromDrawable(drawable: Drawable): Bitmap {
        val bitmap = Bitmap.createBitmap(SIZE_PX, SIZE_PX, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        drawable.setBounds(0, 0, SIZE_PX, SIZE_PX)
        drawable.draw(canvas)
        return bitmap
    }

    private fun tintSilhouette(source: Bitmap): Bitmap {
        val tinted = Bitmap.createBitmap(source.width, source.height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(tinted)
        canvas.drawBitmap(source, 0f, 0f, null)
        val paint = Paint().apply {
            color = CREAM_INT
            xfermode = PorterDuffXfermode(PorterDuff.Mode.SRC_IN)
        }
        canvas.drawRect(0f, 0f, source.width.toFloat(), source.height.toFloat(), paint)
        return tinted
    }

    private companion object {
        const val SIZE_PX = 192
        val CREAM_INT: Int = 0xFFEFE5C3.toInt()
    }
}
