package com.catlaunta.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class NotificationFilterTest {

    private fun candidate(
        packageName: String = "com.example.app",
        postTime: Long = 1L,
        text: String? = "hello",
        isOngoing: Boolean = false,
        isTransportCategory: Boolean = false,
        isGroupSummary: Boolean = false,
        isMediaStyle: Boolean = false,
        visibilitySecret: Boolean = false,
    ) = NotificationCandidate(
        packageName = packageName,
        postTime = postTime,
        text = text,
        isOngoing = isOngoing,
        isTransportCategory = isTransportCategory,
        isGroupSummary = isGroupSummary,
        isMediaStyle = isMediaStyle,
        visibilitySecret = visibilitySecret,
    )

    @Test
    fun keepsMostRecentPerPackage() {
        val result = NotificationFilter.selectMostRecent(
            listOf(
                candidate(postTime = 1L, text = "old"),
                candidate(postTime = 5L, text = "new"),
                candidate(postTime = 3L, text = "middle"),
            ),
        )
        assertEquals(mapOf("com.example.app" to "new"), result)
    }

    @Test
    fun filtersOngoingTransportGroupAndMediaStyle() {
        val result = NotificationFilter.selectMostRecent(
            listOf(
                candidate(packageName = "a", text = "x", isOngoing = true),
                candidate(packageName = "b", text = "x", isTransportCategory = true),
                candidate(packageName = "c", text = "x", isGroupSummary = true),
                candidate(packageName = "d", text = "x", isMediaStyle = true),
                candidate(packageName = "e", text = "kept"),
            ),
        )
        assertEquals(mapOf("e" to "kept"), result)
    }

    @Test
    fun secretNotificationsShowGenericTextInsteadOfContent() {
        val result = NotificationFilter.selectMostRecent(
            listOf(candidate(text = "private message", visibilitySecret = true)),
        )
        assertEquals(NotificationFilter.SECRET_TEXT, result["com.example.app"])
        assertTrue(result.values.none { it.contains("private") })
    }

    @Test
    fun secretTextStillFilteredWhenMediaStyle() {
        val result = NotificationFilter.selectMostRecent(
            listOf(candidate(visibilitySecret = true, isMediaStyle = true)),
        )
        assertNull(result["com.example.app"])
    }

    @Test
    fun blankTextIsDroppedAndWhitespaceCollapsed() {
        val result = NotificationFilter.selectMostRecent(
            listOf(
                candidate(packageName = "a", text = "   "),
                candidate(packageName = "b", text = "hola\n  mundo\t!"),
            ),
        )
        assertEquals(mapOf("b" to "hola mundo !"), result)
    }
}
