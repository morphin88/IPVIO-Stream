package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/** T-526: deleting a profile must clear every per-profile file, or the next profile with the same id inherits it. */
class ProfileScopedFilesTest {
    private val dir = listOf("src/main/java/com/ipvio/stream", "app/src/main/java/com/ipvio/stream")
        .map(::File).first { it.isDirectory }
    private val sources = dir.listFiles { f -> f.name.endsWith(".kt") }!!.map { it.readText() }

    /** File names given to `Profiles.sp`: literals, `PREFS` of the same file and the names of the block layouts. */
    private fun perProfileFiles(): Set<String> {
        val out = HashSet<String>()
        val call = Regex("""Profiles\.sp\(\w+, ("(\w+)"|PREFS)\)""")
        val const = Regex("""const val PREFS = "(\w+)"""")
        val layout = Regex("""BlockLayout\("(\w+)"""")
        for (s in sources) {
            for (m in call.findAll(s)) out.add(m.groupValues[2].ifEmpty { const.find(s)!!.groupValues[1] })
            layout.findAll(s).forEach { out.add(it.groupValues[1]) }
        }
        return out
    }

    @Test
    fun everyPerProfileFileIsClearedWithTheProfile() {
        val block = File(dir, "Profiles.kt").readText().substringAfter("val SCOPED = listOf(").substringBefore("\n    )")
        val scoped = Regex(""""(\w+)"""").findAll(block).map { it.groupValues[1] }.toSet()
        val used = perProfileFiles()
        assertTrue(used.containsAll(listOf("ipvio_lib", "ipvio_hist", "ipvio_watch", "ipvio_audio", "ipvio_homelayout")))
        assertEquals(emptySet<String>(), used - scoped)
    }
}
