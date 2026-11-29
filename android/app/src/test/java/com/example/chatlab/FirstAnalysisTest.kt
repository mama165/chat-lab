package com.example.chatlab

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FirstAnalysisTest {
    @Test
    fun withoutAnyRecordedRunItIsTheFirstAnalysis() {
        assertTrue(isFirstAnalysis(null))
    }

    @Test
    fun afterARecordedRunTheTrailIsLeftOut() {
        assertFalse(isFirstAnalysis(RunReport(0L, 0L, false, emptyList())))
    }
}
