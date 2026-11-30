package com.example.chatlab

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class HiddenFilesTest {
    @Test
    fun aNameStartingWithADotIsHidden() {
        assertTrue(HiddenFiles.isHidden(".thumbnails"))
        assertTrue(HiddenFiles.isHidden(".trashed-1700000000-IMG_1.jpg"))
        assertTrue(HiddenFiles.isHidden(".pending-1700000000-IMG_2.jpg"))
        assertFalse(HiddenFiles.isHidden("IMG_1.jpg"))
        assertFalse(HiddenFiles.isHidden("photo.v2.jpg"))
        assertFalse(HiddenFiles.isHidden("."))
        assertFalse(HiddenFiles.isHidden(""))
    }

    @Test
    fun anAddressThroughAHiddenFolderIsHidden() {
        val thumbnails = "content://com.android.externalstorage.documents/tree/primary%3APictures/document/primary%3APictures%2F.thumbnails%2F123456"
        assertTrue(HiddenFiles.isHiddenAddress(thumbnails))
        assertTrue(HiddenFiles.isHiddenAddress("primary:Pictures/.thumbnails/123.jpg"))
        assertTrue(HiddenFiles.isHiddenAddress("/storage/emulated/0/DCIM/.trashed-1700-IMG.jpg"))
    }

    @Test
    fun anOrdinaryAddressIsNotHidden() {
        assertFalse(HiddenFiles.isHiddenAddress("content://com.android.externalstorage.documents/tree/primary%3ADCIM/document/primary%3ADCIM%2FCamera%2FPXL_1.jpg"))
        assertFalse(HiddenFiles.isHiddenAddress("primary:Pictures/Screenshots/a.png"))
        assertFalse(HiddenFiles.isHiddenAddress(""))
    }

    @Test
    fun aDotInsideANameIsNotAHiddenFolder() {
        assertFalse(HiddenFiles.isHiddenAddress("primary:Pictures/Photos.2026/a.jpg"))
        assertEquals(false, HiddenFiles.isHiddenAddress("primary:Android/media/com.whatsapp/WhatsApp/Media/WhatsApp Images/IMG-1.jpg"))
    }
}
