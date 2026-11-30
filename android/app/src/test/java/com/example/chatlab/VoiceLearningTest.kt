package com.example.chatlab

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class VoiceLearningTest {
    @Test
    fun aWordChangedByHandIsLearnedAndAppliedAfterTwice() {
        val book = CorrectionBook()
        val first = VoiceLearning.learn(book, "gaufres gouffre", emptyList(), "", "gaufres gaufre hier")
        assertEquals(listOf("gouffre" to "gaufre"), first.learned)
        assertNull(book.target("gouffre"))
        VoiceLearning.learn(book, "gouffre", emptyList(), "", "gaufre")
        assertEquals("gaufre", book.target("gouffre"))
    }

    @Test
    fun whatWasInTheBoxBeforeIsNotTheDictations() {
        val book = CorrectionBook()
        val r = VoiceLearning.learn(book, "hier", emptyList(), "gaufres", "gaufres hier")
        assertTrue(r.diff.typed.isEmpty() && r.diff.replaced.isEmpty())
        assertEquals(1, r.diff.kept)
    }

    @Test
    fun aWordWrittenByTheBookAndChangedAgainIsForgotten() {
        val book = CorrectionBook()
        repeat(2) { book.learn("gouffre", "gaufre") }
        val r = VoiceLearning.learn(book, "gaufre", listOf("gouffre" to "gaufre"), "", "gouffre")
        assertEquals(listOf("gouffre"), r.forgotten)
        assertNull(book.target("gouffre"))
    }

    @Test
    fun aChangeOfMindTeachesNothing() {
        val book = CorrectionBook()
        val r = VoiceLearning.learn(book, "2 personnes qui sourit bleu", emptyList(), "", "des chaussures bleu")
        assertTrue(r.learned.isEmpty())
        assertTrue(book.list().isEmpty())
    }
}
