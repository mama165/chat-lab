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

    @Test fun photosLikeTheRefusedOnesComeAfterTheRealOnes() {
        val refused = entry("refused", "gaufre", vector = floatArrayOf(1f, 0f), takenMs = 5)
        // The screenshot-like photo is the most recent: by date it would come first.
        val alike = entry("alike", "gaufre", vector = floatArrayOf(0.95f, 0.31f), takenMs = 4)
        val real = entry("real", "gaufre", vector = floatArrayOf(0.1f, 0.99f), takenMs = 1)
        val ranked = listOf(Match(alike, 0.2f), Match(real, 0.2f))
        val before = SearchResults.compute(listOf(refused, alike, real), "gaufre", ranked, Filters(), 0, TIME)
        assertEquals(listOf(alike.source, real.source), before.close.map { SearchResults.keyOf(it) })
        val book = PhotoWordBook().withNotFor("gaufre", listOf(refused.source))
        val after = SearchResults.compute(listOf(refused, alike, real), "gaufre", ranked, Filters(), 0, TIME, book)
        assertEquals(listOf(real.source, alike.source), after.close.map { SearchResults.keyOf(it) })
    }

    @Test fun aLoweredPhotoComesAfterTheOthersWithoutBeingRemoved() {
        val a = entry("a", "gaufre", takenMs = 3)
        val b = entry("b", "gaufre", takenMs = 2)
        val c = entry("c", "gaufre", takenMs = 1)
        val ranked = listOf(Match(a, 0.5f), Match(b, 0.5f), Match(c, 0.5f))
        val book = PhotoWordBook().withLowered("gaufre", listOf(a.source))
        val outcome = SearchResults.compute(listOf(a, b, c), "gaufre", ranked, Filters(), 0, TIME, book)
        assertEquals(listOf(b.source, c.source, a.source), outcome.close.map { SearchResults.keyOf(it) })
        assertTrue(book.loweredKeys("gaufre").contains(a.source))
        assertFalse(book.isNotFor("gaufre", a.source))
    }

    @Test fun aKeptPhotoComesFirstForItsWords() {
        val a = entry("a", "gaufre", takenMs = 3)
        val b = entry("b", "gaufre", takenMs = 2)
        val c = entry("c", "gaufre", takenMs = 1)
        val ranked = listOf(Match(a, 0.5f), Match(b, 0.5f), Match(c, 0.5f))
        val book = PhotoWordBook().withKept("gaufre", listOf(c.source))
        val outcome = SearchResults.compute(listOf(a, b, c), "gaufre", ranked, Filters(), 0, TIME, book)
        assertEquals(listOf(c.source, a.source, b.source), outcome.close.map { SearchResults.keyOf(it) })
        assertEquals(setOf(c.source), book.keptKeys("gaufre"))
    }

    @Test fun aPhotoPutFirstByHandComesFirstAndTheLastOneBeforeIt() {
        val a = entry("a", "gaufre", takenMs = 3)
        val b = entry("b", "gaufre", takenMs = 2)
        val c = entry("c", "gaufre", takenMs = 1)
        val ranked = listOf(Match(a, 0.5f), Match(b, 0.5f), Match(c, 0.5f))
        val book = PhotoWordBook().withTop("gaufre", c.source).withTop("gaufre", b.source)
        val outcome = SearchResults.compute(listOf(a, b, c), "gaufre", ranked, Filters(), 0, TIME, book)
        assertEquals(listOf(b.source, c.source, a.source), outcome.close.map { SearchResults.keyOf(it) })
        assertEquals(listOf(b.source, c.source), book.topKeys("gaufre"))
    }

    @Test fun aLessClosePhotoPutFirstJoinsTheTopOfTheResults() {
        val a = entry("a", "gaufre", takenMs = 3)
        val far = entry("far", "", takenMs = 1)
        val ranked = listOf(Match(a, 0.9f), Match(far, 0.04f))
        val plain = SearchResults.compute(listOf(a, far), "gaufre", ranked, Filters(), 30, TIME)
        assertFalse(plain.close.any { SearchResults.keyOf(it) == far.source })
        val book = PhotoWordBook().withTop("gaufre", far.source)
        val moved = SearchResults.compute(listOf(a, far), "gaufre", ranked, Filters(), 30, TIME, book)
        assertEquals(listOf(far.source, a.source), moved.close.map { SearchResults.keyOf(it) })
        assertTrue(moved.extra.none { SearchResults.keyOf(it) == far.source })
    }

    @Test fun aLoweredPhotoGivenTheWordsStillGoesLast() {
        val a = entry("a", "gaufre", takenMs = 3)
        val b = entry("b", "gaufre", takenMs = 2)
        val c = entry("c", "gaufre", takenMs = 1)
        val ranked = listOf(Match(a, 0.5f), Match(b, 0.5f), Match(c, 0.5f))
        val book = PhotoWordBook().withKept("gaufre", listOf(a.source)).withLowered("gaufre", listOf(a.source))
        val outcome = SearchResults.compute(listOf(a, b, c), "gaufre", ranked, Filters(), 0, TIME, book)
        assertEquals(a.source, SearchResults.keyOf(outcome.close.last()))
    }

    @Test fun aPhotoMovedDownGoesOneNotchPerPressThenIntoTheLessClose() {
        val a = entry("a", "gaufre", takenMs = 4)
        val b = entry("b", "gaufre", takenMs = 3)
        val c = entry("c", "gaufre", takenMs = 2)
        val far = entry("far", "", takenMs = 1)
        val all = listOf(a, b, c, far)
        val ranked = listOf(Match(a, 0.5f), Match(b, 0.5f), Match(c, 0.5f), Match(far, 0.04f))
        fun run(book: PhotoWordBook) = SearchResults.compute(all, "gaufre", ranked, Filters(), 5, TIME, book)
        fun ids(l: List<Match>) = l.map { SearchResults.keyOf(it) }
        val one = run(PhotoWordBook().withDown("gaufre", a.source))
        assertEquals(listOf(b.source, a.source, c.source), ids(one.close))
        val two = run(PhotoWordBook().withDown("gaufre", a.source).withDown("gaufre", a.source))
        assertEquals(listOf(b.source, c.source, a.source), ids(two.close))
        val three = run(PhotoWordBook().withDown("gaufre", a.source).withDown("gaufre", a.source).withDown("gaufre", a.source))
        assertEquals(listOf(b.source, c.source), ids(three.close))
        assertEquals(listOf(a.source, far.source), ids(three.extra))
        val undone = run(PhotoWordBook().withDown("gaufre", a.source).withoutDown("gaufre", a.source))
        assertEquals(listOf(a.source, b.source, c.source), ids(undone.close))
    }

    @Test fun theDownNotchesSurviveTheRoundTrip() {
        val book = PhotoWordBook().withDown("gaufre", "a").withDown("gaufre", "a")
        assertEquals(mapOf("a" to 2), PhotoWordBook.decode(book.encode()).downSteps("gaufre"))
    }

    @Test fun undoingAnAnswerTakesItBack() {
        val book = PhotoWordBook().withLowered("gaufre", listOf("a")).withTop("gaufre", "b")
        val undone = book.withoutLowered("gaufre", "a").withoutTop("gaufre", "b")
        assertTrue(undone.loweredKeys("gaufre").isEmpty())
        assertTrue(undone.topKeys("gaufre").isEmpty())
        assertTrue(undone.isEmpty)
    }
}
