package com.catlaunta.model

import android.graphics.drawable.Drawable

/**
 * A launchable app as reported by PackageManager.
 *
 * [category] is provisional in Paso 1 (always [Category.OTHER]); it is resolved in
 * Paso 2. [icon] is kept as a [Drawable] per the spec; the Compose layer converts
 * it to a bitmap for display (see ui/components/AppIcon).
 */
data class AppInfo(
    val label: String,
    val icon: Drawable,
    val packageName: String,
    val activityName: String,
    val category: Category = Category.OTHER,
)
