package com.example.chatlab

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class AutocompleteTest {
    private val recents = listOf("gaufre hier", "gaufre 2 personnes novembre", "plage")

    @Test
    fun theEndOfTheMostRecentMatchingSearchIsOffered() {
        assertEquals("fre hier", Autocomplete.suggest("gau", recents))
        assertEquals(" hier", Autocomplete.suggest("gaufre", recents))
        assertEquals("hier", Autocomplete.suggest("gaufre ", recents))
    }

    @Test
    fun caseIsIgnoredAndTheTypedTextIsKept() {
        assertEquals("fre hier", Autocomplete.suggest("GAU", recents))
        assertEquals("ge", Autocomplete.suggest("pla", recents))
    }

    @Test
    fun theNextRecentSearchIsUsedWhenTheFirstDoesNotMatchAnyMore() {
        assertEquals(" personnes novembre", Autocomplete.suggest("gaufre 2", recents))
    }

    @Test
    fun nothingIsOfferedWhenThereIsNothingToComplete() {
        assertNull(Autocomplete.suggest("", recents))
        assertNull(Autocomplete.suggest("g", recents))
        assertNull(Autocomplete.suggest("   ", recents))
        assertNull(Autocomplete.suggest("plage", recents))
        assertNull(Autocomplete.suggest("chaussures", recents))
        assertNull(Autocomplete.suggest("gau", emptyList()))
    }
}
