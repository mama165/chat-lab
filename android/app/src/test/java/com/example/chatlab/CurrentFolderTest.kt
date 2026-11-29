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

    @Test
    fun theCountersIncludeThePhotosAlreadyAnalysedInTheFolder() {
        // 230 photos in the folder, 171 already analysed: the run reads 59, 6 done -> 177 sur 230.
        val folders = listOf(FolderProgress("Media", 6, 59, before = 171))
        assertEquals(177 to 230, CurrentFolder.shown(folders, 6, 59))
    }

    @Test
    fun aFolderWithNothingToReadAddsNothing() {
        val folders = listOf(FolderProgress("Camera", 0, 0, before = 900), FolderProgress("Media", 0, 59, before = 171))
        assertEquals(171 to 230, CurrentFolder.shown(folders, 0, 59))
    }

    @Test
    fun withoutAnyEarlierAnalysisTheCountersAreThoseOfTheRun() {
        assertEquals(3 to 10, CurrentFolder.shown(listOf(FolderProgress("A", 3, 10)), 3, 10))
    }

    @Test
    fun aPauseTheUserAskedForIsNotAnnouncedAsAStop() {
        assertEquals("L'analyse est en pause.\nRien n'est perdu : les 12 photos prêtes restent disponibles.", interruptedText(true, 12))
        assertEquals("L'app s'est arrêtée pendant l'analyse.\nRien n'est perdu : les 12 photos prêtes restent disponibles.", interruptedText(false, 12))
    }
}
