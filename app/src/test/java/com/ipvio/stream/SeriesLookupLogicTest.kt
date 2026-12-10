package com.ipvio.stream

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** T-153: the player reads the series from the database when the in-memory list does not hold it. */
class SeriesLookupLogicTest {
    @Test fun episodeOfSeriesMissingInMemoryNeedsLookup() =
        assertTrue(SeriesLookupLogic.needsDatabaseLookup(foundInMemory = false, live = false, archive = false, season = 1, episode = 3))

    @Test fun episodeZeroOfSeasonOneNeedsLookup() =
        assertTrue(SeriesLookupLogic.needsDatabaseLookup(false, false, false, season = 1, episode = 0))

    @Test fun seasonZeroSpecialNeedsLookup() =
        assertTrue(SeriesLookupLogic.needsDatabaseLookup(false, false, false, season = 0, episode = 2))

    @Test fun seriesFoundInMemoryNeedsNoLookup() =
        assertFalse(SeriesLookupLogic.needsDatabaseLookup(true, false, false, 1, 3))

    @Test fun movieNeedsNoLookup() =
        assertFalse(SeriesLookupLogic.needsDatabaseLookup(false, false, false, 0, 0))

    @Test fun liveChannelNeedsNoLookup() =
        assertFalse(SeriesLookupLogic.needsDatabaseLookup(false, true, false, 0, 0))

    @Test fun catchUpNeedsNoLookup() =
        assertFalse(SeriesLookupLogic.needsDatabaseLookup(false, false, true, 1, 1))
}
