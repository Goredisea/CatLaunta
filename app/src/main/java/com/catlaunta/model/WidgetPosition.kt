package com.catlaunta.model

/** Where the media widget sits relative to the clock and the favorites. */
enum class WidgetPosition {
    ABOVE_CLOCK,
    BELOW_CLOCK,
    BELOW_FAVORITES,
}

/** Engine used by the "Search the web" result row. */
enum class WebSearchEngine {
    GOOGLE,
    DUCKDUCKGO,
}
