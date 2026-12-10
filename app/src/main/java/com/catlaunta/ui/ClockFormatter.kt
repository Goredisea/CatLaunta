package com.catlaunta.ui

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Pure clock/date/battery formatting so it stays easy to reason about. */
object ClockFormatter {

    fun formatTime(date: Date, use24Hour: Boolean): String =
        SimpleDateFormat(if (use24Hour) "HH:mm" else "h:mm", Locale.getDefault()).format(date)

    /** e.g. `Thursday, Dec 10`. */
    fun formatDate(date: Date): String =
        SimpleDateFormat("EEEE, MMM d", Locale.getDefault()).format(date)

    fun batteryPercent(level: Int, scale: Int): Int {
        if (scale <= 0 || level < 0) return 0
        return (level * 100 / scale).coerceIn(0, 100)
    }
}
