package com.example.chatlab

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class VoiceAudioGuardTest {
    private fun fromVosk(message: String): RuntimeException = RuntimeException(message).apply {
        stackTrace = arrayOf(StackTraceElement("org.vosk.android.SpeechService\$RecognizerThread", "run", "SpeechService.java", 229))
    }

    @Test
    fun theLostMicrophoneOfVoskIsRecognised() {
        assertTrue(VoiceAudioGuard.isAudioReadError(fromVosk("error reading audio buffer")))
    }

    @Test
    fun otherErrorsAreNotSwallowed() {
        assertFalse(VoiceAudioGuard.isAudioReadError(fromVosk("something else")))
        assertFalse(VoiceAudioGuard.isAudioReadError(IllegalStateException("error reading audio buffer")))
        val elsewhere = RuntimeException("error reading audio buffer").apply {
            stackTrace = arrayOf(StackTraceElement("com.example.chatlab.Other", "run", "Other.kt", 1))
        }
        assertFalse(VoiceAudioGuard.isAudioReadError(elsewhere))
    }
}
