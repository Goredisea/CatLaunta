package com.catlaunta.data

/** Small helpers for the icon pack appfilter format. */
object AppFilter {

    /**
     * Accepts `ComponentInfo{pkg/cls}` or `pkg/cls` and returns the normalized
     * `pkg/cls` key used by PackageManager. Kept pure so it can be unit tested.
     */
    fun normalizeComponent(raw: String?): String? {
        var value = raw?.trim().orEmpty()
        if (value.isEmpty()) return null

        if (value.startsWith("ComponentInfo{")) {
            value = value.removePrefix("ComponentInfo{")
            if (value.endsWith("}")) value = value.dropLast(1)
        }
        if (value.startsWith("{") && value.endsWith("}")) {
            value = value.substring(1, value.length - 1)
        }

        val slash = value.indexOf('/')
        if (slash <= 0 || slash >= value.lastIndex) return null
        val packageName = value.substring(0, slash).trim()
        var className = value.substring(slash + 1).trim()
        if (packageName.isEmpty() || className.isEmpty()) return null
        if (className.startsWith(".")) className = packageName + className
        return "$packageName/$className"
    }

    /**
     * Package-level fallback entries, computed once per pack: a package maps
     * to an icon name only when every entry for that package agrees (or an
     * explicit bare-package entry exists). Mirrors the Grace (backup-v3)
     * uniquePackageEntries rule. Keys are component strings or bare packages.
     */
    fun uniquePackageDrawables(drawables: Map<String, String>): Map<String, String> {
        val byPackage = drawables.entries.groupBy { it.key.substringBefore('/') }
        return byPackage.mapNotNull { (pkg, entries) ->
            val explicit = drawables[pkg]
            val unique = entries.map { it.value }.distinct().singleOrNull()
            (explicit ?: unique)?.let { pkg to it }
        }.toMap()
    }

    /** Exact component match first, then the unique package fallback. */
    fun resolveDrawableName(
        drawables: Map<String, String>,
        packageDrawables: Map<String, String>,
        component: String,
    ): String? =
        drawables[component] ?: packageDrawables[component.substringBefore('/')]
}
