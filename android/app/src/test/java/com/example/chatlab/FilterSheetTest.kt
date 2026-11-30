package com.example.chatlab

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FilterSheetTest {
    private val utc = java.util.TimeZone.getTimeZone("UTC")
    private val time = When(0L, utc)

    @Test
    fun sheetValueIsEmptyUntilTheCategoryIsSet() {
        assertEquals("", sheetValue(SheetCategory.DATE, Filters()))
        assertEquals("", sheetValue(SheetCategory.TYPE, Filters()))
    }

    @Test
    fun sheetValueShowsTheChosenValuePerCategory() {
        val filters = Filters(
            date = DateFilter(DatePreset.LAST_7D),
            place = Place.INDOOR,
            people = People.MANY,
            kind = FileKind.PDF,
        )
        assertEquals("7 derniers jours", sheetValue(SheetCategory.DATE, filters))
        assertEquals("Intérieur", sheetValue(SheetCategory.PLACE, filters))
        assertEquals("2 et plus", sheetValue(SheetCategory.PEOPLE, filters))
        assertEquals("PDF", sheetValue(SheetCategory.TYPE, filters))
    }

    @Test
    fun sheetValueOfACustomRangeIsItsLabel() {
        val range = DateRange(SimpleDate(2026, 11, 9), SimpleDate(2026, 11, 17))
        val label = sheetValue(SheetCategory.DATE, Filters(date = DateFilter(range = range)))
        assertTrue(label.isNotEmpty())
        assertFalse(label.startsWith("Date"))
    }

    @Test
    fun datePresetsAreInTheSheetOrder() {
        assertEquals(
            listOf(
                DatePreset.ALL, DatePreset.TODAY, DatePreset.LAST_7D, DatePreset.LAST_30D, DatePreset.LAST_12M,
            ),
            SheetDatePresets,
        )
    }

    @Test
    fun choosingTheSamePlaceAgainRemovesIt() {
        assertEquals(Place.INDOOR, toggledPlace(Place.ALL, Place.INDOOR))
        assertEquals(Place.ALL, toggledPlace(Place.INDOOR, Place.INDOOR))
        assertEquals(Place.OUTDOOR, toggledPlace(Place.INDOOR, Place.OUTDOOR))
    }

    @Test
    fun peopleSheetOffersTheFourChoices() {
        assertEquals(listOf("Peu importe", "Aucune", "1", "2 et plus"), People.entries.map { it.label })
    }

    @Test
    fun fileKindSheetOffersAllImagePdf() {
        assertEquals(listOf("Tous les types", "Image", "PDF"), FileKind.entries.map { it.label })
    }

    @Test
    fun noTabHasADotWhenNoFilterIsSet() {
        SheetCategory.entries.forEach { assertEquals(it.name, "", sheetValue(it, Filters())) }
    }

    @Test
    fun eachFilterLightsItsOwnTabOnly() {
        val cases = listOf(
            SheetCategory.FOLDER to Filters(origin = Origin.CAMERA),
            SheetCategory.FOLDER to Filters(folders = setOf("DCIM")),
            SheetCategory.PLACE to Filters(place = Place.OUTDOOR),
            SheetCategory.PEOPLE to Filters(people = People.MANY),
            SheetCategory.TYPE to Filters(kind = FileKind.PDF),
        )
        for ((lit, filters) in cases) {
            SheetCategory.entries.forEach { category ->
                val has = sheetValue(category, filters).isNotEmpty()
                assertEquals("${category.name} with the filter of ${lit.name}", category == lit, has)
            }
        }
    }

    @Test
    fun theFolderTabShowsTheIconOfTheOriginChosen() {
        assertEquals(FolderNames.CAMERA_ICON, categoryIcon(SheetCategory.FOLDER, Filters(origin = Origin.CAMERA)))
        assertEquals(FolderNames.SCREENSHOT_ICON, categoryIcon(SheetCategory.FOLDER, Filters(origin = Origin.SCREENSHOTS)))
        assertEquals(FOLDER_ICON, categoryIcon(SheetCategory.FOLDER, Filters(folders = setOf("DCIM"))))
    }

    @Test
    fun resettingTheFiltersLightsNoTabAndMakesThemDefault() {
        val set = Filters(origin = Origin.CAMERA, place = Place.INDOOR, people = People.ONE, kind = FileKind.PDF)
        assertEquals(false, set.isDefault)
        val reset = Filters()
        assertEquals(true, reset.isDefault)
        SheetCategory.entries.forEach { assertEquals("", sheetValue(it, reset)) }
    }
}

class SegmentLabelsTest {
    @Test
    fun everyLabelOfASegmentIsShort() {
        People.entries.forEach { assertTrue(it.name, SegmentLabels.people(it).length <= SegmentLabels.MAX_CHARS) }
        FileKind.entries.forEach { assertTrue(it.name, SegmentLabels.kind(it).length <= SegmentLabels.MAX_CHARS) }
    }

    @Test
    fun theFirstChoiceHasAShortNameInTheSegments() {
        assertEquals("Toutes", SegmentLabels.people(People.ANY))
        assertEquals("Tous", SegmentLabels.kind(FileKind.ANY))
    }

    @Test
    fun theOtherChoicesKeepTheirNames() {
        assertEquals("Aucune", SegmentLabels.people(People.NONE))
        assertEquals("2 et plus", SegmentLabels.people(People.MANY))
        assertEquals("PDF", SegmentLabels.kind(FileKind.PDF))
    }

    @Test
    fun theLongNamesStayForThePillsOfTheFilters() {
        assertEquals("Peu importe", People.ANY.label)
        assertEquals("Tous les types", FileKind.ANY.label)
    }
}
