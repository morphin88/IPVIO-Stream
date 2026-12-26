package com.ipvio.stream

import org.junit.Assert.*
import org.junit.Test

class DownloadReleaseLogicTest {
    @Test fun everyPartIsReleasedEvenWhenOneFails() {
        val done = mutableListOf<String>()
        DownloadReleaseLogic.releaseAll(
            { done.add("manager") },
            { error("cache already released") },
            { done.add("threads") },
            { done.add("database") }
        )
        assertEquals(listOf("manager", "threads", "database"), done)
    }
}
