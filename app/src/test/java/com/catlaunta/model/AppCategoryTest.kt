package com.catlaunta.model

import org.junit.Assert.assertEquals
import org.junit.Test

class AppCategoryTest {

    @Test
    fun mapsSystemCategoriesToRailBuckets() {
        // ApplicationInfo codes: GAME=0 AUDIO=1 VIDEO=2 IMAGE=3 SOCIAL=4
        // NEWS=5 PRODUCTIVITY=6 ACCESSIBILITY=7 UNSPECIFIED=-1
        assertEquals(AppCategory.AUDIO, AppCategoryMapper.fromSystemCategory(1))
        assertEquals(AppCategory.MEDIA, AppCategoryMapper.fromSystemCategory(2))
        assertEquals(AppCategory.MEDIA, AppCategoryMapper.fromSystemCategory(3))
        assertEquals(AppCategory.GAMES, AppCategoryMapper.fromSystemCategory(0))
        assertEquals(AppCategory.INTERNET, AppCategoryMapper.fromSystemCategory(4))
        assertEquals(AppCategory.INTERNET, AppCategoryMapper.fromSystemCategory(5))
        assertEquals(AppCategory.TOOLS, AppCategoryMapper.fromSystemCategory(6))
        assertEquals(AppCategory.TOOLS, AppCategoryMapper.fromSystemCategory(7))
        assertEquals(AppCategory.SYSTEM, AppCategoryMapper.fromSystemCategory(-1))
        assertEquals(AppCategory.SYSTEM, AppCategoryMapper.fromSystemCategory(99))
    }

    @Test
    fun manualOverrideWinsOverSystem() {
        assertEquals(
            AppCategory.GAMES,
            AppCategoryMapper.resolve(systemCategory = 1, override = AppCategory.GAMES),
        )
        assertEquals(
            AppCategory.AUDIO,
            AppCategoryMapper.resolve(systemCategory = 1, override = null),
        )
    }
}
