package com.catlaunta.data

import com.catlaunta.model.AppFolder
import java.util.UUID

/**
 * Pure folder/alias logic plus the DataStore encodings. Kept free of Android
 * types so it is unit-testable on the JVM.
 *
 * Encodings (single strings, like the comma-joined favorites list):
 * - folders: `id|name|pkg1,pkg2` entries joined by `;`
 * - aliases: `package|alias` entries joined by newline
 * Fields escape `\`, and the separator characters, with a backslash, so user
 * names may contain any punctuation. Parsing is tolerant: malformed entries
 * are skipped instead of failing.
 */
object FolderLogic {

    const val DEFAULT_NAME = "Folder"

    fun cleanName(name: String): String =
        name.trim().replace(Regex("\\s+"), " ").ifBlank { DEFAULT_NAME }

    fun create(
        folders: List<AppFolder>,
        name: String,
        packageName: String? = null,
        id: String = UUID.randomUUID().toString(),
    ): List<AppFolder> {
        val packages = listOfNotNull(packageName?.takeIf { it.isNotBlank() }).distinct()
        return folders + AppFolder(id = id, name = cleanName(name), packageNames = packages)
    }

    fun rename(folders: List<AppFolder>, folderId: String, newName: String): List<AppFolder> =
        folders.map { if (it.id == folderId) it.copy(name = cleanName(newName)) else it }

    fun delete(folders: List<AppFolder>, folderId: String): List<AppFolder> =
        folders.filterNot { it.id == folderId }

    fun addApp(folders: List<AppFolder>, folderId: String, packageName: String): List<AppFolder> {
        if (packageName.isBlank()) return folders
        return folders.map { folder ->
            if (folder.id == folderId && packageName !in folder.packageNames) {
                folder.copy(packageNames = folder.packageNames + packageName)
            } else {
                folder
            }
        }
    }

    fun removeApp(folders: List<AppFolder>, folderId: String, packageName: String): List<AppFolder> =
        folders.map { folder ->
            if (folder.id == folderId) {
                folder.copy(packageNames = folder.packageNames - packageName)
            } else {
                folder
            }
        }

    fun toggleApp(folders: List<AppFolder>, folderId: String, packageName: String): List<AppFolder> {
        val folder = folders.firstOrNull { it.id == folderId } ?: return folders
        return if (packageName in folder.packageNames) {
            removeApp(folders, folderId, packageName)
        } else {
            addApp(folders, folderId, packageName)
        }
    }

    fun containing(folders: List<AppFolder>, packageName: String): AppFolder? =
        folders.firstOrNull { packageName in it.packageNames }
}

object FolderCodec {

    fun encodeFolders(folders: List<AppFolder>): String =
        folders.joinToString(";") { folder ->
            listOf(
                escape(folder.id),
                escape(folder.name),
                folder.packageNames
                    .map { it.trim() }
                    .filter { it.isNotEmpty() }
                    .distinct()
                    .joinToString(","),
            ).joinToString("|")
        }

    fun decodeFolders(raw: String?): List<AppFolder> {
        if (raw.isNullOrBlank()) return emptyList()
        return splitUnescaped(raw, ';').mapNotNull { entry ->
            val fields = splitUnescaped(entry, '|')
            val id = fields.getOrNull(0)?.let { unescape(it) }?.takeIf { it.isNotBlank() }
                ?: return@mapNotNull null
            val name = fields.getOrNull(1)?.let { unescape(it) }?.takeIf { it.isNotBlank() }
                ?: return@mapNotNull null
            val packages = fields.getOrNull(2)
                ?.split(",")
                ?.map { it.trim() }
                ?.filter { it.isNotEmpty() }
                ?.distinct()
                .orEmpty()
            AppFolder(id = id, name = name, packageNames = packages)
        }.distinctBy { it.id }
    }

    fun encodeAliases(aliases: Map<String, String>): String =
        aliases.entries
            .filter { (pkg, alias) -> pkg.isNotBlank() && alias.isNotBlank() }
            .joinToString("\n") { (pkg, alias) -> "${escape(pkg)}|${escape(alias)}" }

    fun decodeAliases(raw: String?): Map<String, String> {
        if (raw.isNullOrBlank()) return emptyMap()
        val result = LinkedHashMap<String, String>()
        raw.split("\n").forEach { line ->
            val fields = splitUnescaped(line, '|')
            val pkg = fields.getOrNull(0)?.let { unescape(it) }?.takeIf { it.isNotBlank() }
                ?: return@forEach
            val alias = fields.getOrNull(1)?.let { unescape(it) }?.trim()
                ?.takeIf { it.isNotEmpty() } ?: return@forEach
            result[pkg] = alias
        }
        return result
    }

    private fun escape(value: String): String = buildString {
        for (char in value) {
            when (char) {
                '\\' -> append("\\\\")
                '\n' -> append("\\n")
                '\r' -> append("\\r")
                '|', ';', ',' -> append('\\').append(char)
                else -> append(char)
            }
        }
    }

    private fun unescape(value: String): String = buildString {
        var index = 0
        while (index < value.length) {
            val char = value[index]
            if (char == '\\' && index + 1 < value.length) {
                when (value[index + 1]) {
                    'n' -> append('\n')
                    'r' -> append('\r')
                    else -> append(value[index + 1])
                }
                index += 2
            } else {
                append(char)
                index++
            }
        }
    }

    private fun splitUnescaped(value: String, delimiter: Char): List<String> {
        val result = mutableListOf<String>()
        val current = StringBuilder()
        var index = 0
        while (index < value.length) {
            val char = value[index]
            if (char == '\\' && index + 1 < value.length) {
                current.append(char).append(value[index + 1])
                index += 2
            } else if (char == delimiter) {
                result += current.toString()
                current.clear()
                index++
            } else {
                current.append(char)
                index++
            }
        }
        result += current.toString()
        return result
    }
}
