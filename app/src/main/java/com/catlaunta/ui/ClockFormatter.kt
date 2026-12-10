package com.catlaunta.ui

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Pure clock/date/battery formatting so it stays easy to reason about. */
object ClockFormatter {

    fun formatTime(date: Date, use24Hour: Boolean): String =
        SimpleDateFormat(if (use24Hour) "HH:mm" else "h:mm", Locale.ENGLISH).format(date)

    /** e.g. `Mon, May 4`, matching the compact reference style. */
    fun formatDate(date: Date): String =
        SimpleDateFormat("EEE, MMM d", Locale.ENGLISH).format(date)

    /**
     * The single small line under the time: date, battery percentage, or both.
     * Returns an empty string when neither piece is enabled.
     */
    fun formatSubtitle(
        date: Date,
        batteryPercent: Int?,
        showDate: Boolean,
        showBattery: Boolean,
    ): String {
        val dateText = if (showDate) formatDate(date) else null
        val batteryText = if (showBattery && batteryPercent != null) {
            "${batteryPercent.coerceIn(0, 100)}%"
        } else {
            null
        }
        return listOfNotNull(dateText, batteryText).joinToString(" ")
    }

    fun batteryPercent(level: Int, scale: Int): Int {
        if (scale <= 0 || level < 0) return 0
        return (level * 100 / scale).coerceIn(0, 100)
    }
}
