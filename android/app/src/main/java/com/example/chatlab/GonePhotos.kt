package com.example.chatlab

import android.content.Context
import android.net.Uri
import androidx.documentfile.provider.DocumentFile
import org.json.JSONObject
import java.util.concurrent.ConcurrentHashMap

/** Thrown when the system says a photo is no longer there: the file was deleted, moved or renamed (the gallery's bin does it). */
class PhotoGoneException : Exception("photo introuvable")

/**
 * A photo deleted from the phone stays in the library until something tells the app. What tells it is the system: when the
 * photo is opened to draw its thumbnail, or to show it large, and the answer is « not found ». Only that answer counts: a
 * refused access, a missing memory card or a failed read leave the photo in the library.
 */
object GonePhotos {
    private val handling = ConcurrentHashMap.newKeySet<String>()

    /**
     * Whether the photo is to be forgotten. [notFound] is what the system answered. A folder that cannot be read at all
     * (a memory card taken out) answers « not found » for each of its photos: when other photos of the same folder are
     * there, one of them must still be reachable, otherwise the folder is the problem, not the photo.
     */
    fun shouldForget(notFound: Boolean, siblingsChecked: Int, siblingsReachable: Int): Boolean =
        notFound && (siblingsChecked == 0 || siblingsReachable > 0)

    /** Takes a photo out of the library, if it is really gone. Called off the main thread. Gives true when it was removed. */
    fun forgetIfGone(context: Context, entry: LibraryEntry, library: List<LibraryEntry>): Boolean {
        if (!handling.add(entry.id)) return false
        try {
            val location = entry.source.ifBlank { entry.path }
            // The thumbnail already got « not found »; the photo is looked at once more, and some neighbours of its folder.
            if (reachable(context, location)) return false
            val siblings = library.filter { it.id != entry.id && it.folder == entry.folder }.take(SIBLINGS)
            val reachable = siblings.count { reachable(context, it.source.ifBlank { it.path }) }
            if (!shouldForget(notFound = true, siblingsChecked = siblings.size, siblingsReachable = reachable)) return false
            synchronized(CompactLibrary.lock) { PhotoDatabase(context).use { it.delete(entry.id) } }
            LiveLibrary.remove(entry.id)
            Diagnostics.event(context, "photoGone", JSONObject().put("folder", entry.folder).put("neighboursChecked", siblings.size))
            return true
        } finally {
            handling.remove(entry.id)
        }
    }

    /** Whether the photo can still be found: its address answers, or its file is there. */
    fun reachable(context: Context, location: String): Boolean = try {
        if (location.startsWith("content:")) DocumentFile.fromSingleUri(context, Uri.parse(location))?.exists() == true
        else java.io.File(location).exists()
    } catch (e: Exception) {
        // A failure other than « not found » says nothing about the photo: it is kept.
        true
    }

    private const val SIBLINGS = 3
}
