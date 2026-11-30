package com.example.chatlab

import android.content.Context
import org.json.JSONObject

/**
 * What happened during one dictation, for the diagnostics: how long it took, what the memory did (native heap and
 * process), what was heard, what the person corrected by hand, and what the search found with the final text. It
 * writes nothing itself: [summary] gives the numbers, [VoiceJournal] puts them in the journal.
 *
 * The relevance cannot be known for sure (nobody tells the app what was meant); it is read from signs: words kept as
 * they were heard, words changed by hand, and whether the final search found photos.
 */
class VoiceSession(
    private val nativeMb: () -> Long,
    private val processMb: () -> Long,
    private val now: () -> Long = System::currentTimeMillis,
) {
    private val startedAt = now()
    private val nativeAtStart = nativeMb()
    private var nativePeak = nativeAtStart
    private var processPeak = processMb()
    private var firstWordAt = 0L
    private var partials = 0
    private val phrases = mutableListOf<String>()
    private var endedAt = 0L
    private var endReason = ""
    private var finalText = ""
    private var nativeAtEnd = nativeAtStart
    private var found: Int? = null

    /** A sample of the memory, taken at each event of the dictation: the highest values are kept. */
    private fun sample() {
        nativePeak = maxOf(nativePeak, nativeMb())
        processPeak = maxOf(processPeak, processMb())
    }

    fun partial() {
        partials++
        sample()
    }

    fun phrase(text: String) {
        if (phrases.isEmpty()) firstWordAt = now()
        phrases += text
        sample()
    }

    /** The listening is over: [reason] is "stop", "idle", "error", "leave" or "end"; [text] is the box at that moment. */
    fun end(reason: String, text: String) {
        sample()
        endedAt = now()
        endReason = reason
        finalText = text
        nativeAtEnd = nativeMb()
    }

    /** The number of photos the search found with the final text, once known. */
    fun result(count: Int) {
        found = count
    }

    val spoken: String get() = phrases.joinToString(" ")

    fun summary(): JSONObject {
        val spokenWords = words(spoken)
        val kept = VoiceRelevance.kept(spoken, finalText)
        return JSONObject()
            .put("reason", endReason)
            .put("ms", endedAt - startedAt)
            .put("firstWordMs", if (firstWordAt == 0L) -1L else firstWordAt - startedAt)
            .put("phrases", phrases.size)
            .put("partials", partials)
            .put("spoken", spoken)
            .put("finalText", finalText)
            .put("spokenWords", spokenWords.size)
            .put("keptWords", kept)
            .put("keptPercent", VoiceRelevance.percent(spoken, finalText))
            .put("editedByHand", spokenWords.isNotEmpty() && kept < spokenWords.size)
            .put("found", found ?: -1)
            .put("nativeStartMb", nativeAtStart)
            .put("nativePeakMb", nativePeak)
            .put("nativeEndMb", nativeAtEnd)
            .put("nativeGrowthMb", nativeAtEnd - nativeAtStart)
            .put("processPeakMb", processPeak)
    }

    private fun words(text: String) = VoiceRelevance.words(text)
}

/** Signs of the relevance of what was heard: how much of it is still in the box after the person's own edits. */
object VoiceRelevance {
    fun words(text: String): List<String> =
        text.lowercase().split(Regex("[^\\p{L}\\p{N}]+")).filter { it.isNotEmpty() }

    /** The number of spoken words that are still in the final text (each word counted once per occurrence). */
    fun kept(spoken: String, finalText: String): Int {
        val left = words(finalText).toMutableList()
        var count = 0
        for (word in words(spoken)) {
            if (left.remove(word)) count++
        }
        return count
    }

    /** The share of the spoken words that are kept, 0 to 100; 100 when nothing was spoken. */
    fun percent(spoken: String, finalText: String): Int {
        val total = words(spoken).size
        return if (total == 0) 100 else kept(spoken, finalText) * 100 / total
    }
}

/** Puts the dictation's measures in the journal, next to the search and memory events. */
object VoiceJournal {
    private fun mb() = android.os.Debug.getNativeHeapAllocatedSize() / (1024 * 1024)

    private fun processMb(): Long {
        val info = android.os.Debug.MemoryInfo()
        android.os.Debug.getMemoryInfo(info)
        return info.totalPss / 1024L
    }

    fun newSession(): VoiceSession = VoiceSession(::mb, ::processMb)

    /** The model read from the folder and loaded: how long, and the native memory it added. */
    fun modelLoaded(context: Context, ms: Long, nativeBeforeMb: Long, ok: Boolean) {
        Diagnostics.event(
            context,
            "voiceModelLoad",
            JSONObject()
                .put("ok", ok)
                .put("ms", ms)
                .put("nativeBeforeMb", nativeBeforeMb)
                .put("nativeAfterMb", mb())
                .put("addedMb", (mb() - nativeBeforeMb).coerceAtLeast(0L))
                .put("processMb", processMb()),
        )
    }

    fun mbNow(): Long = mb()

    /** The search the dictation led to: the final text, the photos found, and the signs of the relevance. */
    fun writeResult(context: Context, session: VoiceSession, query: String) {
        Diagnostics.event(
            context,
            "voiceResult",
            JSONObject()
                .put("query", query)
                .put("found", session.summary().getInt("found"))
                .put("keptPercent", session.summary().getInt("keptPercent"))
                .put("editedByHand", session.summary().getBoolean("editedByHand")),
        )
    }

    fun write(context: Context, session: VoiceSession) {
        Diagnostics.event(context, "voiceSession", session.summary())
    }
}
