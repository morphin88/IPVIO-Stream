package com.ipvio.stream

import com.ipvio.stream.TraktSignInLogic.Failure
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.concurrent.CountDownLatch
import kotlin.concurrent.thread

/** T-562: being offline is no refusal, and a running sync never brings a removed sign-in back. */
class TraktSignInLogicTest {
    private val slot = TraktSignInLogic.Slot()
    @Volatile private var stored: String? = "first"
    private fun renew(expected: String, next: String) = slot.replace(expected, { stored }) { stored = next }

    @Test fun offlineIsNoRefusal() {
        assertEquals(Failure.UNREACHABLE, TraktSignInLogic.failure(null, same = true))
    }

    @Test fun onlyBadRequestAndUnauthorizedAreARefusal() {
        for (code in listOf(400, 401)) assertEquals(Failure.REFUSED, TraktSignInLogic.failure(code, same = true))
        // 200: an answer without usable tokens
        for (code in listOf(200, 403, 404, 408, 423, 429, 500, 502, 503, 520)) assertEquals("HTTP $code", Failure.UNREACHABLE, TraktSignInLogic.failure(code, same = true))
    }

    @Test fun aRemovedOrReplacedSignInIsNeitherRefusedNorUnreachable() {
        for (code in listOf(null, 200, 400, 401, 503)) assertEquals(Failure.CHANGED, TraktSignInLogic.failure(code, same = false))
    }

    @Test fun renewalReplacesTheSignInItStartedWith() {
        assertTrue(renew("first", "second"))
        assertEquals("second", stored)
    }

    @Test fun renewalDoesNotBringBackARemovedSignIn() {
        slot.set { stored = null; true }
        assertFalse(renew("first", "second"))
        assertNull(stored)
    }

    @Test fun renewalDoesNotOverwriteANewSignIn() {
        slot.set { stored = "other account"; true }
        assertFalse(renew("first", "second"))
        assertEquals("other account", stored)
    }

    @Test fun aSecondRenewalStartsFromTheFirstOne() {
        assertTrue(renew("first", "second"))
        assertFalse(renew("first", "third"))
        assertTrue(renew("second", "third"))
        assertEquals("third", stored)
    }

    @Test fun removalAtTheSameMomentAlwaysWins() {
        repeat(200) {
            stored = "first"
            val go = CountDownLatch(1)
            val sync = thread { go.await(); renew("first", "second") }
            val button = thread { go.await(); slot.set { stored = null; true } }
            go.countDown()
            sync.join(); button.join()
            assertNull(stored)
        }
    }
}
