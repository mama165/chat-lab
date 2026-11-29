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
            ChoiceOrder.offersFor(listOf(media), paths) { it in analysed },
        )
    }

    @Test
    fun aFolderWhereEverythingIsAnalysedIsNotOffered() {
        val screenshots = node("/s/Screenshots")
        val paths = listOf("/s/Screenshots/x.png")
        assertEquals(emptyList<ChoiceOrder.Offer>(), ChoiceOrder.offersFor(listOf(screenshots), paths) { true })
    }

    @Test
    fun aTieIsOrderedByName() {
        val roots = listOf(node("/s/Zeta"), node("/s/Alpha"))
        val counts = mapOf("/s/Zeta" to 10, "/s/Alpha" to 10)
        assertEquals(listOf("Alpha", "Zeta"), ChoiceOrder.offers(roots, counts).map { it.name })
    }

    @Test
    fun aDeepFolderWithPhotosIsOfferedAsTheHighestFolderAboveIt() {
        // A and A/B hold nothing themselves, A/B/C holds photos: A is the highest folder with photos.
        val tree = node("/s/A", node("/s/A/B", node("/s/A/B/C")))
        val counts = mapOf("/s/A/B/C" to 7)
        assertEquals(listOf(ChoiceOrder.Offer("/s/A", "A", 7)), ChoiceOrder.offers(listOf(tree), counts))
    }

    @Test
    fun theTotalIncludesAllSubfoldersEvenWhenTheRootHasItsOwnPhotos() {
        val media = node("/s/Media", node("/s/Media/WhatsApp", node("/s/Media/WhatsApp/Sent")))
        val counts = mapOf("/s/Media" to 5, "/s/Media/WhatsApp/Sent" to 20)
        assertEquals(25, ChoiceOrder.total(media, counts))
        assertEquals(listOf(ChoiceOrder.Offer("/s/Media", "Media", 25)), ChoiceOrder.offers(listOf(media), counts))
    }

    @Test
    fun photosOutsideTheRootAreNotCounted() {
        val media = node("/s/Media")
        val paths = listOf("/other/Media/a.jpg")
        assertEquals(emptyList<ChoiceOrder.Offer>(), ChoiceOrder.offersFor(listOf(media), paths) { false })
    }

    @Test
    fun noRootGivesNoOffer() {
        assertEquals(emptyList<ChoiceOrder.Offer>(), ChoiceOrder.offers(emptyList(), emptyMap()))
    }

    @Test
    fun thousandsAreSpacedAsOnTheScreens() {
        assertEquals("0", ChoiceOrder.spaced(0))
        assertEquals("36", ChoiceOrder.spaced(36))
        assertEquals("214", ChoiceOrder.spaced(214))
        assertEquals("1 210", ChoiceOrder.spaced(1210))
        assertEquals("1 460", ChoiceOrder.spaced(1460))
        assertEquals("12 345 678", ChoiceOrder.spaced(12345678))
    }

    @Test
    fun theLineUnderAFolderSaysHowManyPhotosRemain() {
        assertEquals("1 460 photos à analyser", ChoiceOrder.photosLine(1460))
        assertEquals("1 photos à analyser", ChoiceOrder.photosLine(1))
    }

    @Test
    fun anAnalysedFolderIsListedGreyedWhenNothingIsLeftToAnalyseInIt() {
        val offers = listOf(ChoiceOrder.Offer("/s/Media", "Media", 1460))
        val analysed = listOf(ChoiceOrder.Analysed("Camera", 233))
        assertEquals(listOf(ChoiceOrder.Analysed("Camera", 233)), ChoiceOrder.analysedBelow(analysed, offers))
    }

    @Test
    fun anAnalysedFolderThatStillHasPhotosToAnalyseIsAnOfferNotGreyed() {
        val offers = listOf(ChoiceOrder.Offer("/s/DCIM/Camera", "Camera", 12))
        val analysed = listOf(ChoiceOrder.Analysed("Camera", 233))
        assertEquals(emptyList<ChoiceOrder.Analysed>(), ChoiceOrder.analysedBelow(analysed, offers))
    }

    @Test
    fun theAnalysedFoldersAreOrderedByPhotosThenByName() {
        val analysed = listOf(
            ChoiceOrder.Analysed("Zeta", 10),
            ChoiceOrder.Analysed("Camera", 233),
            ChoiceOrder.Analysed("Alpha", 10),
        )
        assertEquals(listOf("Camera", "Alpha", "Zeta"), ChoiceOrder.analysedBelow(analysed, emptyList()).map { it.name })
    }

    @Test
    fun noAnalysedFolderGivesNoGreyedSection() {
        assertEquals(emptyList<ChoiceOrder.Analysed>(), ChoiceOrder.analysedBelow(emptyList(), emptyList()))
    }

    @Test
    fun theLineOfAnAnalysedFolderGivesItsPhotos() {
        assertEquals("233 photos", ChoiceOrder.analysedLine(233))
        assertEquals("1 024 photos", ChoiceOrder.analysedLine(1024))
    }

    @Test
    fun photosInSubfoldersAreCountedOnceInTheTotalOfTheOfferedRoot() {
        // 3 photos pending in Media/WhatsApp and 1 directly in Media: the offer must say 4, not more.
        val media = node("/s/Media", node("/s/Media/WhatsApp"))
        val paths = listOf(
            "/s/Media/WhatsApp/a.jpg", "/s/Media/WhatsApp/b.jpg", "/s/Media/WhatsApp/c.jpg",
            "/s/Media/d.jpg",
        )
        assertEquals(
            listOf(ChoiceOrder.Offer("/s/Media", "Media", 4)),
            ChoiceOrder.offersFor(listOf(media), paths) { false },
        )
    }

    private val some = listOf(ChoiceOrder.Offer("/s/A", "A", 1))

    @Test
    fun theFinishedScreenWaitsWhileTheFoldersAreLookedFor() {
        assertEquals(ChoiceOrder.FinishedStage.LOADING, ChoiceOrder.finishedStage(null, failed = false, choosing = false))
    }

    @Test
    fun withNothingLeftTheEndScreenComesAtOnceWithoutTheQuestion() {
        assertEquals(ChoiceOrder.FinishedStage.ALL_DONE, ChoiceOrder.finishedStage(emptyList(), failed = false, choosing = false))
        // Even if the person had pressed Oui before the answer arrived.
        assertEquals(ChoiceOrder.FinishedStage.ALL_DONE, ChoiceOrder.finishedStage(emptyList(), failed = false, choosing = true))
    }

    @Test
    fun withFoldersLeftTheQuestionComesFirst() {
        assertEquals(ChoiceOrder.FinishedStage.QUESTION, ChoiceOrder.finishedStage(some, failed = false, choosing = false))
    }

    @Test
    fun afterOuiTheFoldersAlreadyReadAreChosenFrom() {
        assertEquals(ChoiceOrder.FinishedStage.CHOOSING, ChoiceOrder.finishedStage(some, failed = false, choosing = true))
    }

    @Test
    fun whenTheSearchFailedNothingIsKnownAndOnlyTheSearchIsOffered() {
        assertEquals(ChoiceOrder.FinishedStage.SEARCH_ONLY, ChoiceOrder.finishedStage(null, failed = true, choosing = false))
        assertEquals(ChoiceOrder.FinishedStage.SEARCH_ONLY, ChoiceOrder.finishedStage(some, failed = true, choosing = true))
    }

    @Test
    fun everyFolderAnalysedGivesTheWholeGreyedSectionAtTheEnd() {
        val analysed = listOf(ChoiceOrder.Analysed("Camera", 233), ChoiceOrder.Analysed("Media", 1460))
        assertEquals(listOf("Media", "Camera"), ChoiceOrder.analysedBelow(analysed, emptyList()).map { it.name })
    }
}
