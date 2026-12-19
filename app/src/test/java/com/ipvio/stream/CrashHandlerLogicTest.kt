package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.concurrent.CountDownLatch
import java.util.concurrent.atomic.AtomicInteger

class CrashHandlerLogicTest {
    @Test fun installer_runs_only_for_the_first_call() {
        val gate = InstallOnce()
        var n = 0
        assertTrue(gate.runOnce { n++ })
        assertFalse(gate.runOnce { n++ })
        assertFalse(gate.runOnce { n++ })
        assertEquals(1, n)
    }

    @Test fun failed_installer_can_be_tried_again() {
        val gate = InstallOnce()
        var n = 0
        try { gate.runOnce { n++; error("boom") } } catch (_: IllegalStateException) {}
        assertTrue(gate.runOnce { n++ })
        assertEquals(2, n)
    }

    @Test fun parallel_calls_install_once() {
        val gate = InstallOnce()
        val n = AtomicInteger()
        val start = CountDownLatch(1)
        val ts = (1..8).map { Thread { start.await(); gate.runOnce { n.incrementAndGet() } }.also { it.start() } }
        start.countDown()
        ts.forEach { it.join() }
        assertEquals(1, n.get())
    }
}
