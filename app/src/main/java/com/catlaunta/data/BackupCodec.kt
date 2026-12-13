package com.catlaunta.data

import com.catlaunta.model.AppCategory
import com.catlaunta.model.AppFolder
import com.catlaunta.model.ClockStyle
import com.catlaunta.model.FontPreset
import com.catlaunta.model.GestureAction
import com.catlaunta.model.IconStyleMode
import com.catlaunta.model.LauncherColorPreset
import com.catlaunta.model.LauncherSettings
import com.catlaunta.model.SideRailMode
import com.catlaunta.model.WebSearchEngine
import com.catlaunta.model.WidgetPosition

/** Full local snapshot of launcher state, serialized as JSON (no dependencies). */
data class LauncherBackup(
    val settings: LauncherSettings,
    val favorites: List<String> = emptyList(),
    val hidden: Set<String> = emptySet(),
    val folders: List<AppFolder> = emptyList(),
    val aliases: Map<String, String> = emptyMap(),
    val categoryOverrides: Map<String, AppCategory> = emptyMap(),
    val iconOverrides: Map<String, String> = emptyMap(),
    val popupHiddenRows: Set<String> = emptySet(),
    val musicApps: Set<String> = emptySet(),
    val searchRecent: List<String> = emptyList(),
    val searchCounts: Map<String, Int> = emptyMap(),
)

/**
 * Hand-rolled JSON writer/reader for backups so the format stays stable and
 * unit-testable without org.json (which is stubbed in local unit tests).
 * Decoding is tolerant: unknown keys are ignored, missing keys fall back to
 * defaults, malformed documents return null.
 */
object BackupCodec {

    const val FORMAT = "catlaunta-backup"
    const val VERSION = 1

    fun encode(backup: LauncherBackup, exportedAtMs: Long = System.currentTimeMillis()): String {
        val s = backup.settings
        val settings = linkedMapOf<String, Any?>(
            "showClock" to s.showClock,
            "showDate" to s.showDate,
            "showBattery" to s.showBattery,
            "clock24h" to s.clock24h,
            "clockStyle" to s.clockStyle.name,
            "swipeUpAction" to s.swipeUpAction.name,
            "swipeDownAction" to s.swipeDownAction.name,
            "doubleTapAction" to s.doubleTapAction.name,
            "sideRailMode" to s.sideRailMode.name,
            "showMediaWidget" to s.showMediaWidget,
            "textShadowEnabled" to s.textShadowEnabled,
            "uiScale" to s.uiScale.toDouble(),
            "fontScale" to s.fontScale.toDouble(),
            "iconSizeDp" to s.iconSizeDp.toDouble(),
            "textColorPreset" to s.textColorPreset.name,
            "iconPackPackage" to s.iconPackPackage,
            "iconStyleMode" to s.iconStyleMode.name,
            "tintIconPack" to s.tintIconPack,
            "fontPreset" to s.fontPreset.name,
            "customFontFileName" to s.customFontFileName,
            "customFontDisplayName" to s.customFontDisplayName,
            "dim" to s.dim.toDouble(),
            "hideStatusBar" to s.hideStatusBar,
            "lockWallpaperOrientation" to s.lockWallpaperOrientation,
            "hideAlphabet" to s.hideAlphabet,
            "hideFavoriteNames" to s.hideFavoriteNames,
            "clockTopOffsetDp" to s.clockTopOffsetDp.toDouble(),
            "clockHorizontalOffsetDp" to s.clockHorizontalOffsetDp.toDouble(),
            "favoritesTopSpacingDp" to s.favoritesTopSpacingDp.toDouble(),
            "favoriteItemSpacingDp" to s.favoriteItemSpacingDp.toDouble(),
            "appItemSpacingDp" to s.appItemSpacingDp.toDouble(),
            "mediaWidgetPosition" to s.mediaWidgetPosition.name,
            "showSearchFab" to s.showSearchFab,
            "webSuggestionsEnabled" to s.webSuggestionsEnabled,
            "webSearchEngine" to s.webSearchEngine.name,
            "contactsEnabled" to s.contactsEnabled,
            "smartSuggestionsEnabled" to s.smartSuggestionsEnabled,
            "calculatorEnabled" to s.calculatorEnabled,
        )
        val root = linkedMapOf<String, Any?>(
            "format" to FORMAT,
            "version" to VERSION,
            "exportedAt" to exportedAtMs,
            "settings" to settings,
            "favorites" to backup.favorites,
            "hidden" to backup.hidden.toList(),
            "folders" to backup.folders.map { folder ->
                linkedMapOf<String, Any?>(
                    "id" to folder.id,
                    "name" to folder.name,
                    "packages" to folder.packageNames,
                )
            },
            "aliases" to backup.aliases,
            "categoryOverrides" to backup.categoryOverrides.mapValues { it.value.name },
            "iconOverrides" to backup.iconOverrides,
            "popupHiddenRows" to backup.popupHiddenRows.toList(),
            "musicApps" to backup.musicApps.toList(),
            "searchRecent" to backup.searchRecent,
            "searchCounts" to backup.searchCounts,
        )
        return JsonWriter.write(root)
    }

