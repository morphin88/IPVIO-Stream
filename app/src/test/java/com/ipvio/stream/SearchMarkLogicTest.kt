package com.ipvio.stream

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** T-583: a portal search that is cancelled does not count as done; one that ends keeps its mark. */
class SearchMarkLogicTest {
    private val done = hashSetOf("star")

    @Test fun aCancelledSearch_mayRunAgain() = runBlocking {
        val inside = CompletableDeferred<Unit>()
        val job = launch { SearchMarkLogic.marked({ done.remove("star") }) { inside.complete(Unit); awaitCancellation() } }
        inside.await()
        assertTrue("star" in done)
        job.cancelAndJoin()
        assertFalse("star" in done)
    }

    @Test fun aFailedSearch_mayRunAgain() = runBlocking {
        runCatching { SearchMarkLogic.marked<Int>({ done.remove("star") }) { error("no answer") } }
        assertFalse("star" in done)
    }

    @Test fun aFinishedSearch_isNotRepeated() = runBlocking {
        assertEquals(7, SearchMarkLogic.marked({ done.remove("star") }) { 7 })
        assertTrue("star" in done)
    }

    /** The search itself needs Android: that it uses the mark, and stops when Search is left, is read from the code. */
    @Test fun thePortalSearchUsesIt() {
        val find = java.io.File("src/main/java/com/ipvio/stream/StalkerFind.kt").takeIf { it.exists() }?.readText() ?: error("source not found")
        assertTrue(find.contains("return SearchMarkLogic.marked({ synchronized(lock) { done.remove(\"s|\$u|\$lower\") } })"))
        assertTrue(find.contains("{ latest == lower && job.isActive }"))
    }
}
