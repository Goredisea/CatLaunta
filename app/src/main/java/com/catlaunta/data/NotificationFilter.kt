package com.catlaunta.data

/**
 * Platform-free view of a posted notification, so the filtering rules can be
 * unit tested without Android framework objects.
 *
 * [visibilitySecret] mirrors `Notification.VISIBILITY_SECRET` (-1).
 */
data class NotificationCandidate(
    val packageName: String,
    val postTime: Long,
    val text: String?,
    val isOngoing: Boolean,
    val isTransportCategory: Boolean,
    val isGroupSummary: Boolean,
    val isMediaStyle: Boolean,
    val visibilitySecret: Boolean,
)

/**
 * Picks, in memory only, the most recent visible notification per package.
 * Content is never persisted or logged anywhere.
 */
object NotificationFilter {

    const val SECRET_TEXT = "Contenido sensible"
    private const val MAX_PREVIEW_CHARS = 120

    fun selectMostRecent(candidates: List<NotificationCandidate>): Map<String, String> {
        val byPackage = HashMap<String, NotificationCandidate>()
        for (candidate in candidates) {
            val preview = previewText(candidate) ?: continue
            val current = byPackage[candidate.packageName]
            if (current == null || candidate.postTime >= current.postTime) {
                byPackage[candidate.packageName] = candidate.copy(text = preview)
            }
        }
        return byPackage.mapValues { clean(it.value.text) }
    }

    private fun previewText(candidate: NotificationCandidate): String? {
        // Media notifications are already represented by the player block.
        if (candidate.isMediaStyle) return null
        if (candidate.isOngoing) return null
        if (candidate.isTransportCategory) return null
        if (candidate.isGroupSummary) return null
        if (candidate.packageName.isBlank()) return null

        if (candidate.visibilitySecret) return SECRET_TEXT
        val text = candidate.text?.trim()?.takeIf { it.isNotEmpty() } ?: return null
        return text
    }

    private fun clean(text: String?): String =
        text.orEmpty()
            .replace(Regex("\\s+"), " ")
            .trim()
            .take(MAX_PREVIEW_CHARS)
}
