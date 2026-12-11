package com.catlaunta.ui.components

import org.junit.Assert.assertEquals
import org.junit.Test

class SideRailMathTest {

    @Test
    fun indexIsProportionalOverFullHeight() {
        assertEquals(0, alphabetIndexAt(y = 0f, height = 1000f, count = 10))
        assertEquals(2, alphabetIndexAt(y = 250f, height = 1000f, count = 10))
        assertEquals(9, alphabetIndexAt(y = 999f, height = 1000f, count = 10))
    }

    @Test
    fun indexClampsAtEnds() {
        assertEquals(0, alphabetIndexAt(y = -50f, height = 1000f, count = 10))
        assertEquals(9, alphabetIndexAt(y = 5000f, height = 1000f, count = 10))
        assertEquals(0, alphabetIndexAt(y = 500f, height = 1000f, count = 1))
        assertEquals(0, alphabetIndexAt(y = 500f, height = 0f, count = 10))
    }

    @Test
    fun driftFloatsWithFingerBeyondEnds() {
        // Finger below the rail bottom: drift grows so the effective
        // position stays within [0, height] while movement continues.
        var drift = alphabetDriftAt(y = 900f, height = 1000f, previous = 0f, enabled = true)
        assertEquals(0f, drift, 0.001f)
        drift = alphabetDriftAt(y = 1200f, height = 1000f, previous = drift, enabled = true)
        assertEquals(200f, drift, 0.001f)
        // Reversing keeps the retained origin (no dead travel to undo).
        drift = alphabetDriftAt(y = 1100f, height = 1000f, previous = drift, enabled = true)
        assertEquals(200f, drift, 0.001f)
        drift = alphabetDriftAt(y = 900f, height = 1000f, previous = drift, enabled = true)
        assertEquals(200f, drift, 0.001f)
        drift = alphabetDriftAt(y = 800f, height = 1000f, previous = drift, enabled = true)
        assertEquals(200f, drift, 0.001f)
        drift = alphabetDriftAt(y = 100f, height = 1000f, previous = drift, enabled = true)
        assertEquals(100f, drift, 0.001f)
    }

    @Test
    fun driftDisabledOrDegenerateStaysZero() {
        assertEquals(0f, alphabetDriftAt(y = 500f, height = 1000f, previous = 300f, enabled = false), 0.001f)
        assertEquals(0f, alphabetDriftAt(y = 500f, height = 0f, previous = 300f, enabled = true), 0.001f)
    }
}
