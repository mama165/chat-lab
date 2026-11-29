package com.example.chatlab

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class CurrentFolderTest {
    private fun folder(name: String, done: Int, total: Int) = FolderProgress(name, done, total)

    @Test
    fun theFolderBeingProcessedIsNotTheFirstOneWhenTheFirstWasAnalysedBefore() {
        // Camera was analysed before (nothing to process), Media is the one being read now.
        val folders = listOf(folder("Camera", 0, 0), folder("Media", 12, 1460))
        assertEquals("Media", CurrentFolder.of(folders)?.name)
    }

    @Test
    fun theFirstFolderWithPhotosLeftIsTheCurrentOne() {
        val folders = listOf(folder("A", 10, 10), folder("B", 3, 20), folder("C", 0, 5))
        assertEquals("B", CurrentFolder.of(folders)?.name)
    }

    @Test
    fun whenEverythingIsDoneTheFirstFolderWithPhotosToProcessIsKept() {
        val folders = listOf(folder("Camera", 0, 0), folder("Media", 1460, 1460))
        assertEquals("Media", CurrentFolder.of(folders)?.name)
    }

    @Test
    fun withNothingToProcessTheFirstFolderIsGiven() {
        val folders = listOf(folder("Camera", 0, 0), folder("Media", 0, 0))
        assertEquals("Camera", CurrentFolder.of(folders)?.name)
    }

    @Test
    fun noFolderGivesNothing() {
        assertNull(CurrentFolder.of(emptyList()))
    }
}
