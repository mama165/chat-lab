package com.example.chatlab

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
     * which ones are already in the library), counted under [root], then ordered as [offers].
     */
    fun offersFor(
        roots: List<FolderNode>,
        root: String,
        photoPaths: Collection<String>,
        isAnalysed: (String) -> Boolean,
    ): List<Offer> {
        val pending = photoPaths.filterNot(isAnalysed)
        return offers(roots, FolderCounts.countByFolder(pending, root))
    }

    /** A number with a space between the thousands, as the screens write it: 1 460. */
    fun spaced(n: Int): String = n.toString().reversed().chunked(3).joinToString(" ").reversed()

    /** The line under a folder: how many photos are still to analyse there. */
    fun photosLine(photos: Int): String = "${spaced(photos)} photos à analyser"
}
