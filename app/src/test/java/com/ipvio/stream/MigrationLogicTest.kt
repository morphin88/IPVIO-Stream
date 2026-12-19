package com.ipvio.stream

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** R-02 to R-08: rules of the background database migration. */
class MigrationLogicTest {
    @Test fun userAction_stopsARunningMigrationThatHoldsTheLock() {
        assertTrue(MigrationLogic.userLoadStopsMigration(running = true, lockHeld = true))
    }

    @Test fun userAction_neverStopsARealLoad() {
        assertFalse(MigrationLogic.userLoadStopsMigration(running = false, lockHeld = true))
    }

    @Test fun userAction_nothingToStopWhenIdle() {
        assertFalse(MigrationLogic.userLoadStopsMigration(running = false, lockHeld = false))
        assertFalse(MigrationLogic.userLoadStopsMigration(running = true, lockHeld = false))
    }

    @Test fun databaseFailure_normalLoadFallsBackToMemory() {
        assertTrue(MigrationLogic.dbFailureFallsBack(memoryFallback = true))
    }

    @Test fun databaseFailure_migrationDoesNotParseAgainInMemory() {
        assertFalse(MigrationLogic.dbFailureFallsBack(memoryFallback = false))
    }

    @Test fun cachesAreFreedForAReloadThatShowsAList() {
        assertTrue(MigrationLogic.releaseCachesBeforeBuild(useDb = true, shownBytes = 1_000L, migration = false))
    }

    @Test fun cachesAreKeptDuringTheMigration() {
        assertFalse(MigrationLogic.releaseCachesBeforeBuild(useDb = true, shownBytes = 1_000L, migration = true))
    }

    @Test fun cachesAreNotFreedWithoutADatabaseOrWithoutAShownList() {
        assertFalse(MigrationLogic.releaseCachesBeforeBuild(useDb = false, shownBytes = 1_000L, migration = false))
        assertFalse(MigrationLogic.releaseCachesBeforeBuild(useDb = true, shownBytes = 0L, migration = false))
    }

    @Test fun aQuarterWindowIsNotStoredByAMigration() {
        assertFalse(MigrationLogic.mayStoreWindow(quarter = true))
    }

    @Test fun aWholeWindowIsStoredByAMigration() {
        assertTrue(MigrationLogic.mayStoreWindow(quarter = false))
    }
}
