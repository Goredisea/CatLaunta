package com.catlaunta.ui.components

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import androidx.compose.foundation.Image
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap

/**
 * Shows an app [icon] in Compose.
 *
 * Paso 1 displays the original icon as-is (converted to a bitmap); monochrome
 * outline tinting is Paso 5. Conversion is remembered per icon/package so a
 * reload with a fresh Drawable re-renders.
 */
@Composable
fun AppIcon(
    icon: Drawable,
    packageName: String,
    modifier: Modifier = Modifier,
) {
    val bitmap = remember(packageName, icon) { icon.toBitmap() }
    Image(
        bitmap = bitmap.asImageBitmap(),
        contentDescription = null,
        modifier = modifier,
    )
}

private fun Drawable.toBitmap(): Bitmap {
    if (this is BitmapDrawable && bitmap.width > 0 && bitmap.height > 0) {
        return bitmap
    }
    val width = intrinsicWidth.takeIf { it > 0 } ?: FALLBACK_SIZE_PX
    val height = intrinsicHeight.takeIf { it > 0 } ?: FALLBACK_SIZE_PX
    val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    setBounds(0, 0, width, height)
    draw(canvas)
    return bitmap
}

private const val FALLBACK_SIZE_PX = 96
