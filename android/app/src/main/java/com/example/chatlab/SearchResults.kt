package com.example.chatlab

/**
 * What the search screen shows for a query:
 * - [close]: the similar photos, above the chosen starting point;
 * - [extra]: the "less close" photos already revealed, one by one.
 * A photo appears only once.
 */
data class SearchOutcome(
    val close: List<Match>,
    val extra: List<Match>,
    /** Less close photos still available, up to [MoreResults.MAX_EXTRA]. */
    val remaining: Int,
    /** True if the limit of less close photos was reached while some were left. */
    val limitReached: Boolean,
) {
    val total: Int get() = close.size + extra.size
    val isEmpty: Boolean get() = total == 0
    val hasMore: Boolean get() = remaining > 0

    /** Number of photos the next tap on "Voir des photos moins proches" will add. */
    val nextBatch: Int get() = minOf(MoreResults.BATCH, remaining)

    companion object {
        val EMPTY = SearchOutcome(emptyList(), emptyList(), 0, false)
    }
}

/** Settings of the one-by-one drip of "Voir des photos moins proches". */
object MoreResults {
    /** Photos added at each tap. */
    const val BATCH = 6

    /** At most this number of less close photos for a search. */
    const val MAX_EXTRA = 30

    /** Below this score, a photo does not look enough alike to be offered. */
    const val FLOOR = 0.03f
}

object SearchResults {
    /** Two photos this alike (the same vectors as the search, photo against photo) count as alike for the photos refused. */
    const val REFUSED_LOOK_ALIKE = 0.6f

    /** Key of a photo: its original address, or its path otherwise. */
    fun keyOf(match: Match): String = match.entry.source.ifBlank { match.entry.path }

