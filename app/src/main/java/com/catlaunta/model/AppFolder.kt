package com.catlaunta.model

import androidx.compose.runtime.Immutable

/**
 * A minimalist home folder: a name plus the package names it contains, in
 * order. Persisted (encoded) through SettingsRepository.
 */
@Immutable
data class AppFolder(
    val id: String,
    val name: String,
    val packageNames: List<String> = emptyList(),
)
