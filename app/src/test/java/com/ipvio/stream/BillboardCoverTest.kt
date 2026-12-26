package com.ipvio.stream

import androidx.compose.runtime.snapshots.Snapshot
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * T-470: the root background asks [BillboardCover] while it draws and is drawn again only when a state it read changes. If the
 * question itself is not a state, a billboard that goes away never makes the root fill again and old pages stay on the screen.
 */
class BillboardCoverTest {
    @Test
    fun askingWhoCoversTheRootIsRecordedAsAStateRead() {
        val read = ArrayList<Any>()
        Snapshot.observe(readObserver = { read.add(it) }) { BillboardCover.covers }
        assertTrue("BillboardCover.covers must be a Compose state", read.isNotEmpty())
    }
}
