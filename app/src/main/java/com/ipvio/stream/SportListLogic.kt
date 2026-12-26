package com.ipvio.stream

/**
 * T-490: the lists of the Sports Hub are filled with data from outside (results service, TV guide, playlist), which can deliver the
 * same entry twice. A lazy list throws when two items share a key, so entries are shown once and keys are made unique here.
 * No Android imports (`SportListLogicTest`).
 */
object SportListLogic {
    /** The same headline once (also when two competitions carry it), in the order it arrived. */
    fun <T> onceByHeadline(news: List<T>, headline: (T) -> String): List<T> = news.distinctBy { headline(it).trim().lowercase() }

    /** Keys of the rows of a cell list: the key of the first cell of every row, unique whatever the service sends. */
    fun <T> rowKeys(rows: List<List<T>>, key: (T) -> String): List<String> = LazyKeysLogic.unique(rows.map { "cells-" + key(it.first()) })

    /**
     * T-594: [keys] (of [rowKeys]) with the row under the cursor keeping the key it had. [held] = the key of a cell with the cursor and
     * the key of its row. A game that is added or leaves above moves every game by one place, so all rows below get a new first game;
     * with a new key the row under the cursor was removed together with the cursor. The keys stay unique: another row that starts with
     * the game the kept key was made of gets a different one.
     */
    fun <T> holdRow(keys: List<String>, rows: List<List<T>>, held: Map<String, String>, key: (T) -> String): List<String> {
        if (held.isEmpty()) return keys
        val at = rows.indexOfFirst { r -> r.any { key(it) in held } }
        if (at < 0) return keys
        val kept = rows[at].firstNotNullOf { held[key(it)] }
        if (keys[at] == kept) return keys
        val used = keys.toHashSet().apply { add(kept) }
        return keys.mapIndexed { i, k ->
            if (i == at) kept
            else if (k != kept) k
            else generateSequence(2) { it + 1 }.map { "$k#moved$it" }.first { used.add(it) }
        }
    }
}
