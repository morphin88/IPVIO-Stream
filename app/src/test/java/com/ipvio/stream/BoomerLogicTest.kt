package com.ipvio.stream

import com.ipvio.stream.BoomerPlayerLogic.Act
import com.ipvio.stream.BoomerPlayerLogic.Key
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** T-389: rules of the simple mode. */
class BoomerLogicTest {
    private val stored = listOf("clock", "ch", "resume", "vod", "wl", "hist", "newm", "news")
    private val standard = setOf("wl", "hist", "newm", "news")
    private fun item(id: String, kind: Kind = Kind.LIVE) = Item(id, kind, id, null, "u$id", null, "g")
    private fun films(vararg id: String) = id.map { item(it, Kind.MOVIE) }

    // Areas
    @Test fun threeAreasByDefault() = assertEquals(listOf("ch", "resume", "vod"), BoomerLogic.shown(stored, standard))
    @Test fun hiddenAreasAreGoneButTheScreenIsNeverEmpty() {
        assertEquals(listOf("ch"), BoomerLogic.shown(stored, standard + "resume" + "vod"))
        assertEquals(listOf("ch"), BoomerLogic.shown(stored, stored.toSet()))
    }
    @Test fun anOldRowThatIsStillOnKeepsMoviesAndSeriesOn() {
        assertEquals(listOf("ch", "vod"), BoomerLogic.shown(stored, setOf("resume", "vod", "wl", "hist", "news")))
    }
    @Test fun hidingMoviesAndSeriesAlsoHidesTheOldRows() {
        val h = BoomerLogic.setShown("vod", false, setOf("wl", "hist"))
        assertFalse("vod" in BoomerLogic.shown(stored, h))
        assertTrue("vod" in BoomerLogic.shown(stored, BoomerLogic.setShown("vod", true, h)))
    }
    @Test fun channelsStayExceptAnOlderVersionHidThem() {
        assertFalse(BoomerLogic.canHide("ch", stored, standard))
        assertTrue(BoomerLogic.canHide("ch", stored, standard + "ch"))
        assertTrue(BoomerLogic.canHide("vod", stored, standard))
    }
    @Test fun movingKeepsTheOldIdsInPlace() {
        val old = listOf("clock", "wl", "ch", "newm", "resume", "vod", "hist", "news")
        assertEquals(listOf("clock", "wl", "resume", "newm", "ch", "vod", "hist", "news"), BoomerLogic.move(old, "resume", -1))
        assertEquals(old, BoomerLogic.move(old, "ch", -1))
        assertEquals(old, BoomerLogic.move(old, "vod", 1))
    }
    @Test fun missingAreasAreAppended() = assertEquals(listOf("vod", "ch", "resume"), BoomerLogic.order(listOf("vod", "x")))

    // Content
    @Test fun channelsPickedThenFavoritesThenRecentThenFirst() {
        val live = listOf("a", "b", "c").map { item(it) }
        assertEquals(listOf("c", "a"), BoomerLogic.tiles(live, listOf("b"), emptyList(), listOf("c", "gone", "a")).map { it.id })
        assertEquals(listOf("b"), BoomerLogic.tiles(live, listOf("b"), listOf("a")).map { it.id })
        assertEquals(listOf("a"), BoomerLogic.tiles(live, emptyList(), listOf("a")).map { it.id })
        assertEquals(2, BoomerLogic.tiles(live, emptyList(), emptyList(), max = 2).size)
        assertTrue(BoomerLogic.tiles(emptyList(), listOf("b"), listOf("a")).isEmpty())
    }
    @Test fun aChannelThatIsTwiceInThePlaylistGivesOneTile() {
        // the tile key is the id: a second one would end the app
        val twice = listOf(item("a"), item("a"), item("b"))
        assertEquals(listOf("a", "b"), BoomerLogic.tiles(twice, emptyList(), emptyList()).map { it.id })
        assertEquals(listOf("b", "a"), BoomerLogic.tiles(twice, emptyList(), emptyList(), custom = listOf("b", "a", "b")).map { it.id })
    }
    @Test fun onlySeriesHaveAPageInTheSimpleMode() {
        assertTrue(BoomerLogic.hasPage(on = true, kind = Kind.SERIES))
        assertFalse(BoomerLogic.hasPage(on = true, kind = Kind.MOVIE))
        assertFalse(BoomerLogic.hasPage(on = true, kind = null))
        assertTrue(BoomerLogic.hasPage(on = false, kind = Kind.MOVIE))
        assertTrue(BoomerLogic.hasPage(on = false, kind = null))
    }
    @Test fun pickedTitlesComeBeforeTheOldRowsAndWithoutBothTheFavoritesShow() {
        val none = { emptyList<Item>() }
        assertEquals(listOf("p", "o"), BoomerLogic.films(films("p"), films("o", "p"), films("f"), films("w"), none).map { it.id })
        assertEquals(listOf("f", "w"), BoomerLogic.films(emptyList(), emptyList(), listOf(item("tv")) + films("f"), films("w", "f"), none).map { it.id })
        assertEquals(listOf("n"), BoomerLogic.films(emptyList(), emptyList(), emptyList(), emptyList(), { films("n") }).map { it.id })
    }
    @Test fun ownSelectionIsNeverCut() = assertEquals(60, BoomerLogic.films((1..60).map { item("p$it", Kind.MOVIE) }, films("o"), emptyList(), emptyList(), { emptyList() }).size)

