package com.catlaunta.data

import android.content.Context

/**
 * Applies the bundled Miku wallpaper to the system wallpaper. The launcher
 * window itself stays transparent over the system wallpaper, so changing
 * the wallpaper in system settings takes effect instantly with no overlay.
 */
object SystemWallpaperActions {

    fun applyMikuWallpaper(context: Context): Boolean = runCatching {
        val manager = android.app.WallpaperManager.getInstance(context)
        manager.setResource(com.catlaunta.R.raw.default_miku_wallpaper)
        true
    }.getOrDefault(false)
}
