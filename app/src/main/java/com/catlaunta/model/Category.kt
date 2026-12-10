package com.catlaunta.model

/**
 * App categories.
 *
 * Paso 1 only introduces the type so [AppInfo.category] is stable. Resolution
 * (ApplicationInfo.category mapping, heuristics, manual overrides) and the
 * per-category icons belong to Paso 2; every app uses [OTHER] for now.
 */
enum class Category {
    GAMES,
    UTILITIES,
    INTERNET,
    SYSTEM,
    MULTIMEDIA,
    OTHER,
}
