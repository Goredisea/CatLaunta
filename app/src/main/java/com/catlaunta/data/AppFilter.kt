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
}