    // Size
    @Test fun sizeFollowsTheOldValuesUntilOneIsStored() {
        assertEquals(0, BoomerLogic.size(null, 1, 1))
        assertEquals(0, BoomerLogic.size(null, 0, 0))
        assertEquals(1, BoomerLogic.size(null, 2, 1))
        assertEquals(1, BoomerLogic.size(null, 1, 3))
        assertEquals(0, BoomerLogic.size(0, 3, 3))
        assertEquals(1, BoomerLogic.size(9, 0, 0))
    }
    @Test fun twoOrThreeTilesFitWithAPieceOfTheNext() {
        for ((w, h) in listOf(960f to 540f, 1171f to 540f)) for (size in 0..1) {
            val g = BoomerLogic.grid(w, h, size)
            assertEquals(3 - size, g.columns)
            val used = g.pad + g.columns * (g.tileW + g.gap)
            assertTrue("$g", used < w - g.pad && g.tileH < h / 1.9f)
        }
    }
    @Test fun uprightTheTilesRunDown() {
        val g = BoomerLogic.grid(540f, 1171f, 0)
        assertTrue(g.wrap)
        assertEquals(2, g.columns)
        assertEquals(1, BoomerLogic.grid(540f, 1171f, 1).columns)
        assertTrue(2 * g.pad + g.columns * g.tileW + g.gap <= 540.5f)
    }

    // Focus
    private val rows = listOf("ch" to listOf("c1", "c2", "c3"), "resume" to listOf("r8"), "vod" to listOf("v8", "v9"))
    @Test fun focusStartsOnTheLastChannel() {
        assertEquals(BoomerLogic.Cell(0, 1), BoomerLogic.startCell(rows, null, listOf("c7", "c2")))
        assertEquals(BoomerLogic.Cell(0, 0), BoomerLogic.startCell(rows, null, emptyList()))
    }
    @Test fun focusReturnsToTheOpenedTitle() = assertEquals(BoomerLogic.Cell(2, 1), BoomerLogic.startCell(rows, "v9", listOf("c2")))
    @Test fun afterSwitchingInThePlayerTheFocusIsOnTheChannelWatchedLast() = assertEquals(BoomerLogic.Cell(0, 2), BoomerLogic.startCell(rows, "c1", listOf("c3")))
    @Test fun aTitleThatIsGoneFallsBackToTheFirstRow() {
        assertEquals(BoomerLogic.Cell(0, 0), BoomerLogic.startCell(rows, "vx", emptyList()))
        assertEquals(BoomerLogic.Cell(0, 0), BoomerLogic.startCell(rows.drop(1), null, listOf("c2")))
        assertNull(BoomerLogic.startCell(emptyList(), "v9", listOf("c2")))
    }

    // Series
    private val eps = listOf(1 to 1, 1 to 2, 2 to 1)
    @Test fun nextEpisode() {
        assertEquals(1, BoomerLogic.nextEpisode(eps, 1 to 2) { false })
        assertEquals(2, BoomerLogic.nextEpisode(eps, null) { it == (1 to 2) })
        assertEquals(0, BoomerLogic.nextEpisode(eps, 9 to 9) { false })
        assertEquals(0, BoomerLogic.nextEpisode(eps, null) { true })
        assertNull(BoomerLogic.nextEpisode(emptyList(), 1 to 1) { true })
    }

    // Quiet
    @Test fun onlyRemindersAndSecurityQuestionsAppearInTheSimpleMode() {
        assertEquals(setOf(BoomerLogic.Notice.REMINDER, BoomerLogic.Notice.SECURITY), BoomerLogic.Notice.entries.filter { BoomerLogic.allows(it, true) }.toSet())
        assertTrue(BoomerLogic.Notice.entries.all { BoomerLogic.allows(it, false) })
        assertFalse(BoomerLogic.allowsShortcut(ColourKeyLogic.Action.CATEGORY, true))
        assertTrue(BoomerLogic.allowsShortcut(ColourKeyLogic.Action.CHANNEL, true))
        assertTrue(BoomerLogic.allowsShortcut(ColourKeyLogic.Action.CATEGORY, false))
    }

    // Player keys
    @Test fun channelKeys() {
        assertEquals(Act.PREVIOUS, BoomerPlayerLogic.act(Key.LEFT, true, false))
        assertEquals(Act.NEXT, BoomerPlayerLogic.act(Key.RIGHT, true, false))
        assertEquals(Act.NEXT, BoomerPlayerLogic.act(Key.CHANNEL_UP, true, false))
        assertEquals(Act.PREVIOUS, BoomerPlayerLogic.act(Key.UP, true, false))
        assertEquals(Act.NEXT, BoomerPlayerLogic.act(Key.UP, true, true))
        assertEquals(Act.SHOW_NAME, BoomerPlayerLogic.act(Key.OK, true, false))
    }
    @Test fun movieKeys() {
        listOf(Key.OK, Key.LEFT, Key.RIGHT, Key.PLAY_PAUSE, Key.SEEK).forEach { assertEquals(Act.NORMAL, BoomerPlayerLogic.act(it, false, false)) }
        listOf(Key.UP, Key.DOWN, Key.MENU).forEach { assertEquals(Act.SHOW_NAME, BoomerPlayerLogic.act(it, false, false)) }
    }
    @Test fun volumeStaysWithTheTv() {
        assertEquals(Act.SYSTEM, BoomerPlayerLogic.act(Key.OTHER, true, false))
        assertEquals(Act.SYSTEM, BoomerPlayerLogic.act(Key.OTHER, false, false))
        assertEquals(Act.IGNORE, BoomerPlayerLogic.act(Key.DIGIT, true, false))
    }
}
