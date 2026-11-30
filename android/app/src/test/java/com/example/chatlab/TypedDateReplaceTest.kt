package com.example.chatlab

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class TypedDateReplaceTest {
    private val day = SimpleDate(2026, 11, 29)

    @Test
    fun aTypedDateRemovesTheDateChosenBefore() {
        val before = Filters(date = DateFilter(range = DateRange(day, day, DayPart.ALL)), place = Place.INDOOR)
        val after = before.replacedByTyped(DateRange(day, day, DayPart.ALL))
        assertFalse(after.date.isActive)
        assertEquals(Place.INDOOR, after.place)
    }

    @Test
    fun withoutATypedDateNothingChanges() {
        val before = Filters(date = DateFilter(DatePreset.LAST_7D))
        assertEquals(before, before.replacedByTyped(null))
    }
}
