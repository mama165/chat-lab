package com.example.chatlab

import org.junit.Assert.assertEquals
import org.junit.Test

class SavedProgressTest {
    @Test
    fun theRunCountersAndTheReadyPhotosAreKeptApart() {
        // A library of 2 540 photos, a run of 234 photos, 32 done: the bar is 32 of 234, not 2 572 of 2 774.
        val saved = Diagnostics.SavedProgress.of(32, 234, "Media", listOf("a"), ready = 2572)
        assertEquals(32, saved.done)
        assertEquals(234, saved.total)
        assertEquals(2572, saved.ready)
    }

    @Test
    fun whatAnOlderVersionWroteKeepsItsMeaning() {
        // Before: the done count was the whole library. It stays the ready count; nothing is lost.
        val saved = Diagnostics.SavedProgress.of(120, 300, "Camera", emptyList(), ready = null)
        assertEquals(120, saved.done)
        assertEquals(300, saved.total)
        assertEquals(120, saved.ready)
    }

    @Test
    fun aRunStartedOnAnEmptyLibraryHasNothingReady() {
        val saved = Diagnostics.SavedProgress.of(0, 235, "Camera", emptyList(), ready = 0)
        assertEquals(0, saved.ready)
        assertEquals(235, saved.total)
    }

    @Test
    fun theFolderAndTheRecentPhotosAreKept() {
        val saved = Diagnostics.SavedProgress.of(1, 2, "Media", listOf("x", "y"), ready = 10)
        assertEquals("Media", saved.folder)
        assertEquals(listOf("x", "y"), saved.recent)
    }
}
