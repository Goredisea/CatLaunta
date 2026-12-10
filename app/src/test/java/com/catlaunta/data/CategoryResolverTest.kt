package com.catlaunta.data

import com.catlaunta.model.Category
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * JVM tests for the pure [CategoryResolver]. Android category ints are the
 * verified ApplicationInfo.CATEGORY_* values (GAME=0, AUDIO=1, VIDEO=2,
 * IMAGE=3, SOCIAL=4, NEWS=5, MAPS=6, PRODUCTIVITY=7, UNDEFINED=-1).
 */
class CategoryResolverTest {

    private fun resolve(androidCategory: Int, packageName: String) =
        CategoryResolver.resolve(androidCategory, packageName, emptyMap())

    // ---- ApplicationInfo.category mappings ----

    @Test
    fun `game maps to GAMES`() {
        assertEquals(Category.GAMES, resolve(0, "com.example.unknown"))
    }

    @Test
    fun `audio video and image map to MULTIMEDIA`() {
        assertEquals(Category.MULTIMEDIA, resolve(1, "com.example.unknown"))
        assertEquals(Category.MULTIMEDIA, resolve(2, "com.example.unknown"))
        assertEquals(Category.MULTIMEDIA, resolve(3, "com.example.unknown"))
    }

    @Test
    fun `productivity maps to UTILITIES`() {
        assertEquals(Category.UTILITIES, resolve(7, "com.example.unknown"))
    }

    @Test
    fun `social news and maps map to INTERNET`() {
        assertEquals(Category.INTERNET, resolve(4, "com.example.unknown"))
        assertEquals(Category.INTERNET, resolve(5, "com.example.unknown"))
        assertEquals(Category.INTERNET, resolve(6, "com.example.unknown"))
    }

    @Test
    fun `undefined falls back to OTHER when no keyword matches`() {
        assertEquals(Category.OTHER, resolve(-1, "com.example.unknown"))
    }

    @Test
    fun `unknown system category falls back to OTHER`() {
        assertEquals(Category.OTHER, resolve(99, "com.example.unknown"))
    }

    // ---- Heuristics (only for UNDEFINED) ----

    @Test
    fun `browser packages are INTERNET via heuristic`() {
        assertEquals(Category.INTERNET, resolve(-1, "org.mozilla.firefox"))
        assertEquals(Category.INTERNET, resolve(-1, "com.android.chrome"))
        assertEquals(Category.INTERNET, resolve(-1, "com.example.browser"))
    }

    @Test
    fun `settings and launcher packages are SYSTEM via heuristic`() {
        assertEquals(Category.SYSTEM, resolve(-1, "com.android.settings"))
        assertEquals(Category.SYSTEM, resolve(-1, "com.android.systemui"))
        assertEquals(Category.SYSTEM, resolve(-1, "com.example.launcher"))
    }

    @Test
    fun `music and camera packages are MULTIMEDIA via heuristic`() {
        assertEquals(Category.MULTIMEDIA, resolve(-1, "com.maxmpz.audioplayer"))
        assertEquals(Category.MULTIMEDIA, resolve(-1, "com.android.camera2"))
        assertEquals(Category.MULTIMEDIA, resolve(-1, "com.google.android.apps.photos"))
    }

    @Test
    fun `calculator and files packages are UTILITIES via heuristic`() {
        assertEquals(Category.UTILITIES, resolve(-1, "com.google.android.calculator"))
        assertEquals(Category.UTILITIES, resolve(-1, "me.zhanghai.android.files"))
    }

    // ---- Override precedence ----

    @Test
    fun `manual override wins over system category`() {
        val overrides = mapOf("com.android.settings" to Category.GAMES)
        assertEquals(
            Category.GAMES,
            CategoryResolver.resolve(7, "com.android.settings", overrides),
        )
    }

    @Test
    fun `manual override wins over heuristic and fallback`() {
        val overrides = mapOf("org.mozilla.firefox" to Category.SYSTEM)
        assertEquals(
            Category.SYSTEM,
            CategoryResolver.resolve(-1, "org.mozilla.firefox", overrides),
        )
    }

    @Test
    fun `override for another package does not apply`() {
        val overrides = mapOf("com.example.other" to Category.GAMES)
        assertEquals(
            Category.OTHER,
            CategoryResolver.resolve(-1, "com.example.unknown", overrides),
        )
    }
}
