package com.catlaunta.data

import com.catlaunta.model.Category

/**
 * Pure categorization logic (Paso 2). No Android classes: it receives the raw
 * `ApplicationInfo.category` int, the packageName and the manual override map,
 * so it is fully unit-testable on the JVM.
 *
 * Priority: manual override > ApplicationInfo.category mapping > packageName
 * heuristic (only when the system category is UNDEFINED) > OTHER.
 *
 * The int constants mirror `android.content.pm.ApplicationInfo.CATEGORY_*`
 * (verified against the SDK 35 android.jar), duplicated here so this file has
 * no Android dependency.
 */
object CategoryResolver {

    const val ANDROID_CATEGORY_UNDEFINED = -1
    const val ANDROID_CATEGORY_GAME = 0
    const val ANDROID_CATEGORY_AUDIO = 1
    const val ANDROID_CATEGORY_VIDEO = 2
    const val ANDROID_CATEGORY_IMAGE = 3
    const val ANDROID_CATEGORY_SOCIAL = 4
    const val ANDROID_CATEGORY_NEWS = 5
    const val ANDROID_CATEGORY_MAPS = 6
    const val ANDROID_CATEGORY_PRODUCTIVITY = 7

    fun resolve(
        androidCategory: Int,
        packageName: String,
        overrides: Map<String, Category>,
    ): Category {
        overrides[packageName]?.let { return it }

        return when (androidCategory) {
            ANDROID_CATEGORY_GAME -> Category.GAMES
            ANDROID_CATEGORY_AUDIO,
            ANDROID_CATEGORY_VIDEO,
            ANDROID_CATEGORY_IMAGE -> Category.MULTIMEDIA
            ANDROID_CATEGORY_PRODUCTIVITY -> Category.UTILITIES
            ANDROID_CATEGORY_SOCIAL,
            ANDROID_CATEGORY_NEWS,
            ANDROID_CATEGORY_MAPS -> Category.INTERNET
            ANDROID_CATEGORY_UNDEFINED -> heuristic(packageName)
            else -> Category.OTHER
        }
    }

    /**
     * Keyword heuristic over the packageName, used only when the system reports
     * CATEGORY_UNDEFINED. Order matters: specific system packages win first,
     * then games, multimedia, internet and finally utilities.
     */
    fun heuristic(packageName: String): Category {
        val pkg = packageName.lowercase()

        if (containsAny(pkg, SYSTEM_KEYWORDS)) return Category.SYSTEM
        if (containsAny(pkg, GAME_KEYWORDS)) return Category.GAMES
        if (containsAny(pkg, MULTIMEDIA_KEYWORDS)) return Category.MULTIMEDIA
        if (containsAny(pkg, INTERNET_KEYWORDS)) return Category.INTERNET
        if (containsAny(pkg, UTILITY_KEYWORDS)) return Category.UTILITIES
        return Category.OTHER
    }

    private fun containsAny(pkg: String, keywords: List<String>): Boolean =
        keywords.any { pkg.contains(it) }

    private val SYSTEM_KEYWORDS = listOf(
        "settings", "systemui", "launcher", "trebuchet", "permissioncontroller",
        "dialer", "telecom", "phonesky", "systemui", "setupwizard",
    )

    private val GAME_KEYWORDS = listOf(
        ".game", "games", "roblox", "minecraft", "supercell", "king.com",
        "gameloft", "ea.games", "nintendo", "steam",
    )

    private val MULTIMEDIA_KEYWORDS = listOf(
        "music", "audioplayer", "poweramp", "maxmpz", "spotify", "youtube",
        "playlist", "podcast", "gallery", "photos", "photo", "camera",
        "videoplayer", "mxplayer", "vlc", "media.", ".media", "mediaplayer",
    )

    private val INTERNET_KEYWORDS = listOf(
        "browser", "chrome", "firefox", "opera", "webview", "mozilla",
        "gmail", "mail", "maps", "news", "facebook", "instagram", "twitter",
        "telegram", "whatsapp", "messenger", "discord", "reddit", "social",
        "chrome", "chromium", "web",
    )

    private val UTILITY_KEYWORDS = listOf(
        "calculator", "calendar", "clock", "deskclock", "note", "notes",
        "todo", "files", "filemanager", "explorer", "document", "drive",
        "office", "pdf", "scanner", "translate", "weather", "wallet",
        "password", "authenticator", "cleaner", "backup", "sync", "tool",
        "utility", "utilities", "productivity", "editor",
    )
}
