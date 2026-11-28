package com.example.chatlab

import org.junit.Assert.assertEquals
import org.junit.Test

class AnalysisModeTest {
    @Test
    fun cpuIsTheDefault() {
        assertEquals(AnalysisMode.CPU, AnalysisMode.DEFAULT)
        assertEquals(AnalysisMode.CPU, AnalysisMode.of(null))
    }

    @Test
    fun aStoredNameGivesItsMode() {
        assertEquals(AnalysisMode.GPU, AnalysisMode.of("GPU"))
        assertEquals(AnalysisMode.CPU, AnalysisMode.of("CPU"))
    }

    @Test
    fun anUnknownNameGivesTheDefault() {
        assertEquals(AnalysisMode.CPU, AnalysisMode.of("AUTO"))
        assertEquals(AnalysisMode.CPU, AnalysisMode.of(""))
    }
}
