package com.example.chatlab

import android.content.Context
import android.net.Uri
import android.os.Environment
import android.provider.DocumentsContract
import androidx.documentfile.provider.DocumentFile
import java.io.File

/**
 * The one place where ChatLab writes its own files (analyses, diagnostics, snapshots).
 *
 * The reference is the chatlab folder the person chose, the one that holds the models. It is only
 * saved once the models were found in it (see the folder picker). Its files go next to the models.
 * When that folder is not on the main storage as a plain path, or the all-files access is not
 * granted, the files stay in the private space of the app: nothing is written in the photo folders.
 */
object Workspace {
    /** The chatlab folder as a plain path on the main storage, or null when it is not one. */
    fun chatlabPath(context: Context): File? = try {
        val uri = context.getSharedPreferences(PREFERENCES, Context.MODE_PRIVATE)
            .getString(KEY_FOLDER, null)?.let(Uri::parse) ?: return null
        val root = DocumentFile.fromTreeUri(context, uri) ?: return null
        val chatlab = ModelFiles.chatlabDir(root)
        val id = try {
            DocumentsContract.getDocumentId(chatlab.uri)
        } catch (e: Exception) {
            DocumentsContract.getTreeDocumentId(chatlab.uri)
        }
        if (id.startsWith("primary:")) File(Environment.getExternalStorageDirectory(), id.removePrefix("primary:"))
        else null
    } catch (e: Exception) {
        null
    }

    /** A folder of ChatLab ("analyses", "diagnostics", "snapshots"), next to the models when possible. */
    fun dir(context: Context, name: String): File {
        val shared = if (StorageAccess.granted()) chatlabPath(context) else null
        return File(shared ?: context.filesDir, name)
    }
}
