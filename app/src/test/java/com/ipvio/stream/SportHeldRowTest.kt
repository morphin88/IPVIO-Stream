package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** T-594: the row with the cursor keeps its key while games are added and leave above it. */
class SportHeldRowTest {
    private fun rows(games: List<String>) = games.chunked(2)
    private fun plain(games: List<String>) = SportListLogic.rowKeys(rows(games)) { it }
    private fun keys(games: List<String>, held: Pair<String, String>?) = SportListLogic.holdRow(plain(games), rows(games), listOfNotNull(held).toMap()) { it }

    @Test
    fun withoutACursorTheKeysAreAsBefore() {
        val games = listOf("a", "b", "c", "d", "a", "e")
        assertEquals(plain(games), keys(games, null))
        assertEquals(plain(games), keys(games, Pair("gone", "cells-gone")))
    }

    @Test
    fun aGameAddedAboveLeavesTheKeyOfTheRowWithTheCursor() {
        // Cursor on d, the second game of the row "cells-c"
        assertEquals(listOf("cells-x", "cells-b", "cells-c"), keys(listOf("x", "a", "b", "c", "d"), Pair("d", "cells-c")))
        // Cursor on c, the first game of its row: it moves to the second place of the row above
        assertEquals(listOf("cells-x", "cells-c", "cells-d"), keys(listOf("x", "a", "b", "c", "d"), Pair("c", "cells-c")))
    }

    @Test
    fun aGameThatLeavesAboveLeavesTheKeyOfTheRowWithTheCursor() {
        assertEquals(listOf("cells-c", "cells-d"), keys(listOf("b", "c", "d"), Pair("c", "cells-c")))
    }

    @Test
    fun aRowThatWouldGetTheSameKeyGetsAnother() {
        // b keeps the key made of a, a starts a row of its own
        val k = keys(listOf("a", "x", "b", "c"), Pair("b", "cells-a"))
        assertEquals("cells-a", k[1])
        assertEquals(2, k.toSet().size)
    }

    @Test
    fun theCursorOfAPageBelowIsNotMixedUp() {
        // A league page lies above the list; its cursor is on a game of its own
        val games = listOf("x", "a", "b", "c", "d")
        val held = linkedMapOf("oz" to "cells-oy", "d" to "cells-c")
        assertEquals(listOf("cells-x", "cells-b", "cells-c"), SportListLogic.holdRow(plain(games), rows(games), held) { it })
    }

    @Test
    fun theKeysStayUniqueAndTheCursorKeepsItsRowInARandomRun() {
        val rnd = java.util.Random(594)
        var next = 0
        var games = List(20) { "g${next++}" }
        var held = Pair(games[9], keys(games, null)[4])
        repeat(3000) {
            val m = games.toMutableList()
            repeat(1 + rnd.nextInt(3)) {
                when (rnd.nextInt(3)) {
                    0 -> m.add(rnd.nextInt(m.size + 1), "g${next++}")
                    1 -> m.indices.random(kotlin.random.Random(rnd.nextLong())).let { i -> if (m[i] != held.first && m.size > 5) m.removeAt(i) }
                    // the service sends a game twice, or a game changes its place
                    else -> if (rnd.nextInt(4) == 0) m.add(rnd.nextInt(m.size), m[rnd.nextInt(m.size)]) else m.add(rnd.nextInt(m.size), m.removeAt(m.indexOf(held.first)))
                }
            }
            games = m.distinct().take(40).let { if (held.first in it) it else it + held.first }.let { if (rnd.nextInt(5) == 0) it + it[0] else it }
            val k = keys(games, held)
            assertEquals(k.size, k.toSet().size)
            assertTrue(held.second in k)
            val at = k.indexOf(held.second)
            assertTrue(held.first in rows(games)[at])
            // now and then the cursor moves to another game
            if (rnd.nextInt(10) == 0) { val r = rnd.nextInt(k.size); held = Pair(rows(games)[r].last(), k[r]) }
        }
    }
}
