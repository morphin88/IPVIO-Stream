package com.ipvio.stream

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.io.IOException
import java.util.zip.GZIPInputStream
import java.util.zip.GZIPOutputStream

/**
 * T-581 (S5-03): a damaged playlist database is built again once from the stored whole list. SQLite needs a device, so a text file
 * stands in for the database; lock, parser, stored list, waiting and the order of the steps are the real ones.
 */
class DamagedDbLogicTest {
    @get:Rule val dir = TemporaryFolder()

    private lateinit var db: File
    private lateinit var gz: File
    private val files = DamagedDbLogic.Files()
    private val lock = LoadLock()
    private var tried = false
    private var builds = 0
    private var loading = 0
    private var playing = 0
    private var shown = true
    private var storage = true
    private var fail: Exception? = null
    private val list = "#EXTM3U\n" + (1..50).joinToString("\n") { "#EXTINF:-1 group-title=\"Movies\",Title $it (2020)\nhttp://h/movie/u/p/$it.mkv" }

    @Before fun files() {
        db = File(dir.root, "pl_1.db").apply { writeText("damaged") }
        gz = File(dir.root, "pl_1.m3u.gz")
        GZIPOutputStream(gz.outputStream()).bufferedWriter().use { it.write(list) }
    }

    private fun usable() = db.exists() && !files.has(db)

    /** What `PlaylistStore.repairDb` does, with the text file as database. */
    private suspend fun repair() = DamagedDbLogic.repair(
        ready = { loading <= 0 && playing <= 0 },
        pause = { loading--; playing-- },
        take = { lock.tryTake(LoadLockLogic.Owner.MIGRATION) },
        give = { lock.give() },
        due = { DamagedDbLogic.due(usable(), shown, gz.exists(), storage, tried) },
        build = {
            tried = true; builds++
            assertTrue("the damaged file stays until the new one is complete", db.exists())
            val titles = GZIPInputStream(gz.inputStream()).reader().use { M3uParser.parseStream(it) }.items
            fail?.let { throw it }
            val tmp = File(dir.root, "pl_1.db.tmp").apply { writeText(titles.joinToString("\n") { it.title }); setLastModified(db.lastModified() + 5_000) }
            tmp.renameTo(db)
        },
        clear = { assertTrue(lock.isLocked); if (files.has(db)) db.delete() }
    )

    @Test fun builtAgainFromTheStoredList() = runBlocking {
        val before = gz.readBytes()
        assertTrue(files.note(db))
        assertTrue(repair())
        assertTrue(usable())
        assertEquals((1..50).map { "Title $it" }, db.readLines().map { it.substringBefore(" (") })
        assertArrayEquals(before, gz.readBytes())
        assertFalse(lock.isLocked)
    }

    @Test fun aFailedOrStoppedBuildLeavesTheStoredListAndNoDatabase() = runBlocking {
        for (e in listOf(IOException("full"), CancellationException("stopped"))) {
            files(); tried = false; fail = e
            val before = gz.readBytes()
            assertTrue(files.note(db))
            assertTrue(runCatching { repair() }.exceptionOrNull() === e)
            assertFalse("the next start finds no database and builds it", db.exists())
            assertArrayEquals(before, gz.readBytes())
            assertFalse(lock.isLocked)
            db.delete()
        }
    }

    @Test fun oneTryPerRun() = runBlocking {
        assertTrue(files.note(db))
        assertFalse("many reads fail at once, one report", files.note(db))
        assertTrue(repair())
        assertTrue("the new file is damaged too", files.note(db))
        assertFalse(repair())
        assertEquals(1, builds)
        assertFalse(db.exists())
        assertFalse("no file, nothing to report", files.note(db))
    }

    @Test fun waitsForALoadAndForThePlayer() = runBlocking {
        assertTrue(files.note(db))
        loading = 3; playing = 5
        assertTrue(repair())
        assertEquals(0, playing)
    }

    @Test fun aLoadThatWroteANewDatabaseIsLeftAlone() = runBlocking {
        assertTrue(files.note(db))
        db.writeText("new"); db.setLastModified(System.currentTimeMillis() + 60_000)
        assertFalse(repair())
        assertEquals("new", db.readText())
        assertEquals(0, builds)
    }

    @Test fun nothingIsBuiltWithoutStoredListStorageOrWhenNotShown() = runBlocking {
        assertTrue(files.note(db)); storage = false
        assertFalse(repair())
        assertFalse(db.exists())
        files(); db.setLastModified(1_000_000_000_000); assertTrue(files.note(db)); storage = true; shown = false
        assertFalse(repair())
        files(); db.setLastModified(1_100_000_000_000); assertTrue(files.note(db)); shown = true; gz.delete()
        assertFalse(repair())
        assertEquals(0, builds)
    }
}
