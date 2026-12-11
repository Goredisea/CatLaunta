package com.catlaunta.data

import org.junit.Assert.assertEquals
import org.junit.Test

class SearchIndexTest {

    private val apps = listOf(
        "com.example.maps" to "Maps",
        "com.example.mail" to "Mail",
        "com.example.maps2" to "Google Maps",
        "com.example.calc" to "Calculator",
        "com.example.3d" to "3DMark",
        "com.example.maps3" to "Maps",
    )

    private fun index() = SearchIndex(
        apps = apps,
        labelOf = { it.second },
        packageOf = { it.first },
    )

    @Test
    fun rankMatchesClassicRanker() {
        val idx = index()
        listOf("map", "maps", "ma", "calc", "google", "3d", "example", "").forEach { query ->
            val classic = SearchRanker.rank(
                apps, labelOf = { it.second }, packageOf = { it.first }, rawQuery = query,
            )
            assertEquals("query=$query", classic, idx.rank(query))
        }
    }

    @Test
    fun sectionsGroupByFirstLetter() {
        val sections = index().sections
        assertEquals(listOf("Maps", "Mail", "Maps"), sections["M"].orEmpty().map { it.second })
        assertEquals(listOf("Google Maps"), sections["G"].orEmpty().map { it.second })
        assertEquals(listOf("Calculator"), sections["C"].orEmpty().map { it.second })
        assertEquals(listOf("3DMark"), sections["#"].orEmpty().map { it.second })
    }
}
