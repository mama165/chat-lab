package com.example.chatlab

import com.example.chatlab.TestData.entry
import org.junit.Assert.assertEquals
import org.junit.Test

class PhotoOriginTest {
    @Test
    fun theCameraFolderInsideTheFolderChosenIsFound() {
        // The library keeps « DCIM », the folder chosen for the analysis; the address says where the file is.
        val address = "content://com.android.externalstorage.documents/tree/primary%3ADCIM/document/primary%3ADCIM%2FCamera%2FPXL_1.jpg"
        assertEquals(Origin.CAMERA, Origin.fromAddress(address))
        assertEquals(Origin.CAMERA, Origin.of(entry("a").copy(source = address, folder = "DCIM")))
    }

    @Test
    fun screenshotsAreFoundInPictures() {
        assertEquals(Origin.SCREENSHOTS, Origin.fromAddress("primary:Pictures/Screenshots/Screenshot_1.png"))
        assertEquals(Origin.SCREENSHOTS, Origin.fromAddress("/storage/emulated/0/DCIM/Screenshots/a.png"))
    }

    @Test
    fun theFileNameAloneNeverCounts() {
        assertEquals(Origin.ANY, Origin.fromAddress("primary:Download/Camera"))
        assertEquals(Origin.ANY, Origin.fromAddress("primary:Download/IMG_1.jpg"))
        assertEquals(Origin.ANY, Origin.fromAddress(""))
    }

    @Test
    fun theNameOfTheFolderIsTheFallback() {
        assertEquals(Origin.CAMERA, Origin.of(entry("a").copy(source = "", path = "", folder = "Camera")))
        assertEquals(Origin.ANY, Origin.of(entry("a").copy(source = "", path = "", folder = "DCIM")))
    }

    @Test
    fun theOriginFiltersThePhotos() {
        val camera = entry("c").copy(source = "primary:DCIM/Camera/a.jpg", folder = "DCIM")
        val screen = entry("s").copy(source = "primary:Pictures/Screenshots/b.png", folder = "Pictures")
        val filters = Filters(origin = Origin.CAMERA)
        val time = When(0L)
        assertEquals(true, filters.matches(camera, time))
        assertEquals(false, filters.matches(screen, time))
    }

    @Test
    fun whatsAppFoldersAreRecognised() {
        val images = "content://com.android.externalstorage.documents/tree/primary%3AAndroid/document/primary%3AAndroid%2Fmedia%2Fcom.whatsapp%2FWhatsApp%2FMedia%2FWhatsApp%20Images%2FIMG-1.jpg"
        assertEquals(Origin.WHATSAPP, Origin.fromAddress(images))
        assertEquals(Origin.WHATSAPP, Origin.fromAddress("primary:Pictures/WhatsApp Images/IMG-2.jpg"))
        assertEquals(Origin.WHATSAPP, Origin.fromName("WhatsApp"))
        assertEquals(Origin.ANY, Origin.fromAddress("primary:Pictures/MyWhatsAppNotes/a.jpg"))
    }

    @Test
    fun theCameraAndTheScreenshotsComeBeforeWhatsApp() {
        assertEquals(Origin.CAMERA, Origin.fromAddress("primary:DCIM/Camera/WhatsApp/a.jpg"))
    }
}