    fun decode(json: String): LauncherBackup? {
        val parsed = runCatching { JsonParser(json).parseValue() }.getOrNull() as? Map<*, *>
            ?: return null
        @Suppress("UNCHECKED_CAST")
        val root = parsed as Map<String, Any?>
        val format = root["format"] as? String
        if (format != null && format != FORMAT) return null
        val version = (root["version"] as? Number)?.toInt() ?: VERSION
        if (version > VERSION + 1) return null

        @Suppress("UNCHECKED_CAST")
        val settingsMap = root["settings"] as? Map<String, Any?> ?: emptyMap()
        val d = LauncherSettings()
        fun bool(key: String, fallback: Boolean) = settingsMap[key] as? Boolean ?: fallback
        fun str(key: String) = settingsMap[key] as? String
        fun num(key: String, fallback: Float): Float =
            (settingsMap[key] as? Number)?.toFloat() ?: fallback
        fun <E : Enum<E>> enum(key: String, fallback: E, entries: Array<E>): E =
            str(key)?.let { name -> entries.firstOrNull { it.name == name } } ?: fallback

        val settings = LauncherSettings(
            showClock = bool("showClock", d.showClock),
            showDate = bool("showDate", d.showDate),
            showBattery = bool("showBattery", d.showBattery),
            clock24h = settingsMap["clock24h"] as? Boolean ?: d.clock24h,
            clockStyle = enum("clockStyle", d.clockStyle, ClockStyle.entries.toTypedArray()),
            swipeUpAction = enum("swipeUpAction", d.swipeUpAction, GestureAction.entries.toTypedArray()),
            swipeDownAction = enum("swipeDownAction", d.swipeDownAction, GestureAction.entries.toTypedArray()),
            doubleTapAction = enum("doubleTapAction", d.doubleTapAction, GestureAction.entries.toTypedArray()),
            sideRailMode = enum("sideRailMode", d.sideRailMode, SideRailMode.entries.toTypedArray()),
            showMediaWidget = bool("showMediaWidget", d.showMediaWidget),
            textShadowEnabled = bool("textShadowEnabled", d.textShadowEnabled),
            uiScale = num("uiScale", d.uiScale),
            fontScale = num("fontScale", d.fontScale),
            iconSizeDp = num("iconSizeDp", d.iconSizeDp),
            textColorPreset = enum("textColorPreset", d.textColorPreset, LauncherColorPreset.entries.toTypedArray()),
            iconPackPackage = str("iconPackPackage")?.takeIf { it.isNotBlank() } ?: d.iconPackPackage,
            iconStyleMode = enum("iconStyleMode", d.iconStyleMode, IconStyleMode.entries.toTypedArray()),
            tintIconPack = bool("tintIconPack", d.tintIconPack),
            fontPreset = enum("fontPreset", d.fontPreset, FontPreset.entries.toTypedArray()),
            customFontFileName = str("customFontFileName")?.takeIf { it.isNotBlank() },
            customFontDisplayName = str("customFontDisplayName")?.takeIf { it.isNotBlank() },
            dim = num("dim", d.dim),
            hideStatusBar = bool("hideStatusBar", d.hideStatusBar),
            lockWallpaperOrientation = bool("lockWallpaperOrientation", d.lockWallpaperOrientation),
            hideAlphabet = bool("hideAlphabet", d.hideAlphabet),
            hideFavoriteNames = bool("hideFavoriteNames", d.hideFavoriteNames),
            clockTopOffsetDp = num("clockTopOffsetDp", d.clockTopOffsetDp),
            clockHorizontalOffsetDp = num("clockHorizontalOffsetDp", d.clockHorizontalOffsetDp),
            favoritesTopSpacingDp = num("favoritesTopSpacingDp", d.favoritesTopSpacingDp),
            favoriteItemSpacingDp = num("favoriteItemSpacingDp", d.favoriteItemSpacingDp),
            appItemSpacingDp = num("appItemSpacingDp", d.appItemSpacingDp),
            mediaWidgetPosition = enum("mediaWidgetPosition", d.mediaWidgetPosition, WidgetPosition.entries.toTypedArray()),
            showSearchFab = bool("showSearchFab", d.showSearchFab),
            webSuggestionsEnabled = bool("webSuggestionsEnabled", d.webSuggestionsEnabled),
            webSearchEngine = enum("webSearchEngine", d.webSearchEngine, WebSearchEngine.entries.toTypedArray()),
            contactsEnabled = bool("contactsEnabled", d.contactsEnabled),
            smartSuggestionsEnabled = bool("smartSuggestionsEnabled", d.smartSuggestionsEnabled),
            calculatorEnabled = bool("calculatorEnabled", d.calculatorEnabled),
        )

        fun stringList(key: String): List<String> =
            (root[key] as? List<*>)?.mapNotNull { (it as? String)?.takeIf { s -> s.isNotBlank() } }
                ?.distinct().orEmpty()

        fun stringMap(key: String): Map<String, String> {
            val map = root[key] as? Map<*, *> ?: return emptyMap()
            return map.entries.mapNotNull { (k, v) ->
                val ks = k as? String ?: return@mapNotNull null
                val vs = (v as? String)?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
                ks.takeIf { it.isNotBlank() }?.let { it to vs }
            }.toMap()
        }

        val folders = (root["folders"] as? List<*>).orEmpty().mapNotNull { item ->
            @Suppress("UNCHECKED_CAST")
            val map = item as? Map<String, Any?> ?: return@mapNotNull null
            val id = (map["id"] as? String)?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
            val name = (map["name"] as? String)?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
            val packages = (map["packages"] as? List<*>).orEmpty()
                .mapNotNull { (it as? String)?.takeIf { p -> p.isNotBlank() } }
                .distinct()
            AppFolder(id = id, name = name, packageNames = packages)
        }.distinctBy { it.id }

        val categoryOverrides = stringMap("categoryOverrides").mapNotNull { (pkg, name) ->
            AppCategory.entries.firstOrNull { it.name == name }?.let { pkg to it }
        }.toMap()

        val searchCounts = (root["searchCounts"] as? Map<*, *>).orEmpty().entries.mapNotNull { (k, v) ->
            val ks = (k as? String)?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
            val count = (v as? Number)?.toInt()?.takeIf { it > 0 } ?: return@mapNotNull null
            ks to count
        }.toMap()

        return LauncherBackup(
            settings = settings,
            favorites = stringList("favorites"),
            hidden = stringList("hidden").toSet(),
            folders = folders,
            aliases = stringMap("aliases"),
            categoryOverrides = categoryOverrides,
            iconOverrides = stringMap("iconOverrides").filterValues { it in setOf("arcticons", "letter", "original") },
            popupHiddenRows = stringList("popupHiddenRows").toSet(),
            musicApps = stringList("musicApps").toSet(),
            searchRecent = stringList("searchRecent"),
            searchCounts = searchCounts,
        )
    }
}

