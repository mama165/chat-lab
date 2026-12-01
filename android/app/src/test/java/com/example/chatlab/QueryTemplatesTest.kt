package com.example.chatlab

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class QueryTemplatesTest {
    @Test fun shortMeansOneToThreeWords() {
        assertTrue(QueryTemplates.isShort("chat"))
        assertTrue(QueryTemplates.isShort(" plage du matin "))
        assertFalse(QueryTemplates.isShort("un chat sur le canapé"))
        assertFalse(QueryTemplates.isShort("  "))
    }

    @Test fun wrapElidesBeforeAVowelOrH() {
        assertEquals("une photo de chat", QueryTemplates.wrap("chat"))
        assertEquals("une photo d'arbre", QueryTemplates.wrap("Arbre"))
        assertEquals("une photo d'hiver", QueryTemplates.wrap("hiver"))
    }

    @Test fun combineIsUnitLength() {
        val v = QueryTemplates.combine(floatArrayOf(1f, 0f), floatArrayOf(0f, 1f))
        assertEquals(1.0, Math.sqrt((v[0] * v[0] + v[1] * v[1]).toDouble()), 1e-6)
    }

    @Test fun parseFallsBackToPlain() {
        assertEquals(ShortQueryMode.BOTH, QueryTemplates.parse("BOTH"))
        assertEquals(ShortQueryMode.PLAIN, QueryTemplates.parse("nope"))
        assertEquals(ShortQueryMode.PLAIN, QueryTemplates.parse(null))
    }

    @Test fun overlapCountsCommonIds() {
        assertEquals(2, QueryTemplates.overlap(listOf("a", "b", "c"), listOf("b", "c", "d")))
    }
}
