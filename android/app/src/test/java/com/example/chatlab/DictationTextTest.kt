package com.example.chatlab

import org.junit.Assert.assertEquals
import org.junit.Test

class DictationTextTest {
    @Test
    fun numbersInLettersBeforePeopleBecomeDigits() {
        assertEquals("gaufre 2 personnes", DictationText.normalize("gaufre deux personnes"))
        assertEquals("3 visages", DictationText.normalize("trois visages"))
        assertEquals("plage 10 personnes", DictationText.normalize("plage dix personnes"))
    }

    @Test
    fun deBeforePersonnesIsReadAsTwo() {
        assertEquals("gaufre 2 personnes", DictationText.normalize("gaufre de personnes"))
    }

    @Test
    fun otherWordsAreLeftAlone() {
        assertEquals("une photo de plage", DictationText.normalize("une photo de plage"))
        assertEquals("deux gaufres", DictationText.normalize("deux gaufres"))
        assertEquals("une personne", DictationText.normalize("une personne"))
    }

    @Test
    fun aPhraseIsAddedAtTheEndOfTheBox() {
        assertEquals("gaufre hier", DictationText.append("gaufre", "hier"))
        assertEquals("gaufre novembre", DictationText.append("gaufre ", " novembre "))
        assertEquals("novembre", DictationText.append("", "novembre"))
        assertEquals("gaufre", DictationText.append("gaufre", "  "))
    }

    @Test
    fun whatIsTypedMeanwhileIsKept() {
        // « gaufre hier » was dictated, « hier » was erased with the keyboard, then « novembre » is heard.
        val box = "gaufre"
        assertEquals("gaufre novembre", DictationText.append(box, "novembre"))
    }
}
