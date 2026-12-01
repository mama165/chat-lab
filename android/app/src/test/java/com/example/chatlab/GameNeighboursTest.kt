package com.example.chatlab

import com.example.chatlab.TestData.entry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class GameNeighboursTest {
    private fun v(vararg x: Float) = floatArrayOf(*x)

    @Test fun theClosestPhotosComeFirstAndThePhotoItselfIsLeftOut() {
        val chosen = entry("chosen", vector = v(1f, 0f))
        val near = entry("near", vector = v(0.9f, 0.1f))
        val nearer = entry("nearer", vector = v(0.99f, 0.01f))
        val far = entry("far", vector = v(0f, 1f))
        val result = gameNeighbours(chosen, listOf(chosen, near, far, nearer))
        assertEquals(listOf("nearer", "near"), result.map { it.id })
    }

    @Test fun noVectorGivesNoNeighbours() {
        assertTrue(gameNeighbours(entry("a"), listOf(entry("b", vector = v(1f)))).isEmpty())
    }

    @Test fun atMostThreeAreOffered() {
        val chosen = entry("c", vector = v(1f, 0f))
        val pool = (1..6).map { entry("p$it", vector = v(1f, 0f)) }
        assertEquals(3, gameNeighbours(chosen, pool).size)
    }
}
