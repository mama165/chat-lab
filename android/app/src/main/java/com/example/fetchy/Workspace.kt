package com.example.fetchy

import android.content.Context
import android.net.Uri
import android.os.Environment
import android.provider.DocumentsContract
import androidx.documentfile.provider.DocumentFile
import java.io.File

/**
 * The one place where Fetchy writes its own files (analyses, diagnostics, snapshots).
 *
 * The reference is the fetchy folder the person chose, the one that holds the models. It is only
 * saved once the models were found in it (see the folder picker). Its files go next to the models.
 * When that folder is not on the main storage as a plain path, or the all-files access is not
 * granted, the files stay in the private space of the app: nothing is written in the photo folders.
 */
object Workspace {
    private var cached: Pair<String, File?>? = null

    /** The fetchy folder as a plain path on the main storage, or null when it is not one. Read once per choice. */
    @Synchronized
    fun fetchyPath(context: Context): File? {
        val key = context.getSharedPreferences(PREFERENCES, Context.MODE_PRIVATE).getString(KEY_FOLDER, null)
            ?: return null
        cached?.takeIf { it.first == key }?.let { return it.second }
        val path = readPath(context, Uri.parse(key))
        cached = key to path
        return path
    }

    private fun readPath(context: Context, uri: Uri): File? = try {
        val root = DocumentFile.fromTreeUri(context, uri) ?: return null
        val fetchy = ModelFiles.fetchyDir(root)
        val id = try {
            DocumentsContract.getDocumentId(fetchy.uri)
        } catch (e: Exception) {
            DocumentsContract.getTreeDocumentId(fetchy.uri)
        }
        if (id.startsWith("primary:")) File(Environment.getExternalStorageDirectory(), id.removePrefix("primary:"))
        else null
    } catch (e: Exception) {
        null
    }

    /** A folder of Fetchy ("analyses", "diagnostics", "snapshots"), next to the models when possible. */
    fun dir(context: Context, name: String): File {
        val shared = if (StorageAccess.granted()) fetchyPath(context) else null
        return File(shared ?: context.filesDir, name)
    }
}
