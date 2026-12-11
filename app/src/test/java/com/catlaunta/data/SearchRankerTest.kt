package com.catlaunta.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SearchRankerTest {

    private data class FakeApp(val label: String, val pkg: String, val installed: Long = 0L)

    private fun rank(apps: List<FakeApp>, query: String): List<FakeApp> =
        SearchRanker.rank(
            apps = apps,
            labelOf = { it.label },
            packageOf = { it.pkg },
            rawQuery = query,
        )

    @Test
    fun normalizeStripsAccentsAndCase() {
        assertEquals("cafe con leche", SearchRanker.normalize("  Café   con Leche "))
        assertEquals("angles", SearchRanker.normalize("ÁNGLES"))
    }

    @Test
    fun rankPrefersPrefixOverSubstringOverPackage() {
        val apps = listOf(
            FakeApp("My Camera Tools", "com.tools"),
            FakeApp("Camera", "com.cam"),
            FakeApp("Other", "com.camera.app"),
        )
        val ranked = rank(apps, "camerá")
        assertEquals(listOf("Camera", "My Camera Tools", "Other"), ranked.map { it.label })
    }

    @Test
    fun rankDropsNonMatchesAndBlankReturnsAll() {
        val apps = listOf(FakeApp("Alpha", "com.a"), FakeApp("Beta", "com.b"))
        assertEquals(apps, rank(apps, "  "))
        assertEquals(listOf("Alpha"), rank(apps, "alp").map { it.label })
        assertTrue(rank(apps, "zzz").isEmpty())
    }

    @Test
    fun suggestionsBuildLastFrequentRecentWithoutDuplicates() {
        val apps = listOf(
            FakeApp("Alpha", "com.a", installed = 100L),
            FakeApp("Beta", "com.b", installed = 300L),
            FakeApp("Gamma", "com.c", installed = 200L),
            FakeApp("Delta", "com.d", installed = 0L),
            FakeApp("Echo", "com.e", installed = 50L),
        )
        @Suppress("UNCHECKED_CAST")
        val sections = SearchRanker.buildSuggestions(
            apps = apps,
            recentPackages = listOf("com.b", "com.a"),
            counts = mapOf("com.b" to 9, "com.c" to 5, "com.a" to 1),
            smartEnabled = true,
            packageOf = { it.pkg },
            installedAt = { it.installed },
        ) as List<SuggestionSection<FakeApp>>
        assertEquals(
            listOf(SearchRanker.REASON_LAST, SearchRanker.REASON_FREQUENT, SearchRanker.REASON_RECENT),
            sections.map { it.reasonKey },
        )
        assertEquals(listOf("Beta"), sections[0].apps.map { it.label })
        // Beta already shown as last result, so frequent starts at Gamma.
        assertEquals(listOf("Gamma", "Alpha"), sections[1].apps.map { it.label })
        assertTrue(sections[2].apps.none { it.pkg == "com.b" })
        assertEquals(
            emptyList<Any>(),
            SearchRanker.buildSuggestions(
                apps = apps,
                recentPackages = listOf("com.b"),
                counts = mapOf("com.b" to 3),
                smartEnabled = false,
                packageOf = { it.pkg },
                installedAt = { it.installed },
            ),
        )
    }

    @Test
    fun contactMatchingIsAccentInsensitive() {
        assertTrue(SearchRanker.contactMatches("José Ángel", "jose"))
        assertTrue(SearchRanker.contactMatches("José Ángel", "angel"))
        assertTrue(SearchRanker.contactMatches("María", "MARIA"))
    }
}
