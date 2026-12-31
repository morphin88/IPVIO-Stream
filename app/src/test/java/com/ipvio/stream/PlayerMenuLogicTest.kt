package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** The player menus have one level and no entry of the former single list got lost. */
class PlayerMenuLogicTest {
    private val bools = listOf(false, true)

    @Test fun filmMenuStartsWithTheFrequentOnes() {
        for (series in bools) {
            val rows = PlayerMenuLogic.film(series)
            assertEquals("twice", rows.size, rows.toSet().size)
            assertEquals(listOf(PlayerMenuLogic.TRACKS, PlayerMenuLogic.ASPECT), rows.take(2))
        }
    }

    @Test fun filmMenuHoldsEveryFormerEntryOnOneLevel() {
        for (series in bools) {
            // the single list before T-393; 40 = audio and subtitles, which had its own key then
            val before = buildList {
                addAll(listOf(0, 1, 30, 31, 2, 3, 4))
                if (series) addAll(listOf(5, 13))
                addAll(listOf(6, 10, 14, 11, 8, 7, 40))
            }
            assertEquals(before.toSet(), PlayerMenuLogic.film(series).toSet())
        }
    }

    @Test fun liveMenuHoldsOnlyWhatMakesSense() {
        val plain = PlayerMenuLogic.live(subtitles = false, quality = false, lastChannel = false, seekable = false, speed = false)
        assertEquals(
            listOf(PlayerMenuLogic.TRACKS, PlayerMenuLogic.AV_DELAY, PlayerMenuLogic.ASPECT, PlayerMenuLogic.SECOND, PlayerMenuLogic.SLEEP,
                PlayerMenuLogic.CLOCK, PlayerMenuLogic.FIELD, PlayerMenuLogic.ARRANGE, PlayerMenuLogic.TECH, PlayerMenuLogic.EXTERNAL),
            plain
        )
        val all = PlayerMenuLogic.live(subtitles = true, quality = true, lastChannel = true, seekable = true, speed = true)
        assertEquals("twice", all.size, all.toSet().size)
        assertEquals(
            setOf(PlayerMenuLogic.SUB_STYLE, PlayerMenuLogic.SUB_DELAY, PlayerMenuLogic.QUALITY, PlayerMenuLogic.LAST_CHANNEL,
                PlayerMenuLogic.SPEED, PlayerMenuLogic.STEP),
            all.toSet() - plain.toSet()
        )
        // films and series only
        for (id in listOf(PlayerMenuLogic.AUTO_NEXT, PlayerMenuLogic.SKIP_OUTRO, PlayerMenuLogic.BAR_END_TIME, PlayerMenuLogic.END_TIME)) {
            assertFalse(id in all)
        }
    }

    @Test fun secondPictureMenuHasEverySetting() {
        assertEquals(setOf(21, 22, 23, 24, 25, 26), PlayerMenuLogic.second(split = false).toSet())
        assertEquals(setOf(21, 22, 23, 26), PlayerMenuLogic.second(split = true).toSet())
        assertEquals(PlayerMenuLogic.SECOND_OFF, PlayerMenuLogic.second(true).last())
    }

    @Test fun switchesAndQuietValues() {
        assertTrue(PlayerMenuLogic.isSwitch(PlayerMenuLogic.AUTO_NEXT))
        assertFalse("opens a page", PlayerMenuLogic.isSwitch(PlayerMenuLogic.CLOCK))
        assertFalse(PlayerMenuLogic.isActive("Aus")); assertFalse(PlayerMenuLogic.isActive(AvSyncLogic.label(0)))
        assertTrue(PlayerMenuLogic.isActive("30 min"))
    }

    @Test fun nameOfAKeyIsCentredAndStaysOnTheScreen() {
        assertEquals(480f, PlayerBarLogic.labelX(500f, 60, 100, 1920, 56), 0.01f)
        assertEquals("left edge", 56f, PlayerBarLogic.labelX(56f, 60, 300, 1920, 56), 0.01f)
        assertEquals("right edge", 1564f, PlayerBarLogic.labelX(1804f, 60, 300, 1920, 56), 0.01f)
        assertEquals("wider than the screen", 56f, PlayerBarLogic.labelX(500f, 60, 1900, 1920, 56), 0.01f)
    }
}
