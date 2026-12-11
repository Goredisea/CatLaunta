package com.catlaunta.data

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.drawable.Drawable
import android.util.LruCache
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.asImageBitmap

/**
 * Rasterizes app icons once and keeps the resulting bitmaps in an LRU cache
 * sized in bytes (up to 32 MB, keyed by the composite style key built in
 * AppRepository). Rendering happens off the main thread; all cache access
 * is synchronized.
 */
class IconCache {

    private val lock = Any()
    private val cache = object : LruCache<String, ImageBitmap>(MAX_KB) {
        override fun sizeOf(key: String, value: ImageBitmap): Int =
            (value.asAndroidBitmap().byteCount / 1024).coerceAtLeast(1)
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
        /** 1/8 of heap, capped at 32 MB, expressed in KB for LruCache. */
        private val MAX_KB: Int = (Runtime.getRuntime().maxMemory() / 8 / 1024)
            .coerceIn(8 * 1024L, 32 * 1024L).toInt()
        const val ICON_SIZE = 192
        private const val DISPLAY_ICON_DP = 38f
        private const val INITIAL_STROKE_DP = 1.5f
        private const val OUTLINE_RADIUS_FRACTION = 0.021f

        private fun blankBitmap(width: Int, height: Int): Bitmap =
            runCatching {
                Bitmap.createBitmap(
                    width.coerceAtLeast(1),
                    height.coerceAtLeast(1),
                    Bitmap.Config.ARGB_8888,
                )
            }.getOrElse { Bitmap.createBitmap(1, 1, Bitmap.Config.ARGB_8888) }

        /** Draws any drawable into a square bitmap with transparent padding. */
        fun rasterize(drawable: Drawable, sizePx: Int = ICON_SIZE): Bitmap =
            runCatching {
                val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
                val canvas = Canvas(bitmap)
                drawable.setBounds(0, 0, sizePx, sizePx)
                drawable.draw(canvas)
                bitmap
            }.getOrDefault(blankBitmap(sizePx, sizePx))

        /**
         * Niagara Outline rendering: keeps only the morphological contour of
         * the (already fitted) silhouette, repainted in [colorArgb] with a
         * transparent interior. At the 192px icon size the radius below makes
         * the stroke about 8px wide, i.e. ~1.6dp at the 38dp display size.
         */
        fun outline(source: Bitmap, colorArgb: Int): Bitmap =
            runCatching { outlineInternal(source, colorArgb) }
                .getOrDefault(blankBitmap(source.width, source.height))

        private fun outlineInternal(source: Bitmap, colorArgb: Int): Bitmap {
            val pixels = IntArray(source.width * source.height)
            source.getPixels(pixels, 0, source.width, 0, 0, source.width, source.height)
            val radius = (source.width * OUTLINE_RADIUS_FRACTION)
                .toInt()
                .coerceIn(2, 8)
            val mask = IconAnalysis.outlineAlpha(pixels, source.width, source.height, radius)
            val tinted = Bitmap.createBitmap(
                source.width,
                source.height,
                Bitmap.Config.ARGB_8888,
            )
            if (mask.size == pixels.size) {
                val rgb = colorArgb and 0x00FFFFFF
                val outlined = IntArray(pixels.size) { index ->
                    val alpha = mask[index]
                    if (alpha == 0) 0 else rgb or (alpha shl 24)
                }
                tinted.setPixels(outlined, 0, source.width, 0, 0, source.width, source.height)
            }
            return tinted
        }

        fun tint(source: Bitmap, colorArgb: Int): Bitmap =
            runCatching { tintInternal(source, colorArgb) }
                .getOrDefault(blankBitmap(source.width, source.height))

        private fun tintInternal(source: Bitmap, colorArgb: Int): Bitmap {
            val tinted = Bitmap.createBitmap(source.width, source.height, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(tinted)
            canvas.drawBitmap(source, 0f, 0f, null)
            val paint = Paint().apply {
                color = colorArgb
                xfermode = PorterDuffXfermode(PorterDuff.Mode.SRC_IN)
            }
            canvas.drawRect(0f, 0f, source.width.toFloat(), source.height.toFloat(), paint)
            return tinted
        }

        /**
         * Crops transparent padding and fits the visible glyph into the box.
         * This normalizes adaptive foreground safe-zone padding and legacy icons.
         */
        fun trimAndFit(
            source: Bitmap,
            sizePx: Int = ICON_SIZE,
            paddingFraction: Float = 0.06f,
        ): Bitmap =
            runCatching { trimAndFitInternal(source, sizePx, paddingFraction) }
                .getOrDefault(blankBitmap(sizePx, sizePx))

        private fun trimAndFitInternal(
            source: Bitmap,
            sizePx: Int = ICON_SIZE,
            paddingFraction: Float = 0.06f,
        ): Bitmap {
            val pixels = IntArray(source.width * source.height)
            source.getPixels(pixels, 0, source.width, 0, 0, source.width, source.height)
            val bounds = IconAnalysis.alphaBounds(pixels, source.width, source.height)
                ?: return Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)

            val padding = sizePx * paddingFraction
            val available = sizePx - padding * 2f
            val scale = minOf(
                available / bounds.width.toFloat(),
                available / bounds.height.toFloat(),
            )
            val destWidth = bounds.width * scale
            val destHeight = bounds.height * scale
            val left = (sizePx - destWidth) / 2f
            val top = (sizePx - destHeight) / 2f

            val output = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(output)
            val paint = Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG)
            canvas.drawBitmap(
                source,
                Rect(bounds.left, bounds.top, bounds.right, bounds.bottom),
                RectF(left, top, left + destWidth, top + destHeight),
                paint,
            )
            return output
        }

