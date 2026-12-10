package com.catlaunta.ui.components

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import com.catlaunta.R
import com.catlaunta.model.Category

/** UI label (English string resource) for a category header. */
@StringRes
fun categoryLabelRes(category: Category): Int = when (category) {
    Category.GAMES -> R.string.category_games
    Category.UTILITIES -> R.string.category_utilities
    Category.INTERNET -> R.string.category_internet
    Category.SYSTEM -> R.string.category_system
    Category.MULTIMEDIA -> R.string.category_multimedia
    Category.OTHER -> R.string.category_other
}

/** Outline vector icon for a category (Paso 2 vectors, used by the Paso 3 rail). */
@DrawableRes
fun categoryIconRes(category: Category): Int = when (category) {
    Category.GAMES -> R.drawable.category_games
    Category.UTILITIES -> R.drawable.category_utilities
    Category.INTERNET -> R.drawable.category_internet
    Category.SYSTEM -> R.drawable.category_system
    Category.MULTIMEDIA -> R.drawable.category_multimedia
    Category.OTHER -> R.drawable.category_other
}
