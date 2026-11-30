package com.example.chatlab

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WordDiffTest {
    @Test
    fun aWordReplacedByOneThatLooksLikeItIsAReplacement() {
        val r = WordDiff.compare("gaufres gouffre hier", "gaufres gaufre hier")
        assertEquals(listOf("gouffre" to "gaufre"), r.replaced)
        assertEquals(2, r.kept)
        assertTrue(r.removed.isEmpty() && r.typed.isEmpty())
    }

    @Test
    fun removedWordsAreNotReplacements() {
        val r = WordDiff.compare("gaufres hier chaussures 2 personnes", "2 personnes")
        assertEquals(listOf("gaufres", "hier", "chaussures"), r.removed)
        assertTrue(r.replaced.isEmpty())
        assertEquals(2, r.kept)
    }

    @Test
    fun aRewrittenPassageIsNotAReplacement() {
        val r = WordDiff.compare("2 personnes qui sourit bleu", "des chaussures bleu")
        assertTrue(r.replaced.isEmpty())
        assertEquals(1, r.kept)
        assertEquals(listOf("des", "chaussures"), r.typed)
        assertEquals(listOf("2", "personnes", "qui", "sourit"), r.removed)
    }

    @Test
    fun wordsAddedByHandAreTyped() {
        val r = WordDiff.compare("gaufres hier", "gaufres hier chaussures")
        assertEquals(listOf("chaussures"), r.typed)
    }

    @Test
    fun theSameSoundDifferentEndingIsAReplacement() {
        val r = WordDiff.compare("personnes qui sourit", "personnes qui sourient")
        assertEquals(listOf("sourit" to "sourient"), r.replaced)
    }

    @Test
    fun numbersAndShortWordsAreNeverPaired() {
        assertFalse(WordDiff.similar("2", "3"))
        assertFalse(WordDiff.similar("de", "du"))
        assertTrue(WordDiff.similarity("Gaufre", "gaufre") == 1.0)
    }
}
