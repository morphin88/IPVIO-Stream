package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import java.io.IOException

/** R-14: a provider error of a streamed Xtream load goes to the caller; other failures keep the file path. */
class XtreamProviderErrorTest {
    @Test fun producerPlaylistErrorIsAProviderError() {
        assertTrue(XtreamPipe.isProviderError(PipeBroken(PlaylistError("Zugang abgelehnt."))))
        assertTrue(XtreamPipe.isProviderError(PipeBroken(PlaylistError("part missing", incomplete = true))))
    }

    @Test fun otherFailuresAreNotProviderErrors() {
        assertFalse(XtreamPipe.isProviderError(PipeBroken(IOException("reset"))))
        assertFalse(XtreamPipe.isProviderError(IOException("x")))
        // a PlaylistError raised on the consumer side (not through the pipe) keeps the file path
        assertFalse(XtreamPipe.isProviderError(PlaylistError("too big")))
        assertFalse(XtreamPipe.isProviderError(RuntimeException("x")))
    }

    @Test fun orNull_passesOnTheProducersPlaylistError() {
        val err = PlaylistError("Zugang abgelehnt.")
        var stopped = 0
        var noted = 0
        try {
            XtreamPipe.orNull(stop = { stopped++ }, cancelled = { false }, note = { noted++ }) { throw PipeBroken(err) }
            fail("expected the provider error")
        } catch (e: PlaylistError) {
            assertSame(err, e)
        }
        assertEquals(1, stopped)
        assertEquals(0, noted)
    }

    @Test fun orNull_ioFailureStillGivesNull() {
        var noted = 0
        val r = XtreamPipe.orNull(stop = {}, cancelled = { false }, note = { noted++ }) { throw PipeBroken(IOException("reset")); 1 }
        assertEquals(null, r)
        assertEquals(1, noted)
    }

    @Test fun orNull_cancelWinsOverAProviderError() {
        try {
            XtreamPipe.orNull(stop = {}, cancelled = { true }, note = {}) { throw PipeBroken(PlaylistError("x")) }
            fail("expected a cancel")
        } catch (e: java.util.concurrent.CancellationException) {
            // the user's cancel is a cancel
        }
    }
}
