package com.ipvio.stream

import kotlinx.coroutines.CancellationException
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

/** T490 (B-890, T-610): a sort or filter pass ends after a new choice and gives the same list otherwise. */
class StopTickerLogicTest {
    private val titles = (0 until 2_345).map { (it * 7919) % 2_345 }

    @Test fun sameResultAndOrder() {
        val ticker = StopTicker {}
        val old = titles.filter { it % 3 != 0 }.sortedBy { it / 10 }
        assertEquals(old, titles.filter(ticker.on { it % 3 != 0 }).sortedBy(ticker.on { it / 10 }))
    }

    @Test fun askedAtTheStartAndAfterEveryBlock() {
        var asked = 0
        val ticker = StopTicker { asked++ }
        titles.forEach { ticker.tick() }
        assertEquals(5, asked)   // at titles 0, 500, 1000, 1500 and 2000
    }

    @Test fun aCancelledPassReadsNoMoreThanOneBlock() {
        var cancelled = false
        var read = 0
        val ticker = StopTicker { if (cancelled) throw CancellationException("replaced") }
        assertThrows(CancellationException::class.java) {
            titles.filter(ticker.on { read++; if (read == 700) cancelled = true; true })
        }
        assertEquals(1_000, read)
    }
}
