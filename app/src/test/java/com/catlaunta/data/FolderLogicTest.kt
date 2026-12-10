package com.catlaunta.data

import com.catlaunta.model.AppFolder
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class FolderLogicTest {

    @Test
    fun createAddsFolderWithOptionalApp() {
        val folders = FolderLogic.create(emptyList(), "  My   Apps ", "com.example.a", id = "f1")
        assertEquals(1, folders.size)
        assertEquals("My Apps", folders[0].name)
        assertEquals(listOf("com.example.a"), folders[0].packageNames)
    }

    @Test
    fun blankNamesFallBackToDefault() {
        val folders = FolderLogic.create(emptyList(), "   ", null, id = "f1")
        assertEquals(FolderLogic.DEFAULT_NAME, folders[0].name)
        assertTrue(folders[0].packageNames.isEmpty())

        val renamed = FolderLogic.rename(folders, "f1", "  ")
        assertEquals(FolderLogic.DEFAULT_NAME, renamed[0].name)
    }

    @Test
    fun addAppDedupesAndToggleRemoves() {
        var folders = FolderLogic.create(emptyList(), "F", id = "f1")
        folders = FolderLogic.addApp(folders, "f1", "com.a")
        folders = FolderLogic.addApp(folders, "f1", "com.a")
        assertEquals(listOf("com.a"), folders[0].packageNames)

        folders = FolderLogic.toggleApp(folders, "f1", "com.a")
        assertTrue(folders[0].packageNames.isEmpty())

        folders = FolderLogic.toggleApp(folders, "f1", "com.b")
        assertEquals(listOf("com.b"), folders[0].packageNames)
        assertEquals("f1", FolderLogic.containing(folders, "com.b")?.id)
        assertNull(FolderLogic.containing(folders, "com.missing"))
    }

    @Test
    fun removeRenameAndDelete() {
        var folders = listOf(
            AppFolder("f1", "One", listOf("com.a", "com.b")),
            AppFolder("f2", "Two", listOf("com.c")),
        )
        folders = FolderLogic.removeApp(folders, "f1", "com.a")
        assertEquals(listOf("com.b"), folders[0].packageNames)

        folders = FolderLogic.rename(folders, "f2", "Renamed")
        assertEquals("Renamed", folders[1].name)

        folders = FolderLogic.delete(folders, "f1")
        assertEquals(listOf("f2"), folders.map { it.id })
    }

    @Test
    fun folderCodecRoundTripsSpecialCharacters() {
        val folders = listOf(
            AppFolder("id|1", "My | Folder,;\\test", listOf("com.a", "com.b")),
            AppFolder("id2", "line\nbreak", emptyList()),
        )
        val decoded = FolderCodec.decodeFolders(FolderCodec.encodeFolders(folders))
        assertEquals(folders, decoded)
    }

    @Test
    fun folderCodecSkipsMalformedEntries() {
        val decoded = FolderCodec.decodeFolders("garbage;;;|noname|com.a;good|Name|com.b")
        assertEquals(1, decoded.size)
        assertEquals("good", decoded[0].id)
        assertEquals(listOf("com.b"), decoded[0].packageNames)
        assertTrue(FolderCodec.decodeFolders(null).isEmpty())
        assertTrue(FolderCodec.decodeFolders("").isEmpty())
    }

    @Test
    fun folderCodecDeduplicatesIds() {
        val decoded = FolderCodec.decodeFolders("same|One|com.a;same|Two|com.b;other|Three|com.c")
        assertEquals(listOf("same", "other"), decoded.map { it.id })
    }

    @Test
    fun aliasCodecRoundTripsAndSkipsMalformed() {
        val aliases = mapOf(
            "com.a" to "My | App,;\\name",
            "com.b" to "line\nbreak",
        )
        assertEquals(aliases, FolderCodec.decodeAliases(FolderCodec.encodeAliases(aliases)))
        assertEquals(
            mapOf("com.c" to "Fine"),
            FolderCodec.decodeAliases("|noPkg\ncom.c|Fine\nbrokenline"),
        )
        assertTrue(FolderCodec.decodeAliases(null).isEmpty())
    }
}
