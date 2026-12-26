package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

/** T-567: search in the TV guide and in the guide channel picker, the same hits in the same order as before, and it can be ended. */
class GuideSearchLogicTest {
    private class Ended : RuntimeException()

    private val now = 1_800_000_000L
    private val live = BigLiveList.make(20_000)
    private val names = listOf(
        "Tagesschau", "Die Straße – Teil 2", "Fußball: Hinspiel", "Élite", "Café Müller", "Der Tatort", "News & Weather", "NBA: L.A. @ N.Y.",
        "Новости", "ニュース", "  Late   Show ", "S.W.A.T.", "Big Bang", "", "İstanbul Haber", "Tatort"
    )
    private val shows: Map<String, List<EpgEntry>> = Random(1).let { r ->
        live.filterIndexed { i, _ -> i % 3 != 0 }.associate { c ->
            c.id to List(r.nextInt(0, 6)) { n ->
                val s = now - 7200 + n * 3600L + r.nextInt(4) * 900L
                EpgEntry(names[r.nextInt(names.size)] + if (r.nextInt(3) == 0) " ${r.nextInt(500)}" else "", "", s, s + 3600)
            }
        }
    }
    private fun showsOf(c: Item) = shows[c.id].orEmpty()

    /** The search as it was before T-567. */
    private fun before(channels: List<Item>, query: String, nowSec: Long, limit: Int = 60, maxChannels: Int = 150): List<GuideSearchLogic.Hit> {
        val q = ChannelSearch.norm(query)
        if (q.isEmpty()) return emptyList()
        val words = q.split(' ').filter { it.isNotEmpty() }
        val out = ArrayList<GuideSearchLogic.Hit>()
        for (c in ChannelSearch.filter(channels, query).take(maxChannels)) {
            out.add(GuideSearchLogic.Hit(c, null, showsOf(c).firstOrNull { it.start <= nowSec && nowSec < it.end }))
        }
        val hits = ArrayList<GuideSearchLogic.Hit>()
        for (c in channels) {
            for (e in showsOf(c)) {
                if (e.end <= nowSec - 3600) continue
                val t = ChannelSearch.norm(e.title)
                if (words.all { it in t }) hits.add(GuideSearchLogic.Hit(c, e))
            }
            if (hits.size > 600) break
        }
        hits.sortBy { it.entry!!.start }
        out.addAll(hits.take(limit))
        return out
    }

    private fun plain(l: List<GuideSearchLogic.Hit>) = l.map { Triple(it.channel.id, it.entry, it.now) }

    @Test fun guideSearch_sameHitsInTheSameOrder() {
        val titles = ShowTitleKeys()
        for (q in listOf("t", "ta", "tat", "tatort", "tatort 12", "strasse", "fussball", "cafe mul", "elite", "нов", "swat", "s w a t", "sky", "das erste 7", "istanbul", "&", " ", "zzz")) {
            val want = plain(before(live, q, now))
            assertEquals(q, want, plain(GuideSearchLogic.search(live, q, now, titles = titles, showsOf = ::showsOf)))
            assertEquals(q, want, plain(GuideSearchLogic.search(live, q, now, titles = ShowTitleKeys(3), showsOf = ::showsOf)))
        }
    }

    @Test fun guideSearch_endsSoonAfterTheNextLetter() {
        var looked = 0
        var checks = 0
        runCatching {
            GuideSearchLogic.search(live, "zzz", now, check = { if (++checks > live.size / ChannelSearch.CHECK_EVERY + 3) throw Ended() }, showsOf = { looked++; emptyList() })
        }.let { assertTrue(it.exceptionOrNull() is Ended) }
        assertTrue("looked at $looked channels", looked in 1..2 * ChannelSearch.CHECK_EVERY)
    }

    @Test fun channelFilter_endsSoon() {
        var checks = 0
        assertTrue(runCatching { ChannelSearch.filter(live, "sky") { if (++checks == 2) throw Ended() } }.exceptionOrNull() is Ended)
        assertEquals(2, checks)
        assertEquals(ChannelSearch.filter(live, "sky sport"), ChannelSearch.filter(live, "sky sport") { })
    }

    @Test fun showTitles_fullCacheKeepsWhatItHas() {
        val t = ShowTitleKeys(2)
        for (round in 1..2) for (s in listOf("Élite", "Straße", "Tele-5", "  A  B ")) assertEquals(ChannelSearch.norm(s), t.of(s))
        assertEquals(2, t.size)
    }

