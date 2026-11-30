package com.example.chatlab

import java.net.URLDecoder

/**
 * Files and folders whose name starts with a dot are hidden from the gallery and the file manager: the thumbnails kept by
 * the gallery (« .thumbnails », small blurry copies of the photos), the bin (« .trashed-… »), the files not finished
 * (« .pending-… »). They are not photos of the person: they are left out of the analysis, and out of the library when it is read.
 */
object HiddenFiles {
    /** Whether a file or a folder is hidden, by its name. */
    fun isHidden(name: String): Boolean = name.startsWith(".") && name.length > 1

    /** Whether an address goes through a hidden folder, or ends on a hidden file. */
    fun isHiddenAddress(address: String): Boolean {
        if (address.isBlank()) return false
        val readable = runCatching { URLDecoder.decode(address, "UTF-8") }.getOrDefault(address)
        return readable.split('/', ':', '\\').any { isHidden(it) }
    }
}
