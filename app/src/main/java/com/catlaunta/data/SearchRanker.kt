package com.catlaunta.data

import com.catlaunta.model.AppInfo
import java.text.Normalizer

/** A row group shown when the search bar is empty and smart suggestions are on. */
data class SuggestionSection<T>(
    val reasonKey: String,
    val apps: List<T>,
)

/**
 * Pure search ranking and suggestion building: accent/case-insensitive
 * matching, relevance ordering, and the Last result / Frequently searched /
 * Recently installed sections shown on the empty search screen.
 */
object SearchRanker {

    const val REASON_LAST = "last"
    const val REASON_FREQUENT = "frequent"
    const val REASON_RECENT = "recent"

    fun normalize(value: String): String {
        val decomposed = Normalizer.normalize(value, Normalizer.Form.NFD)
        return decomposed
            .replace(Regex("\\p{Mn}+"), "")
            .lowercase()
            .replace(Regex("\\s+"), " ")
            .trim()
    }

    /** Sorts matches by relevance; non-matches are dropped. */
    fun rankApps(apps: List<AppInfo>, rawQuery: String): List<AppInfo> =
        SearchIndex.fromApps(apps).rank(rawQuery)

    /** Section key (`#` or `A`–`Z`) for the first letter of a label. */
    fun sectionOf(label: String): String =
        label.firstOrNull()?.uppercaseChar()?.takeIf { it in 'A'..'Z' }?.toString() ?: "#"

    fun <T> rank(
        apps: List<T>,
        labelOf: (T) -> String,
        packageOf: (T) -> String,
        rawQuery: String,
    ): List<T> {
        val query = normalize(rawQuery)
        if (query.isEmpty()) return apps
        return apps.mapNotNull { app ->
            val score = score(labelOf(app), packageOf(app), query) ?: return@mapNotNull null
            Triple(app, score, normalize(labelOf(app)))
        }
            .sortedWith(
                compareByDescending<Triple<T, Int, String>> { it.second }
                    .thenBy { it.third }
                    .thenBy { packageOf(it.first) },
            )
            .map { it.first }
    }

    private fun score(label: String, pkg: String, query: String): Int? {
        val normalizedLabel = normalize(label)
        val normalizedPkg = normalize(pkg)
        return when {
            normalizedLabel == query -> 100
            normalizedLabel.startsWith(query) -> 80
            normalizedLabel.split(' ', '-', '_').any { it.startsWith(query) } -> 60
            normalizedLabel.contains(query) -> 40
            normalizedPkg.contains(query) -> 20
            else -> null
        }
    }

    /**
     * Builds the empty-query suggestion sections. Apps already shown in an
     * earlier section are not repeated in later ones.
     */
    fun buildSuggestions(
        apps: List<AppInfo>,
        recentPackages: List<String>,
        counts: Map<String, Int>,
        smartEnabled: Boolean,
    ): List<SuggestionSection<AppInfo>> =
        buildSuggestions(
            apps = apps,
            recentPackages = recentPackages,
            counts = counts,
            smartEnabled = smartEnabled,
            packageOf = { it.packageName },
            installedAt = { it.firstInstallTime },
        )

    fun <T> buildSuggestions(
        apps: List<T>,
        recentPackages: List<String>,
        counts: Map<String, Int>,
        smartEnabled: Boolean,
        packageOf: (T) -> String,
        installedAt: (T) -> Long,
    ): List<SuggestionSection<T>> {
        if (!smartEnabled) return emptyList()
        val byPackage = apps.associateBy(packageOf)
        val shown = mutableSetOf<String>()
        val sections = mutableListOf<SuggestionSection<T>>()

        val last = recentPackages.firstNotNullOfOrNull { byPackage[it] }
        if (last != null) {
            sections += SuggestionSection(REASON_LAST, listOf(last))
            shown += packageOf(last)
        }

        val frequent = counts.entries
            .filter { (pkg, count) -> count > 0 && pkg in byPackage && pkg !in shown }
            .sortedByDescending { it.value }
            .take(5)
            .map { byPackage.getValue(it.key) }
        if (frequent.isNotEmpty()) {
            sections += SuggestionSection(REASON_FREQUENT, frequent)
            frequent.forEach { shown += packageOf(it) }
        }

        val recent = apps
            .filter { installedAt(it) > 0 && packageOf(it) !in shown }
            .sortedByDescending(installedAt)
            .take(5)
        if (recent.isNotEmpty()) {
            sections += SuggestionSection(REASON_RECENT, recent)
        }

        return sections
    }

    internal fun scoreNormalized(normalizedLabel: String, normalizedPkg: String, query: String): Int? =
        when {
            normalizedLabel == query -> 100
            normalizedLabel.startsWith(query) -> 80
            normalizedLabel.split(' ', '-', '_').any { it.startsWith(query) } -> 60
            normalizedLabel.contains(query) -> 40
            normalizedPkg.contains(query) -> 20
            else -> null
        }

    /** Contact name matching, on the same normalization as app search. */
    fun contactMatches(name: String, rawQuery: String): Boolean {
        val query = normalize(rawQuery)
        if (query.isEmpty()) return true
        val normalized = normalize(name)
        return normalized.startsWith(query) ||
            normalized.split(' ', '-', '_').any { it.startsWith(query) } ||
            normalized.contains(query)
    }
}

/**
 * Precomputed search index over a fixed catalog: normalized labels/packages
 * and `#`/`A`–`Z` sections are computed once (off the keystroke path), so
 * ranking a query is pure string compares. Build once per catalog version
 * with `remember(apps)` and reuse for every keystroke.
 */
class SearchIndex<T>(
    apps: List<T>,
    labelOf: (T) -> String,
    packageOf: (T) -> String,
    normalizedLabelOf: (T) -> String = { "" },
) {
    private data class Entry<T>(val app: T, val normalizedLabel: String, val normalizedPkg: String)

    private val entries: List<Entry<T>> = apps.map { app ->
        val label = labelOf(app)
        Entry(
            app = app,
            normalizedLabel = normalizedLabelOf(app).takeIf { it.isNotBlank() }
                ?: SearchRanker.normalize(label),
            normalizedPkg = SearchRanker.normalize(packageOf(app)),
        )
    }

    /** Apps grouped by section (`#`, `A`–`Z`), preserving catalog order. */
    val sections: Map<String, List<T>> =
        apps.groupBy { SearchRanker.sectionOf(labelOf(it)) }

    private data class Scored<T>(val app: T, val score: Int, val label: String, val pkg: String)

    /** Same ordering as [SearchRanker.rankApps], without re-normalizing. */
    fun rank(rawQuery: String): List<T> {
        val query = SearchRanker.normalize(rawQuery)
        if (query.isEmpty()) return entries.map { it.app }
        return entries.mapNotNull { entry ->
            val score = SearchRanker.scoreNormalized(entry.normalizedLabel, entry.normalizedPkg, query)
                ?: return@mapNotNull null
            Scored(entry.app, score, entry.normalizedLabel, entry.normalizedPkg)
        }
            .sortedWith(
                compareByDescending<Scored<T>> { it.score }
                    .thenBy { it.label }
                    .thenBy { it.pkg },
            )
            .map { it.app }
    }

    companion object {
        fun fromApps(apps: List<AppInfo>): SearchIndex<AppInfo> = SearchIndex(
            apps = apps,
            labelOf = { it.label },
            packageOf = { it.packageName },
            normalizedLabelOf = { it.normalizedLabel },
        )
    }
}
