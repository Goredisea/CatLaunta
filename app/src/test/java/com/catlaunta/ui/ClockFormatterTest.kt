package com.catlaunta.ui

import java.util.Calendar
import java.util.GregorianCalendar
import org.junit.Assert.assertEquals
import org.junit.Test

class ClockFormatterTest {

    private val may4 = GregorianCalendar(2026, Calendar.MAY, 4, 10, 55, 0).time

    @Test
    fun formatsTimeInBothModes() {
        assertEquals("10:55", ClockFormatter.formatTime(may4, use24Hour = true))
        assertEquals("10:55", ClockFormatter.formatTime(may4, use24Hour = false))
    }

    @Test
    fun formatsCompactEnglishDate() {
        assertEquals("Mon, May 4", ClockFormatter.formatDate(may4))
    }

    @Test
    fun joinsDateAndBatteryOnOneLine() {
        assertEquals(
            "Mon, May 4 65%",
            ClockFormatter.formatSubtitle(
                date = may4,
                batteryPercent = 65,
                showDate = true,
                showBattery = true,
            ),
        )
        assertEquals(
            "Mon, May 4",
            ClockFormatter.formatSubtitle(
                date = may4,
                batteryPercent = 65,
                showDate = true,
                showBattery = false,
            ),
        )
        assertEquals(
            "65%",
            ClockFormatter.formatSubtitle(
                date = may4,
                batteryPercent = 65,
                showDate = false,
                showBattery = true,
            ),
        )
        assertEquals(
            "",
            ClockFormatter.formatSubtitle(
                date = may4,
                batteryPercent = null,
                showDate = false,
                showBattery = false,
            ),
        )
    }

    @Test
    fun computesBatteryPercentageSafely() {
        assertEquals(65, ClockFormatter.batteryPercent(level = 65, scale = 100))
        assertEquals(50, ClockFormatter.batteryPercent(level = 1, scale = 2))
        assertEquals(0, ClockFormatter.batteryPercent(level = -1, scale = 100))
        assertEquals(0, ClockFormatter.batteryPercent(level = 50, scale = 0))
    }
}
