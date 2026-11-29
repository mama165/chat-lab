package com.example.chatlab

import org.junit.Assert.assertEquals
import org.junit.Test

class FinishedSubtitleTest {
    private fun report(name: String, analyzed: Int) =
        FolderReport(name, "file:/s/$name", analyzed, emptyList(), 0, emptyList(), false)

    private fun run(vararg folders: FolderReport) = RunReport(0L, 0L, false, folders.toList())

    @Test
    fun theLineShowsTheFolderJustAnalysedAndItsOwnPhotos() {
        val lastRun = run(report("Camera", 233), report("Media", 1460))
        val sources = listOf(SourceFolder("file:/s/Camera", "Camera"), SourceFolder("file:/s/Media", "Media"))
        assertEquals("📂 Media · 1 460 photos prêtes", finishedSubtitle(sources, lastRun, "Media"))
    }

    @Test
    fun withoutASavedFolderTheFirstSourceIsUsed() {
        val lastRun = run(report("Camera", 233))
        val sources = listOf(SourceFolder("file:/s/Camera", "Camera"))
        assertEquals("📂 Camera · 233 photos prêtes", finishedSubtitle(sources, lastRun, ""))
    }

    @Test
    fun withoutAReportTheCountIsZero() {
        val sources = listOf(SourceFolder("file:/s/Camera", "Camera"))
        assertEquals("📂 Camera · 0 photos prêtes", finishedSubtitle(sources, null, "Camera"))
    }
}
