package com.example.chatlab

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class FilterChipCategoryTest {
    @Test
    fun eachFilterPillOpensItsOwnCategory() {
        assertEquals(SheetCategory.PLACE, Filters(place = Place.INDOOR).chips().single().category)
        assertEquals(SheetCategory.PEOPLE, Filters(people = People.ONE).chips().single().category)
        assertEquals(SheetCategory.TYPE, Filters(kind = FileKind.PDF).chips().single().category)
        val day = SimpleDate(2026, 11, 11)
        val dated = Filters(date = DateFilter(range = DateRange(day, day, DayPart.ALL)))
        assertEquals(SheetCategory.DATE, dated.chips().single().category)
        assertEquals(SheetCategory.FOLDER, Filters(origin = Origin.CAMERA).chips().single().category)
        assertEquals(SheetCategory.FOLDER, Filters(folders = setOf("Download")).chips().single().category)
    }

    @Test
    fun theFolderCategorySaysWhatIsChosen() {
        assertEquals("", folderValue(Filters()))
        assertEquals("Caméra", folderValue(Filters(origin = Origin.CAMERA)))
        assertEquals("Caméra, Download", folderValue(Filters(origin = Origin.CAMERA, folders = setOf("Download"))))
        assertEquals("Captures d'écran", sheetValue(SheetCategory.FOLDER, Filters(origin = Origin.SCREENSHOTS)))
    }

    @Test
    fun aPillWithoutASheetCategoryOpensNothing() {
        assertNull(Filters(closeUp = true).chips().single().category)
    }
}
