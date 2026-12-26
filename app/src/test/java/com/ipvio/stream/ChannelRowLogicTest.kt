package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ChannelRowLogicTest {
    @Test fun smallIsTheDefault() {
        assertEquals(0, ChannelRowLogic.DEFAULT_SIZE)
        assertEquals(ChannelRowLogic.dims(0), ChannelRowLogic.dims(ChannelRowLogic.DEFAULT_SIZE))
    }

    @Test fun sizesGrowAndUnknownValuesAreClamped() {
        val all = (0..2).map { ChannelRowLogic.dims(it) }
        assertTrue(all.zipWithNext().all { (a, b) -> a.height < b.height && a.logo < b.logo && a.title < b.title })
        assertEquals(all[0], ChannelRowLogic.dims(-1))
        assertEquals(all[2], ChannelRowLogic.dims(7))
    }

    @Test fun everyRowHoldsItsLines() {
        // line height about 1.3 times the text size; the progress line needs 3 dp at the bottom
        for (d in (0..2).map { ChannelRowLogic.dims(it) }) {
            val lines = d.title * 1.3 + d.epg * 1.3 + (if (d.nextLine) 12 * 1.3 else 0.0)
            assertTrue("height ${d.height}", lines + 3 <= d.height)
        }
    }

    @Test fun timeShowsTheRangeOn24HoursAndOnlyTheStartOn12Hours() {
        assertEquals("20:15–21:00", ChannelRowLogic.time("20:15", "21:00"))
        assertEquals("20.15–21.00", ChannelRowLogic.time("20.15", "21.00"))
        assertEquals("8:15 PM", ChannelRowLogic.time("8:15 PM", "9:00 PM"))
    }

    @Test fun shortQualityKeepsTheResolution() {
        assertEquals("FHD", ChannelRowLogic.shortQuality("FHD · 50 fps"))
        assertEquals("4K", ChannelRowLogic.shortQuality("4K"))
    }
}
