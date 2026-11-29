package com.example.chatlab

/**
 * The folder the analysis is working on, for the screens that show its name. The first folder of the list is
 * not always that one: a folder analysed before stays first while the new one is the one being read.
 */
object CurrentFolder {
    /**
     * The first folder with photos still to process, else the first folder with photos to process at all,
     * else the first folder of the list.
     */
    fun of(folders: List<FolderProgress>): FolderProgress? =
        folders.firstOrNull { it.total > 0 && it.done < it.total }
            ?: folders.firstOrNull { it.total > 0 }
            ?: folders.firstOrNull()
}
