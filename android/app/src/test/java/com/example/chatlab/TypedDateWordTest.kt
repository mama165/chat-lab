package com.example.chatlab

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class TypedDateWordTest {
    private val time = When(System.currentTimeMillis())

    @Test
    fun theWordTypedIsKept() {
        assertEquals("hier", TypedDates.parse("hier", time).word)
        assertEquals("avant-hier", TypedDates.parse("plage avant-hier", time).word)
    }

    @Test
    fun noDateNoWord() {
        assertNull(TypedDates.parse("plage", time).word)
    }
}
