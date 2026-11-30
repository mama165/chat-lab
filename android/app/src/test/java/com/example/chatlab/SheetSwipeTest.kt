package com.example.chatlab

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SheetSwipeTest {
    private val threshold = 100f

    @Test
    fun theCategoriesFollowTheOrderOfTheTabs() {
        assertEquals(
            listOf(SheetCategory.FOLDER, SheetCategory.DATE, SheetCategory.PLACE, SheetCategory.PEOPLE, SheetCategory.TYPE),
            SheetCategory.entries,
        )
    }

    @Test
    fun aSlideToTheLeftGoesToTheNextCategory() {
        assertEquals(SheetCategory.DATE, SheetSwipe.target(SheetCategory.FOLDER, -150f, threshold))
        assertEquals(SheetCategory.TYPE, SheetSwipe.target(SheetCategory.PEOPLE, -300f, threshold))
    }

    @Test
    fun aSlideToTheRightGoesToThePreviousCategory() {
        assertEquals(SheetCategory.FOLDER, SheetSwipe.target(SheetCategory.DATE, 150f, threshold))
        assertEquals(SheetCategory.PLACE, SheetSwipe.target(SheetCategory.PEOPLE, 120f, threshold))
    }

    @Test
    fun thereIsNothingBeyondTheFirstAndTheLastCategory() {
        assertNull(SheetSwipe.target(SheetCategory.FOLDER, 400f, threshold))
        assertNull(SheetSwipe.target(SheetCategory.TYPE, -400f, threshold))
    }

    @Test
    fun aShortSlideDoesNothing() {
        assertNull(SheetSwipe.target(SheetCategory.DATE, -99f, threshold))
        assertNull(SheetSwipe.target(SheetCategory.DATE, 99f, threshold))
        assertNull(SheetSwipe.target(SheetCategory.DATE, 0f, threshold))
    }

    @Test
    fun theThresholdItselfCounts() {
        assertEquals(SheetCategory.PLACE, SheetSwipe.target(SheetCategory.DATE, -100f, threshold))
        assertEquals(SheetCategory.FOLDER, SheetSwipe.target(SheetCategory.DATE, 100f, threshold))
    }

    @Test
    fun theNeighbourStopsAtTheEnds() {
        assertNull(SheetSwipe.neighbour(SheetCategory.FOLDER, -1))
        assertNull(SheetSwipe.neighbour(SheetCategory.TYPE, 1))
        assertEquals(SheetCategory.DATE, SheetSwipe.neighbour(SheetCategory.FOLDER, 1))
        assertEquals(SheetCategory.PEOPLE, SheetSwipe.neighbour(SheetCategory.TYPE, -1))
    }

    @Test
    fun walkingThroughAllTheCategoriesToTheLeftThenBackToTheRightComesHome() {
        var current: SheetCategory? = SheetCategory.FOLDER
        repeat(SheetCategory.entries.size - 1) { current = SheetSwipe.target(current!!, -200f, threshold) }
        assertEquals(SheetCategory.TYPE, current)
        repeat(SheetCategory.entries.size - 1) { current = SheetSwipe.target(current!!, 200f, threshold) }
        assertEquals(SheetCategory.FOLDER, current)
        assertTrue(SheetSwipe.THRESHOLD_DP > 0f)
        assertFalse(SheetSwipe.THRESHOLD_DP.isNaN())
    }
}
