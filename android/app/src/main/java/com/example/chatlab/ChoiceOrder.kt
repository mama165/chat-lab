package com.example.chatlab

import java.io.File

/**
 * The folders offered for a new analysis, as the choice of view 1.1.6.2 shows them:
 * - only the highest folder that holds photos to analyse: a folder whose subfolders hold them is
 *   offered as one block (its total includes them), and its subfolders are not listed;
 * - the folders with no photo left to analyse are not offered at all;
 * - the most photos first.
 * Pure: the counts come from the caller, per folder path, for the photos not yet in the library.
 */
object ChoiceOrder {
    /** One folder offered: its path, its name, and the photos to analyse in it and below. */
    data class Offer(val path: String, val name: String, val photos: Int)

    /** The photos to analyse in [node] and all its subfolders. */
    fun total(node: FolderNode, counts: Map<String, Int>): Int =
        (counts[node.path] ?: 0) + node.children.sumOf { total(it, counts) }

    /** The highest folders with photos to analyse, the most photos first. */
    fun offers(roots: List<FolderNode>, counts: Map<String, Int>): List<Offer> =
        roots.flatMap { pick(it, counts) }
            .map { Offer(it.path, it.name, total(it, counts)) }
            .sortedWith(compareByDescending<Offer> { it.photos }.thenBy { it.name })

    /** [node] itself when it holds photos to analyse, otherwise the highest folders below it that do. */
    private fun pick(node: FolderNode, counts: Map<String, Int>): List<FolderNode> =
        if (total(node, counts) > 0) listOf(node) else node.children.flatMap { pick(it, counts) }

    /**
     * The offers for a new analysis: only the photos not yet analysed count ([isAnalysed] tells
     * which ones are already in the library). Each photo is counted once, in its own folder; [total] then
     * adds the subfolders, so a photo is never counted twice in the total of a folder above it.
     */
    fun offersFor(
        roots: List<FolderNode>,
        photoPaths: Collection<String>,
        isAnalysed: (String) -> Boolean,
    ): List<Offer> {
        val own = HashMap<String, Int>()
        for (path in photoPaths) {
            if (isAnalysed(path)) continue
            val folder = File(path).parent ?: continue
            own[folder] = (own[folder] ?: 0) + 1
        }
        return offers(roots, own)
    }

    /** A number with a space between the thousands, as the screens write it: 1 460. */
    fun spaced(n: Int): String = n.toString().reversed().chunked(3).joinToString(" ").reversed()

    /** The line under a folder: how many photos are still to analyse there. */
    fun photosLine(photos: Int): String = "${spaced(photos)} photos à analyser"

    /** A folder analysed before: its name and the photos of it in the library. */
    data class Analysed(val name: String, val photos: Int)

    /**
     * The folders shown greyed under the offers: the ones analysed before, except a folder that still has
     * photos to analyse (it is then an offer, not greyed). The most photos first. Nothing is supposed: a
     * folder only appears here when the offers do not contain it.
     */
    fun analysedBelow(analysed: List<Analysed>, offers: List<Offer>): List<Analysed> =
        analysed
            .filter { folder -> offers.none { it.name == folder.name } }
            .sortedWith(compareByDescending<Analysed> { it.photos }.thenBy { it.name })

    /** The line of an analysed folder: "233 photos". */
    fun analysedLine(photos: Int): String = "${spaced(photos)} photos"

    /** What the finished screen shows. */
    enum class FinishedStage { LOADING, QUESTION, SEARCH_ONLY, CHOOSING, ALL_DONE }

    /**
     * The finished screen looks for the folders at once, so the person is never asked to add a folder when
     * there is none: nothing left gives the end screen straight away. [offers] is null while they are looked
     * for. When the search failed, nothing is known: the question stays, with the search only.
     */
    fun finishedStage(offers: List<Offer>?, failed: Boolean, choosing: Boolean): FinishedStage = when {
        failed -> FinishedStage.SEARCH_ONLY
        offers == null -> FinishedStage.LOADING
        offers.isEmpty() -> FinishedStage.ALL_DONE
        choosing -> FinishedStage.CHOOSING
        else -> FinishedStage.QUESTION
    }
}
