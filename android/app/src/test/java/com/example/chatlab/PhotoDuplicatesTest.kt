package com.example.chatlab

import com.example.chatlab.TestData.entry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PhotoDuplicatesTest {
    private fun unit(vararg v: Float): FloatArray {
        val n = kotlin.math.sqrt(v.fold(0f) { a, x -> a + x * x })
        return FloatArray(v.size) { v[it] / n }
    }

    private fun match(id: String, vector: FloatArray?, source: String = "content://x/$id", takenMs: Long = 0L, folder: String = "") =
        Match(entry(id, vector = vector, source = source, takenMs = takenMs, folder = folder), 0.2f)

    private val shoes = unit(1f, 0f, 0f)
    private val blurryShoes = unit(1f, 0.1f, 0f)     // almost the same direction
    private val cat = unit(0f, 1f, 0f)

    @Test
    fun theBlurryCopyOfAPhotoIsHidden() {
        val original = match("o", shoes, "primary:DCIM/Camera/a.jpg", takenMs = 1_000)
        val copy = match("c", blurryShoes, "primary:Pictures/WhatsApp/a.jpg", takenMs = 2_000)
        val result = PhotoDuplicates.collapse(listOf(copy, original))
        assertEquals(listOf("o"), result.kept.map { it.entry.id })
        assertEquals(1, result.hidden)
    }

    @Test
    fun theCameraOriginalStaysEvenWhenItIsTheNewestOne() {
        val camera = match("cam", shoes, "primary:DCIM/Camera/a.jpg", takenMs = 9_000)
        val other = match("oth", blurryShoes, "primary:Pictures/a.jpg", takenMs = 1_000)
        assertEquals(listOf("cam"), PhotoDuplicates.collapse(listOf(camera, other)).kept.map { it.entry.id })
    }

    @Test
    fun withoutTheCameraTheOldestStays() {
        val older = match("old", shoes, "primary:Pictures/a.jpg", takenMs = 1_000)
        val newer = match("new", blurryShoes, "primary:Pictures/b.jpg", takenMs = 2_000)
        assertEquals(listOf("old"), PhotoDuplicates.collapse(listOf(newer, older)).kept.map { it.entry.id })
    }

    @Test
    fun differentPhotosAreAllKept() {
        val result = PhotoDuplicates.collapse(listOf(match("a", shoes), match("b", cat)))
        assertEquals(2, result.kept.size)
        assertEquals(0, result.hidden)
    }

    @Test
    fun photosWithoutAVectorAreNeverHidden() {
        val result = PhotoDuplicates.collapse(listOf(match("a", null), match("b", null), match("c", shoes)))
        assertEquals(3, result.kept.size)
    }

    @Test
    fun theOrderOfTheListIsKept() {
        val a = match("a", shoes, "primary:DCIM/Camera/a.jpg")
        val b = match("b", cat)
        val c = match("c", blurryShoes, "primary:Pictures/c.jpg", takenMs = 5)
        assertEquals(listOf("b", "a"), PhotoDuplicates.collapse(listOf(b, c, a)).kept.map { it.entry.id })
    }

    @Test
    fun aCopyOfAPhotoAlreadyShownAboveIsHiddenToo() {
        val shown = match("shown", shoes, "primary:DCIM/Camera/a.jpg")
        val copy = match("copy", blurryShoes, "primary:Pictures/a.jpg")
        val result = PhotoDuplicates.collapse(listOf(copy, match("other", cat)), alreadyShown = listOf(shown))
        assertEquals(listOf("other"), result.kept.map { it.entry.id })
    }

    @Test
    fun theResemblanceThresholdIsRespected() {
        val a = match("a", unit(1f, 0f, 0f))
        val b = match("b", unit(1f, 1f, 0f)) // 45 degrees apart: not the same photo
        assertEquals(2, PhotoDuplicates.collapse(listOf(a, b)).kept.size)
        assertEquals(1, PhotoDuplicates.collapse(listOf(a, b), similar = 0.5f).kept.size)
    }

    @Test
    fun aLongListIsNotCompared() {
        val many = (1..PhotoDuplicates.MAX_COMPARED + 20).map { match("m$it", shoes, takenMs = it.toLong()) }
        val result = PhotoDuplicates.collapse(many)
        // The first ones are reduced to one; the rest, past the limit, is left as it is.
        assertEquals(1 + 20, result.kept.size)
        assertTrue(result.hidden == PhotoDuplicates.MAX_COMPARED - 1)
    }
}
