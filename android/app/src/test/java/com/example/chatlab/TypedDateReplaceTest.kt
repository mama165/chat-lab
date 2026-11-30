package com.example.chatlab

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class TypedDateReplaceTest {
    private val day = SimpleDate(2026, 11, 29)
    private val time = When(System.currentTimeMillis())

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

    @Test
    fun removingTheTypedWordsRestoresNoDate() {
        // « hier » replaced the range; once the word is removed, the typed date is gone and nothing comes back.
        val replaced = Filters(date = DateFilter(range = DateRange(day, day, DayPart.ALL)))
            .replacedByTyped(DateRange(day, day, DayPart.ALL))
        assertEquals(null, TypedDates.parse("plage", time).range)
        assertFalse(replaced.date.isActive)
    }

    @Test
    fun aDateChosenInTheSheetTakesTheTypedWordsOutOfTheBox() {
        assertEquals("plage", queryAfterSheetDate("plage hier", dateChosen = true, time = time))
    }

    @Test
    fun withoutADateChosenOrTypedTheBoxIsKept() {
        assertEquals("plage hier", queryAfterSheetDate("plage hier", dateChosen = false, time = time))
        assertEquals("plage", queryAfterSheetDate("plage", dateChosen = true, time = time))
    }
}
