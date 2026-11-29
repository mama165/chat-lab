package com.example.chatlab

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ShowsFinishedTest {
    private fun run(analyzed: Int) =
        RunReport(0L, 0L, false, listOf(FolderReport("DCIM", "", analyzed, emptyList(), 0, emptyList(), false)))

    @Test
    fun justAfterARunTheEndScreenIsShown() {
        assertTrue(showsFinished(justFinished = true, interrupted = false, lastRun = run(10)))
    }

    @Test
    fun comingBackLaterWithAnalysedPhotosStillShowsIt() {
        assertTrue(showsFinished(justFinished = false, interrupted = false, lastRun = run(2847)))
    }

    @Test
    fun withoutAnyRunTheLibraryReallyIsEmpty() {
        assertFalse(showsFinished(justFinished = false, interrupted = false, lastRun = null))
        assertFalse(showsFinished(justFinished = false, interrupted = false, lastRun = run(0)))
    }

    @Test
    fun anInterruptedRunComesFirstSoThatItCanBeResumed() {
        assertFalse(showsFinished(justFinished = true, interrupted = true, lastRun = run(10)))
    }
}
