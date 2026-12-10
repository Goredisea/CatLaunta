package com.catlaunta.ui

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Pure clock/date/battery formatting (Paso 4). No Android classes, so it is
 * JVM unit-testable. The date format is pinned to [Locale.ENGLISH] on purpose:
 * the UI language is English regardless of the system locale.
 */
object ClockFormatter {

    /** `HH:mm` in 24-hour format, e.g. `09:05`. */
    fun formatTime(date: Date): String =
        SimpleDateFormat("HH:mm", Locale.ENGLISH).format(date)

    /** e.g. `Mon, May 4` (no year, no leading zero on the day). */
    fun formatDate(date: Date): String =
        SimpleDateFormat("EEE, MMM d", Locale.ENGLISH).format(date)

    /** Battery percentage from BatteryManager extras: level * 100 / scale. */
    fun batteryPercent(level: Int, scale: Int): Int {
        if (scale <= 0 || level < 0) return 0
        return (level * 100 / scale).coerceIn(0, 100)
    }

    /** Second clock line: `Mon, May 4  65%` (two spaces before the percentage). */
    fun formatDateLine(date: Date, batteryPercent: Int): String =
        "${formatDate(date)}  $batteryPercent%"
}
