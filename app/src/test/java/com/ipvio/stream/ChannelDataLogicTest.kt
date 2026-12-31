package com.ipvio.stream

import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/** T-712 (B-1122): genres and adult marks of the open channel data only add to the app's own detection. Invented channels. */
class ChannelDataLogicTest {
    private val sport = ChannelDataLogic.facts(listOf("sports"), false)
    private val news = ChannelDataLogic.facts(listOf("news", "sports"), false)
    private val adult = ChannelDataLogic.facts(listOf("xxx"), true)

    private fun index() = ChannelDataLogic.Index(sequenceOf(
        ChannelDataLogic.Entry("Arena.de", "de", sport, listOf("Arena Eins", "AE1")),
        ChannelDataLogic.Entry("Velvet.fr", "fr", adult, listOf("Velvet Nights")),
        ChannelDataLogic.Entry("Joy.ro", "ro", adult, listOf("Joy Channel")),
        ChannelDataLogic.Entry("Joy.tw", "tw", ChannelDataLogic.NONE, listOf("Joy Channel")),
        ChannelDataLogic.Entry("Both.de", "de", sport, listOf("Both")),
        ChannelDataLogic.Entry("Both.nl", "nl", news, listOf("Both"))
    ))

    private fun item(title: String, kind: Kind = Kind.LIVE, tvgId: String? = null, group: String = "Mixed") =
        Item(title, kind, title, null, "", null, group, tvgId = tvgId)

    @After fun off() = KnownChannels.use(null)

    @Test fun categoriesBecomeGenres() {
        fun genres(vararg c: String) = LiveGenre.ALL.map { it.key }.filter { ChannelDataLogic.inGenre(ChannelDataLogic.facts(c.toList(), false), it) }
        assertEquals(listOf("GEN:sport"), genres("sports"))
        assertEquals(listOf("GEN:movies"), genres("series"))
        assertEquals(listOf("GEN:doku", "GEN:kids"), genres("science", "kids"))
        assertEquals(listOf("GEN:news", "GEN:music"), genres("music", "news", "general"))
        assertEquals(emptyList<String>(), genres("animation", "family", "business", "weather", "general"))
        // an adult channel is in no genre
        assertEquals(ChannelDataLogic.ADULT, ChannelDataLogic.facts(listOf("movies"), true))
        assertEquals(ChannelDataLogic.ADULT, ChannelDataLogic.facts(listOf("xxx", "movies"), false))
    }

    @Test fun theSwitchOffKnowsNothing() {
        assertFalse(KnownChannels.active)
        assertFalse(ParentalLogic.isAdult(item("Velvet Nights")))
        assertTrue(LiveGenre.split(listOf(item("Arena Eins"))).isEmpty())
    }

    @Test fun aNeutralNameJoinsItsGenreAndNoneLeaves() {
        val live = listOf(item("DE: Arena Eins HD"), item("Kids World"), item("Unknown"))
        val before = LiveGenre.split(live)
        KnownChannels.use(index(), live)
        LiveGenre.clear()
        val now = LiveGenre.split(live)
        assertEquals(listOf(live[0]), now["GEN:sport"])
        assertTrue(LiveGenre.matches(LiveGenre.byKey("GEN:sport")!!, live[0]))
        for ((g, l) in before) assertTrue(g, now[g].orEmpty().containsAll(l))
    }

    @Test fun adultByGuideIdOrName() {
        KnownChannels.use(index())
        assertTrue(ParentalLogic.isAdult(item("Velvet Nights FHD")))
        assertTrue(ParentalLogic.isAdult(item("Something", tvgId = "velvet.fr@SD")))
        assertTrue(ParentalLogic.isAdult(item("Arena Eins", group = "XXX")))   // the data never clears a channel
        assertFalse(ParentalLogic.isAdult(item("Arena Eins")))
    }

    @Test fun aSharedNameIsNotMarkedWithoutIdOrCountry() {
        KnownChannels.use(index())
        assertFalse(ParentalLogic.isAdult(item("Joy Channel")))
        assertTrue(ParentalLogic.isAdult(item("RO: Joy Channel")))
        assertFalse(ParentalLogic.isAdult(item("TW: Joy Channel")))
        assertTrue(ParentalLogic.isAdult(item("Joy Channel", tvgId = "Joy.ro")))
        assertFalse(ParentalLogic.isAdult(item("Joy Channel", tvgId = "Joy.tw")))
        // of two channels only what both have in common
        assertEquals(sport, KnownChannels.facts(item("Both")))
        assertEquals(ChannelDataLogic.NONE, KnownChannels.facts(item("US: Both")))
    }

    @Test fun moviesAndSeriesAreNotAffected() {
        KnownChannels.use(index())
        assertFalse(ParentalLogic.isAdult(item("Velvet Nights", Kind.MOVIE)))
        assertFalse(ParentalLogic.isAdult(item("Velvet Nights", Kind.SERIES)))
    }

    @Test fun everyListRuleUsesTheMark() {
        KnownChannels.use(index())
        val i = item("Velvet Nights")
        assertTrue(PrivateLogic.isPrivate(i, emptySet(), true))
        assertTrue(PrivateLogic.visible(listOf(i), emptySet(), true).isEmpty())
        assertTrue(PipLogic.restricted(false, i, false))
        val started = StartedTitles()
        started.note(item("Something", tvgId = "Velvet.fr"))
        assertTrue(started.isPrivate("Something", emptySet(), true))
    }

    @Test fun storedForm() {
        val e = ChannelDataLogic.Entry("a.de", "de", adult, listOf("A|B", "C\tD"))
        val back = ChannelDataLogic.decode(ChannelDataLogic.encode(e))!!
        assertEquals(listOf("A B", "C D"), back.names)
        assertEquals(adult, back.facts)
        assertNull(ChannelDataLogic.decode("a.de\tde\thttps://x/logo.png\tA"))   // a line of the logo list
        assertNull(ChannelDataLogic.decode("broken"))
    }

    /** Live channels must be checked as an [Item]; the text form knows neither kind nor guide ID. */
    @Test fun listsWithLiveChannelsUseTheItemCheck() {
        val dir = listOf("src/main/java/com/ipvio/stream", "app/src/main/java/com/ipvio/stream").map(::File).first { it.isDirectory }
        for (f in listOf("Parental", "PrivateLogic", "PlaylistStore", "RemoteBrowse", "WatchList", "WatchNextLogic", "KidsSettings", "KidsScreen", "LiveTab", "SublistLogic", "PipLogic")) {
            val text = File(dir, "$f.kt").readText()
            assertTrue(f, "ParentalLogic.isAdult(" in text)
            assertFalse(f, Regex("""ParentalLogic\.isAdult\(\w+\.group""").containsMatchIn(text))
        }
    }
}
