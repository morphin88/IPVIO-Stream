package com.ipvio.stream

/**
 * T-361 (issue #285): "Continue watching" on the Android TV home screen (Watch Next). No Android imports, so the JVM tests cover
 * it. [row] is also what the in-app "Continue watching" row shows, so both always use the same data.
 */
object WatchNextLogic {
    /** A card was selected on the home screen but the title did not show up in the list within this time: forget the request. */
    const val REQUEST_TTL_MS = 5 * 60_000L

    /**
     * The started titles that are in the list, newest first; [noAdult]: adult titles stay off the home pages. [hidden]: titles of
     * private categories (T-563): they can arrive from another device where the category is not private. They are only left out here;
     * the stored entry stays, or the live sync would delete it on the other device.
     */
    fun row(entries: List<Entry>, byId: Map<String, Item>, noAdult: Boolean, hidden: (Item) -> Boolean = { false }): List<Pair<Entry, Item>> =
        visible(entries.mapNotNull { e -> byId[e.itemId]?.let { e to it } }, noAdult, hidden)

    fun visible(joined: List<Pair<Entry, Item>>, noAdult: Boolean, hidden: (Item) -> Boolean = { false }): List<Pair<Entry, Item>> =
        joined.filterNot { (_, i) -> (noAdult && ParentalLogic.isAdult(i.group, i.title)) || hidden(i) }

    /** One card of the home screen. [season] and [episode] are 0 for movies and when unknown. */
    data class Card(
        val id: String, val title: String, val series: Boolean, val next: Boolean, val season: Int, val episode: Int,
        val positionMs: Long, val durationMs: Long, val engagedMs: Long, val art: String? = null, val wideArt: Boolean = false
    )

    fun card(e: Entry, item: Item, art: String? = null, wideArt: Boolean = false): Card {
        val series = item.kind == Kind.SERIES
        val se = if (!series) null else if (e.season > 0 || e.ep > 0) e.season to e.ep else ResumeLogic.seasonEp(e.title)
        return Card(
            e.itemId, item.title, series, e.next, se?.first ?: 0, se?.second ?: 0,
            e.pos.coerceAtLeast(0), e.dur.coerceAtLeast(0), e.ts,
            art?.takeIf { it.startsWith("http://") || it.startsWith("https://") }, wideArt
        )
    }

    /** A card that is already on the home screen. [browsable] false: the viewer removed it there. */
    data class Row(val rowId: Long, val id: String, val browsable: Boolean, val engagedMs: Long)

    data class Plan(val insert: List<Card>, val update: List<Pair<Long, Card>>, val delete: List<Long>)

    /**
     * Brings the home screen in line with [cards]. A card the viewer removed there stays removed until the title is watched again
     * (a newer time than the removed card has).
     */
    fun plan(rows: List<Row>, cards: List<Card>): Plan {
        val want = cards.associateBy { it.id }
        val taken = HashSet<String>()
        val update = ArrayList<Pair<Long, Card>>()
        val delete = ArrayList<Long>()
        for (r in rows) {
            val c = want[r.id]
            when {
                c == null || r.id in taken -> delete.add(r.rowId)   // gone, or a second card of the same title
                r.browsable -> { taken.add(r.id); update.add(r.rowId to c) }
                c.engagedMs > r.engagedMs -> delete.add(r.rowId)    // watched again: a fresh card replaces the removed one
                else -> taken.add(r.id)
            }
        }
        return Plan(cards.filter { it.id !in taken }, update, delete)
    }

    enum class Action { CLEAR, PUBLISH, KEEP }

    /**
     * [listLoaded]: the playlist is complete in memory (a half-loaded list would drop cards). [otherProfile]: the cards on the
     * home screen belong to another profile, so they must not stay while this one's list loads.
     */
    fun action(enabled: Boolean, hasPlaylist: Boolean, hasEntries: Boolean, listLoaded: Boolean, otherProfile: Boolean): Action = when {
        !enabled || !hasPlaylist || !hasEntries -> Action.CLEAR
        listLoaded -> Action.PUBLISH
        otherProfile -> Action.CLEAR
        else -> Action.KEEP
    }
}
