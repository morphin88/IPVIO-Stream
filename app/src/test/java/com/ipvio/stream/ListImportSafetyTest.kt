package com.ipvio.stream

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayOutputStream
import java.util.Random
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

/** T-595: a wrong file must not empty imported lists (S16-03), private titles (S16-12), size of a ZIP (S16-11). */
class ListImportSafetyTest {
    private fun item(id: String, title: String, group: String = "G", kind: Kind = Kind.MOVIE, year: Int? = null) =
        Item(id = id, kind = kind, title = title, year = year, url = "http://h/$id", logo = null, group = group)

    private fun row(title: String, year: Int? = null) = ListImportLogic.Row(title, year, ListImportLogic.Status.WATCHED, null)
    private val priv: (Item) -> Boolean = { it.group == "P" }

    private fun zip(vararg files: Pair<String, ByteArray>): ByteArray {
        val out = ByteArrayOutputStream()
        ZipOutputStream(out).use { z -> for ((n, b) in files) { z.putNextEntry(ZipEntry(n)); z.write(b); z.closeEntry() } }
        return out.toByteArray()
    }

    private fun outcomeOf(name: String, bytes: ByteArray) =
        ListImportLogic.outcome(runCatching { ListImportLogic.parse(name, bytes) }.getOrDefault(emptyList()).size, 0, true)

    @Test
    fun wrongFilesStoreNothing() {
        val none = ListImportLogic.Outcome.NO_TITLES
        assertEquals(none, outcomeOf("photo.jpg", ByteArray(5000) { (it * 31).toByte() }))
        assertEquals(none, outcomeOf("notes.txt", "just some text\nand more".toByteArray()))
        assertEquals(none, outcomeOf("trakt.json", "[{\"title\":\"Heat\"}]".toByteArray()))
        assertEquals(none, outcomeOf("feed.xml", "<rss><title>Heat</title></rss>".toByteArray()))
        assertEquals(none, outcomeOf("other.zip", zip("readme.csv" to "Name\nHeat\n".toByteArray())))
        assertEquals(none, outcomeOf("empty.csv", ByteArray(0)))
        val good = zip("watched.csv" to ("Name,Year\n" + (1..500).joinToString("\n") { "Movie $it,2000" }).toByteArray())
        assertEquals(none, outcomeOf("cut.zip", good.copyOf(good.size / 2)))
    }

    @Test
    fun nothingFoundCountsOnlyWhenAPlaylistWasCompared() {
        assertEquals(ListImportLogic.Outcome.NO_PLAYLIST, ListImportLogic.outcome(3, 0, false))
        assertEquals(ListImportLogic.Outcome.STORE, ListImportLogic.outcome(3, 0, true))
        assertEquals(ListImportLogic.Outcome.STORE, ListImportLogic.outcome(3, 1, false))
        assertEquals(ListImportLogic.Outcome.STORE, ListImportLogic.outcome(3, 2, true))
    }

    @Test
    fun zipIsReadUpToTheLimitOnly() {
        val csv = "Name,Year\nHeat,1995\n".toByteArray()
        val ok = ListImportLogic.parse("l.zip", zip("watched.csv" to csv, "watchlist.csv" to csv))
        assertEquals(listOf(ListImportLogic.Status.WATCHED, ListImportLogic.Status.WATCHLIST), ok.map { it.status })
        val large = ByteArray(ListImportLogic.MAX_BYTES + 1) { ' '.code.toByte() }
        // a half list would replace the whole one
        assertTrue(ListImportLogic.parse("l.zip", zip("watched.csv" to csv, "watchlist.csv" to large)).isEmpty())
        val half = ByteArray(ListImportLogic.MAX_BYTES / 2 + 1) { ' '.code.toByte() }
        assertTrue(ListImportLogic.parse("l.zip", zip("watched.csv" to half, "ratings.csv" to half)).isEmpty())
    }

    @Test
    fun normalCopyWinsAndLonePrivateTitleIsKept() {
        val items = listOf(item("p1", "Heat", "P"), item("n1", "Heat"), item("p2", "Alien", "P"), item("p3", "Alien", "P"), item("n2", "Up", year = 1950))
        val rows = listOf(row("Heat"), row("Alien"), row("Up", 2009), row("Missing"))
        val want = listOf("n1", "p2", null, null)
        // the normal copy may come in a later part of the database than the private one
        for (size in 1..items.size) assertEquals(want, ListImportLogic.hitsChunks(rows, items.chunked(size).asSequence(), priv).map { it?.id })
        assertEquals(want, ListImportLogic.hitsChunks(rows, sequenceOf(ListImportLogic.privateLast(items, priv))).map { it?.id })
    }

    @Test
    fun withoutPrivateTitlesTheResultIsAsBefore() {
        val rnd = Random(7)
        val names = (1..300).map { "Title $it" }
        val items = (1..5000).map { item("i$it", names[rnd.nextInt(names.size)], if (rnd.nextInt(4) == 0) "P" else "G", if (rnd.nextBoolean()) Kind.MOVIE else Kind.SERIES, 1990 + rnd.nextInt(20)) }
        val rows = (1..400).map { ListImportLogic.Row(names[rnd.nextInt(names.size)], if (rnd.nextBoolean()) 1990 + rnd.nextInt(20) else null, ListImportLogic.Status.WATCHED, listOf(true, false, null)[rnd.nextInt(3)]) }
        val before = ListImportLogic.hitsChunks(rows, sequenceOf(items))
        assertArrayEquals(before, ListImportLogic.hitsChunks(rows, items.chunked(97).asSequence()) { false })
        assertSame(items, ListImportLogic.privateLast(items, null))
        assertSame(items, ListImportLogic.privateLast(items) { false })
        // with private titles: one pass over the parts = private titles at the end of the whole list
        val whole = ListImportLogic.hitsChunks(rows, sequenceOf(ListImportLogic.privateLast(items, priv)))
        assertArrayEquals(whole, ListImportLogic.hitsChunks(rows, items.chunked(97).asSequence(), priv))
        // every row that found something before still does, so no stored entry gets lost
        for (n in rows.indices) if (before[n] == null) assertNull(whole[n]) else assertTrue(whole[n] != null)
    }

    @Test
    fun malEntriesAreReadAsBefore() {
        val xml = "<myanimelist>" +
            "<anime><series_title><![CDATA[Cowboy & Bebop]]></series_title><series_type>TV</series_type><my_status>Completed</my_status></anime>" +
            "<anime><series_title>Akira &amp; Co</series_title><series_type>Movie</series_type><my_status>Plan to Watch</my_status></anime>" +
            "<anime><series_type>TV</series_type></anime></myanimelist>"
        assertEquals(
            listOf(
                ListImportLogic.Row("Cowboy & Bebop", null, ListImportLogic.Status.WATCHED, true),
                ListImportLogic.Row("Akira & Co", null, ListImportLogic.Status.WATCHLIST, false)
            ),
            ListImportLogic.parse("animelist.xml", xml.toByteArray())
        )
    }

    /** S16-17: with the shown name of the file a single watchlist is no longer taken for watched titles. */
    @Test
    fun nameOfTheFileDecidesTheList() {
        val csv = "Name,Year\nHeat,1995\n".toByteArray()
        assertEquals(ListImportLogic.Status.WATCHLIST, ListImportLogic.parse("watchlist.csv", csv).single().status)
        assertEquals(ListImportLogic.Status.WATCHED, ListImportLogic.parse("msf:123", csv).single().status)
    }
}
