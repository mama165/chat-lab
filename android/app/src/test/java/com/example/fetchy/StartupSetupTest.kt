package com.example.fetchy

import org.junit.Assert.assertEquals
import org.junit.Test

class StartupSetupTest {
    @Test
    fun nothingIsMissingWhenEverythingIsThere() {
        assertEquals(emptyList<SetupStep>(), missingSteps(access = true, fetchyChosen = true, modelsFound = true, photosChosen = true))
    }

    @Test
    fun theAccessToFilesIsListedWhenMissing() {
        assertEquals(listOf(SetupStep.ACCESS), missingSteps(access = false, fetchyChosen = true, modelsFound = true, photosChosen = true))
    }

    @Test
    fun withoutTheFetchyFolderTheModelsCannotBeFoundEither() {
        assertEquals(
            listOf(SetupStep.FETCHY, SetupStep.MODELS),
            missingSteps(access = true, fetchyChosen = false, modelsFound = false, photosChosen = true),
        )
    }

    @Test
    fun aFetchyFolderWithoutModelsIsReported() {
        assertEquals(listOf(SetupStep.MODELS), missingSteps(access = true, fetchyChosen = true, modelsFound = false, photosChosen = true))
    }

    @Test
    fun afterAReinstallEveryStepIsMissingInOrder() {
        assertEquals(
            listOf(SetupStep.ACCESS, SetupStep.FETCHY, SetupStep.MODELS),
            missingSteps(access = false, fetchyChosen = false, modelsFound = false, photosChosen = true),
        )
    }

    @Test
    fun withoutAPhotoFolderThePhotosAreMissing() {
        assertEquals(
            listOf(SetupStep.PHOTOS),
            missingSteps(access = true, fetchyChosen = true, modelsFound = true, photosChosen = false),
        )
    }

    @Test
    fun aPhotoFolderIsNotListedOnceChosen() {
        assertEquals(
            emptyList<SetupStep>(),
            missingSteps(access = true, fetchyChosen = true, modelsFound = true, photosChosen = true),
        )
    }

    @Test
    fun afterAReinstallThePhotosComeLastInOrder() {
        assertEquals(
            listOf(SetupStep.ACCESS, SetupStep.FETCHY, SetupStep.MODELS, SetupStep.PHOTOS),
            missingSteps(access = false, fetchyChosen = false, modelsFound = false, photosChosen = false),
        )
    }

    @Test
    fun theStageFollowsTheFirstMissingStep() {
        assertEquals(0, setupStage(listOf(SetupStep.ACCESS, SetupStep.FETCHY, SetupStep.MODELS, SetupStep.PHOTOS)))
        assertEquals(1, setupStage(listOf(SetupStep.FETCHY, SetupStep.MODELS, SetupStep.PHOTOS)))
        assertEquals(1, setupStage(listOf(SetupStep.MODELS, SetupStep.PHOTOS)))
        assertEquals(2, setupStage(listOf(SetupStep.PHOTOS)))
    }

    @Test
    fun theStageIsDoneWhenNothingIsMissing() {
        assertEquals(3, setupStage(emptyList()))
    }
}
