package com.example.chatlab

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ResultItemsTest {
    private fun matches(prefix: String, count: Int) = (1..count).map { TestData.match("$prefix$it", 0.1f) }

    private fun outcome(close: Int = 0, extra: Int = 0, remaining: Int = 0, limit: Boolean = false) =
        SearchOutcome(matches("c", close), matches("e", extra), remaining, limit)

    @Test
    fun resemblingPhotosUnderOneLabel() {
        val items = resultItems(outcome(close = 2), "gaufre", -1)
        assertEquals(ResultItem.Label("Ressemblantes"), items[0])
        assertEquals(2, items.count { it is ResultItem.Tile })
        assertEquals(3, items.size)
    }

    @Test
    fun firstLinkAnnouncesTheFirstBatch() {
        val more = resultItems(outcome(close = 2, remaining = 20), "gaufre", -1).last()
        assertEquals(ResultItem.Controls("＋  6 photos moins proches", fold = false), more)
    }

    @Test
    fun laterLinksGiveTheCumulativeCount() {
        val items = resultItems(outcome(close = 2, extra = 6, remaining = 20), "gaufre", 0)
        assertEquals(ResultItem.Separator("Moins proches · 6 sur 30 au plus"), items.first { it is ResultItem.Separator })
        // Once some are shown: one more batch, or fold them all.
        assertEquals(ResultItem.Controls("＋  6 de plus", fold = true), items.last())
    }

    @Test
    fun onlyTheLastBatchIsMarkedNew() {
        val items = resultItems(outcome(close = 1, extra = 12, remaining = 3), "gaufre", 6)
        val extraTiles = items.filterIsInstance<ResultItem.Tile>().drop(1)
        assertEquals(12, extraTiles.size)
        assertTrue(extraTiles.take(6).none { it.isNew })
        assertTrue(extraTiles.drop(6).all { it.isNew })
    }

    @Test
    fun nothingIsNewBeforeTheFirstTap() {
        val items = resultItems(outcome(close = 3, extra = 0, remaining = 9), "gaufre", -1)
        assertTrue(items.filterIsInstance<ResultItem.Tile>().none { it.isNew })
    }

    @Test
    fun endMessageAtTheFloor() {
        val items = resultItems(outcome(close = 1, extra = 9, remaining = 0), "gaufre", 6)
        val end = items.first { it is ResultItem.End }
        // At the end, only « Voir moins » is left.
        assertEquals(ResultItem.Controls(null, fold = true), items.last())
        assertEquals(
            ResultItem.End(
                "Plus de photos proches de « gaufre »",
                "Les suivantes ne ressemblent plus assez. Essaie d'autres mots, ou retire un filtre.",
            ),
            end,
        )
    }

    @Test
    fun endMessageAtTheLimitPointsToTheFilters() {
        val end = resultItems(outcome(close = 1, extra = 30, remaining = 0, limit = true), "gaufre", 24).first { it is ResultItem.End } as ResultItem.End
        assertEquals("Pour aller plus loin, choisis Large dans les filtres.", end.detail)
    }

    @Test
    fun noEndMessageWhenNoLessClosePhotoWasAsked() {
        val items = resultItems(outcome(close = 1), "gaufre", -1)
        assertTrue(items.none { it is ResultItem.End || it is ResultItem.Controls })
    }

    @Test
    fun keysAreUnique() {
        val items = resultItems(outcome(close = 4, extra = 6, remaining = 2), "gaufre", 0)
        assertEquals(items.size, items.map { it.key }.toSet().size)
    }

    @Test
    fun emptyOutcomeHasNoItems() {
        assertTrue(resultItems(SearchOutcome.EMPTY, "x", -1).isEmpty())
    }

    @Test
    fun foldIsOfferedOnlyOnceSomeLessClosePhotosAreShown() {
        val first = resultItems(outcome(close = 2, remaining = 20), "gaufre", -1).filterIsInstance<ResultItem.Controls>().single()
        assertFalse(first.fold)
        val later = resultItems(outcome(close = 2, extra = 6, remaining = 14), "gaufre", 0).filterIsInstance<ResultItem.Controls>().single()
        assertTrue(later.fold)
        assertEquals("＋  6 de plus", later.more)
    }

    @Test
    fun theLastBatchMayBeSmallerThanSix() {
        val controls = resultItems(outcome(close = 1, extra = 6, remaining = 4), "gaufre", 0).filterIsInstance<ResultItem.Controls>().single()
        assertEquals("＋  4 de plus", controls.more)
    }

    @Test
    fun atTheEndThereIsNoMoreButFoldRemains() {
        val controls = resultItems(outcome(close = 1, extra = 12, remaining = 0), "gaufre", 6).filterIsInstance<ResultItem.Controls>().single()
        assertEquals(null, controls.more)
        assertTrue(controls.fold)
    }

    @Test
    fun noControlsWithoutLessClosePhotos() {
        assertTrue(resultItems(outcome(close = 3), "gaufre", -1).none { it is ResultItem.Controls })
        assertTrue(resultItems(SearchOutcome.EMPTY, "gaufre", -1).isEmpty())
    }
}
