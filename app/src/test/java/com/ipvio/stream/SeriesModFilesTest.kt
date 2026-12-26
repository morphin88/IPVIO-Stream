package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

/** T-547 (S10-05): the "last modified" dates come from the files of the shown playlists only. */
class SeriesModFilesTest {
    @get:Rule val folder = TemporaryFolder()

    private val show = SeriesModLogic.key(SeriesModLogic.BY_NAME, SeriesModLogic.nameKey("The Bear"))

    private fun store(key: Int, base: String, vararg entries: Pair<String, Long>) =
        File(folder.root, "smod_$key.tsv").writeText(SeriesModLogic.encode(base, entries.toList()))

    private fun byName(key: Int, date: Long) = store(key, SeriesModLogic.BY_NAME, SeriesModLogic.nameKey("The Bear") to date)

    @Test
    fun aPlaylistThatIsNotShownGivesNoDate() {
        byName(-7, 900L)
        assertEquals(emptyMap<String, Long>(), SeriesMod.read(folder.root, setOf(5)))
        byName(5, 300L)
        assertEquals(mapOf(show to 300L), SeriesMod.read(folder.root, setOf(5)))
    }

    @Test
    fun severalShownPlaylistsKeepAllOfTheirDates() {
        store(1, "http://a.tld", "12" to 100L)
        store(-2, "http://b.tld", "12" to 200L, "13" to 250L)
        store(3, "http://c.tld", "12" to 999L)
        val m = SeriesMod.read(folder.root, listOf(1, -2))
        assertEquals(
            mapOf(SeriesModLogic.key("http://a.tld", "12") to 100L, SeriesModLogic.key("http://b.tld", "12") to 200L, SeriesModLogic.key("http://b.tld", "13") to 250L),
            m.toMap()
        )
    }

    @Test
    fun theLastPlaylistWinsForTheSameName() {
        byName(1, 100L)
        byName(2, 200L)
        assertEquals(100L, SeriesMod.read(folder.root, listOf(2, 1))[show])
        assertEquals(200L, SeriesMod.read(folder.root, listOf(1, 2))[show])
    }

    @Test
    fun everyFileIsReadWhileNothingIsShown() {
        store(1, "http://a.tld", "12" to 100L)
        store(-2, "http://b.tld", "13" to 250L)
        File(folder.root, "smod_1.tsv.tmp").writeText(SeriesModLogic.encode("http://a.tld", listOf("99" to 5L)))
        assertEquals(setOf(SeriesModLogic.key("http://a.tld", "12"), SeriesModLogic.key("http://b.tld", "13")), SeriesMod.read(folder.root, null).keys.toSet())
    }
}
