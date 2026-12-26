package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.IOException
import java.net.Socket

class PhoneServerLogicTest {
    private val served = ArrayList<Int>()
    private val closed = ArrayList<Int>()
    private val held = ArrayList<() -> Unit>()
    private var pauses = 0

    /** [steps]: a number = a connection, null = accept fails; the server is stopped behind the last one. */
    private fun server(steps: List<Int?>, limit: Int = 32, spawn: (() -> Unit) -> Unit = { it() }): PhoneServerLogic<Int> {
        var at = 0
        return PhoneServerLogic(
            accept = { steps[at++] ?: throw IOException("accept") }, close = { closed.add(it) }, serve = { served.add(it) },
            stopped = { at >= steps.size }, limit = limit, pause = { pauses++ }, spawn = spawn
        )
    }

    @Test fun aFailedAcceptDoesNotEndTheServer() {
        assertTrue(server(listOf(1, null, null, 2, 3)).run())
        assertEquals(listOf(1, 2, 3), served)
        assertEquals(2, pauses)
    }

    @Test fun itGivesUpAndSaysSoWhenNoConnectionCanBeTakenAnyMore() {
        assertFalse(server(List(1000) { null }).run())
        assertEquals(PhoneServerLogic.MAX_FAILS - 1, pauses)
    }

    @Test fun aThreadThatCannotBeStartedClosesOnlyThatConnection() {
        var n = 0
        assertTrue(server(listOf(1, 2, 3), limit = 1) { f -> if (++n == 2) throw OutOfMemoryError("pthread_create") else f() }.run())
        assertEquals(listOf(1, 3), served)      // 3 got the place that 2 gave back
        assertEquals(listOf(1, 2, 3), closed)
    }

    @Test fun connectionsOverTheLimitAreClosedAndAFinishedOneMakesRoom() {
        assertTrue(server(listOf(1, 2, 3), limit = 2) { held.add(it) }.run())
        assertEquals(listOf(3), closed)
        held.forEach { it() }
        assertEquals(listOf(1, 2), served)
        assertEquals(listOf(3, 1, 2), closed)
    }

    @Test fun aFailingAnswerGivesItsPlaceBack() {
        var left = 3
        val s = PhoneServerLogic(accept = { left--; 1 }, close = { closed.add(it) }, serve = { served.add(it); error("answer") },
            stopped = { left == 0 }, limit = 1, pause = { }, spawn = { it() })
        assertTrue(s.run())
        assertEquals(3, served.size)
    }

    /** The real server: more idle connections than places, then a phone comes after they have gone. */
    @Test fun theServerAnswersAgainAfterTooManyIdleConnections() {
        val pi = PhoneImport { }
        assertTrue(pi.start())
        try {
            val idle = List(PhoneServerLogic.LIMIT + 8) { Socket("127.0.0.1", pi.port) }
            idle.forEach { it.close() }
            var answer = ""
            for (i in 1..50) {
                answer = runCatching {
                    Socket("127.0.0.1", pi.port).use { s ->
                        s.getOutputStream().write("GET / HTTP/1.1\r\nHost: x\r\n\r\n".toByteArray())
                        s.getInputStream().readBytes().toString(Charsets.UTF_8)
                    }
                }.getOrDefault("")
                if (answer.isNotEmpty()) break
                Thread.sleep(100)
            }
            assertTrue(answer.startsWith("HTTP/1.1 200"))
        } finally { pi.stop() }
    }
}
