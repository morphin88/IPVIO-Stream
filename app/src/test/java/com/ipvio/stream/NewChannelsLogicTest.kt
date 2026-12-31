package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream

class NewChannelsLogicTest {
    private val day = 86_400_000L
    private val t0 = 20_000L * day

    private fun url(id: Int, host: String = "http://a.example:8080", user: String = "bob", pass: String = "secret") = "$host/live/$user/$pass/$id.ts"

    private fun list(vararg ch: Pair<String, String>) = NewChannelsLogic.Collector().also { c -> ch.forEach { c.add(it.first, it.second) } }
    private fun channels(ids: IntRange) = ids.map { "Ch $it" to url(it) }.toTypedArray()

    private fun load(prev: NewChannelsLogic.State?, got: NewChannelsLogic.Collector, now: Long, scope: Long = 0L) =
        NewChannelsLogic.apply(prev, got, scope, now)!!

    private fun NewChannelsLogic.State.new(now: Long) = NewChannelsLogic.current(marks, now)
    private fun keys(vararg names: String) = names.map { NewChannelsLogic.nameKey(it) }.toSet()

    @Test fun theFirstLoadMarksNothing() {
        assertTrue(load(null, list(*channels(1..5)), t0).new(t0).isEmpty())
    }

    @Test fun anAddedChannelIsNewForSevenDaysAcrossRefreshes() {
        var s = load(null, list(*channels(1..5)), t0)
        s = load(s, list(*channels(1..6)), t0 + day)
        assertEquals(keys("Ch 6"), s.new(t0 + day))
        s = load(s, list(*channels(1..6)), t0 + 4 * day)
        assertEquals(keys("Ch 6"), s.new(t0 + 8 * day - 1))
        assertTrue(s.new(t0 + 8 * day).isEmpty())
        assertTrue(load(s, list(*channels(1..6)), t0 + 9 * day).marks.isEmpty())
    }

    @Test fun aChangedLoginOrServerMarksNothing() {
        val s = load(null, list(*channels(1..5)), t0)
        val moved = (1..5).map { "Ch $it" to url(it, "http://backup.example", "eve", "other") }.toTypedArray()
        assertTrue(load(s, list(*moved), t0 + day).marks.isEmpty())
    }

    @Test fun theStreamKeyLeavesOutServerAndLogin() {
        assertEquals(NewChannelsLogic.streamKey(url(7)), NewChannelsLogic.streamKey("https://b.example/u2/p2/7.m3u8|User-Agent=x"))
        assertNotEquals(NewChannelsLogic.streamKey(url(7)), NewChannelsLogic.streamKey(url(8)))
        assertEquals(0L, NewChannelsLogic.streamKey("udp://@239.0.0.1:1234"))
    }

    @Test fun aRenamedOrRenumberedChannelIsNotNew() {
        val s = load(null, list(*channels(1..5)), t0)
        val got = list("Ch 1 HD" to url(1), "Ch 2" to url(902), "ch   3" to url(3))
        assertTrue(load(s, got, t0 + day).marks.isEmpty())
    }

    @Test fun aChannelAPartlyFailedRefreshLeftOutIsNotNewLater() {
        var s = load(null, list(*channels(1..50)), t0)
        s = load(s, list(*channels(1..10)), t0 + day)
        s = load(s, list(*channels(1..50)), t0 + 2 * day)
        assertTrue(s.marks.isEmpty())
    }

    @Test fun aMarkSurvivesARefreshThatMissesTheChannel() {
        var s = load(null, list(*channels(1..5)), t0)
        s = load(s, list(*channels(1..6)), t0 + day)
        s = load(s, list(*channels(1..5)), t0 + 2 * day)
        s = load(s, list(*channels(1..6)), t0 + 3 * day)
        assertEquals(t0 + day, s.marks[NewChannelsLogic.nameKey("Ch 6")])
    }

    @Test fun anotherContentChoiceMarksNothing() {
        var s = load(null, list(*channels(1..5)), t0, scope = 11L)
        s = load(s, list(*channels(1..9)), t0 + day, scope = 0L)
        assertTrue(s.marks.isEmpty())
        assertEquals(keys("Ch 10"), load(s, list(*channels(1..10)), t0 + 2 * day).new(t0 + 2 * day))
    }

    @Test fun anotherListUnderTheSameAddressMarksNothing() {
        val s = load(null, list(*channels(1..30)), t0)
        assertTrue(load(s, list(*channels(101..160)), t0 + day).marks.isEmpty())
    }

    @Test fun aListWithoutLiveChannelsKeepsTheState() {
        val s = load(null, list(*channels(1..5)), t0)
        assertNull(NewChannelsLogic.apply(s, list(), 0L, t0 + day))
    }

    @Test fun aChannelMissingForLongIsForgotten() {
        var s = load(null, list(*channels(1..5)), t0)
        s = load(s, list(*channels(1..4)), t0 + 50 * day)
        s = load(s, list(*channels(1..4)), t0 + 100 * day)
        s = load(s, list(*channels(1..4)), t0 + 101 * day)
        assertEquals(keys("Ch 5"), load(s, list(*channels(1..5)), t0 + 102 * day).new(t0 + 102 * day))
    }

    @Test fun aLongPauseWithoutRefreshForgetsNothing() {
        var s = load(null, list(*channels(1..5)), t0)
        s = load(s, list(*channels(1..4)), t0 + 200 * day)
        assertTrue(load(s, list(*channels(1..5)), t0 + 201 * day).marks.isEmpty())
    }

    @Test fun theStateSurvivesStoringAndHoldsNoText() {
        val s = load(load(null, list(*channels(1..5)), t0), list(*channels(1..6)), t0 + day)
        val out = ByteArrayOutputStream()
        NewChannelsLogic.write(out, s)
        val bytes = out.toByteArray()
        val back = NewChannelsLogic.read(ByteArrayInputStream(bytes))
        assertEquals(s.marks, back.marks)
        assertEquals(s.marks, NewChannelsLogic.readMarks(ByteArrayInputStream(bytes)))
        assertTrue(s.known.contentEquals(back.known))
        assertTrue(s.seen.contentEquals(back.seen))
        val text = String(bytes, Charsets.ISO_8859_1)
        assertTrue(listOf("secret", "bob", "example", "Ch 6").none { it in text })
    }

    @Test fun theParserReportsChannelsOfHiddenLanguagesToo() {
        val m3u = sequenceOf(
            "#EXTM3U",
            "#EXTINF:-1 group-title=\"DE| News\",DE: One", url(1),
            "#EXTINF:-1 group-title=\"FR| News\",FR: Two", url(2),
            "#EXTINF:-1 group-title=\"Films\",A Film (2020)", "http://a.example/movie/bob/secret/3.mp4"
        )
        val got = NewChannelsLogic.Collector()
        val parsed = M3uParser.parseLines(m3u, hidden = setOf("fr"), live = got)
        assertEquals(1, parsed.items.count { it.kind == Kind.LIVE })
        assertEquals(2, got.channels)
    }

    @Test fun theNewRowStandsBelowAllChannelsOnlyWhenThereAreNewOnes() {
        fun names(hasNew: Boolean) = LiveCatLayoutLogic.build(
            emptySet(), false, emptyList(), emptyList(), mapOf("News" to null), listOf("News"), emptyList(), false, false, { it }, hasNew
        ).names
        assertEquals(NEW_CAT, names(true)[names(true).indexOf(LIVE_ALL) + 1])
        assertTrue(NEW_CAT !in names(false))
    }
}
