package com.catlaunta.data

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * In-memory bridge between the system-bound notification listener service and
 * the UI. Previews live only here: they are never written to disk or logs.
 */
object NotificationPreviewStore {

    private val _previews = MutableStateFlow<Map<String, String>>(emptyMap())
    val previews: StateFlow<Map<String, String>> = _previews.asStateFlow()

    fun replace(candidates: List<NotificationCandidate>) {
        _previews.value = NotificationFilter.selectMostRecent(candidates)
    }

    fun clear() {
        _previews.value = emptyMap()
    }
}
