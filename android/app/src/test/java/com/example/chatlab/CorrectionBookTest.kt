package com.example.chatlab

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CorrectionBookTest {
    @Test
    fun aCorrectionMadeOnceDoesNotApplyYet() {
        val book = CorrectionBook()
        assertFalse(book.learn("gouffre", "gaufre"))
        assertNull(book.target("gouffre"))
        assertEquals("gaufres gouffre", book.apply("gaufres gouffre").text)
    }

    @Test
    fun aCorrectionMadeTwiceAppliesByItself() {
        val book = CorrectionBook()
        book.learn("gouffre", "gaufre")
        assertTrue(book.learn("gouffre", "gaufre"))
        val applied = book.apply("un gouffre hier")
        assertEquals("un gaufre hier", applied.text)
        assertEquals(listOf("gouffre" to "gaufre"), applied.used)
    }

    @Test
    fun anotherCorrectionOfTheSameWordStartsAgain() {
        val book = CorrectionBook()
        book.learn("gouffre", "gaufre")
        book.learn("gouffre", "gaufre")
        book.learn("gouffre", "gouffres")
        assertNull(book.target("gouffre"))
    }

    @Test
    fun forgetAndClear() {
        val book = CorrectionBook()
        repeat(2) { book.learn("gouffre", "gaufre") }
        book.forget("gouffre")
        assertNull(book.target("gouffre"))
        repeat(2) { book.learn("sourit", "sourient") }
        book.clear()
        assertTrue(book.list().isEmpty())
    }

    @Test
    fun wordsThatDoNotLookAlikeAreNotLearned() {
        val book = CorrectionBook()
        repeat(3) { book.learn("sourit", "chaussures") }
        assertTrue(book.list().isEmpty())
    }

    @Test
    fun theBookSurvivesItsJson() {
        val book = CorrectionBook()
        repeat(2) { book.learn("gouffre", "gaufre") }
        val back = CorrectionBook.fromJson(book.toJson())
        assertEquals("gaufre", back.target("gouffre"))
    }
}
