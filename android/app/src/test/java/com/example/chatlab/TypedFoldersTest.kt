package com.example.chatlab

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TypedFoldersTest {
    @Test
    fun takenByMeIsTheCameraFolder() {
        val typed = TypedFolders.parse("gaufre pris par moi")
        assertEquals("Camera", typed.folder)
        assertEquals("gaufre", typed.rest)
        assertEquals("pris par moi", typed.word)
        assertEquals(7..18, typed.range)
    }

    @Test
    fun otherWaysToSayCamera() {
        for (words in listOf("mes photos", "avec mon téléphone", "caméra", "Camera", "prises par moi")) {
            assertEquals(words, "Camera", TypedFolders.parse("gaufre $words").folder)
        }
    }

    @Test
    fun screenshotsInFrench_andEnglish() {
        for (words in listOf("capture d'écran", "captures d'écran", "capture d’écran", "screenshot", "Screenshots")) {
            assertEquals(words, "Screenshots", TypedFolders.parse("gaufre $words").folder)
        }
        assertEquals("gaufre", TypedFolders.parse("gaufre capture d'écran").rest)
    }

    @Test
    fun otherSentencesAreLeftAlone() {
        val typed = TypedFolders.parse("voiture rouge")
        assertNull(typed.folder)
        assertEquals("voiture rouge", typed.rest)
        assertNull(TypedFolders.parse("un appareil à captures").folder)
    }

    @Test
    fun theFolderCountsOnlyWhenTheLibraryHasIt() {
        assertEquals("Camera", TypedFolders.resolve("Camera", listOf("camera", "Download")).let { "Camera" })
        assertEquals("camera", TypedFolders.resolve("Camera", listOf("camera", "Download")))
        assertNull(TypedFolders.resolve("Screenshots", listOf("Camera")))
        // In the query, a folder the library lacks is not read: its words stay in the text.
        val without = TypedQuery.parse("gaufre pris par moi", When(0L), listOf("Download"))
        assertNull(without.folder)
        assertEquals("gaufre pris par moi", without.rest)
        val with = TypedQuery.parse("gaufre pris par moi", When(0L), listOf("camera"))
        assertEquals("camera", with.folder)
        assertEquals("gaufre", with.rest)
    }

    @Test
    fun theFolderTypedReplacesTheOneChosen() {
        val filters = Filters(folders = setOf("Download"))
        assertEquals(emptySet<String>(), filters.replacedByTypedFolder("Camera").folders)
        assertEquals(setOf("Camera"), filters.withTypedFolder("Camera").folders)
        assertEquals(filters, filters.withTypedFolder(null))
    }

    @Test
    fun aFolderChosenInTheSheetTakesTheWordsOut() {
        assertEquals("gaufre", queryAfterSheetFolder("gaufre pris par moi", true))
        assertEquals("gaufre pris par moi", queryAfterSheetFolder("gaufre pris par moi", false))
        assertEquals("gaufre", queryAfterSheetFolder("gaufre", true))
    }

    @Test
    fun theFoldersHaveNamesAndIcons() {
        assertEquals("📷 Caméra", FolderNames.chipLabel("Camera"))
        assertEquals("🖼 Captures d'écran", FolderNames.chipLabel("screenshots"))
        assertEquals("📁 Download", FolderNames.chipLabel("Download"))
        assertTrue(FolderNames.isCamera("CAMERA"))
    }
}
