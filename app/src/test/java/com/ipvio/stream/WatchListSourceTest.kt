package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/** T-701 (B-1111): saving writes the whole word list, so every change has to read the stored words first. */
class WatchListSourceTest {
    private val source = listOf("src/main/java/com/ipvio/stream", "app/src/main/java/com/ipvio/stream")
        .map(::File).first { it.isDirectory }.let { File(it, "WatchList.kt").readText() }

    @Test fun everyChangeReadsTheStoredWordsFirst() {
        val functions = Regex("""\n    fun (\w+)\(c: Context.*?(?=\n    (?:/\*\*|//|fun|private|suspend)|\n})""", RegexOption.DOT_MATCHES_ALL)
            .findAll(source).filter { "save(c)" in it.value }.toList()
        assertEquals(setOf("add", "remove", "setHours", "setInDesc"), functions.map { it.groupValues[1] }.toSet())
        for (f in functions) assertTrue(f.groupValues[1], f.value.indexOf("init(c)") in 0 until f.value.indexOf("save(c)"))
    }
}
