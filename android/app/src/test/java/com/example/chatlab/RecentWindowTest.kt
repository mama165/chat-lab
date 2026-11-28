package com.example.chatlab

import org.junit.Assert.assertEquals
import org.junit.Test

class RecentWindowTest {
    @Test
    fun nothingIsShownWithoutAnyRecentPhoto() {
        assertEquals(emptyList<String>(), recentWindow(emptyList<String>(), turn = 3))
    }

    @Test
    fun twoPhotosAreShownAsTheyAre() {
        assertEquals(listOf("a", "b"), recentWindow(listOf("a", "b"), turn = 0))
    }

    @Test
    fun theWindowRotatesByOnePhotoEachTurn() {
        assertEquals(listOf("b", "a"), recentWindow(listOf("a", "b"), turn = 1))
        assertEquals(listOf("a", "b"), recentWindow(listOf("a", "b"), turn = 2))
    }

    @Test
    fun atMostFourPhotosAreShownAndTheRotationWrapsAround() {
        val recent = listOf("a", "b", "c", "d", "e", "f")
        assertEquals(listOf("a", "b", "c", "d"), recentWindow(recent, turn = 0))
        assertEquals(listOf("b", "c", "d", "a"), recentWindow(recent, turn = 1))
    }
}