        fun hasContent(bitmap: Bitmap): Boolean = runCatching {
            val pixels = IntArray(bitmap.width * bitmap.height)
            bitmap.getPixels(pixels, 0, bitmap.width, 0, 0, bitmap.width, bitmap.height)
            IconAnalysis.hasContent(pixels, bitmap.width, bitmap.height)
        }.getOrDefault(false)

        fun isSolidBlock(bitmap: Bitmap): Boolean = runCatching {
            val pixels = IntArray(bitmap.width * bitmap.height)
            bitmap.getPixels(pixels, 0, bitmap.width, 0, 0, bitmap.width, bitmap.height)
            IconAnalysis.isSolidBlock(pixels, bitmap.width, bitmap.height)
        }.getOrDefault(false)

        /** Thin circle + initial glyph, used when an icon is a solid block. */
        fun fallbackInitial(
            label: String,
            tintArgb: Int,
            typeface: Typeface,
            sizePx: Int = ICON_SIZE,
        ): Bitmap = runCatching { fallbackInitialInternal(label, tintArgb, typeface, sizePx) }
            .getOrDefault(blankBitmap(sizePx, sizePx))

        private fun fallbackInitialInternal(
            label: String,
            tintArgb: Int,
            typeface: Typeface,
            sizePx: Int = ICON_SIZE,
        ): Bitmap {
            val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bitmap)
            val center = sizePx / 2f
            val stroke = sizePx * (INITIAL_STROKE_DP / DISPLAY_ICON_DP)
            val radius = sizePx * 0.41f

            val ring = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = tintArgb
                style = Paint.Style.STROKE
                strokeWidth = stroke
            }
            canvas.drawCircle(center, center, radius, ring)

            val glyph = label.trim().firstOrNull()?.uppercaseChar()?.toString() ?: "?"
            val text = Paint(Paint.ANTI_ALIAS_FLAG or Paint.SUBPIXEL_TEXT_FLAG).apply {
                color = tintArgb
                this.typeface = typeface
                textSize = sizePx * 0.52f
                textAlign = Paint.Align.CENTER
            }
            val metrics = text.fontMetrics
            val baseline = center - (metrics.ascent + metrics.descent) / 2f
            canvas.drawText(glyph, center, baseline, text)
            return bitmap
        }

        fun asImage(bitmap: Bitmap): ImageBitmap = bitmap.asImageBitmap()
    }
}
