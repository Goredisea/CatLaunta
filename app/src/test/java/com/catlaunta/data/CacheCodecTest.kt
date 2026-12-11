package com.catlaunta.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CacheCodecTest {

    @Test
    fun appsIndexRoundTrips() {
        val metas = listOf(
            CachedAppMeta("com.example.maps", "Main", "Maps \"Pro\"", "maps \"pro\"", 3, 100L, 200L),
            CachedAppMeta("com.example.3d", "Main", "3DMark", "3dmark", -1, 0L, 0L),
        )
        assertEquals(metas, AppIndexCodec.decode(AppIndexCodec.encode(metas)))
    }

    @Test
    fun appsIndexRejectsGarbage() {
        assertNull(AppIndexCodec.decode(null))
        assertNull(AppIndexCodec.decode(""))
        assertNull(AppIndexCodec.decode("not json"))
        assertNull(AppIndexCodec.decode("[]"))
        assertNull(AppIndexCodec.decode("{\"a\":1}"))
    }

    @Test
    fun iconPackIndexRoundTripsAndKeepsVersion() {
        val drawables = mapOf(
            "com.a/com.a.Main" to "ic_a",
            "com.b/com.b.Main" to "ic_b",
        )
        val json = IconPackIndexCodec.encode("org.arcticons.iconpack", 42L, drawables)
        val decoded = IconPackIndexCodec.decode(json)
        assertEquals("org.arcticons.iconpack", decoded?.packageName)
        assertEquals(42L, decoded?.lastUpdateTime)
        assertEquals(drawables, decoded?.drawables)
    }

    @Test
    fun iconPackIndexRejectsGarbage() {
        assertNull(IconPackIndexCodec.decode(null))
        assertNull(IconPackIndexCodec.decode("[]"))
        assertTrue(IconPackIndexCodec.decode("{\"package\":\"x\"}") == null)
    }
}
