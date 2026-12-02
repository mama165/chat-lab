package com.example.fetchy

import org.junit.Assert.assertEquals
import org.junit.Test

class PhotosTabStateTest {
    @Test
    fun withoutAFolderOfPhotosTheTabIsEmpty() {
        // view 1.1.3: "Pas encore de photos", even when the fetchy folder is there
        assertEquals(PhotosTab.EMPTY, photosTab(fetchyChosen = true, folders = 0, running = false))
    }

    @Test
    fun withoutTheFetchyFolderTheTabIsEmptyToo() {
        assertEquals(PhotosTab.EMPTY, photosTab(fetchyChosen = false, folders = 2, running = false))
    }

    @Test
    fun aFolderAtRestShowsTheFolders() {
        // view 1.2: the folders, the performance and "Lancer l'analyse"
        assertEquals(PhotosTab.FOLDERS, photosTab(fetchyChosen = true, folders = 1, running = false))
    }

    @Test
    fun aRunningAnalysisShowsTheProgress() {
        assertEquals(PhotosTab.RUNNING, photosTab(fetchyChosen = true, folders = 1, running = true))
    }
}
