package com.catlaunta.ui.components

import org.junit.Assert.assertEquals
import org.junit.Test

class SideRailGeometryTest {
    private val cell = 17f
    private val n = 24
    private val top = 308f

    @Test fun slot_mapping_moves_one_letter_per_17dp() {
        assertEquals(0, railSlotAt(top + 1f, top, cell, n))
        assertEquals(1, railSlotAt(top + 17f + 1f, top, cell, n))
        assertEquals(23, railSlotAt(top + 23 * cell + 1f, top, cell, n))
        assertEquals(23, railSlotAt(10_000f, top, cell, n))
        assertEquals(0, railSlotAt(-10_000f, top, cell, n))
    }

    @Test fun overshoot_drags_the_column_and_it_stays() {
        val s = railShiftAt(y = 10f, top = top, cell = cell, count = n, previous = 0f)
        assertEquals(-298f, s, 0.01f)
        assertEquals(s, railShiftAt(200f, top, cell, n, s), 0.001f)
        val s2 = railShiftAt(y = 716f + 20f, top = top, cell = cell, count = n, previous = 0f)
        assertEquals(20f, s2, 0.01f)
    }

    @Test fun bend_finger_near_edge() {
        val amp = railBendAmplitude(fingerX = 23f, restX = 27f, apexOffset = 75f, apexMinX = -296f)
        assertEquals(79f, amp, 1f)
        assertEquals(amp, railWavePull(0f, amp, 70f), 0.01f)
        assertEquals(52f, railWavePull(68f, amp, 70f), 3f)
        assertEquals(0f, railWavePull(400f, amp, 70f), 0.5f)
    }

    @Test fun bend_finger_far_left() {
        val amp = railBendAmplitude(fingerX = -227f, restX = 27f, apexOffset = 75f, apexMinX = -296f)
        assertEquals(323f, amp, 1f)
        assertEquals(130f, railWavePull(203f, amp, 70f), 5f)
    }

    @Test fun no_bend_when_finger_is_right_of_rest() {
        assertEquals(0f, railBendAmplitude(fingerX = 200f, restX = 27f, apexOffset = 75f, apexMinX = -296f), 0.001f)
        assertEquals(0f, railWavePull(0f, 0f, 70f), 0.001f)
    }
}
