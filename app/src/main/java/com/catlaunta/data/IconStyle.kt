package com.catlaunta.data

import com.catlaunta.model.LauncherSettings

/** Everything the icon renderer needs to know. */
data class IconStyle(
    val tintArgb: Int,
    val iconPackPackage: String?,
    val tintIconPack: Boolean,
)

fun LauncherSettings.toIconStyle(): IconStyle = IconStyle(
    tintArgb = textColorPreset.argb.toInt(),
    iconPackPackage = iconPackPackage,
    tintIconPack = tintIconPack,
)
