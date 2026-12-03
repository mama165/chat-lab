package com.example.fetchy.prototype

import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sign

/** A calendar day, without java.time (the app still runs on Android 7). */
data class Day(val year: Int, val month: Int, val day: Int) : Comparable<Day> {
    val dayOfYear: Int get() = (1 until month).sumOf { monthLength(year, it) } + day

    /** Monday is 0. */
    val weekday: Int get() {
        // Zeller-like count from a known Monday: 1 January 2024.
        var days = 0
        for (y in 2024 until year) days += if (leap(y)) 366 else 365
        return (days + dayOfYear - 1).mod(7)
    }

    override fun compareTo(other: Day): Int = compareValuesBy(this, other, { it.year }, { it.month }, { it.day })

    fun long(): String = "${weekdays[weekday]} $day ${months[month - 1]} $year".replaceFirstChar { it.uppercase() }
    fun short(): String = "$day ${months[month - 1]}"
    fun monthYear(): String = "${months[month - 1]} $year".replaceFirstChar { it.uppercase() }

    companion object {
        val months = listOf(
            "janvier", "février", "mars", "avril", "mai", "juin",
            "juillet", "août", "septembre", "octobre", "novembre", "décembre",
        )
        val shortMonths = listOf("J", "F", "M", "A", "M", "J", "J", "A", "S", "O", "N", "D")
        private val weekdays = listOf("lundi", "mardi", "mercredi", "jeudi", "vendredi", "samedi", "dimanche")

        fun leap(year: Int) = (year % 4 == 0 && year % 100 != 0) || year % 400 == 0
        fun monthLength(year: Int, month: Int) = when (month) {
            2 -> if (leap(year)) 29 else 28
            4, 6, 9, 11 -> 30
            else -> 31
        }
        fun daysIn(year: Int) = if (leap(year)) 366 else 365

        /** The day of a given rank in the year, from 1. */
        fun ofYearDay(year: Int, dayOfYear: Int): Day {
            var left = dayOfYear.coerceIn(1, daysIn(year))
            for (m in 1..12) {
                val length = monthLength(year, m)
                if (left <= length) return Day(year, m, left)
                left -= length
            }
            return Day(year, 12, 31)
        }
    }
}

/** The made-up photos per day: a quiet baseline, and a bump that peaks on each moment. */
object DayCounts {
    fun build(year: Int, peaks: List<Pair<Int, Int>>, lastDay: Int): IntArray {
        val days = Day.daysIn(year)
        val counts = IntArray(days)
        var seed = 7L
        for (d in 0 until days) {
            if (d >= lastDay) break
            seed = (seed * 6364136223846793005L + 1442695040888963407L)
            val noise = ((seed ushr 33) % 7).toInt()
            // Weekends get a few more photos.
            val weekend = if (Day.ofYearDay(year, d + 1).weekday >= 5) 3 else 0
            var value = noise + weekend
            for ((peakDay, peak) in peaks) {
                val distance = abs(d + 1 - peakDay).toDouble()
                value += (peak * exp(-distance * distance / 3.0)).toInt()
            }
            counts[d] = value
        }
        return counts
    }
}

/** The tilt of the phone, read from gravity, as two values between -1 and 1. */
object TiltMath {
    /** The angle, in degrees, that gives a full tilt of 1. */
    const val FULL_DEGREES = 35f

    /** Left-right tilt (roll) in degrees, from the gravity vector of the sensor. Right side down is positive. */
    fun rollDegrees(gx: Float, gy: Float, gz: Float): Float =
        Math.toDegrees(kotlin.math.atan2(-gx.toDouble(), kotlin.math.sqrt((gy * gy + gz * gz).toDouble()))).toFloat()

    /** Front-back tilt (pitch) in degrees. Top edge towards the person is positive. */
    fun pitchDegrees(gx: Float, gy: Float, gz: Float): Float =
        Math.toDegrees(kotlin.math.atan2(gy.toDouble(), gz.toDouble())).toFloat()

    /** From degrees to -1..1, around a neutral angle, with a small dead zone so a still hand reads 0. */
    fun normalise(degrees: Float, neutral: Float, deadZone: Float = 2.5f): Float {
        val delta = degrees - neutral
        if (abs(delta) <= deadZone) return 0f
        val past = (abs(delta) - deadZone) * sign(delta)
        return (past / (FULL_DEGREES - deadZone)).coerceIn(-1f, 1f)
    }

