package com.example.chatlab

/** The items of the list of results, in display order. */
sealed interface ResultItem {
    val key: String

    data class Label(val text: String) : ResultItem { override val key = "label-$text" }
    data class Tile(val match: Match, val isNew: Boolean) : ResultItem { override val key = "t-" + SearchResults.keyOf(match) }
    data class Separator(val text: String) : ResultItem { override val key = "sep" }
    /** The row of pills under the photos: « ＋ N photos moins proches » (and « ＋ N de plus »), and « － Voir moins » to fold them. */
    data class Controls(val more: String?, val fold: Boolean) : ResultItem { override val key = "controls" }
    data class End(val title: String, val detail: String) : ResultItem { override val key = "end" }
}

fun resultItems(outcome: SearchOutcome, query: String, newFrom: Int): List<ResultItem> = buildList<ResultItem> {
    if (outcome.close.isNotEmpty() || outcome.extra.isNotEmpty()) {
        add(ResultItem.Label("Ressemblantes"))
        outcome.close.forEach { add(ResultItem.Tile(it, false)) }
    }
    if (outcome.extra.isNotEmpty()) {
        add(ResultItem.Separator("Moins proches · ${outcome.extra.size} sur ${MoreResults.MAX_EXTRA} au plus"))
        outcome.extra.forEachIndexed { index, match -> add(ResultItem.Tile(match, newFrom in 0..index)) }
    }
    if (outcome.hasMore) {
        // The first time one pill; once some are shown, one more batch, or fold them all.
        add(
            if (outcome.extra.isEmpty()) ResultItem.Controls("＋  ${outcome.nextBatch} photos moins proches", fold = false)
            else ResultItem.Controls("＋  ${outcome.nextBatch} de plus", fold = true),
        )
    } else if (outcome.extra.isNotEmpty()) {
        add(
            ResultItem.End(
                "Plus de photos proches de « $query »",
                if (outcome.limitReached) "Pour aller plus loin, choisis Large dans les filtres."
                else "Les suivantes ne ressemblent plus assez. Essaie d'autres mots, ou retire un filtre.",
            ),
        )
        add(ResultItem.Controls(null, fold = true))
    }
}
