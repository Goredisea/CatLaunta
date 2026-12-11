package com.catlaunta.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DrawerSectionFilterTest {

    // Headers are encoded as "§<key>", apps are plain labels (mirrors the
    // DrawerRow shape without needing Android-backed AppInfo fixtures).
    private fun rows(): List<String> = listOf(
        "§#", "3DMark",
        "§M", "Maps", "Mail",
        "§N", "Notes",
        "§O", "Opera",
    )

    private fun keyOf(row: String): String? = row.removePrefix("§").takeIf { row.startsWith("§") }

    @Test
    fun isolatesOnlyTheActiveLetter() {
        assertEquals(
            listOf("§N", "Notes"),
            rowsForSection(rows(), "N", ::keyOf),
        )
    }

    @Test
    fun isolatesHashSection() {
        assertEquals(
            listOf("§#", "3DMark"),
            rowsForSection(rows(), "#", ::keyOf),
        )
    }

    @Test
    fun missingSectionReturnsEmpty() {
        assertTrue(rowsForSection(rows(), "Z", ::keyOf).isEmpty())
        assertTrue(rowsForSection(emptyList<String>(), "A", ::keyOf).isEmpty())
    }

    @Test
    fun stopsAtNextSection() {
        val filtered = rowsForSection(rows(), "M", ::keyOf)
        assertEquals(listOf("§M", "Maps", "Mail"), filtered)
    }
}
