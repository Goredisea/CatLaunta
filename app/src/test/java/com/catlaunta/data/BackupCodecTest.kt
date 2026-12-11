package com.catlaunta.data

import com.catlaunta.model.AppCategory
import com.catlaunta.model.AppFolder
import com.catlaunta.model.LauncherSettings
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class BackupCodecTest {

    @Test
    fun roundTripPreservesState() {
        val backup = LauncherBackup(
            settings = LauncherSettings(
                showClock = false,
                dim = 0.4f,
                clock24h = true,
                iconPackPackage = "org.arcticons.iconpack",
                hideAlphabet = true,
            ),
            favorites = listOf("com.a", "com.b"),
            hidden = setOf("com.hidden"),
            folders = listOf(AppFolder("f1", "Games | fun", listOf("com.a", "com.b"))),
            aliases = mapOf("com.a" to "Alpha \"A\""),
            categoryOverrides = mapOf("com.a" to AppCategory.GAMES),
            iconOverrides = mapOf("com.a" to "letter"),
            popupHiddenRows = setOf("screentime"),
            musicApps = setOf("com.music"),
            searchRecent = listOf("com.a"),
            searchCounts = mapOf("com.a" to 3),
        )

        val json = BackupCodec.encode(backup, exportedAtMs = 42L)
        assertTrue(json.contains("\"format\":\"catlaunta-backup\""))

        val decoded = BackupCodec.decode(json)
        assertEquals(backup, decoded)
    }

    @Test
    fun decodeRejectsGarbageAndForeignFormat() {
        assertNull(BackupCodec.decode("not json"))
        assertNull(BackupCodec.decode("{\"format\":\"other\",\"version\":1}"))
        assertNull(BackupCodec.decode(""))
    }

    @Test
    fun decodeFillsDefaultsForPartialDocument() {
        val decoded = BackupCodec.decode("{\"format\":\"catlaunta-backup\",\"version\":1}")
        assertEquals(LauncherSettings(), decoded?.settings)
        assertTrue(decoded?.favorites.isNullOrEmpty())
    }
}
