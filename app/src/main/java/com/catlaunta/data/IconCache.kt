package com.catlaunta.data

import android.graphics.drawable.Drawable
import android.util.LruCache

/**
 * In-memory icon cache keyed by packageName (Paso 1 robustness requirement).
 *
 * Access may come from a background coroutine (loading) and from the main thread
 * (invalidation on PACKAGE_CHANGED), so every operation is synchronized.
 */
class IconCache {

    private val lock = Any()
    private val cache = object : LruCache<String, Drawable>(MAX_ENTRIES) {
        override fun sizeOf(key: String, value: Drawable): Int = 1
    }

    fun get(packageName: String): Drawable? = synchronized(lock) { cache.get(packageName) }

    fun put(packageName: String, icon: Drawable) {
        synchronized(lock) { cache.put(packageName, icon) }
    }

    fun invalidate(packageName: String) {
        synchronized(lock) { cache.remove(packageName) }
    }

    fun clear() {
        synchronized(lock) { cache.evictAll() }
    }

    private companion object {
        const val MAX_ENTRIES = 256
    }
}
