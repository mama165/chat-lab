package com.example.chatlab

import org.junit.Assert.assertEquals
import org.junit.Test
import java.io.InputStream

class ProgressRecentTest {
    private fun photo(name: String) = object : FileNode {
        override val name = name
        override val length = 0L
        override val lastModified = 0L
        override val id = name
        override fun open(): InputStream? = null
    }

    @Test
    fun theNewestPhotoComesFirst() {
        val progress = Progress().withRecent(photo("a.jpg")).withRecent(photo("b.jpg"))
        assertEquals(listOf("b.jpg", "a.jpg"), progress.recent.map { it.name })
    }

    @Test
    fun onlyTheLastTwelveAreKept() {
        var progress = Progress()
        for (i in 1..20) progress = progress.withRecent(photo("p$i.jpg"))
        assertEquals(RECENT_MAX, progress.recent.size)
        assertEquals("p20.jpg", progress.recent.first().name)
        assertEquals("p9.jpg", progress.recent.last().name)
    }
}
