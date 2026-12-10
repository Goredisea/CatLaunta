package com.catlaunta.data

/**
 * Pure alpha-mask analysis, kept free of Android types so it can be unit
 * tested on the JVM.
 */
object IconAnalysis {

    data class Bounds(
        val left: Int,
        val top: Int,
        val right: Int,
        val bottom: Int,
    ) {
        val width: Int get() = right - left
        val height: Int get() = bottom - top

        val isEmpty: Boolean get() = width <= 0 || height <= 0
    }

    private const val CONTENT_ALPHA = 8
    private const val SOLID_ALPHA = 192

    fun alphaBounds(pixels: IntArray, width: Int, height: Int): Bounds? {
        if (width <= 0 || height <= 0 || pixels.size < width * height) return null
        var left = width
        var top = height
        var right = -1
        var bottom = -1

        for (y in 0 until height) {
            val row = y * width
            for (x in 0 until width) {
                if (alpha(pixels[row + x]) >= CONTENT_ALPHA) {
                    if (x < left) left = x
                    if (x > right) right = x
                    if (y < top) top = y
                    if (y > bottom) bottom = y
                }
            }
        }

        if (right < left || bottom < top) return null
        return Bounds(left, top, right + 1, bottom + 1)
    }

    /**
     * A legacy icon is considered a solid block when almost the whole visible
     * area is opaque and its border is opaque too. Filled circles (about 78%
     * coverage) do not cross the threshold.
     */
    fun isSolidBlock(pixels: IntArray, width: Int, height: Int): Boolean {
        val bounds = alphaBounds(pixels, width, height) ?: return false
        if (bounds.isEmpty) return false

        var opaque = 0
        for (y in bounds.top until bounds.bottom) {
            val row = y * width
            for (x in bounds.left until bounds.right) {
                if (alpha(pixels[row + x]) >= SOLID_ALPHA) opaque++
            }
        }
        val area = bounds.width * bounds.height
        if (area <= 0) return false
        val coverage = opaque.toFloat() / area
        if (coverage < 0.78f) return false

        var borderPixels = 0
        var borderOpaque = 0
        fun count(x: Int, y: Int) {
            borderPixels++
            if (alpha(pixels[y * width + x]) >= SOLID_ALPHA) borderOpaque++
        }

        for (x in bounds.left until bounds.right) {
            count(x, bounds.top)
            count(x, bounds.bottom - 1)
        }
        for (y in bounds.top + 1 until bounds.bottom - 1) {
            count(bounds.left, y)
            count(bounds.right - 1, y)
        }
        val borderCoverage = if (borderPixels == 0) 0f else {
            borderOpaque.toFloat() / borderPixels
        }

        return coverage >= 0.90f || borderCoverage >= 0.55f
    }

    fun hasContent(pixels: IntArray, width: Int, height: Int): Boolean =
        alphaBounds(pixels, width, height) != null

    /**
     * Niagara Outline mask: a thin contour following the silhouette edge,
     * computed morphologically as `dilate(alpha, radius) - erode(alpha, radius)`.
     *
     * Deep inside the glyph both terms are 255 (result 0, transparent
     * interior) and far outside both are 0 (result 0). Along the edge the
     * band between them stays, about `2 * radius` pixels wide in total.
     * Glyphs thinner than that band have an empty erosion, so the result
     * falls back to the dilation alone instead of disappearing.
     *
     * Returns one alpha value (0..255) per pixel, row-major like [pixels].
     */
    fun outlineAlpha(pixels: IntArray, width: Int, height: Int, radius: Int): IntArray {
        val size = width * height
        if (width <= 0 || height <= 0 || pixels.size < size) return IntArray(0)
        if (radius <= 0) return IntArray(size)

        val source = IntArray(size) { alpha(pixels[it]) }
        val dilated = morph(source, width, height, radius, dilate = true)
        val eroded = morph(source, width, height, radius, dilate = false)
        return IntArray(size) { index ->
            (dilated[index] - eroded[index]).coerceIn(0, 255)
        }
    }

    /**
     * Separable morphological dilation (window max) or erosion (window min)
     * of an alpha channel. Out-of-bounds samples count as 0, which erodes
     * shapes touching the bitmap border and never dilates from outside.
     */
    private fun morph(
        source: IntArray,
        width: Int,
        height: Int,
        radius: Int,
        dilate: Boolean,
    ): IntArray {
        val horizontal = IntArray(source.size)
        for (y in 0 until height) {
            val row = y * width
            for (x in 0 until width) {
                var best = if (dilate) 0 else 255
                for (dx in -radius..radius) {
                    val sx = x + dx
                    val value = if (sx in 0 until width) source[row + sx] else 0
                    best = if (dilate) maxOf(best, value) else minOf(best, value)
                }
                horizontal[row + x] = best
            }
        }

        val result = IntArray(source.size)
        for (y in 0 until height) {
            for (x in 0 until width) {
                var best = if (dilate) 0 else 255
                for (dy in -radius..radius) {
                    val sy = y + dy
                    val value = if (sy in 0 until height) horizontal[sy * width + x] else 0
                    best = if (dilate) maxOf(best, value) else minOf(best, value)
                }
                result[y * width + x] = best
            }
        }
        return result
    }

    private fun alpha(pixel: Int): Int = (pixel ushr 24) and 0xFF
}
