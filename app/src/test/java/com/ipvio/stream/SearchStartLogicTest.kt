package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** T-290: Search right after a cold start (database hits before the in-memory index). */
class SearchStartLogicTest {
    @Test fun searchOpensWithTheListOrWithAReadableDatabase() {
        assertTrue(SearchStartLogic.openAllowed(hasChannels = true, dbReady = false))
        assertTrue(SearchStartLogic.openAllowed(hasChannels = false, dbReady = true))
        assertTrue(SearchStartLogic.openAllowed(hasChannels = true, dbReady = true))
        assertFalse(SearchStartLogic.openAllowed(hasChannels = false, dbReady = false))
    }

    @Test fun memoryModeStillWaitsForTheIndex() {
        assertFalse(SearchStartLogic.canSearch(indexReady = false, dbReady = false))
        assertTrue(SearchStartLogic.canSearch(indexReady = true, dbReady = false))
    }

    @Test fun databaseModeSearchesBeforeTheIndexIsReady() {
        assertTrue(SearchStartLogic.canSearch(indexReady = false, dbReady = true))
        assertTrue(SearchStartLogic.canSearch(indexReady = true, dbReady = true))
    }

    @Test fun noPauseWhenOnlyTheIndexArrivedForTheShownQuery() {
        assertEquals(0L, SearchStartLogic.pauseMs("news", "news", 250))
        assertEquals(250L, SearchStartLogic.pauseMs("new", "news", 250))
        assertEquals(250L, SearchStartLogic.pauseMs("", "news", 250))
    }

    @Test fun withoutIndexAndWithoutDatabaseHitsTheSearchKeepsWaiting() {
        assertTrue(SearchStartLogic.waitsForIndex(indexReady = false, dbHitsRead = false))
        assertFalse(SearchStartLogic.waitsForIndex(indexReady = false, dbHitsRead = true))
        assertFalse(SearchStartLogic.waitsForIndex(indexReady = true, dbHitsRead = false))
    }
}
