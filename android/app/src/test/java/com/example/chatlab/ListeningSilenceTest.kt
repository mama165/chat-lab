package com.example.chatlab

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ListeningSilenceTest {
    @Test
    fun nothingHeardCutsTheListening() {
        assertTrue(ListeningSilence.cuts(heardAnything = false, partial = ""))
    }

    @Test
    fun aPartialWordKeepsTheMicrophoneOpen() {
        assertFalse(ListeningSilence.cuts(heardAnything = false, partial = "gau"))
    }

    @Test
    fun aPhraseAlreadyHeardKeepsTheMicrophoneOpen() {
        assertFalse(ListeningSilence.cuts(heardAnything = true, partial = ""))
    }

    @Test
    fun theLimitIsFiveSeconds() {
        assertEquals(5000L, ListeningSilence.LIMIT_MS)
        assertEquals("Rien entendu pendant 5 s : l'écoute est coupée.", ListeningSilence.MESSAGE)
    }
}
