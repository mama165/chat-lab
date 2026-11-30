package com.example.chatlab

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

/**
 * A measure, not a feature: how the scores of a few subjects ("a photo with people", "a document", "a beach") are spread over
 * the library, and how far the two signals we already have agree (the faces counted by the analysis, the score of the text
 * model). The numbers go to the journal. They say where the zone of doubt is and how big it is, before anything is asked to
 * anybody: the questions of a learning game would be chosen in that zone.
 */
object DoubtMeasure {
    /** The subjects measured, as the text model reads them. */
    val CONCEPTS = listOf(
        "une photo avec des personnes",
        "un document, un ticket ou une facture",
        "une plage",
    )

    data class Bin(val low: Float, val high: Float, val total: Int, val withFace: Int)

    /** Spreads the scores (with whether the photo has a face) in [bins] equal bins between the lowest and the highest. */
    fun histogram(scores: List<Pair<Float, Boolean>>, bins: Int = 20): List<Bin> {
        if (scores.isEmpty() || bins <= 0) return emptyList()
        val low = scores.minOf { it.first }
        val high = scores.maxOf { it.first }
        val width = if (high > low) (high - low) / bins else 1f
        val total = IntArray(bins)
        val faces = IntArray(bins)
        for ((score, face) in scores) {
            val index = if (high > low) ((score - low) / width).toInt().coerceIn(0, bins - 1) else 0
            total[index]++
            if (face) faces[index]++
        }
        return List(bins) { Bin(low + it * width, low + (it + 1) * width, total[it], faces[it]) }
    }

    /** The value below which [percent] percent of the scores fall. */
    fun percentile(sorted: List<Float>, percent: Int): Float =
        if (sorted.isEmpty()) 0f else sorted[((sorted.size - 1) * percent / 100).coerceIn(0, sorted.size - 1)]

    /**
     * The photos on which the two signals disagree: a face but a score in the lowest quarter, or no face but a score in the
     * highest quarter. These are real doubts, the first candidates for a question.
     */
    fun disagreements(scores: List<Pair<Float, Boolean>>): Int {
        if (scores.isEmpty()) return 0
        val sorted = scores.map { it.first }.sorted()
        val low = percentile(sorted, 25)
        val high = percentile(sorted, 75)
        return scores.count { (score, face) -> (face && score <= low) || (!face && score >= high) }
    }

    /** One line of the journal for a subject. */
    fun summary(concept: String, scores: List<Pair<Float, Boolean>>): JSONObject {
        val sorted = scores.map { it.first }.sorted()
        val bins = histogram(scores)
        return JSONObject()
            .put("concept", concept)
            .put("photos", scores.size)
            .put("withFace", scores.count { it.second })
            .put("min", sorted.firstOrNull() ?: 0f)
            .put("p10", percentile(sorted, 10))
            .put("p50", percentile(sorted, 50))
            .put("p90", percentile(sorted, 90))
            .put("max", sorted.lastOrNull() ?: 0f)
            .put("disagreements", disagreements(scores))
            .put("bins", JSONArray(bins.map { JSONArray().put("%.3f".format(it.low)).put(it.total).put(it.withFace) }))
    }

    @Volatile private var done = false

    /** Writes the measure of every subject to the journal, once per run. Called off the main thread, with the text model loaded. */
    fun run(context: Context, entries: List<LibraryEntry>) {
        if (done || entries.size < 50) return
        done = true
        val withVector = entries.filter { it.vector != null }
        for (concept in CONCEPTS) {
            val vector = TextModels.vectorFor(context, concept)
            val scores = withVector.map { Library.dot(vector, it.vector!!) to (it.faces > 0) }
            Diagnostics.event(context, "doubtMeasure", summary(concept, scores))
        }
    }
}
