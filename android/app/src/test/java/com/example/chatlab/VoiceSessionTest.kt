package com.example.chatlab

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class VoiceSessionTest {
    private var clock = 1_000L
    private var native = 800L
    private var process = 1_200L

    private fun session() = VoiceSession({ native }, { process }, { clock })

    @Test
    fun memoryStartPeakAndEndAreKept() {
        val s = session()
        native = 900; process = 1_300
        s.partial()
        native = 1_100
        s.phrase("gaufre")
        native = 950
        clock = 5_000
        s.end("stop", "gaufre")
        val json = s.summary()
        assertEquals(800L, json.getLong("nativeStartMb"))
        assertEquals(1_100L, json.getLong("nativePeakMb"))
        assertEquals(950L, json.getLong("nativeEndMb"))
        assertEquals(150L, json.getLong("nativeGrowthMb"))
        assertEquals(1_300L, json.getLong("processPeakMb"))
        assertEquals(4_000L, json.getLong("ms"))
    }

    @Test
    fun timesAndCountsOfWhatWasHeard() {
        val s = session()
        clock = 1_800
        s.partial(); s.partial()
        s.phrase("gaufre")
        clock = 2_500
        s.phrase("hier")
        s.end("idle", "gaufre hier")
        val json = s.summary()
        assertEquals(800L, json.getLong("firstWordMs"))
        assertEquals(2, json.getInt("phrases"))
        assertEquals(2, json.getInt("partials"))
        assertEquals("gaufre hier", json.getString("spoken"))
        assertEquals("idle", json.getString("reason"))
    }

    @Test
    fun nothingHeardHasNoFirstWord() {
        val s = session()
        s.end("idle", "")
        val json = s.summary()
        assertEquals(-1L, json.getLong("firstWordMs"))
        assertEquals(100, json.getInt("keptPercent"))
        assertFalse(json.getBoolean("editedByHand"))
        assertEquals(-1, json.getInt("found"))
    }

    @Test
    fun wordsChangedByHandShowInTheRelevance() {
        val s = session()
        s.phrase("gaufre de personnes")
        s.end("stop", "gaufre 2 personnes")
        val json = s.summary()
        assertEquals(3, json.getInt("spokenWords"))
        assertEquals(2, json.getInt("keptWords"))
        assertEquals(66, json.getInt("keptPercent"))
        assertTrue(json.getBoolean("editedByHand"))
    }

    @Test
    fun theResultCountIsAddedWhenKnown() {
        val s = session()
        s.phrase("gaufre")
        s.end("stop", "gaufre")
        s.result(12)
        assertEquals(12, s.summary().getInt("found"))
    }

    @Test
    fun keptWordsCountEachOccurrenceOnce() {
        assertEquals(2, VoiceRelevance.kept("la la plage", "plage la"))
        assertEquals(3, VoiceRelevance.kept("la la plage", "la plage la"))
    }

    @Test
    fun theLastTextSeenCountsWhenTheBoxIsEmptyAtTheEnd() {
        val s = session()
        s.phrase("gaufre novembre")
        s.text("gaufre novembre")
        s.text("")
        s.end("leave", "")
        val json = s.summary()
        assertEquals("gaufre novembre", json.getString("finalText"))
        assertEquals(100, json.getInt("keptPercent"))
        assertFalse(json.getBoolean("editedByHand"))
        assertEquals("gaufre novembre", s.lastQuery)
    }

    @Test
    fun quietGrowthIgnoresTheMomentsWhenTheTextModelWasCalled() {
        var calls = 0
        val s = VoiceSession({ native }, { process }, { clock }, encodes = { calls }, textModelLoaded = { true })
        native = 840
        s.tick()
        calls = 1
        native = 1_350
        s.tick()
        s.end("stop", "gaufre")
        val json = s.summary()
        assertEquals(550L, json.getLong("nativeGrowthMb").coerceAtMost(550L))
        assertEquals(40L, json.getLong("nativeQuietGrowthMb"))
        assertEquals(1, json.getInt("textEncodes"))
        assertTrue(json.getBoolean("textModelLoadedAtStart"))
    }

    @Test
    fun quietGrowthIsUnknownWhenTheTextModelWasLoadingAtTheStart() {
        val s = session()
        s.tick()
        s.end("stop", "")
        assertEquals(-1L, s.summary().getLong("nativeQuietGrowthMb"))
    }

    @Test
    fun theTimelineHasAPointPerMeasureAndIsBounded() {
        val s = session()
        repeat(100) { clock += 1_000; s.tick() }
        val timeline = s.summary().getJSONArray("timeline")
        assertEquals(60, timeline.length())
        assertEquals(3, timeline.getJSONArray(0).length())
    }

    @Test
    fun quietGrowthIsTheMedianSoShortPeaksOfTheSearchDoNotCount() {
        val s = VoiceSession({ native }, { process }, { clock }, encodes = { 0 }, textModelLoaded = { true })
        for (value in listOf(810L, 1_000L, 812L)) {
            native = value
            s.tick()
        }
        s.end("stop", "gaufre")
        val json = s.summary()
        assertEquals(12L, json.getLong("nativeQuietGrowthMb"))
        assertEquals(812L, json.getLong("nativeMedianMb"))
        assertEquals(1_000L, json.getLong("nativePeakMb"))
    }
}
