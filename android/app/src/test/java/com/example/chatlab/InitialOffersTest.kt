package com.example.chatlab

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class InitialOffersTest {
    @Test
    fun aLastSearchWithNothingToAnalyseGivesTheEndScreenAtOnce() {
        assertEquals(emptyList<ChoiceOrder.Offer>(), initialOffers(0))
    }

    @Test
    fun aLastSearchWithFoldersLeftOrNoSearchYetKeepsTheLoadingGauge() {
        assertNull(initialOffers(2))
        assertNull(initialOffers(null))
    }
}
