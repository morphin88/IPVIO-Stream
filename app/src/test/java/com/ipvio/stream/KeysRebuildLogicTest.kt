package com.ipvio.stream

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.io.IOException
import java.util.concurrent.CyclicBarrier
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicReference
import java.util.concurrent.locks.ReentrantReadWriteLock
import kotlin.concurrent.read
import kotlin.concurrent.thread
import kotlin.concurrent.write

/**
 * T-570: a search makes the key file of the shown database again while a load writes the next database of the same playlist.
 * Both files must be exactly what they are when nothing else runs. The load is played by the calls of [CatalogWriter]
 * (clean-up at the start, one key per title, finish, rename); SQLite is not part of a JVM test.
 */
class KeysRebuildLogicTest {
    @get:Rule val folder = TemporaryFolder()

    private val keys: File get() = File(folder.root, "pl_-12.keys")
    private fun names() = folder.root.list()!!.sorted()

    /** Kind code, row number, title. */
    private fun titles(n: Int, word: String) = List(n) { i -> Triple(if (i % 4 == 0) 2 else 1, i + 1, "$word title number $i") }
    private val old = titles(6_000, "Old")
    private val new = titles(6_500, "New")

    /** The bytes of a key file written with nothing else running. */
    private fun alone(titles: List<Triple<Int, Int, String>>, stamp: Long): ByteArray {
        val f = File(folder.newFolder(), "pl_1.keys")
        val w = SearchKeysLogic.Writer(f)
        for ((k, r, t) in titles) w.add(k, r, t)
        w.finish(stamp)
        return f.readBytes().also { f.parentFile!!.deleteRecursively() }
    }

    /** What [CatalogWriter] does with the key file. */
    private inner class Load {
        private val tmp = SearchKeysLogic.loadTmp(keys)
        private val w: SearchKeysLogic.Writer
        init {
            for (f in SearchKeysLogic.Writer.filesOf(tmp)) f.delete()
            w = SearchKeysLogic.Writer(tmp)
        }
        fun add(part: List<Triple<Int, Int, String>>) { for ((k, r, t) in part) w.add(k, r, t) }
        fun finish(stamp: Long) = w.finish(stamp)
        fun place() = assertTrue(tmp.renameTo(keys))
        fun bytes(): ByteArray = tmp.readBytes()
    }

    private val errors = ArrayList<Exception>()

    private fun rebuild(
        titles: List<Triple<Int, Int, String>>, stamp: Long, whileOpen: (() -> Boolean) -> Boolean = { it() }, at: (Int) -> Unit = {}
    ): Boolean = KeysRebuildLogic.rebuild(
        keys, stamp,
        titles = { add -> titles.forEachIndexed { i, (k, r, t) -> at(i); add(k, r, t) } },
        whileOpen = whileOpen,
        failed = { synchronized(errors) { errors.add(it) } }
    )

    @Test
    fun aSearchRebuildsTheKeysWhileALoadIsWriting() {
        val load = Load()
        load.add(new.take(3_000))
        assertTrue(rebuild(old, 1L))
        assertArrayEquals(alone(old, 1L), keys.readBytes())
        load.add(new.drop(3_000))
        load.finish(2L)
        assertArrayEquals(alone(new, 2L), load.bytes())
        load.place()
        assertEquals(listOf("pl_-12.keys"), names())
    }

    @Test
    fun aLoadStartsAndEndsWhileASearchRebuildsTheKeys() {
        val made = AtomicReference<ByteArray>()
        val ok = rebuild(old, 1L) { i ->
            if (i == 3_000) { val load = Load(); load.add(new); load.finish(2L); made.set(load.bytes()) }
        }
        assertTrue(ok)
        assertEquals(emptyList<Exception>(), errors)
        assertArrayEquals(alone(new, 2L), made.get())
        assertArrayEquals(alone(old, 1L), keys.readBytes())
    }

    @Test
    fun bothAtTheSameTimeInTwoThreads() {
        val wantOld = alone(old, 1L)
        val wantNew = alone(new, 2L)
        repeat(40) { round ->
            keys.delete()
            val start = CyclicBarrier(2)
            val failure = AtomicReference<Throwable>()
            val ok = AtomicReference(false)
            val search = thread { start.await(); runCatching { ok.set(rebuild(old, 1L)) }.onFailure { failure.set(it) } }
            start.await()
            val load = Load()
            load.add(new)
            load.finish(2L)
            search.join()
            assertEquals("round $round", null, failure.get())
            assertTrue("round $round: $errors", ok.get())
            assertArrayEquals("round $round", wantOld, keys.readBytes())
            assertArrayEquals("round $round", wantNew, load.bytes())
        }
    }