    // ------------------------------------------------------------------------------------------ guide channel picker

    /** [EpgOverrideLogic.search] as it was before T-567. */
    private fun pickerBefore(all: List<EpgOverrideLogic.GuideChannel>, query: String, channelName: String?, limit: Int = 300): List<EpgOverrideLogic.GuideChannel> {
        val q = EpgMatchLogic.normName(query)
        val raw = query.trim().lowercase()
        val own = EpgMatchLogic.normName(channelName)
        val hits = if (q.isEmpty() && raw.isEmpty()) all else all.filter {
            (q.isNotEmpty() && (EpgMatchLogic.normName(it.name).contains(q) || EpgMatchLogic.normId(it.id).contains(q))) ||
                (raw.isNotEmpty() && (it.id.contains(raw) || it.name.lowercase().contains(raw)))
        }
        return hits.sortedWith(compareBy<EpgOverrideLogic.GuideChannel>({ if (own.isNotEmpty() && EpgMatchLogic.normName(it.name) == own) 0 else 1 }, { it.name.lowercase() }, { it.id }))
            .take(limit)
    }

    private val guide: List<EpgOverrideLogic.GuideChannel> = Random(2).let { r ->
        val base = listOf("Das Erste", "ZDF", "DE: RTL", "Café TV", "Sky Sport ᵁᴴᴰ", "TV1", "Große Oper", "+1 Kanal", "ÖRF 1", "DAZN 1 (DE)", "", "Первый")
        val tail = listOf("", " HD", " FHD", " (DE)", " | AT", " 2")
        // equal names, equal IDs and fully equal entries (only the logo differs) are in there on purpose
        List(3_000) { i ->
            val n = base[r.nextInt(base.size)] + tail[r.nextInt(tail.size)] + if (r.nextBoolean()) " ${r.nextInt(40)}" else ""
            EpgOverrideLogic.GuideChannel(n.lowercase().replace(" ", "") + listOf(".de", ".at", "@hd", "")[r.nextInt(4)], n, "http://i/$i.png")
        }
    }

    @Test fun picker_sameChannelsInTheSameOrder() {
        for (own in listOf(null, "", "DE: Das Erste HD", "TV1", "DAZN 1 FHD", "Not there")) {
            val s = GuideChannelSearch(guide, own)
            for (q in listOf("", " ", "d", "da", "das", "das erste", "Das Erste HD", "hd", ".de", "cafe", "Café", "grosse", "große", "sport uhd", "+1", "1 (de)", "ö", "первый", "--", "zzz")) {
                assertEquals("$own / $q", pickerBefore(guide, q, own), s.search(q))
                assertEquals("$own / $q", pickerBefore(guide, q, own, 7), EpgOverrideLogic.search(guide, q, own, 7))
                assertEquals("$own / $q", pickerBefore(guide, q, own, Int.MAX_VALUE), s.search(q, Int.MAX_VALUE))
            }
        }
        assertEquals(emptyList<EpgOverrideLogic.GuideChannel>(), GuideChannelSearch(emptyList(), "x").search("x"))
    }

    @Test fun picker_endsSoon() {
        var checks = 0
        val s = GuideChannelSearch(guide, "TV1")
        assertTrue(runCatching { s.search("zzz") { if (++checks == 2) throw Ended() } }.exceptionOrNull() is Ended)
        assertEquals(pickerBefore(guide, "tv1", "TV1"), s.search("tv1"))   // the finished list still serves the next letter
    }

    // ------------------------------------------------------------------------------------------ program of a guide file

    @Test fun localProgram_sameRuleAsBefore() {
        val r = Random(3)
        repeat(20_000) {
            val days = listOf(0, 0, 1, 7)[r.nextInt(4)]
            val first = now - r.nextInt(10 * 86400)
            val all = List(r.nextInt(0, 40)) { n -> EpgEntry("s$n", "", first + n * 7200L, first + (n + 1) * 7200L) }
            val from = if (days > 0) now - days * 86400L else now - 3600
            val local = all.filter { it.end > from }
            val ok = local.size >= 3 && local.any { it.end > now } && (days == 0 || local.first().start <= now - 6 * 3600)
            assertEquals(from, EpgFullLogic.from(days, now))
            assertEquals(ok, EpgFullLogic.enough(local, days, now))
        }
    }
}
