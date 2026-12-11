package com.catlaunta.model

import androidx.compose.ui.graphics.ImageBitmap

/** A launchable app as resolved from PackageManager. */
data class AppInfo(
    val label: String,
    val packageName: String,
    val activityName: String,
    val icon: ImageBitmap,
    /** Raw `ApplicationInfo.category` code, -1 when unspecified. */
    val category: Int = -1,
    /** Package install time (epoch ms), 0 when unknown. */
    val firstInstallTime: Long = 0L,
) {
    val key: String get() = "$packageName/$activityName"

    /** First letter used for the alphabetical sections. */
    val section: String
        get() = label.firstOrNull()?.uppercaseChar()
            ?.takeIf { it in 'A'..'Z' }
            ?.toString()
            ?: "#"

    fun matches(query: String): Boolean {
        if (query.isBlank()) return true
        return label.contains(query, ignoreCase = true) ||
            packageName.contains(query, ignoreCase = true)
    }
}