    /** The load closes the old database, then puts its files in place: a rebuild that ends later must not undo that. */
    @Test
    fun aRebuildThatEndsAfterTheLoadLeavesTheNewKeys() {
        val lock = ReentrantReadWriteLock()
        var closed = false
        val inPlace = { put: () -> Boolean ->
            // between the last title and the rename: the load ends
            lock.write { closed = true }
            Load().run { add(new); finish(2L); place() }
            lock.read { !closed && put() }
        }
        assertFalse(rebuild(old, 1L, inPlace))
        assertArrayEquals(alone(new, 2L), keys.readBytes())
        assertEquals(listOf("pl_-12.keys"), names())
    }

    @Test
    fun aFailedRebuildLeavesNothingBehindAndKeepsTheLoadsFiles() {
        val load = Load()
        load.add(new.take(10))
        val before = names()
        assertFalse(rebuild(old, 1L) { if (it == 5_000) throw IOException("no space") })
        assertEquals("no space", errors.single().message)
        assertEquals(before, names())
        load.add(new.drop(10))
        load.finish(2L)
        assertArrayEquals(alone(new, 2L), load.bytes())
    }

    @Test
    fun oneRebuildAtATimeAndTheSecondUsesTheFileOfTheFirst() {
        val running = AtomicInteger()
        val most = AtomicInteger()
        val reads = AtomicInteger()
        val good = AtomicInteger()
        List(4) {
            thread {
                val ok = KeysRebuildLogic.rebuild(
                    keys, 1L,
                    titles = { add ->
                        reads.incrementAndGet()
                        most.accumulateAndGet(running.incrementAndGet()) { a, b -> maxOf(a, b) }
                        for ((k, r, t) in old) add(k, r, t)
                        Thread.sleep(20)
                        running.decrementAndGet()
                    },
                    whileOpen = { it() }, failed = {}
                )
                if (ok) good.incrementAndGet()
            }
        }.forEach { it.join() }
        assertEquals(4, good.get())
        assertEquals(1, most.get())
        assertEquals(1, reads.get())
        assertArrayEquals(alone(old, 1L), keys.readBytes())
    }

    @Test
    fun afterAFailedRebuildTheNextSearchesDoNotTryAgain() {
        assertTrue(KeysRebuildLogic.mayTry(null, 0L))
        assertFalse(KeysRebuildLogic.mayTry(1_000L, 1_000L))
        assertFalse(KeysRebuildLogic.mayTry(1_000L, 1_000L + KeysRebuildLogic.RETRY_MS - 1))
        assertTrue(KeysRebuildLogic.mayTry(1_000L, 1_000L + KeysRebuildLogic.RETRY_MS))
    }

    /** Every name both writers use is known to the clean-up after two days and to the deletion of a playlist. */
    @Test
    fun theCleanUpKnowsEveryTemporaryName() {
        val seen = HashSet<String>()
        val load = Load()
        assertTrue(rebuild(old, 1L, whileOpen = { seen.addAll(names()); it() }) { if (it == 10) seen.addAll(names()) })
        load.finish(2L)
        seen.addAll(names() - keys.name)
        assertEquals(6, seen.size)   // three files each, no name used by both
        val tmp = File(keys.path + ".tmp")   // as PlaylistStore.deleteFiles builds it
        val deleted = (SearchKeysLogic.Writer.partsOf(tmp) + tmp).map { it.name }.toSet()
        for (n in seen) {
            assertTrue(n, StoredFileLogic.isLeftover(n))
            assertTrue(n, n in deleted)
        }
        assertFalse(keys.name in deleted)
    }

    /** More bytes in a part file than this writer wrote (a second writer on the same file) is an error, not a wrong key file. */
    @Test
    fun aPartFileWithForeignTextIsRefused() {
        val out = SearchKeysLogic.loadTmp(keys)
        val w = SearchKeysLogic.Writer(out)
        for ((k, r, t) in new) w.add(k, r, t)
        SearchKeysLogic.Writer.filesOf(out)[1].appendText("foreign title\n".repeat(20_000))   // longer than what the writer still adds
        val e = runCatching { w.finish(2L) }.exceptionOrNull()
        assertNotNull(e)
        w.abort()
        assertEquals(emptyList<String>(), names())
    }
}
