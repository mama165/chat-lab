package com.example.chatlab

/**
 * The same photo can be in the library several times: the original of the camera, and a smaller or blurrier copy (sent by an
 * application, kept as a thumbnail). Their vectors are almost the same. In the results only one of them is kept: the one of
 * the camera first, then the oldest, which is the original.
 */
object PhotoDuplicates {
    /** The resemblance (1 = identical vectors) from which two photos are taken for the same one. */
    const val SIMILAR = 0.97f

    /** Beyond this number of photos the comparison is not made: it would be too long for a result list. */
    const val MAX_COMPARED = 300

    data class Result(val kept: List<Match>, val hidden: Int)

    /**
     * Keeps one photo of each group of the same photo. The order of [matches] is kept; photos without a vector are never
     * hidden. [alreadyShown] are the photos of the list above (the close ones): a less close photo that is the same as one
     * of them is hidden too.
     */
    fun collapse(matches: List<Match>, alreadyShown: List<Match> = emptyList(), similar: Float = SIMILAR): Result {
        if (matches.size <= 1 && alreadyShown.isEmpty()) return Result(matches, 0)
        val compared = matches.take(MAX_COMPARED)
        val rest = matches.drop(MAX_COMPARED)
        val reps = ArrayList<FloatArray>(alreadyShown.mapNotNull { it.entry.vector })
        val dropped = HashSet<Match>()
        // The camera first, then the oldest: the first of a group in this order is the one that stays.
        val byPriority = compared.sortedWith(
            compareBy<Match>({ if (Origin.of(it.entry) == Origin.CAMERA) 0 else 1 }, { it.entry.takenMs.takeIf { ms -> ms > 0 } ?: Long.MAX_VALUE }),
        )
        for (match in byPriority) {
            val vector = match.entry.vector ?: continue
            if (reps.any { Library.dot(vector, it) >= similar }) dropped += match else reps += vector
        }
        return Result(compared.filter { it !in dropped } + rest, dropped.size)
    }
}