internal object JsonWriter {
    fun write(value: Any?): String = buildString { appendValue(value) }

    private fun StringBuilder.appendValue(value: Any?) {
        when (value) {
            null -> append("null")
            is String -> appendQuoted(value)
            is Boolean -> append(value.toString())
            is Number -> append(value.toString())
            is Map<*, *> -> {
                append("{")
                var first = true
                for ((k, v) in value) {
                    if (!first) append(",")
                    first = false
                    appendQuoted(k.toString())
                    append(":")
                    appendValue(v)
                }
                append("}")
            }
            is Iterable<*> -> {
                append("[")
                var first = true
                for (item in value) {
                    if (!first) append(",")
                    first = false
                    appendValue(item)
                }
                append("]")
            }
            else -> appendQuoted(value.toString())
        }
    }

    private fun StringBuilder.appendQuoted(text: String) {
        append('"')
        for (c in text) {
            when (c) {
                '"' -> append("\\\"")
                '\\' -> append("\\\\")
                '\b' -> append("\\b")
                '\u000C' -> append("\\f")
                '\n' -> append("\\n")
                '\r' -> append("\\r")
                '\t' -> append("\\t")
                else -> if (c.code < 0x20) append(String.format("\\u%04x", c.code)) else append(c)
            }
        }
        append('"')
    }
}

