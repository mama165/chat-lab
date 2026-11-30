package com.example.chatlab

/** How long a search may wait for its ranking before the screen says it took too long. */
internal const val SEARCH_LIMIT_MS = 10_000L

/** What the results area shows while the sentence is being ranked. */
internal enum class Waiting { NONE, RANKING, TIMED_OUT }

/**
 * True while the photos are not yet ranked for the sentence typed: the sentence has no vector yet,
 * or the ranking still belongs to an earlier vector. A blank query or a failed model is never pending.
 */
internal fun rankingPending(
    queryBlank: Boolean,
    modelFailed: Boolean,
    vector: FloatArray?,
    rankedFor: FloatArray?,
): Boolean = !queryBlank && !modelFailed && (vector == null || rankedFor !== vector)

/** How long the result stays empty, with no typing, before « Aucune photo » is said. */
internal const val EMPTY_MESSAGE_DELAY_MS = 600L

/** How long the note about a word changed by the book of corrections stays under the field. */
internal const val CORRECTION_NOTE_MS = 4000L

/** How long the line that explains the words understood as a folder stays under the field. */
internal const val EXPLAIN_NOTE_MS = 4000L

/** How long a dictation stays open after it ends, to learn from what the person changes by hand in the box. */
internal const val VOICE_FOLLOW_MS = 90_000L

/**
 * The result is empty right now: nothing is being computed, and the sentence is not blank. It is only said to be empty
 * once it stays so for a moment: while it is computed, or while a word is still typed, grey tiles stand in its place.
 */
internal fun isEmptyNow(loading: Boolean, queryBlank: Boolean, waiting: Waiting, outcomeEmpty: Boolean): Boolean =
    !loading && !queryBlank && waiting == Waiting.NONE && outcomeEmpty

/** The waiting state shown in place of "Aucune photo": the gauge, or the message after the limit. */
internal fun waitingFor(pending: Boolean, timedOut: Boolean): Waiting = when {
    !pending -> Waiting.NONE
    timedOut -> Waiting.TIMED_OUT
    else -> Waiting.RANKING
}
