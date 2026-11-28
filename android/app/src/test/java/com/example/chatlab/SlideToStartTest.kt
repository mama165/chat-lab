package com.example.chatlab

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SlideToStartTest {
    @Test
    fun aSlideNotFarEnoughDoesNotStart() {
        assertFalse(slideReached(offsetPx = 0f, maxPx = 200f))
        assertFalse(slideReached(offsetPx = 169f, maxPx = 200f))
    }

    @Test
    fun aSlideToTheEndStarts() {
        assertTrue(slideReached(offsetPx = 200f, maxPx = 200f))
        assertTrue(slideReached(offsetPx = 170f, maxPx = 200f))
    }

    @Test
    fun withoutATrackNothingStarts() {
        assertFalse(slideReached(offsetPx = 0f, maxPx = 0f))
    }

    @Test
    fun theThresholdIsEightyFivePercent() {
        assertEquals(0.85f, SLIDE_THRESHOLD, 0.0001f)
    }
}
