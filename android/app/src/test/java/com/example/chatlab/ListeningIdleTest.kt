package com.example.chatlab

import org.junit.Assert.assertEquals
import org.junit.Test

class ListeningIdleTest {
    @Test
    fun beforeAnyWordTheListeningIsCutAfterFiveSeconds() {
        assertEquals(5000L, ListeningIdle.limitMs(heardAnything = false))
    }

    @Test
    fun afterAWordTheListeningIsCutAfterFiveSecondsToo() {
        assertEquals(5000L, ListeningIdle.limitMs(heardAnything = true))
    }

    @Test
    fun theMessageSaysWhatHappened() {
        assertEquals("Je n'ai rien entendu. Touche le micro pour réessayer.", ListeningIdle.message(heardAnything = false))
        assertEquals("L'écoute s'est arrêtée.", ListeningIdle.message(heardAnything = true))
    }

    @Test
    fun theMessageStaysThreeSeconds() {
        assertEquals(3000L, ListeningIdle.NOTE_MS)
    }

    @Test
    fun theMessageNeverNamesTheDelay() {
        assert(!ListeningIdle.NOTHING_HEARD.contains("5"))
        assert(!ListeningIdle.STOPPED.contains("30"))
    }
}
