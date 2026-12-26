package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class BillboardPathLogicTest {
    private val fast = 16_000_000L
    private val slow = 70_000_000L

    @Test fun linePerWindowWithFramesAndSlowFramesPerWay() {
        val c = BillboardPathLogic.Counter()
        assertNull(c.add(BillboardPathLogic.BAKED, fast, 1_000))
        assertNull(c.add(BillboardPathLogic.FULL, slow, 1_100))
        assertNull(c.add(BillboardPathLogic.STILL, fast, 1_200))
        assertNull(c.add(BillboardPathLogic.BOX, slow, 1_300))
        assertEquals("BBPATH none=1/0 baked=1/0 still=1/0 box=1/1 full=1/1", c.add(BillboardPathLogic.NONE, fast, 3_000))
    }

    @Test fun countsStartAgainAfterALine() {
        val c = BillboardPathLogic.Counter()
        c.add(BillboardPathLogic.BAKED, fast, 0)
        c.add(BillboardPathLogic.BAKED, fast, 2_000)
        assertNull(c.add(BillboardPathLogic.BAKED, fast, 2_100))
        assertEquals("BBPATH none=0/0 baked=2/0 still=0/0 box=0/0 full=0/0", c.add(BillboardPathLogic.BAKED, fast, 4_000))
    }

    @Test fun unknownWayCountsAsNone() {
        val c = BillboardPathLogic.Counter()
        c.add(99, fast, 0)
        assertEquals("BBPATH none=2/0 baked=0/0 still=0/0 box=0/0 full=0/0", c.add(-1, fast, 2_000))
    }
}
