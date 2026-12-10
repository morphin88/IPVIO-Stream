package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ManualWatchedLogicTest {
    private fun k(s: Int, e: Int) = ResumeLogic.key(s, e)
    private val order = listOf(k(1, 1), k(1, 2), k(1, 3), k(2, 1), k(2, 2))

    @Test fun nextEpisodeIsOfferedWhenOneEpisodeIsMarked() =
        assertEquals(k(1, 2), ManualWatchedLogic.nextUnseen(order, k(1, 1), setOf(k(1, 1))))

    @Test fun watchedEpisodesAreSkipped() =
        assertEquals(k(2, 1), ManualWatchedLogic.nextUnseen(order, k(1, 1), setOf(k(1, 1), k(1, 2), k(1, 3))))

    @Test fun nextSeasonIsOfferedWhenASeasonIsMarked() =
        assertEquals(k(2, 1), ManualWatchedLogic.nextUnseen(order, k(1, 2), setOf(k(1, 1), k(1, 2), k(1, 3))))

    @Test fun nothingIsOfferedWhenTheWholeSeriesIsMarked() =
        assertNull(ManualWatchedLogic.nextUnseen(order, k(1, 2), order.toSet()))

    @Test fun nothingIsOfferedAfterTheLastEpisode() =
        assertNull(ManualWatchedLogic.nextUnseen(order, k(2, 2), setOf(k(2, 2))))

    @Test fun unknownResumeEpisodeGivesNothing() =
        assertNull(ManualWatchedLogic.nextUnseen(order, k(9, 9), emptySet()))

    @Test fun earlierUnwatchedEpisodesAreNotOffered() =
        assertEquals(k(1, 3), ManualWatchedLogic.nextUnseen(order, k(1, 2), setOf(k(1, 2))))
}
