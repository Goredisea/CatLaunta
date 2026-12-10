package com.catlaunta.data

import android.graphics.drawable.Drawable
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import android.util.LruCache

/**
 * Rasterizes app icons once and keeps the resulting bitmaps in an LRU cache.
 * Access can come from a background loader and the main thread, so every
 * operation is synchronized.
 */
class IconCache {

    private val lock = Any()
    private val cache = object : LruCache<String, ImageBitmap>(MAX_ENTRIES) {
        override fun sizeOf(key: String, value: ImageBitmap): Int = 1
    }

    fun get(key: String): ImageBitmap? = synchronized(lock) { cache.get(key) }

    fun put(key: String, icon: ImageBitmap) {
        synchronized(lock) { cache.put(key, icon) }
    }

    fun invalidate(packageName: String) {
        synchronized(lock) {
            cache.snapshot().keys
                .filter { it.startsWith("$packageName|") }
                .forEach { cache.remove(it) }
        }
    }

    fun clear() {
        synchronized(lock) { cache.evictAll() }
    }

    companion object {
        private const val MAX_ENTRIES = 256

        /** Draws any drawable into a square bitmap with transparent padding. */
        fun rasterize(drawable: Drawable, sizePx: Int = 192): ImageBitmap {
            val bitmap = android.graphics.Bitmap.createBitmap(
                sizePx,
                sizePx,
                android.graphics.Bitmap.Config.ARGB_8888,
            )
            val canvas = android.graphics.Canvas(bitmap)
            drawable.setBounds(0, 0, sizePx, sizePx)
            drawable.draw(canvas)
            return bitmap.asImageBitmap()
        }
    }
}
