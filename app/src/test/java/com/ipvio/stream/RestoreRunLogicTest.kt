package com.ipvio.stream

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.asCoroutineDispatcher
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.util.Collections
import java.util.concurrent.CountDownLatch
import java.util.concurrent.Executors

/** T-560: a restore ends with the restart also when the page that started it is left meanwhile. */
class RestoreRunLogicTest {
    /** Stands for the main thread. */
    private val main = Executors.newSingleThreadExecutor().asCoroutineDispatcher()
    private val app = CoroutineScope(SupervisorJob() + main)
    private val log: MutableList<String> = Collections.synchronizedList(ArrayList())
    @Volatile private var front = true

    @After fun end() { app.cancel(); main.close() }

    private fun runner(againMs: Long = 60_000) = RestoreRunLogic(app, Dispatchers.IO, againMs, 5) { front }
    private fun page() = CoroutineScope(Job() + main)

    @Test fun `the restart comes after the page was left`() = runBlocking {
        val page = page(); val started = CompletableDeferred<Unit>(); val go = CountDownLatch(1); val restarted = CompletableDeferred<Unit>()
        val job = page.launch {
            runner().run({ started.complete(Unit); go.await(); 3 }) { log += "restart"; restarted.complete(Unit) }
            log += "page"
        }
        withTimeout(5_000) { started.await() }
        page.cancel()
        go.countDown()
        withTimeout(5_000) { restarted.await(); job.join() }
        assertEquals(listOf("restart"), log.toList())
    }

    @Test fun `a failed restore comes back to the open page and does not restart`() = runBlocking {
        for (err in listOf(Backup.ERR_INVALID, Backup.ERR_PASSPHRASE, Backup.ERR_SAFETY)) {
            var got = 0
            withTimeout(5_000) { page().launch { got = runner().run({ err }) { log += "restart" } }.join() }
            assertEquals(err, got)
        }
        assertTrue(log.isEmpty())
    }

    @Test fun `a failed restore of a page that was left says nothing`() = runBlocking {
        val r = runner(); val page = page(); val started = CompletableDeferred<Unit>(); val go = CountDownLatch(1)
        val job = page.launch { r.run({ started.complete(Unit); go.await(); -1 }) { log += "restart" }; log += "message" }
        withTimeout(5_000) { started.await() }
        page.cancel()
        go.countDown()
        withTimeout(5_000) { job.join(); r.run({ -1 }) {} }   // the second one waits for the end of the first
        assertTrue(log.isEmpty())
    }

    @Test fun `one restore at a time, the next only after a failed one`() = runBlocking {
        val r = runner(); val go = CountDownLatch(1); val restarted = CompletableDeferred<Unit>()
        val started = CompletableDeferred<Unit>()
        page().launch { r.run({ started.complete(Unit); go.await(); log += "one"; -1 }) {} }
        withTimeout(5_000) { started.await() }
        page().launch { r.run({ log += "two"; 1 }) { log += "restart"; restarted.complete(Unit) } }
        go.countDown()
        withTimeout(5_000) { restarted.await() }
        // The process is about to end: a third one must not start writing
        page().launch { r.run({ log += "three"; 1 }) {} }
        Thread.sleep(100)
        assertEquals(listOf("one", "two", "restart"), log.toList())
    }

    @Test fun `a refused restart is asked for again when the app is back in front`() = runBlocking {
        front = false
        val second = CompletableDeferred<Unit>()
        page().launch { runner(againMs = 20).run({ 1 }) { log += "restart"; if (log.size == 2) second.complete(Unit) } }
        Thread.sleep(200)
        assertEquals(1, log.size)
        assertFalse(second.isCompleted)
        front = true
        withTimeout(5_000) { second.await() }
    }

    /** Every restore of a page goes through [RestoreRunLogic]; the phone way restarts through a Handler, which no page can cancel. */
    @Test fun `no page restarts the app after a restore by itself`() {
        val dir = listOf("src/main/java/com/ipvio/stream", "app/src/main/java/com/ipvio/stream").map(::File).first { it.isDirectory }
        val calls = dir.listFiles()!!.filter { it.name != "Backup.kt" }.flatMap { f ->
            f.readLines().filter { "Profiles.restart(ctx, BackupFlowLogic.NOTE_" in it }.map { f.name to it }
        }
        assertEquals(9, calls.size)   // T-690: "Undo last applied changes" is one of them
        assertEquals(emptyList<Pair<String, String>>(), calls.filter { (_, l) -> "}) { Profiles.restart(" !in l && "postDelayed({ Profiles.restart(" !in l })
    }
}