    /** A low-pass step: the new value moves a part of the way to the reading. */
    fun smooth(previous: Float, reading: Float, factor: Float = 0.18f): Float = previous + (reading - previous) * factor
}

/** A tilt that must go past a threshold and come back near flat before it counts again (pages, flips). */
class TiltLatch(private val fire: Float = 0.55f, private val rearm: Float = 0.2f) {
    private var armed = true

    /** -1 or 1 when the tilt passes the threshold on that side, 0 otherwise. */
    fun update(tilt: Float): Int {
        if (armed && abs(tilt) >= fire) {
            armed = false
            return if (tilt > 0) 1 else -1
        }
        if (abs(tilt) <= rearm) armed = true
        return 0
    }
}

/** The time dial: the tilt sets a speed in days per second, slow near flat, fast at full tilt. */
object DialMath {
    const val MAX_DAYS_PER_SECOND = 60f

    fun speed(tilt: Float): Float = tilt * abs(tilt) * MAX_DAYS_PER_SECOND

    /**
     * Moves the cursor (a fractional day of the year, from 0) for one frame, and pulls it gently onto a moment
     * when the hand is almost still, so moments are easy to stop on.
     */
    fun step(cursor: Float, tilt: Float, seconds: Float, moments: List<Int>, lastDay: Int): Float {
        var next = cursor + speed(tilt) * seconds
        if (abs(tilt) < 0.15f && moments.isNotEmpty()) {
            val nearest = moments.minBy { abs(it - next) }
            if (abs(nearest - next) < 6f) next += (nearest - next) * min(1f, seconds * 6f)
        }
        return next.coerceIn(0f, max(0, lastDay - 1).toFloat())
    }

    /** The index of the moment whose day is the closest to the cursor. */
    fun nearest(cursor: Float, moments: List<Int>): Int = moments.indices.minBy { abs(moments[it] - cursor) }
}

/** The tray: a photo slides with the tilt, like a ball, and falls into the left or right bin. */
object TrayMath {
    /** Position from -1 (left edge) to 1 (right edge), and speed per second. */
    data class Ball(val x: Float, val v: Float)

    const val GRAVITY = 5.5f
    const val FRICTION = 2.2f

    fun step(ball: Ball, tilt: Float, seconds: Float): Ball {
        val v = (ball.v + tilt * GRAVITY * seconds) * exp(-FRICTION * seconds)
        return Ball((ball.x + v * seconds).coerceIn(-1.2f, 1.2f), v)
    }

    /** -1 when the photo reached the left bin, 1 for the right one, 0 while it is on the tray. */
    fun landed(ball: Ball): Int = when {
        ball.x <= -1f -> -1
        ball.x >= 1f -> 1
        else -> 0
    }
}

/** The plan of the album video: a title card, then each photo, with a cross-fade between them. */
class VideoPlan(val photos: Int, val fps: Int = 30, val titleSeconds: Float = 2.4f, val photoSeconds: Float = 2.6f, val fadeSeconds: Float = 0.6f, val endSeconds: Float = 2.2f) {
    val totalSeconds: Float get() = titleSeconds + photos * photoSeconds + endSeconds
    val frames: Int get() = (totalSeconds * fps).toInt()

    /** What a frame shows: [Shot.Title], a photo with its progress (0..1) and the fade of the next one, or [Shot.End]. */
    sealed interface Shot {
        data class Title(val progress: Float) : Shot
        data class Photo(val index: Int, val progress: Float, val fadeIn: Float) : Shot
        data class End(val progress: Float) : Shot
    }

    fun shot(frame: Int): Shot {
        val t = frame.toFloat() / fps
        if (t < titleSeconds) return Shot.Title(t / titleSeconds)
        val inPhotos = t - titleSeconds
        val index = (inPhotos / photoSeconds).toInt()
        if (index >= photos) return Shot.End(((inPhotos - photos * photoSeconds) / endSeconds).coerceIn(0f, 1f))
        val local = inPhotos - index * photoSeconds
        val fadeIn = (local / fadeSeconds).coerceIn(0f, 1f)
        return Shot.Photo(index, local / photoSeconds, fadeIn)
    }
}
