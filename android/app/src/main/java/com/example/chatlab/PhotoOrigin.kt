package com.example.chatlab

import java.net.URLDecoder

/**
 * Where a photo comes from, read from its address: the phone's camera, or the screenshots. The folder kept in the library is
 * the one that was chosen for the analysis (« DCIM », for example), which holds the camera folder without being it, so the
 * folders met on the way to the file are read instead.
 */
enum class Origin { ANY, CAMERA, SCREENSHOTS, WHATSAPP;

    companion object {
        private val CAMERA_NAMES = setOf("camera")
        private val SCREENSHOT_NAMES = setOf("screenshots", "screenshot")

        /** The origin of a photo: its address says it, the name of its folder otherwise. */
        fun of(entry: LibraryEntry): Origin {
            for (address in listOf(entry.source, entry.path)) {
                val found = fromAddress(address)
                if (found != ANY) return found
            }
            return fromName(entry.folder)
        }

        /** The folders of an address, readable or written as a document address ("…primary%3ADCIM%2FCamera%2FIMG.jpg"). */
        fun fromAddress(address: String): Origin {
            if (address.isBlank()) return ANY
            val readable = runCatching { URLDecoder.decode(address, "UTF-8") }.getOrDefault(address)
            val parts = readable.split('/', ':', '\\').map { it.trim().lowercase() }
            // Only the folders count, not the file name at the end.
            val folders = if (parts.size > 1) parts.dropLast(1) else emptyList()
            return when {
                folders.any { it in CAMERA_NAMES } -> CAMERA
                folders.any { it in SCREENSHOT_NAMES } -> SCREENSHOTS
                folders.any { isWhatsApp(it) } -> WHATSAPP
                else -> ANY
            }
        }

        fun fromName(name: String): Origin = when {
            name.trim().lowercase() in CAMERA_NAMES -> CAMERA
            name.trim().lowercase() in SCREENSHOT_NAMES -> SCREENSHOTS
            isWhatsApp(name.trim().lowercase()) -> WHATSAPP
            else -> ANY
        }

        /** « WhatsApp », « WhatsApp Images », « com.whatsapp »: the folders of the application. */
        private fun isWhatsApp(folder: String): Boolean = folder == "whatsapp" || folder.startsWith("whatsapp ") || folder == "com.whatsapp"
    }
}
