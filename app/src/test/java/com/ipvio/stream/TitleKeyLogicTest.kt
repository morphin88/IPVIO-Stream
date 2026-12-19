package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class TitleKeyLogicTest {
    @Test fun providerIdGivesMovieAndSeriesKeys() {
        assertEquals("movie:238", TitleKeyLogic.tmdbKeyOf(false, 238))
        assertEquals("tv:1396", TitleKeyLogic.tmdbKeyOf(true, 1396))
    }

    @Test fun keyFormatEqualsTheTopRatedKey() {
        assertEquals(TopRatedLogic.tmdbKey(5, false), TitleKeyLogic.providerKey(false, 5))
        assertEquals(TopRatedLogic.tmdbKey(5, true), TitleKeyLogic.providerKey(true, 5))
    }

    @Test fun noProviderIdGivesNoTmdbKey() {
        assertNull(TitleKeyLogic.tmdbKeyOf(false, 0))
        assertNull(TitleKeyLogic.tmdbKeyOf(true, -1))
    }

    @Test fun cachedIdIsNotTrustedYet() {
        assertEquals(0, TitleKeyLogic.trustedCachedId(238, true))
        assertNull(TitleKeyLogic.tmdbKeyOf(false, 0, 238, true))
    }

    @Test fun providerIdWinsOverTheCachedId() {
        assertEquals("movie:11", TitleKeyLogic.tmdbKeyOf(false, 11, 238, true))
    }

    @Test fun identityFallsBackToTheTitleKey() {
        assertEquals("MOVIE|der pate|1972", TitleKeyLogic.identity(false, 0, 0, false, "MOVIE|der pate|1972"))
        assertEquals("movie:238", TitleKeyLogic.identity(false, 238, 0, false, "MOVIE|der pate|1972"))
    }
}
