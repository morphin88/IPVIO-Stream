package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit

/** T-232: the sports channel list is computed once per live list and no caller ever waits for another thread. */
class SportWatchLogicTest {
    @Test fun nothingBeforeTheFirstResult() = assertNull(SigOnce<List<String>>().peek(1))

    @Test fun onlyOneClaimPerSignature() {
        val s = SigOnce<List<String>>()
        assertTrue(s.claim(7))
        assertFalse(s.claim(7))   // the UI asking again does not start a second job
        assertTrue(s.claim(8))    // a new list starts its own job
    }

    @Test fun publishedResultIsReturnedForItsSignatureOnly() {
        val s = SigOnce<List<String>>()
        val r = listOf("DAZN 1", "Eurosport 2")
        s.claim(7)
        s.publish(7, r)
        assertSame(r, s.peek(7))
        assertNull(s.peek(8))
        assertFalse(s.claim(7))   // already there: nothing to compute
    }

    @Test fun newListReplacesTheOldResult() {
        val s = SigOnce<List<String>>()
        s.publish(1, listOf("a"))
        assertTrue(s.claim(2))
        s.publish(2, listOf("b"))
        assertNull(s.peek(1))
        assertEquals(listOf("b"), s.peek(2))
    }

    @Test fun releaseAfterAFailureAllowsANewTry() {
        val s = SigOnce<List<String>>()
        assertTrue(s.claim(3))
        s.release(3)
        assertTrue(s.claim(3))
    }

    @Test fun peekDoesNotWaitWhileAnotherThreadComputes() {
        val s = SigOnce<List<String>>()
        val started = CountDownLatch(1)
        val finish = CountDownLatch(1)
        assertTrue(s.claim(5))
        val t = Thread {
            started.countDown()
            finish.await(5, TimeUnit.SECONDS)   // a slow filter over a very large list
            s.publish(5, listOf("Sky Sport"))
        }
        t.start()
        started.await(5, TimeUnit.SECONDS)
        val before = System.nanoTime()
        assertNull(s.peek(5))
        assertFalse(s.claim(5))
        assertTrue(System.nanoTime() - before < TimeUnit.SECONDS.toNanos(1))
        finish.countDown()
        t.join(5_000)
        assertEquals(listOf("Sky Sport"), s.peek(5))
    }

    @Test fun signatureMatchesTheFormerFormula() = assertEquals(1234 * 31 + 56_590, SigOnce.sigOf(1234, 56_590))

    // --- T-322 step B: guide scan stored per list and guide load ---

    @Test fun guideScanIsReusedForTheSameListAndGuideWithinThirtyMinutes() {
        val sig = GuideScanLogic.sig(7, 56_590, 900, 3)
        assertTrue(GuideScanLogic.reuse(sig, 1_000, sig, 1_000))
        assertTrue(GuideScanLogic.reuse(sig, 1_000, sig, 1_000 + GuideScanLogic.RESCAN_MS - 1))
        assertFalse(GuideScanLogic.reuse(sig, 1_000, sig, 1_000 + GuideScanLogic.RESCAN_MS))
        assertFalse(GuideScanLogic.reuse(sig, 1_000, sig, 999))   // clock went back
        assertFalse(GuideScanLogic.reuse(null, 1_000, sig, 1_000))
    }

    @Test fun anotherListOrGuideLoadMeansANewScan() {
        val sig = GuideScanLogic.sig(7, 56_590, 900, 3)
        assertNotEquals(sig, GuideScanLogic.sig(8, 56_590, 900, 3))
        assertNotEquals(sig, GuideScanLogic.sig(7, 56_591, 900, 3))
        assertNotEquals(sig, GuideScanLogic.sig(7, 56_590, 901, 3))
        assertNotEquals(sig, GuideScanLogic.sig(7, 56_590, 900, 4))
        assertFalse(GuideScanLogic.reuse(sig, 1_000, GuideScanLogic.sig(7, 56_590, 900, 4), 1_000))
    }

    @Test fun sameListComparesInOrder() {
        val eq: (String, String) -> Boolean = { a, b -> a == b }
        assertTrue(GuideScanLogic.sameList(listOf("a", "b"), listOf("a", "b"), eq))
        assertTrue(GuideScanLogic.sameList(emptyList(), emptyList(), eq))
        assertFalse(GuideScanLogic.sameList(listOf("a", "b"), listOf("b", "a"), eq))
        assertFalse(GuideScanLogic.sameList(listOf("a"), listOf("a", "b"), eq))
    }
}