internal class JsonParser(private val text: String) {
    private var index = 0

    fun parseValue(): Any? {
        skipWhitespace()
        val value = readValue()
        skipWhitespace()
        require(index == text.length) { "Trailing characters in JSON" }
        return value
    }

    private fun readValue(): Any? {
        skipWhitespace()
        require(index < text.length) { "Unexpected end of JSON" }
        return when (text[index]) {
            '{' -> readObject()
            '[' -> readArray()
            '"' -> readString()
            't' -> { expect("true"); true }
            'f' -> { expect("false"); false }
            'n' -> { expect("null"); null }
            else -> readNumber()
        }
    }

    private fun readObject(): Map<String, Any?> {
        val result = LinkedHashMap<String, Any?>()
        index++
        skipWhitespace()
        if (index < text.length && text[index] == '}') {
            index++
            return result
        }
        while (true) {
            skipWhitespace()
            val key = readString()
            skipWhitespace()
            require(index < text.length && text[index] == ':') { "Expected ':'" }
            index++
            result[key] = readValue()
            skipWhitespace()
            require(index < text.length) { "Unterminated object" }
            when (text[index]) {
                ',' -> index++
                '}' -> { index++; return result }
                else -> throw IllegalArgumentException("Expected ',' or '}'")
            }
        }
    }

    private fun readArray(): List<Any?> {
        val result = mutableListOf<Any?>()
        index++
        skipWhitespace()
        if (index < text.length && text[index] == ']') {
            index++
            return result
        }
        while (true) {
            result.add(readValue())
            skipWhitespace()
            require(index < text.length) { "Unterminated array" }
            when (text[index]) {
                ',' -> index++
                ']' -> { index++; return result }
                else -> throw IllegalArgumentException("Expected ',' or ']'")
            }
        }
    }

    private fun readString(): String {
        require(index < text.length && text[index] == '"') { "Expected string" }
        index++
        return buildString {
            while (index < text.length) {
                val c = text[index++]
                when (c) {
                    '"' -> return@buildString
                    '\\' -> {
                        require(index < text.length) { "Unterminated escape" }
                        when (val esc = text[index++]) {
                            '"' -> append('"')
                            '\\' -> append('\\')
                            '/' -> append('/')
                            'b' -> append('\b')
                            'f' -> append('\u000C')
                            'n' -> append('\n')
                            'r' -> append('\r')
                            't' -> append('\t')
                            'u' -> {
                                require(index + 4 <= text.length) { "Bad unicode escape" }
                                append(text.substring(index, index + 4).toInt(16).toChar())
                                index += 4
                            }
                            else -> throw IllegalArgumentException("Bad escape: $esc")
                        }
                    }
                    else -> append(c)
                }
            }
            throw IllegalArgumentException("Unterminated string")
        }
    }

    private fun readNumber(): Number {
        val start = index
        if (index < text.length && text[index] == '-') index++
        while (index < text.length && text[index].isDigit()) index++
        if (index < text.length && text[index] == '.') {
            index++
            while (index < text.length && text[index].isDigit()) index++
        }
        if (index < text.length && (text[index] == 'e' || text[index] == 'E')) {
            index++
            if (index < text.length && (text[index] == '+' || text[index] == '-')) index++
            while (index < text.length && text[index].isDigit()) index++
        }
        require(index > start) { "Invalid number" }
        val raw = text.substring(start, index)
        return raw.toDoubleOrNull() ?: throw IllegalArgumentException("Invalid number: $raw")
    }

    private fun expect(literal: String) {
        require(text.startsWith(literal, index)) { "Expected $literal" }
        index += literal.length
    }

    private fun skipWhitespace() {
        while (index < text.length && text[index].isWhitespace()) index++
    }
}
