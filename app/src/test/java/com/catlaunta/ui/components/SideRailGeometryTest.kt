package com.catlaunta.ui.components

import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * Los valores están en dp reales de CatLaunta. Los vectores salen de fotogramas de Niagara
 * convertidos con 2.289 px/dp (calibrado con el FAB de 54 dp, el margen de 18 dp y las filas
 * de 43.04 / 31.76 dp de la propia app en la misma grabación).
 */
class SideRailGeometryTest {
    private val cell = 19.5f
    private val n = 24
    private val top = 300f

    // Constantes del rail (SideRail.kt) expresadas aquí para el vector de la curva
    private val restX = 23f              // 48 (franja) - 25 (GLYPH_CENTER_FROM_STRIP_END_DP)
    private val apexOffset = 86f         // WAVE_FINGER_TO_APEX_DP
    private val apexMin = -347.8f        // (32 + 38) - X de la franja (471.8 - 6 - 48)
    private val radius = 80f             // WAVE_RADIUS_DP

    @Test fun slot_mapping_moves_one_letter_per_cell() {
        assertEquals(0, railSlotAt(top + 1f, top, cell, n))
        assertEquals(1, railSlotAt(top + cell + 1f, top, cell, n))
        assertEquals(23, railSlotAt(top + 23 * cell + 1f, top, cell, n))
        assertEquals(23, railSlotAt(10_000f, top, cell, n))     // clamp
        assertEquals(0, railSlotAt(-10_000f, top, cell, n))
    }

    @Test fun overshoot_drags_the_column_and_it_stays() {
        val s = railShiftAt(y = 10f, top = top, cell = cell, count = n, previous = 0f)
        assertEquals(-290f, s, 0.01f)                           // la primera celda queda bajo el dedo
        assertEquals(s, railShiftAt(200f, top, cell, n, s), 0.001f)   // volver al medio no lo mueve
        val s2 = railShiftAt(y = top + n * cell + 20f, top = top, cell = cell, count = n, previous = 0f)
        assertEquals(20f, s2, 0.01f)
    }

    // Dedo cerca del borde derecho (fotograma de referencia 1): X de ventana 436 dp -> local 18.2 dp
    @Test fun bend_finger_near_edge() {
        val amp = railBendAmplitude(fingerX = 18.2f, restX = restX, apexOffset = apexOffset, apexMinX = apexMin)
        assertEquals(91f, amp, 1.5f)
        assertEquals(amp, railWavePull(0f, amp, radius), 0.01f)
        assertEquals(60f, railWavePull(78f, amp, radius), 4f)
        assertEquals(0f, railWavePull(460f, amp, radius), 0.5f)
    }

    // Dedo a la izquierda, curva muy abierta (fotograma de referencia 2): X de ventana 149 dp -> local -268.8 dp
    @Test fun bend_finger_far_left() {
        val amp = railBendAmplitude(fingerX = -268.8f, restX = restX, apexOffset = apexOffset, apexMinX = apexMin)
        assertEquals(371f, amp, 1.5f)
        assertEquals(149f, railWavePull(233f, amp, radius), 6f)
    }

    @Test fun no_bend_when_finger_is_right_of_rest() {
        assertEquals(0f, railBendAmplitude(fingerX = 200f, restX = restX, apexOffset = apexOffset, apexMinX = apexMin), 0.001f)
        assertEquals(0f, railWavePull(0f, 0f, radius), 0.001f)
    }
}
