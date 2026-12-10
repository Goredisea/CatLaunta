package com.catlaunta.model

/**
 * A minimalist home folder: a name plus the package names it contains, in
 * order. Persisted (encoded) through SettingsRepository.
 */
data class AppFolder(
    val id: String,
    val name: String,
    val packageNames: List<String> = emptyList(),
)
