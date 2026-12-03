package com.example.fetchy.prototype

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

class PrototypeMathTest {
    @Test
    fun dayOfYearAndBack() {
        assertEquals(1, Day(2026, 1, 1).dayOfYear)
        assertEquals(337, Day(2026, 12, 3).dayOfYear)
        assertEquals(Day(2026, 7, 15), Day.ofYearDay(2026, Day(2026, 7, 15).dayOfYear))
        assertEquals(Day(2024, 2, 29), Day.ofYearDay(2024, 60))
        assertEquals(366, Day.daysIn(2024))
    }

    @Test
    fun weekdaysAndFrenchDates() {
        // 1 January 2026 is a Thursday; 15 July 2026 a Wednesday.
        assertEquals("Jeudi 1 janvier 2026", Day(2026, 1, 1).long())
        assertEquals("Mercredi 15 juillet 2026", Day(2026, 7, 15).long())
        assertEquals("Août 2026", Day(2026, 8, 9).monthYear())
    }

    @Test
    fun dayCountsPeakOnTheMoments() {
        val counts = DayCounts.build(2026, listOf(196 to 400), lastDay = 337)
        assertTrue(counts[195] >= 400)
        assertTrue(counts[195] > counts[190])
        // Nothing after the last day.
        assertEquals(0, counts.drop(337).sum())
    }

    @Test
    fun tiltIsZeroInTheDeadZoneAndFullAtThirtyFiveDegrees() {
        assertEquals(0f, TiltMath.normalise(2f, 0f), 0f)
        assertEquals(1f, TiltMath.normalise(40f, 0f), 0f)
        assertEquals(-1f, TiltMath.normalise(-50f, 0f), 0f)
        assertTrue(TiltMath.normalise(15f, 0f) in 0.3f..0.5f)
        // Around the way the phone is held, not around flat.
        assertEquals(0f, TiltMath.normalise(31f, 30f), 0f)
    }

    @Test
    fun rollFromGravity() {
        // Lying flat: gravity on z only.
        assertEquals(0f, TiltMath.rollDegrees(0f, 0f, 9.81f), 0.01f)
        // Right side down: gravity pulls towards -x in the sensor frame.
        assertTrue(TiltMath.rollDegrees(-4.9f, 0f, 8.5f) > 25f)
    }

    @Test
    fun latchFiresOnceUntilBackToFlat() {
        val latch = TiltLatch(fire = 0.5f, rearm = 0.2f)
        assertEquals(0, latch.update(0.3f))
        assertEquals(-1, latch.update(-0.6f))
        assertEquals(0, latch.update(-0.9f))
        assertEquals(0, latch.update(-0.4f))
        assertEquals(0, latch.update(0.1f))
        assertEquals(1, latch.update(0.7f))
    }

    @Test
    fun dialMovesFasterWithMoreTilt() {
        val slow = DialMath.step(100f, 0.3f, 1f, emptyList(), 337) - 100f
        val fast = DialMath.step(100f, 0.9f, 1f, emptyList(), 337) - 100f
        assertTrue(fast > slow * 5)
        // Left goes back in time, and never before the first day.
        assertEquals(0f, DialMath.step(5f, -1f, 1f, emptyList(), 337), 0f)
    }

    @Test
    fun dialSettlesOnANearbyMomentWhenStill() {
        var cursor = 193f
        repeat(60) { cursor = DialMath.step(cursor, 0f, 1f / 60, listOf(195), 337) }
        assertTrue(abs(cursor - 195f) < 0.1f)
        assertEquals(1, DialMath.nearest(180f, listOf(10, 190, 300)))
    }

    @Test
    fun trayRollsToTheSideOfTheTilt() {
        var ball = TrayMath.Ball(0f, 0f)
        var steps = 0
        while (TrayMath.landed(ball) == 0 && steps < 600) {
            ball = TrayMath.step(ball, -0.6f, 1f / 60)
            steps++
        }
        assertEquals(-1, TrayMath.landed(ball))
        // Flat, a still photo stays where it is.
        assertEquals(0f, TrayMath.step(TrayMath.Ball(0.3f, 0f), 0f, 0.5f).v, 0f)
    }

    @Test
    fun videoPlanCoversEveryPhotoInOrder() {
        val plan = VideoPlan(photos = 3, fps = 10, titleSeconds = 1f, photoSeconds = 2f, fadeSeconds = 0.5f, endSeconds = 1f)
        assertEquals(80, plan.frames)
        assertTrue(plan.shot(0) is VideoPlan.Shot.Title)
        val first = plan.shot(10) as VideoPlan.Shot.Photo
        assertEquals(0, first.index)
        assertEquals(0f, first.fadeIn, 0f)
        assertEquals(1f, (plan.shot(20) as VideoPlan.Shot.Photo).fadeIn, 0f)
        assertEquals(2, (plan.shot(69) as VideoPlan.Shot.Photo).index)
        assertTrue(plan.shot(75) is VideoPlan.Shot.End)
    }

    @Test
    fun yuvOfBlackWhiteAndRed() {
        assertEquals(16, Yuv.luma(0xFF000000.toInt()))
        assertEquals(235, Yuv.luma(0xFFFFFFFF.toInt()))
        assertEquals(128, Yuv.chromaU(128, 128, 128))
        assertTrue(Yuv.chromaV(255, 0, 0) > 230)
    }

    @Test
    fun sampleYearIsInOrderAndItsBusiestDayIsTheSurf() {
        val dates = SampleYear.memories.map { it.date }
        assertEquals(dates.sorted(), dates)
        assertEquals("surfer.jpg", SampleYear.busiest.asset)
        assertTrue(SampleYear.memories.all { SampleYear.camera(it).isNotEmpty() && SampleYear.distance(it).isNotEmpty() })
    }
}
