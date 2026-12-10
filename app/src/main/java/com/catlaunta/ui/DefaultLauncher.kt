package com.catlaunta.ui

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.provider.Settings
import com.catlaunta.R

/**
 * Default-home helpers (Fase 3 Paso 8 provisional, Paso 13 will upgrade the
 * request flow to RoleManager on API 29+).
 *
 * All signatures/constants verified against the SDK 35 android.jar:
 * `Settings.ACTION_HOME_SETTINGS`, `Intent.ACTION_SET_WALLPAPER`,
 * `PackageManager.MATCH_DEFAULT_ONLY` and `resolveActivity(Intent, int)`.
 */
object DefaultLauncher {

    /** True when CatLaunta is the current default home app. */
    fun isDefaultHome(context: Context): Boolean {
        val homeIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
        val resolveInfo = context.packageManager.resolveActivity(
            homeIntent,
            PackageManager.MATCH_DEFAULT_ONLY,
        )
        return resolveInfo?.activityInfo?.packageName == context.packageName
    }

    /** Provisional Paso 8 action: opens the system Home settings screen. */
    fun createSetDefaultIntent(): Intent = Intent(Settings.ACTION_HOME_SETTINGS)

    /** Wallpaper chooser launched from the home menu. */
    fun createWallpaperChooserIntent(context: Context): Intent =
        Intent.createChooser(
            Intent(Intent.ACTION_SET_WALLPAPER),
            context.getString(R.string.wallpaper),
        )
}
