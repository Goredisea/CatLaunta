package com.catlaunta.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class MediaLogicTest {

    @Test
    fun pickerPrefersPlayingThenPausedThenAnyTitled() {
        val descriptors = listOf(
            SessionDescriptor(index = 0, stateRank = MediaSessionPicker.RANK_PAUSED, hasTitle = true),
            SessionDescriptor(index = 1, stateRank = MediaSessionPicker.RANK_PLAYING, hasTitle = true),
            SessionDescriptor(index = 2, stateRank = MediaSessionPicker.RANK_PLAYING, hasTitle = false),
        )
        assertEquals(1, MediaSessionPicker.pickBest(descriptors))
    }

    @Test
    fun pickerReturnsNullWithoutTitledSessions() {
        assertNull(MediaSessionPicker.pickBest(emptyList()))
        assertNull(
            MediaSessionPicker.pickBest(
                listOf(SessionDescriptor(0, MediaSessionPicker.RANK_PLAYING, hasTitle = false)),
            ),
        )
    }

    @Test
    fun modeCycleRunsShuffleRepeatAllRepeatOneOff() {
        with(MediaModeCycle) {
            assertEquals(
                MediaModeCycle.Modes(SHUFFLE_ALL, REPEAT_NONE),
                next(SHUFFLE_NONE, REPEAT_NONE, canShuffle = true, canRepeat = true),
            )
            assertEquals(
                MediaModeCycle.Modes(SHUFFLE_NONE, REPEAT_ALL),
                next(SHUFFLE_ALL, REPEAT_NONE, canShuffle = true, canRepeat = true),
            )
            assertEquals(
                MediaModeCycle.Modes(SHUFFLE_NONE, REPEAT_ONE),
                next(SHUFFLE_NONE, REPEAT_ALL, canShuffle = true, canRepeat = true),
            )
            assertEquals(
                MediaModeCycle.Modes(SHUFFLE_NONE, REPEAT_NONE),
                next(SHUFFLE_NONE, REPEAT_ONE, canShuffle = true, canRepeat = true),
            )
        }
    }

    @Test
    fun modeCycleSkipsUnsupportedModes() {
        with(MediaModeCycle) {
            assertEquals(
                MediaModeCycle.Modes(SHUFFLE_NONE, REPEAT_ALL),
                next(SHUFFLE_NONE, REPEAT_NONE, canShuffle = false, canRepeat = true),
            )
            assertEquals(
                MediaModeCycle.Modes(SHUFFLE_NONE, REPEAT_NONE),
                next(SHUFFLE_ALL, REPEAT_NONE, canShuffle = true, canRepeat = false),
            )
        }
    }
}
