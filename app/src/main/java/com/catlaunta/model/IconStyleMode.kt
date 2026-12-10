package com.catlaunta.model

/**
 * How system icons (and tinted icon-pack glyphs) are drawn.
 *
 * [OUTLINE] is the Niagara Outline look: a thin contour in the text color
 * with a transparent interior. [FILLED] is the solid monochromatic
 * silhouette and [ORIGINAL] keeps the system's own colored icon.
 */
enum class IconStyleMode {
    OUTLINE,
    FILLED,
    ORIGINAL,
}
