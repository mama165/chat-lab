package com.example.chatlab

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class EmptyMessageTest {
    @Test
    fun anEmptyResultOnceTheSearchIsDoneIsEmptyNow() {
        assertTrue(isEmptyNow(loading = false, queryBlank = false, waiting = Waiting.NONE, outcomeEmpty = true))
    }

    @Test
    fun nothingIsSaidWhileTheSearchRuns() {
        assertFalse(isEmptyNow(loading = false, queryBlank = false, waiting = Waiting.RANKING, outcomeEmpty = true))
        assertFalse(isEmptyNow(loading = false, queryBlank = false, waiting = Waiting.TIMED_OUT, outcomeEmpty = true))
    }

    @Test
    fun nothingIsSaidForABlankSentenceOrWhileTheLibraryLoads() {
        assertFalse(isEmptyNow(loading = false, queryBlank = true, waiting = Waiting.NONE, outcomeEmpty = true))
        assertFalse(isEmptyNow(loading = true, queryBlank = false, waiting = Waiting.NONE, outcomeEmpty = true))
    }

    @Test
    fun aResultWithPhotosIsNeverEmpty() {
        assertFalse(isEmptyNow(loading = false, queryBlank = false, waiting = Waiting.NONE, outcomeEmpty = false))
    }

    @Test
    fun theMessageWaitsAMomentSoThatTheResultsCanComeFirst() {
        assertEquals(600L, EMPTY_MESSAGE_DELAY_MS)
    }
}
