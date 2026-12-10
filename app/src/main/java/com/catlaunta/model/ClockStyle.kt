package com.catlaunta.model

/** How the big home clock is drawn. The body font stays independent. */
enum class ClockStyle {
    /** Chunky 8-bit digits (Press Start 2P). */
    PIXEL_8BIT,

    /** Legible pixel font for the digits (Pixelify Sans). */
    PIXEL_LEGIBLE,

    /** Thin system sans, no pixel styling. */
    MINIMAL,
}
