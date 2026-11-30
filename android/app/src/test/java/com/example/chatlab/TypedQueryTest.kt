package com.example.chatlab

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.util.Calendar
import java.util.TimeZone

class TypedQueryTest {
    private val paris: TimeZone = TimeZone.getTimeZone("Europe/Paris")
    private val time = When(
        Calendar.getInstance(paris).apply { clear(); set(2026, Calendar.NOVEMBER, 30, 10, 0) }.timeInMillis,
        paris,
    )

    @Test
    fun twoPeopleIsTwoAndMore() {
        val result = TypedPeoples.parse("gaufre 2 personnes")
        assertEquals(People.MANY, result.people)
        assertEquals("gaufre", result.rest)
        assertEquals("2 personnes", result.word)
    }

    @Test
    fun numbersWrittenInLettersAreRead() {
        assertEquals(People.MANY, TypedPeoples.parse("deux personnes").people)
        assertEquals(People.MANY, TypedPeoples.parse("plusieurs personnes").people)
        assertEquals(People.MANY, TypedPeoples.parse("10 personnes").people)
        assertEquals(People.ONE, TypedPeoples.parse("une personne").people)
        assertEquals(People.ONE, TypedPeoples.parse("1 visage").people)
    }

    @Test
    fun withoutAPersonIsNone() {
        assertEquals(People.NONE, TypedPeoples.parse("plage sans personne").people)
        assertEquals("plage", TypedPeoples.parse("plage sans personne").rest)
    }

    @Test
    fun aSentenceWithoutPeopleIsKept() {
        val result = TypedPeoples.parse("une photo de plage")
        assertNull(result.people)
        assertEquals("une photo de plage", result.rest)
    }

    @Test
    fun theQueryHoldsADateAndPeopleAndTheRest() {
        val query = TypedQuery.parse("gaufre novembre 2 personnes", time)
        assertEquals(DateRange(SimpleDate(2026, 11, 1), SimpleDate(2026, 11, 30)), query.range)
        assertEquals("novembre", query.dateWord)
        assertEquals(People.MANY, query.people)
        assertEquals("gaufre", query.rest)
    }

    @Test
    fun peopleTypedReplaceThePeopleChosenBefore() {
        val before = Filters(people = People.ONE, place = Place.INDOOR)
        val after = before.replacedByTypedPeople(People.MANY)
        assertEquals(People.ANY, after.people)
        assertEquals(Place.INDOOR, after.place)
        assertEquals(before, before.replacedByTypedPeople(null))
        assertEquals(People.MANY, before.withTypedPeople(People.MANY).people)
    }

    @Test
    fun peopleChosenInTheSheetTakeTheTypedWordsOutOfTheBox() {
        assertEquals("gaufre", queryAfterSheetPeople("gaufre 2 personnes", peopleChosen = true))
        assertEquals("gaufre 2 personnes", queryAfterSheetPeople("gaufre 2 personnes", peopleChosen = false))
        assertEquals("gaufre", queryAfterSheetPeople("gaufre", peopleChosen = true))
    }
}
