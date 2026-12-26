package com.ipvio.stream

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class StorageClearLogicTest {
    private val shown = setOf(-123)

    private fun inUse(name: String, loading: Boolean = false) = StorageClearLogic.inUse(name, shown, loading)

    @Test fun databaseAndSearchKeysOfTheShownPlaylistStay() {
        for (n in listOf("pl_-123.db", "pl_-123.db-journal", "pl_-123.db-wal", "pl_-123.db-shm", "pl_-123.keys")) assertTrue(n, inUse(n))
    }

    @Test fun everythingElseIsFreed() {
        for (n in listOf("pl_-123.bin", "pl_-123.m3u.gz", "pl_-123.cu", "pl_-123.home", "pl_-123_p1.home", "pl_-123.db.tmp",
            "pl_-123.part", "pl_-123.info", "pl_-123.m3u", "pl_123.db", "pl_123.keys", "pl_-1234.db", "pl_77.db"))
            assertFalse(n, inUse(n))
    }

    @Test fun aRunningLoadKeepsWhatItWritesAndReads() {
        for (n in listOf("pl_77.part", "pl_77.info", "pl_77.m3u", "pl_77.m3u.liveonly", "pl_77.db.tmp", "pl_77.db.tmp-journal",
            "pl_77.eps.tmp", "pl_77.keys.tmp", "pl_77.keys.tmp.m", "pl_77.db", "pl_77.keys", "pl_77.m3u.gz", "pl_77.bin.tmp"))
            assertTrue(n, inUse(n, loading = true))
        assertFalse(inUse("pl_77.bin", loading = true))
        assertFalse(inUse("pl_77.home", loading = true))
    }
}
