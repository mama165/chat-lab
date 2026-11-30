package com.example.chatlab

import com.example.chatlab.TestData.entry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class GonePhotosTest {
    @Test
    fun aPhotoIsForgottenOnlyWhenTheSystemSaysNotFound() {
        assertFalse(GonePhotos.shouldForget(notFound = false, siblingsChecked = 3, siblingsReachable = 3))
        assertTrue(GonePhotos.shouldForget(notFound = true, siblingsChecked = 3, siblingsReachable = 2))
    }

    @Test
    fun aFolderThatCannotBeReadIsNotTakenForDeletedPhotos() {
        // Memory card out: no neighbour answers either.
        assertFalse(GonePhotos.shouldForget(notFound = true, siblingsChecked = 3, siblingsReachable = 0))
    }

    @Test
    fun theOnlyPhotoOfAFolderCannotBeCheckedAgainstNeighbours() {
        assertTrue(GonePhotos.shouldForget(notFound = true, siblingsChecked = 0, siblingsReachable = 0))
    }

    @Test
    fun theLiveLibraryLetsAPhotoGo() {
        LiveLibrary.replaceAll(listOf(entry("a"), entry("b")))
        val before = LiveLibrary.changes.value
        LiveLibrary.remove("a")
        assertEquals(listOf("b"), LiveLibrary.snapshot().map { it.id })
        assertTrue(LiveLibrary.changes.value > before)
        // Taking out a photo that is not there changes nothing.
        val after = LiveLibrary.changes.value
        LiveLibrary.remove("zzz")
        assertEquals(after, LiveLibrary.changes.value)
        LiveLibrary.replaceAll(emptyList())
    }
}
