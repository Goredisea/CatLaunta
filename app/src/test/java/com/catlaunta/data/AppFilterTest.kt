package com.catlaunta.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AppFilterTest {

    @Test
    fun expandsRelativeClassNames() {
        assertEquals(
            "com.example.app/com.example.app.Main",
            AppFilter.normalizeComponent("com.example.app/.Main"),
        )
    }

    @Test
    fun acceptsComponentInfoWrapper() {
        assertEquals(
            "com.example.app/com.example.app.Main",
            AppFilter.normalizeComponent("ComponentInfo{com.example.app/com.example.app.Main}"),
        )
    }

    @Test
    fun uniquePackageFallbackRequiresAgreement() {
        val drawables = mapOf(
            "com.a/com.a.One" to "icon_one",
            "com.a/com.a.Two" to "icon_one",
            "com.b/com.b.One" to "icon_b1",
            "com.b/com.b.Two" to "icon_b2",
            "com.c" to "icon_c",
            "com.c/com.c.Main" to "icon_c_main",
        )
        val byPackage = AppFilter.uniquePackageDrawables(drawables)
        assertEquals("icon_one", byPackage["com.a"])
        assertNull(byPackage["com.b"])
        // An explicit bare-package entry wins over differing components.
        assertEquals("icon_c", byPackage["com.c"])
    }

    @Test
    fun resolvePrefersExactThenPackageFallback() {
        val drawables = mapOf(
            "com.a/com.a.One" to "icon_one",
            "com.a/com.a.Two" to "icon_one",
            "com.b/com.b.One" to "icon_b1",
            "com.b/com.b.Two" to "icon_b2",
        )
        val byPackage = AppFilter.uniquePackageDrawables(drawables)
        assertEquals(
            "icon_one",
            AppFilter.resolveDrawableName(drawables, byPackage, "com.a/com.a.Three"),
        )
        assertEquals(
            "icon_b1",
            AppFilter.resolveDrawableName(drawables, byPackage, "com.b/com.b.One"),
        )
        assertNull(AppFilter.resolveDrawableName(drawables, byPackage, "com.b/com.b.Three"))
        assertNull(AppFilter.resolveDrawableName(drawables, byPackage, "com.zz/com.zz.Main"))
        assertTrue(AppFilter.uniquePackageDrawables(emptyMap()).isEmpty())
    }

    @Test
    fun rejectsMalformedEntries() {
        assertNull(AppFilter.normalizeComponent(null))
        assertNull(AppFilter.normalizeComponent(""))
        assertNull(AppFilter.normalizeComponent("com.example.app"))
        assertNull(AppFilter.normalizeComponent("/Main"))
        assertNull(AppFilter.normalizeComponent("com.example.app/"))
    }
}
