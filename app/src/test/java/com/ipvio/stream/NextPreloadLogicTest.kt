package com.ipvio.stream

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** T-686 (#584): when the next episode may be queued. */
class NextPreloadLogicTest {
    private fun due(
        enabled: Boolean = true, playWhenReady: Boolean = true, ready: Boolean = true, loading: Boolean = false,
        position: Long = 2_500_000L, buffered: Long = 2_600_000L, duration: Long = 2_600_000L,
    ) = NextPreloadLogic.due(enabled, playWhenReady, ready, loading, position, buffered, duration)

    @Test fun queuesWhenLoadedCompletelyNearTheEnd() {
        assertTrue(due())
        assertTrue(due(buffered = 2_600_000L - NextPreloadLogic.TOLERANCE_MS))
    }

    @Test fun neverWhileTheEpisodeStillLoads() {
        assertFalse(due(loading = true))
        assertFalse(due(buffered = 2_590_000L))
    }

    @Test fun notWhenOffPausedBufferingEarlyOrWithoutDuration() {
        assertFalse(due(enabled = false))
        assertFalse(due(playWhenReady = false))
        assertFalse(due(ready = false))
        assertFalse(due(position = 2_600_000L - NextPreloadLogic.WINDOW_MS - 1))
        assertFalse(due(duration = 0L))
        assertFalse(due(duration = Long.MIN_VALUE + 1))   // unknown (C.TIME_UNSET)
    }

    @Test fun onlyPlainAddressesOfTheSameHost() {
        val a = "http://host.example/series/u/p/1.mkv"
        assertTrue(NextPreloadLogic.allowed(a, "http://host.example/series/u/p/2.mkv"))
        assertFalse(NextPreloadLogic.allowed(a, a))
        assertFalse(NextPreloadLogic.allowed(a, StalkerLogic.itemUrl(1, "efile", "x")))
        assertFalse(NextPreloadLogic.allowed(a, "http://other.example/series/u/p/2.mkv"))
        assertFalse(NextPreloadLogic.allowed(a, "http://host.example/2.mkv|User-Agent=x"))
    }

    @Test fun encryptedEpisodesOpenTheUsualWay() {   // T-680: the key is attached when the stream is opened
        val key = "0123456789abcdef0123456789abcdef"
        val a = "http://host.example/series/1.mpd"
        val b = "http://host.example/series/2.mpd"
        val drm = "|" + ClearKeyLogic.params(ClearKeyLogic.Config(listOf(ClearKeyLogic.Key(key, key)), null, emptyMap()))
        assertTrue(NextPreloadLogic.allowed(a, b))
        assertFalse(NextPreloadLogic.allowed(a, b + drm))
        assertFalse(NextPreloadLogic.allowed(a + drm, b))
    }
}
