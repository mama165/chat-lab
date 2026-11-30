package com.example.chatlab

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TypedFoldersTest {
    @Test
    fun takenByMeIsTheCameraFolder() {
        val typed = TypedFolders.parse("gaufre pris par moi")
        assertEquals(Origin.CAMERA, typed.folder)
        assertEquals("gaufre", typed.rest)
        assertEquals("pris par moi", typed.word)
        assertEquals(7..18, typed.range)
    }

    @Test
    fun otherWaysToSayCamera() {
        for (words in listOf("mes photos", "avec mon téléphone", "caméra", "Camera", "prises par moi")) {
            assertEquals(words, Origin.CAMERA, TypedFolders.parse("gaufre $words").folder)
        }
    }

    @Test
    fun screenshotsInFrench_andEnglish() {
        for (words in listOf("capture d'écran", "captures d'écran", "capture d’écran", "screenshot", "Screenshots")) {
            assertEquals(words, Origin.SCREENSHOTS, TypedFolders.parse("gaufre $words").folder)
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
        assertEquals(Origin.CAMERA, TypedFolders.resolve(Origin.CAMERA, setOf(Origin.CAMERA, Origin.ANY)))
        assertNull(TypedFolders.resolve(Origin.SCREENSHOTS, setOf(Origin.CAMERA)))
        // In the query, an origin the library lacks is not read: its words stay in the text.
        val without = TypedQuery.parse("gaufre pris par moi", When(0L), setOf(Origin.ANY))
        assertNull(without.folder)
        assertEquals("gaufre pris par moi", without.rest)
        val with = TypedQuery.parse("gaufre pris par moi", When(0L), setOf(Origin.CAMERA))
        assertEquals(Origin.CAMERA, with.folder)
        assertEquals("gaufre", with.rest)
    }

    @Test
    fun theFolderTypedReplacesTheOneChosen() {
        val filters = Filters(origin = Origin.SCREENSHOTS)
        assertEquals(Origin.ANY, filters.replacedByTypedFolder(Origin.CAMERA).origin)
        assertEquals(Origin.CAMERA, filters.withTypedFolder(Origin.CAMERA).origin)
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
        assertEquals("📷 Caméra", FolderNames.chipLabel(Origin.CAMERA))
        assertEquals("🖼 Captures d'écran", FolderNames.chipLabel(Origin.SCREENSHOTS))
        assertEquals("📷 Caméra", FolderNames.chipLabel("Camera"))
        assertEquals("📁 Download", FolderNames.chipLabel("Download"))
    }
}

class TypedFoldersWhatsAppTest {
    @Test
    fun whatsAppTypedInTheBoxIsAFolder() {
        for (words in listOf("whatsapp", "WhatsApp", "photos whatsapp", "images WhatsApp")) {
            val typed = TypedFolders.parse("chaussures $words")
            assertEquals(words, Origin.WHATSAPP, typed.folder)
            assertEquals(words, "chaussures", typed.rest)
        }
    }

    @Test
    fun theWordAloneIsNotExplainedButTheLongerOnesAre() {
        assertEquals(false, TypedFolders.needsExplaining("whatsapp", Origin.WHATSAPP))
        assertTrue(TypedFolders.needsExplaining("photos whatsapp", Origin.WHATSAPP))
    }

    @Test
    fun whatsAppHasAChipAndAnIcon() {
        assertEquals("💬 WhatsApp", FolderNames.chipLabel(Origin.WHATSAPP))
        assertEquals("💬 WhatsApp", FolderNames.chipLabel("WhatsApp Images"))
        assertEquals("WhatsApp", folderValue(Filters(origin = Origin.WHATSAPP)))
    }
}

class TypedFoldersExplanationTest {
    @Test
    fun wordsThatAreNotTheNameAreExplained() {
        assertTrue(TypedFolders.needsExplaining("pris par moi", Origin.CAMERA))
        assertTrue(TypedFolders.needsExplaining("mes photos", Origin.CAMERA))
        assertTrue(TypedFolders.needsExplaining("avec mon téléphone", Origin.CAMERA))
        assertTrue(TypedFolders.needsExplaining("screenshot", Origin.SCREENSHOTS))
    }

    @Test
    fun theNameItselfIsNotExplained() {
        assertEquals(false, TypedFolders.needsExplaining("caméra", Origin.CAMERA))
        assertEquals(false, TypedFolders.needsExplaining("Camera", Origin.CAMERA))
        assertEquals(false, TypedFolders.needsExplaining("capture d'écran", Origin.SCREENSHOTS))
        assertEquals(false, TypedFolders.needsExplaining("captures d’écran", Origin.SCREENSHOTS))
    }

    @Test
    fun theLineSaysWhatWasUnderstood() {
        assertEquals("« pris par moi » compris comme 📷 Caméra", TypedFolders.explanation("pris par moi", Origin.CAMERA))
    }
}
