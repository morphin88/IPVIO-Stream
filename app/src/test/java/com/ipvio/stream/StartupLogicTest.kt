package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class StartupLogicTest {
    @Test fun delaysStayShort() {
        assertTrue(StartupLogic.CATCHUP_DELAY_MS in 1_000L..10_000L)
    }

    @Test fun startJobsKeepTheirOrder() {
        val o = StartupLogic.ORDER
        assertTrue(o.zipWithNext().all { (a, b) -> a < b })
    }

    @Test fun updateCheckNoLongerRunsWithTheSearchIndex() {
        assertTrue(StartupLogic.UPDATE_CHECK_DELAY_MS > StartupLogic.SEARCH_INDEX_DELAY_MS)
        assertTrue(StartupLogic.UPDATE_CHECK_DELAY_MS > DevicePerfLogic.GENRE_DELAY_MS)
    }

    @Test fun failedStartRefreshDoesNotCountAsDone() {
        assertFalse(StartupLogic.shouldMarkRefreshed(loadReturned = true, skipped = false, refreshError = "network"))
    }
    @Test fun successfulStartRefreshCountsAsDone() {
        assertTrue(StartupLogic.shouldMarkRefreshed(loadReturned = true, skipped = false, refreshError = null))
    }
    @Test fun skippedOrFailedLoadIsNeverMarked() {
        assertFalse(StartupLogic.shouldMarkRefreshed(loadReturned = true, skipped = true, refreshError = null))
        assertFalse(StartupLogic.shouldMarkRefreshed(loadReturned = false, skipped = false, refreshError = null))
    }

    // T-285a: a saved playlist shows the skeleton from the first frame, never "No channels yet"
    @Test fun savedPlaylistIsPendingFromTheFirstFrame() {
        assertTrue(StartupLogic.startupPending(hasSaved = true, resumeAdd = false))
    }
    @Test fun noPlaylistOrResumedAddIsNeverPending() {
        assertFalse(StartupLogic.startupPending(hasSaved = false, resumeAdd = false))
        assertFalse(StartupLogic.startupPending(hasSaved = true, resumeAdd = true))
    }
    @Test fun pendingStartWithEmptyListShowsSkeleton() {
        assertTrue(StartupLogic.showSkeleton(loading = false, startupPending = true, hasError = false, empty = true, computing = false))
    }
    @Test fun pendingStartWithListOnScreenShowsTheList() {
        assertFalse(StartupLogic.showSkeleton(loading = false, startupPending = true, hasError = false, empty = false, computing = false))
    }
    @Test fun pendingStartNeverHidesAnError() {
        assertFalse(StartupLogic.showSkeleton(loading = false, startupPending = true, hasError = true, empty = true, computing = false))
    }
    @Test fun afterTheStartEmptyListShowsTheEmptyState() {
        assertFalse(StartupLogic.showSkeleton(loading = false, startupPending = false, hasError = false, empty = true, computing = false))
    }
    @Test fun withoutPendingStartTheOldRuleHoldsForEveryCase() {
        for (loading in listOf(false, true)) for (error in listOf(false, true)) for (empty in listOf(false, true)) for (computing in listOf(false, true)) {
            assertEquals((loading && empty) || computing, StartupLogic.showSkeleton(loading, startupPending = false, hasError = error, empty = empty, computing = computing))
        }
    }
    @Test fun pendingStartWhileRowsAreComputedShowsSkeleton() {
        assertTrue(StartupLogic.showSkeleton(loading = false, startupPending = true, hasError = false, empty = false, computing = true))
    }
    @Test fun runningLoadWithAnErrorStillShowsSkeletonAsBefore() {
        assertTrue(StartupLogic.showSkeleton(loading = true, startupPending = true, hasError = true, empty = true, computing = false))
    }
    @Test fun runningLoadAndComputingKeepTheirOldRule() {
        assertTrue(StartupLogic.showSkeleton(loading = true, startupPending = false, hasError = false, empty = true, computing = false))
        assertTrue(StartupLogic.showSkeleton(loading = true, startupPending = false, hasError = true, empty = true, computing = false))
        assertFalse(StartupLogic.showSkeleton(loading = true, startupPending = false, hasError = false, empty = false, computing = false))
        assertTrue(StartupLogic.showSkeleton(loading = false, startupPending = false, hasError = false, empty = false, computing = true))
    }

    // T-285b: rows built from the empty list before the start-up load count as still computing
    @Test fun rowsBuiltFromTheEmptyListCountAsComputing() {
        assertTrue(StartupLogic.homeComputing(listEmpty = false, rowsEmpty = true))
    }
    @Test fun realRowsAreNotComputing() {
        assertFalse(StartupLogic.homeComputing(listEmpty = false, rowsEmpty = false))
    }
    @Test fun anEmptyListIsNotComputing() {
        assertFalse(StartupLogic.homeComputing(listEmpty = true, rowsEmpty = true))
    }
    @Test fun rowsBuiltFromTheEmptyListShowTheSkeletonAfterTheStart() {
        val computing = StartupLogic.homeComputing(listEmpty = false, rowsEmpty = true)
        assertTrue(StartupLogic.showSkeleton(loading = false, startupPending = false, hasError = false, empty = false, computing = computing))
    }

    @Test fun weakDeviceIndexWaitsForTheListRead() {
        assertTrue(StartupLogic.indexKeepsWaiting(weak = true, listRead = false, waitedMs = 0))
        assertFalse(StartupLogic.indexKeepsWaiting(weak = true, listRead = true, waitedMs = 0))
    }
    @Test fun indexNeverWaitsLongerThanTheCap() {
        assertTrue(StartupLogic.indexKeepsWaiting(true, false, StartupLogic.WEAK_INDEX_MAX_WAIT_MS - 1))
        assertFalse(StartupLogic.indexKeepsWaiting(true, false, StartupLogic.WEAK_INDEX_MAX_WAIT_MS))
    }
    @Test fun otherDevicesStartTheIndexAtOnce() {
        assertFalse(StartupLogic.indexKeepsWaiting(weak = false, listRead = false, waitedMs = 0))
    }
}
