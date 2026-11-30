package com.example.chatlab

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class DateSelectionFilterTest {
    private val nov11 = SimpleDate(2026, 11, 11)

    @Test
    fun aSingleTapFiltersTheDay() {
        val filter = DateSelection().tap(nov11).toFilter()
        assertEquals(DateRange(nov11, nov11, DayPart.ALL), filter.range)
        assertEquals(true, filter.isActive)
    }

    @Test
    fun aSecondTapOnTheSameDayRemovesTheDateFilter() {
        val filter = DateSelection().tap(nov11).tap(nov11).toFilter()
        assertEquals(null, filter.range)
        assertFalse(filter.isActive)
    }

    @Test
    fun aRangeKeepsBothDays() {
        val filter = DateSelection().tap(nov11).tap(SimpleDate(2026, 11, 17)).toFilter()
        assertEquals(DateRange(nov11, SimpleDate(2026, 11, 17), DayPart.ALL), filter.range)
    }
}