    /**
     * Computes the results. [ranked] is the full ranking by description (empty if the
     * description is not read yet); [shownExtra] the number of less close photos already
     * revealed.
     */
    fun compute(
        entries: List<LibraryEntry>,
        query: String,
        ranked: List<Match>,
        filters: Filters,
        shownExtra: Int,
        time: When,
        /** The words posed by the person on photos, and the photos refused for a search. */
        book: PhotoWordBook = PhotoWordBook(),
        /** Called at each step, with its name: for the journal. Does nothing by default. */
        probe: (String) -> Unit = {},
    ): SearchOutcome {
        // Without words, a date alone still lists its photos: the ones of that date, in the order of the day.
        if (query.isBlank() && !filters.date.isActive) return SearchOutcome.EMPTY
        probe("kept.start")
        val kept = distinctById(entries, { it.source.ifBlank { it.path } })
            .filter { filters.matches(it, time) }
            // A photo refused for these words (« Retirer » in the game) does not come back in their results.
            .filter { query.isBlank() || !book.isNotFor(query, it.source.ifBlank { it.path }) }
        probe("kept.end")
        if (query.isBlank()) {
            val day = kept.sortedByDescending { it.takenMs }
            return SearchOutcome(day.map { Match(it, null) }, emptyList(), 0, false)
        }
        val allowed = kept.map { it.source.ifBlank { it.path } }.toSet()
        probe("candidates.start")
        val candidates = distinctById(ranked, { keyOf(it) }).filter { match ->
            val key = keyOf(match)
            key in allowed
        }
        probe("candidates.end")
        probe("threshold.start")
        // The score decides which photos come (the threshold); the order shown is always the most recent first.
        // A file name typed again finds its photos first, whatever the description says.
        // The photos the person gave these words to come first too, with the file names.
        val tagged = kept.filter { book.matches(query, it.source.ifBlank { it.path }) }.sortedByDescending { it.takenMs }.map { Match(it, 1f) }
        val named = (nameMatches(kept, query) + tagged).distinctBy { keyOf(it) }
        val namedKeys = named.map { keyOf(it) }.toSet()
        // The same photo kept twice (the camera's, and a blurrier copy) shows once: the original.
        val above = Library.aboveThreshold(
            candidates.filter { keyOf(it) !in namedKeys },
            filters.resemblance.floor,
            filters.resemblance.margin,
        )
        val collapsed = PhotoDuplicates.collapse(above)
        // The photos that look like the ones the person refused for these words (a screenshot of a list with a waffle in it)
        // come after the others: they are not hidden, but they no longer come before the real ones.
        val refusedVectors = book.refusedKeys(query).mapNotNull { key -> entries.firstOrNull { it.source.ifBlank { it.path } == key }?.vector }
        val byDate = collapsed.kept.sortedByDescending { it.entry.takenMs }
        // « Plus bas » photos go last, whatever their date or their look.
        // « OK » photos for these words come first; « moins pertinent » ones last.
        val keptForWords = book.keptKeys(query)
        val (keptFirst, others) = byDate.partition { keyOf(it) in keptForWords }
        val lowered = book.loweredKeys(query)
        val (demoted, notDemoted) = others.partition { keyOf(it) in lowered }
        val ordered = if (refusedVectors.isEmpty()) notDemoted else {
            val (similar, others) = notDemoted.partition { match ->
                match.entry.vector?.let { v -> refusedVectors.any { Library.dot(v, it) >= REFUSED_LOOK_ALIKE } } == true
            }
            others + similar
        }
        val byScore = keptFirst + ordered + demoted
        // A complete file name ("IMG_20261127_093012.jpg") is looked for alone: when it matches, nothing else is shown.
        if (named.isNotEmpty() && isFileName(query)) {
            return SearchOutcome(named, emptyList(), 0, false)
        }
        // The photos put first by hand come before everything, in the order they were put.
        val byHand = book.topKeys(query)
        val rest = named + byScore
        // A photo put first is found among all the candidates, even among the less close ones.
        val restKeys = rest.map { keyOf(it) }.toSet()
        val pool = rest + candidates.filter { keyOf(it) !in restKeys }
        val (restLowered, restNormal) = rest.filter { keyOf(it) !in byHand }.partition { keyOf(it) in lowered }
        // A lowered photo goes to the end of the close ones, whatever put it before (a file name, a word given, « OK »).
        val close = byHand.mapNotNull { key -> pool.firstOrNull { keyOf(it) == key } } + restNormal + restLowered
        val closeKeys = close.map { keyOf(it) }.toSet()
        val belowAll = candidates.filter { keyOf(it) !in closeKeys && (it.score ?: 0f) >= MoreResults.FLOOR }
        // The same for the less close photos, against the close ones too: a copy of a photo already shown is not offered.
        val below = if (belowAll.size <= PhotoDuplicates.MAX_COMPARED) PhotoDuplicates.collapse(belowAll, alreadyShown = byScore).kept else belowAll
        // The photos put lower by hand come last among the less close ones too.
        val offered = below.sortedBy { keyOf(it) in lowered }.take(MoreResults.MAX_EXTRA)
        if (collapsed.hidden > 0 || below.size < belowAll.size) probe("copies.${collapsed.hidden + belowAll.size - below.size}")
        probe("threshold.end")
        val shown = shownExtra.coerceIn(0, offered.size)
        // The photos moved down by hand, notch by notch, are placed in the whole list: the close ones, then the less close ones.
        val down = book.downSteps(query)
        val shownList = offered.take(shown).sortedWith(compareBy<Match> { keyOf(it) in lowered }.thenByDescending { it.entry.takenMs })
        val pulled = offered.drop(shown).filter { keyOf(it) in down }
        val all = (close + shownList + pulled).toMutableList()
        var boundary = close.size
        for ((key, steps) in down) {
            val from = all.indexOfFirst { keyOf(it) == key }
            if (from < 0) continue
            val moved = all.removeAt(from)
            val wasClose = from < boundary
            if (wasClose) boundary--
            // Going past the last close photo costs one notch: it comes first among the less close ones.
            val crosses = wasClose && from + steps > boundary
            val target = minOf(if (crosses) from + steps - 1 else from + steps, all.size)
            all.add(target, moved)
            if (wasClose && !crosses) boundary++
        }
        return SearchOutcome(
            close = all.take(boundary),
            extra = all.drop(boundary),
            remaining = offered.size - shown - pulled.size,
            limitReached = below.size > MoreResults.MAX_EXTRA && shown >= offered.size,
        )
    }

    /**
     * The photos whose name contains the query, read like the text (case and accents aside, the
     * punctuation of the name is ignored): "IMG_20261127_093012.jpg" finds that file. A query shorter
     * than three letters is not a name, so it does not pull in every photo. Most recent first.
     */
    fun nameMatches(entries: List<LibraryEntry>, query: String): List<Match> {
        val phrase = Library.fold(query)
        if (phrase.length < 3) return emptyList()
        return entries
            .filter { Library.foldedName(it.name).contains(phrase) }
            .sortedByDescending { it.takenMs }
            .map { Match(it, 1f) }
    }

    /** A name with an extension at its end, as copied from the name of a photo: "IMG_20261127_093012.jpg". */
    fun isFileName(query: String): Boolean = Regex("\\S+\\.[A-Za-z0-9]{2,5}").matches(query.trim())

    /** The number of less close photos after a new tap. */
    fun nextShown(outcome: SearchOutcome): Int = outcome.extra.size + outcome.nextBatch
}
