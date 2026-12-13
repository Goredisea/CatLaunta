package com.catlaunta.model

/** What a home gesture does when the user configures it in Settings → Gestures. */
enum class GestureAction {
    NONE,
    EXPAND_NOTIFICATIONS,
    OPEN_SEARCH,
    OPEN_DRAWER,
    LOCK_SCREEN,
}

/** Which side rail Home shows: the Niagara wave alphabet or category icons. */
enum class SideRailMode {
    WAVE,
    CATEGORIES,
}
