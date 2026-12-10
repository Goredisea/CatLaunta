package com.catlaunta.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class IconAnalysisTest {

    @Test
    fun ignoresFullyTransparentBitmaps() {
        val pixels = IntArray(10 * 10)
        assertNull(IconAnalysis.alphaBounds(pixels, 10, 10))
        assertFalse(IconAnalysis.hasContent(pixels, 10, 10))
        assertFalse(IconAnalysis.isSolidBlock(pixels, 10, 10))
    }

    @Test
    fun findsVisibleBounds() {
        val width = 10
        val pixels = IntArray(width * width)
        for (y in 2 until 6) {
            for (x in 2 until 7) {
                pixels[y * width + x] = 0xFF000000.toInt()
            }
        }

        val bounds = IconAnalysis.alphaBounds(pixels, width, width)
        requireNotNull(bounds)
        assertEquals(2, bounds.left)
        assertEquals(2, bounds.top)
        assertEquals(7, bounds.right)
        assertEquals(6, bounds.bottom)
    }

    @Test
    fun detectsOpaqueBlocksButNotCircles() {
        val block = IntArray(12 * 12) { 0xFF112233.toInt() }
        assertTrue(IconAnalysis.isSolidBlock(block, 12, 12))

        val circle = IntArray(12 * 12)
        val center = 6f
        for (y in 0 until 12) {
            for (x in 0 until 12) {
                val dx = x + 0.5f - center
                val dy = y + 0.5f - center
                if (dx * dx + dy * dy <= 25f) {
                    circle[y * 12 + x] = 0xFF112233.toInt()
                }
            }
        }
        assertFalse(IconAnalysis.isSolidBlock(circle, 12, 12))
    }
}
