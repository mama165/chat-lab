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

    /**
     * The counters shown to the person: the photos of the folders being read, already analysed ones included
     * ("177 sur 230" and not "6 sur 59" after a resume). Folders with nothing to read add nothing.
     */
    fun shown(folders: List<FolderProgress>, done: Int, total: Int): Pair<Int, Int> {
        val before = folders.filter { it.total > 0 }.sumOf { it.before }
        return (before + done) to (before + total)
    }
}
