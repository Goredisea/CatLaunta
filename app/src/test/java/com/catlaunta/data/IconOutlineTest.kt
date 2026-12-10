package com.catlaunta.data

import com.catlaunta.model.FontPreset
import com.catlaunta.model.IconStyleMode
import com.catlaunta.model.LauncherSettings
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class IconOutlineTest {

    private fun filledSquare(size: Int, from: Int, until: Int): IntArray {
        val pixels = IntArray(size * size)
        for (y in from until until) {
            for (x in from until until) {
                pixels[y * size + x] = 0xFF112233.toInt()
            }
        }
        return pixels
    }

    @Test
    fun outlineIsHollowContourOfFilledSquare() {
        val size = 30
        val pixels = filledSquare(size, from = 10, until = 20)

        val outline = IconAnalysis.outlineAlpha(pixels, size, size, radius = 2)

        assertEquals(size * size, outline.size)
        // Deep interior and far exterior stay transparent.
        assertEquals(0, outline[15 * size + 15])
        assertEquals(0, outline[0])
        assertEquals(0, outline[size * size - 1])
        // The contour straddles the silhouette edge (x = 10 and x = 19).
        assertTrue(outline[15 * size + 10] > 0)
        assertTrue(outline[15 * size + 9] > 0)
        assertTrue(outline[15 * size + 19] > 0)
        assertTrue(outline[15 * size + 20] > 0)
        // And it is a band around the edge, not the filled square: the
        // eroded interior (6x6 here) stays at zero, so the count is the
        // dilated 14x14 minus that interior, well under half the bitmap.
        assertTrue(outline.count { it > 0 } < size * size / 2)
    }

    @Test
    fun thinGlyphDoesNotErodeAway() {
        val size = 30
        val pixels = IntArray(size * size)
        for (x in 5 until 25) {
            pixels[15 * size + x] = 0xFF112233.toInt()
        }

        val outline = IconAnalysis.outlineAlpha(pixels, size, size, radius = 2)

        assertTrue(outline[15 * size + 15] > 0)
    }

    @Test
    fun transparentAndZeroRadiusProduceEmptyOutline() {
        val size = 12
        val empty = IconAnalysis.outlineAlpha(IntArray(size * size), size, size, radius = 2)
        assertTrue(empty.all { it == 0 })

        val square = filledSquare(size, from = 3, until = 9)
        val zeroRadius = IconAnalysis.outlineAlpha(square, size, size, radius = 0)
        assertEquals(size * size, zeroRadius.size)
        assertTrue(zeroRadius.all { it == 0 })
    }

    @Test
    fun outlineIsTheDefaultIconStyleMode() {
        val settings = LauncherSettings()
        assertEquals(IconStyleMode.OUTLINE, settings.iconStyleMode)
        assertEquals(IconStyleMode.OUTLINE, settings.toIconStyle().mode)

        val filled = settings.copy(iconStyleMode = IconStyleMode.FILLED)
        assertEquals(IconStyleMode.FILLED, filled.toIconStyle().mode)
    }

    @Test
    fun pressStart2PIsABodyFontPreset() {
        assertTrue(FontPreset.entries.contains(FontPreset.PRESS_START_2P))
    }
}
