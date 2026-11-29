package com.example.chatlab

import org.junit.Assert.assertEquals
import org.junit.Test

class ChoiceOrderTest {
    private fun node(path: String, vararg children: FolderNode) =
        FolderNode(path, path.substringAfterLast('/'), children.toList())

    @Test
    fun aFolderWithPhotoSubfoldersIsOfferedAsOneBlock() {
        val media = node("/s/Media", node("/s/Media/WhatsApp"), node("/s/Media/Instagram"))
        val counts = mapOf("/s/Media/WhatsApp" to 1000, "/s/Media/Instagram" to 460)
        val offers = ChoiceOrder.offers(listOf(media), counts)
        assertEquals(listOf(ChoiceOrder.Offer("/s/Media", "Media", 1460)), offers)
    }

    @Test
    fun aFolderWithoutPhotosIsSkippedAndTheHighestFolderWithPhotosIsOffered() {
        // DCIM holds no photo itself; its only subfolder does. The root is offered, not the subfolder.
        val dcim = node("/s/DCIM", node("/s/DCIM/Camera"))
        val counts = mapOf("/s/DCIM/Camera" to 233)
        assertEquals(listOf(ChoiceOrder.Offer("/s/DCIM", "DCIM", 233)), ChoiceOrder.offers(listOf(dcim), counts))
    }

    @Test
    fun foldersAlreadyAnalysedAreNotOffered() {
        val screenshots = node("/s/Screenshots")
        assertEquals(emptyList<ChoiceOrder.Offer>(), ChoiceOrder.offers(listOf(screenshots), emptyMap()))
    }

    @Test
    fun theMostPhotosComeFirst() {
        val roots = listOf(node("/s/Download"), node("/s/Screenshots"), node("/s/Media"))
        val counts = mapOf("/s/Download" to 36, "/s/Screenshots" to 214, "/s/Media" to 1460)
        assertEquals(listOf("Media", "Screenshots", "Download"), ChoiceOrder.offers(roots, counts).map { it.name })
    }

    @Test
    fun onlyPhotosNotYetAnalysedAreCounted() {
        val media = node("/s/Media", node("/s/Media/WhatsApp"))
        val paths = listOf("/s/Media/WhatsApp/a.jpg", "/s/Media/WhatsApp/b.jpg", "/s/Media/c.jpg")
        val analysed = setOf("/s/Media/WhatsApp/a.jpg", "/s/Media/WhatsApp/b.jpg")
        assertEquals(
            listOf(ChoiceOrder.Offer("/s/Media", "Media", 1)),
            ChoiceOrder.offersFor(listOf(media), "/s", paths) { it in analysed },
        )
    }

    @Test
    fun aFolderWhereEverythingIsAnalysedIsNotOffered() {
        val screenshots = node("/s/Screenshots")
        val paths = listOf("/s/Screenshots/x.png")
        assertEquals(emptyList<ChoiceOrder.Offer>(), ChoiceOrder.offersFor(listOf(screenshots), "/s", paths) { true })
    }
}
