package com.catlaunta.model

/** The six home categories shown by the category side rail, in rail order. */
enum class AppCategory {
    AUDIO,
    MEDIA,
    TOOLS,
    INTERNET,
    SYSTEM,
    GAMES,
}

/**
 * Maps `ApplicationInfo.category` codes to [AppCategory]:
 * GAME=0, AUDIO=1, VIDEO=2, IMAGE=3, SOCIAL=4, NEWS=5, PRODUCTIVITY=6,
 * ACCESSIBILITY=7, UNSPECIFIED=-1.
 */
object AppCategoryMapper {

    fun fromSystemCategory(code: Int): AppCategory = when (code) {
        1 -> AppCategory.AUDIO
        2, 3 -> AppCategory.MEDIA
        0 -> AppCategory.GAMES
        4, 5 -> AppCategory.INTERNET
        6, 7 -> AppCategory.TOOLS
        else -> AppCategory.SYSTEM
    }

    /** A manual pop-up override wins over the system-reported category. */
    fun resolve(systemCategory: Int, override: AppCategory?): AppCategory =
        override ?: fromSystemCategory(systemCategory)
}
