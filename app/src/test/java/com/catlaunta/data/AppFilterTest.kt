package com.catlaunta.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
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
    fun rejectsMalformedEntries() {
        assertNull(AppFilter.normalizeComponent(null))
        assertNull(AppFilter.normalizeComponent(""))
        assertNull(AppFilter.normalizeComponent("com.example.app"))
        assertNull(AppFilter.normalizeComponent("/Main"))
        assertNull(AppFilter.normalizeComponent("com.example.app/"))
    }
}
