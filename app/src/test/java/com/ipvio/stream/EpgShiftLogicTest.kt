package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** T-702 (#615, B-1112): detection of a guide written in the wrong time zone. */
class EpgShiftLogicTest {
    private val t = 1_800_000_000L
    private fun e(title: String, start: Long) = EpgEntry(title, "", start, start + 3600)
    private val short = listOf(e("News", t), e("Film", t + 3600), e("Sport", t + 7200))
    /** The full guide two hours later than the short guide: it has to move by -2 h. */
    private val late = short.map { e(it.title, it.start + 7200) }

    @Test fun findsTheShiftOfAChannel() {
        assertEquals(-7200L, EpgShiftLogic.channelShift(short, late))
        assertEquals(0L, EpgShiftLogic.channelShift(short, short))
        assertEquals(5400L, EpgShiftLogic.channelShift(short, short.map { e(it.title.uppercase(), it.start - 5400 + 30) }))
    }

    @Test fun saysNothingWithoutTwoMatchingShows() {
        assertNull(EpgShiftLogic.channelShift(short.take(1), late))
        assertNull(EpgShiftLogic.channelShift(short, listOf(e("Other", t))))
        assertNull(EpgShiftLogic.channelShift(short, emptyList()))
        // odd differences are no time zone
        assertNull(EpgShiftLogic.channelShift(short, short.map { e(it.title, it.start + 420) }))
    }

    @Test fun repeatedTitlesGiveNoClearAnswer() {
        val loop = (0..5).map { e("Show", t + it * 3600L) }
        assertNull(EpgShiftLogic.channelShift(loop.take(3), loop))
    }

    @Test fun twoChannelsMustAgree() {
        assertNull(EpgShiftLogic.agreed(listOf(-7200L)))
        assertNull(EpgShiftLogic.agreed(listOf(-7200L, 0L)))
        assertEquals(-7200L, EpgShiftLogic.agreed(listOf(-7200L, 0L, -7200L)))
        assertNull(EpgShiftLogic.agreed(listOf(-7200L, -7200L, 0L, 0L)))
    }

    @Test fun theCorrectionFollowsTheProviderBack() {
        assertEquals(-7200L, EpgShiftLogic.next(0, -7200))
        assertEquals(0L, EpgShiftLogic.next(-7200, 7200))
        assertNull(EpgShiftLogic.next(-7200, 0))
        assertNull(EpgShiftLogic.next(-7200, null))
        assertNull(EpgShiftLogic.next(13 * 3600L, 2 * 3600L))
    }

    @Test fun aReloadThatFailedDoesNotDoubleTheCorrection() {
        val host = "a.example"
        // found on the uncorrected guide; the reload with the correction never came through, so the next start measures the same again
        var applied = emptyMap<String, Long>()
        val first = EpgShiftLogic.next(applied[host] ?: 0L, 7200)!!
        assertEquals(7200L, first)
        assertEquals(7200L, EpgShiftLogic.next(applied[host] ?: 0L, 7200))
        // the reload came through: the guide is right and nothing is added
        applied = EpgShiftLogic.applied(mapOf(host to first), applied, filled = false)
        assertEquals(7200L, applied[host])
        assertNull(EpgShiftLogic.next(applied[host]!!, 0))
    }

    @Test fun aGuideFilledFromOneWithAnotherCorrectionIsNotMeasured() {
        val used = mapOf("a" to 7200L, "b" to 0L)
        assertEquals(mapOf("a" to EpgShiftLogic.UNKNOWN, "b" to 0L), EpgShiftLogic.applied(used, emptyMap(), filled = true))
        assertEquals(used, EpgShiftLogic.applied(used, mapOf("a" to 7200L), filled = true))
        val unknown = mapOf("a" to EpgShiftLogic.UNKNOWN)
        assertEquals(unknown, EpgShiftLogic.decode(EpgShiftLogic.encode(unknown)))
        // the next complete load is known again
        assertEquals(used, EpgShiftLogic.applied(used, unknown, filled = false))
    }

    @Test fun storedTextAndLabel() {
        val m = mapOf("a.example:8080" to -7200L, "b" to 0L)
        assertEquals(mapOf("a.example:8080" to -7200L), EpgShiftLogic.decode(EpgShiftLogic.encode(m)))
        assertEquals(emptyMap<String, Long>(), EpgShiftLogic.decode("x=abc;=5;y=999999"))
        assertEquals("-2 h", EpgShiftLogic.label(-7200))
        assertEquals("+1:30 h", EpgShiftLogic.label(5400))
    }
}
