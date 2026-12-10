package com.catlaunta.data

import org.junit.Assert.assertEquals
import org.junit.Test

class ReplyExtractorTest {

    @Test
    fun findsFirstActionWithRemoteInput() {
        val actions = listOf(
            RawReplyAction(resultKey = null),
            RawReplyAction(resultKey = "key_reply"),
            RawReplyAction(resultKey = "another"),
        )
        assertEquals(1, ReplyExtractor.findReplyIndex(actions))
    }

    @Test
    fun returnsMinusOneWhenNoReplyActionExists() {
        assertEquals(-1, ReplyExtractor.findReplyIndex(emptyList()))
        assertEquals(
            -1,
            ReplyExtractor.findReplyIndex(listOf(RawReplyAction(null), RawReplyAction(""))),
        )
    }
}
