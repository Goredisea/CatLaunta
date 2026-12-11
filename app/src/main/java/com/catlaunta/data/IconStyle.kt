package com.catlaunta.data

import com.catlaunta.model.IconStyleMode
import com.catlaunta.model.LauncherSettings

/** Everything the icon renderer needs to know. */
data class IconStyle(
    val tintArgb: Int,
    val mode: IconStyleMode,
    val iconPackPackage: String?,
    val tintIconPack: Boolean,
    /** Per-app render overrides: "arcticons", "letter" or "original". */
    val iconOverrides: Map<String, String> = emptyMap(),
)

fun LauncherSettings.toIconStyle(): IconStyle = IconStyle(
    tintArgb = textColorPreset.argb.toInt(),
    mode = iconStyleMode,
    iconPackPackage = iconPackPackage,
    tintIconPack = tintIconPack,
)
