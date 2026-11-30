package com.example.chatlab

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DoubtMeasureTest {
    private fun scores(vararg pairs: Pair<Float, Boolean>) = pairs.toList()

    @Test
    fun theHistogramCountsEveryPhotoOnce() {
        val s = (0 until 100).map { (it / 100f) to (it % 2 == 0) }
        val bins = DoubtMeasure.histogram(s, 10)
        assertEquals(10, bins.size)
        assertEquals(100, bins.sumOf { it.total })
        assertEquals(50, bins.sumOf { it.withFace })
    }

    @Test
    fun theLowestAndTheHighestScoresFallInTheEndBins() {
        val bins = DoubtMeasure.histogram(scores(0.0f to false, 1.0f to true), 4)
        assertEquals(1, bins.first().total)
        assertEquals(1, bins.last().total)
        assertEquals(1, bins.last().withFace)
    }

    @Test
    fun aListWithOneValueGoesInTheFirstBin() {
        val bins = DoubtMeasure.histogram(scores(0.2f to true, 0.2f to false, 0.2f to false), 5)
        assertEquals(3, bins.first().total)
        assertEquals(0, bins.drop(1).sumOf { it.total })
    }

    @Test
    fun emptyInputGivesNothing() {
        assertTrue(DoubtMeasure.histogram(emptyList()).isEmpty())
        assertEquals(0, DoubtMeasure.disagreements(emptyList()))
        assertEquals(0f, DoubtMeasure.percentile(emptyList(), 50))
    }

    @Test
    fun thePercentilesFollowTheSortedScores() {
        val sorted = (0..100).map { it / 100f }
        assertEquals(0.1f, DoubtMeasure.percentile(sorted, 10), 0.001f)
        assertEquals(0.5f, DoubtMeasure.percentile(sorted, 50), 0.001f)
        assertEquals(0.9f, DoubtMeasure.percentile(sorted, 90), 0.001f)
    }

    @Test
    fun aDisagreementIsAFaceWithALowScoreOrNoFaceWithAHighScore() {
        // 8 photos: scores 0.1 .. 0.8. Quarter bounds: 0.2 (low) and 0.6 (high).
        val s = listOf(
            0.1f to true,   // face, lowest quarter: disagreement
            0.2f to false,
            0.3f to true,
            0.4f to false,
            0.5f to true,
            0.6f to false,  // no face, score at the high bound: disagreement
            0.7f to false,  // no face, high: disagreement
            0.8f to true,
        )
        assertEquals(3, DoubtMeasure.disagreements(s))
    }

    @Test
    fun theSummaryHasTheNumbersOfTheJournal() {
        val json = DoubtMeasure.summary("une plage", (0 until 40).map { (it / 40f) to (it < 10) })
        assertEquals("une plage", json.getString("concept"))
        assertEquals(40, json.getInt("photos"))
        assertEquals(10, json.getInt("withFace"))
        assertEquals(20, json.getJSONArray("bins").length())
        assertTrue(json.has("disagreements"))
    }
}
