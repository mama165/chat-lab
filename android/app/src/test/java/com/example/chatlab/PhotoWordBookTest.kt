package com.example.chatlab

import com.example.chatlab.TestData.TIME
import com.example.chatlab.TestData.entry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PhotoWordBookTest {
    @Test fun aRefusedPhotoIsRefusedForThatSearchOnly() {
        val book = PhotoWordBook().withNotFor("Gaufre ", listOf("a", "b"))
        assertTrue(book.isNotFor("gaufre", "a"))
        assertFalse(book.isNotFor("plage", "a"))
        assertFalse(book.isNotFor("gaufre", "c"))
    }

    @Test fun wordsAreFoundByAnyPartOfTheQuery() {
        val book = PhotoWordBook().withWords(listOf("a"), listOf("Amies", "deux femmes"))
        assertTrue(book.matches("amies", "a"))
        assertTrue(book.matches("deux femmes", "a"))
        assertTrue(book.matches("femme", "a"))
        assertFalse(book.matches("chien", "a"))
        assertFalse(book.matches("amies", "b"))
        assertFalse(book.matches("", "a"))
    }

    @Test fun aWordIsNotAddedTwiceToAPhoto() {
        val book = PhotoWordBook().withWords(listOf("a"), listOf("amies")).withWords(listOf("a"), listOf("AMIES", "portrait"))
        assertEquals(listOf("amies", "portrait"), book.wordsOf("a"))
    }

    @Test fun theBookSurvivesTheRoundTrip() {
        val book = PhotoWordBook().withWords(listOf("a", "b"), listOf("amies")).withNotFor("gaufre", listOf("a"))
        val back = PhotoWordBook.decode(book.encode())
        assertEquals(book, back)
        assertEquals(PhotoWordBook(), PhotoWordBook.decode("n'importe quoi"))
        assertEquals(PhotoWordBook(), PhotoWordBook.decode(null))
    }

    @Test fun cancellingGivesThePhotosBack() {
        val book = PhotoWordBook().withNotFor("gaufre", listOf("a", "b")).withoutNotFor("gaufre", listOf("a"))
        assertFalse(book.isNotFor("gaufre", "a"))
        assertTrue(book.isNotFor("gaufre", "b"))
        assertTrue(book.withoutNotFor("gaufre", listOf("b")).isEmpty)
    }

    @Test fun popularWordsComeFirst() {
        val book = PhotoWordBook().withWords(listOf("a", "b"), listOf("amies")).withWords(listOf("a"), listOf("portrait"))
        assertEquals("amies", book.popularWords().first())
        assertEquals(2, book.wordCount)
    }

    @Test fun theSearchLeavesRefusedPhotosOutAndBringsTaggedOnesFirst() {
        val refused = entry("refused", "gaufre")
        val tagged = entry("tagged", "personnes")
        val plain = entry("plain", "gaufre")
        val ranked = listOf(Match(refused, 0.5f), Match(plain, 0.5f))
        val book = PhotoWordBook().withNotFor("gaufre", listOf(refused.source)).withWords(listOf(tagged.source), listOf("gaufre"))
        val outcome = SearchResults.compute(listOf(refused, tagged, plain), "gaufre", ranked, Filters(), 0, TIME, book)
        val keys = outcome.close.map { SearchResults.keyOf(it) }
        assertFalse(refused.source in keys)
        assertEquals(tagged.source, keys.first())
        assertTrue(plain.source in keys)
    }
}
