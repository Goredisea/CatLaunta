package com.catlaunta.ui

import org.junit.Assert.assertEquals
import org.junit.Test
import java.util.Calendar

/**
 * JVM tests for the pure [ClockFormatter]. Dates are built with Calendar in
 * local time and formatted with Calendar-derived fields, so expectations hold
 * in any default timezone.
 */
class ClockFormatterTest {

    private fun dateAt(year: Int, month: Int, day: Int, hour: Int, minute: Int) =
        Calendar.getInstance().apply {
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, month)
            set(Calendar.DAY_OF_MONTH, day)
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.time

    @Test
    fun `time is HHmm 24h zero padded`() {
        assertEquals("09:05", ClockFormatter.formatTime(dateAt(2024, Calendar.JANUARY, 1, 9, 5)))
        assertEquals("23:59", ClockFormatter.formatTime(dateAt(2024, Calendar.JANUARY, 1, 23, 59)))
        assertEquals("00:00", ClockFormatter.formatTime(dateAt(2024, Calendar.JANUARY, 1, 0, 0)))
    }

    @Test
    fun `date is English EEE MMM d`() {
        // 2024-01-01 was a Monday.
        assertEquals("Mon, Jan 1", ClockFormatter.formatDate(dateAt(2024, Calendar.JANUARY, 1, 12, 0)))
        // 2024-05-04 was a Saturday.
        assertEquals("Sat, May 4", ClockFormatter.formatDate(dateAt(2024, Calendar.MAY, 4, 12, 0)))
    }

    @Test
    fun `date line includes two spaces and battery percent`() {
        val date = dateAt(2024, Calendar.JANUARY, 1, 12, 0)
        assertEquals("Mon, Jan 1  65%", ClockFormatter.formatDateLine(date, 65))
    }

    @Test
    fun `battery percent is level times 100 over scale`() {
        assertEquals(65, ClockFormatter.batteryPercent(65, 100))
        assertEquals(50, ClockFormatter.batteryPercent(1, 2))
        assertEquals(33, ClockFormatter.batteryPercent(1, 3))
        assertEquals(100, ClockFormatter.batteryPercent(100, 100))
    }

    @Test
    fun `battery percent guards invalid extras`() {
        assertEquals(0, ClockFormatter.batteryPercent(-1, 100))
        assertEquals(0, ClockFormatter.batteryPercent(50, 0))
        assertEquals(0, ClockFormatter.batteryPercent(50, -1))
        assertEquals(100, ClockFormatter.batteryPercent(150, 100))
    }
}
