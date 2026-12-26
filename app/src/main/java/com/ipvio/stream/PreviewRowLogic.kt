package com.ipvio.stream

/**
 * T-383: "Recommendations" on the Android TV home screen (a preview channel). No Android imports, so the JVM tests cover it.
 * The picks come from Discover; this part only turns picks into cards and keeps the channel in step.
 */
object PreviewRowLogic {
    /** The launchers that read preview channels keep about this many cards of one app. */
    const val MAX_CARDS = 8

    /** A card was selected on the home screen but could not be resolved within this time: forget the request. */
    const val REQUEST_TTL_MS = 5 * 60_000L

    /** Stored as the channel's own id, so the channel of this app is found again after a restart or a data clear. */
    const val CHANNEL_KEY = "ipvio_recommended"

    /** One card. [weight] is higher for a better rank: launchers sort the cards of a channel by it, highest first. */
    data class Card(val id: String, val title: String, val series: Boolean, val art: String?, val wideArt: Boolean, val weight: Int)

    /** The cards for [items] (best first): no live channel, no title twice, at most [MAX_CARDS]. [art] gives the picture and whether it is wide. */
    fun cards(items: List<Item>, art: (Item) -> Pair<String?, Boolean>): List<Card> {
        val seen = HashSet<String>()
        val picked = items.filter { it.kind != Kind.LIVE && it.title.isNotBlank() && seen.add(it.id) }.take(MAX_CARDS)
        return picked.mapIndexed { i, item ->
            val (url, wide) = art(item)
            val https = url?.takeIf { it.startsWith("http://") || it.startsWith("https://") }
            Card(item.id, item.title, item.kind == Kind.SERIES, https, wide && https != null, picked.size - i)
        }
    }

    /** A card that is already in the channel. */
    data class Row(val rowId: Long, val id: String)

    data class Plan(val insert: List<Card>, val update: List<Pair<Long, Card>>, val delete: List<Long>)

    /** Brings the channel in line with [cards]: a title that is no longer wanted, or a second card of one title, goes. */
    fun plan(rows: List<Row>, cards: List<Card>): Plan {
        val want = cards.associateBy { it.id }
        val taken = HashSet<String>()
        val update = ArrayList<Pair<Long, Card>>()
        val delete = ArrayList<Long>()
        for (r in rows) {
            val c = want[r.id]
            if (c == null || !taken.add(r.id)) delete.add(r.rowId) else update.add(r.rowId to c)
        }
        return Plan(cards.filter { it.id !in taken }, update, delete)
    }

    enum class Action { CLEAR, PUBLISH, KEEP }

    /**
     * [discoverOn]: Discover is on and a TMDB key works (without both there are no picks). [listLoaded]: the playlist is complete
     * in memory. [otherProfile]: the cards on the home screen belong to another profile, so they must not stay while this one's
     * list loads.
     */
    fun action(enabled: Boolean, discoverOn: Boolean, hasPlaylist: Boolean, listLoaded: Boolean, otherProfile: Boolean): Action = when {
        !enabled || !discoverOn || !hasPlaylist -> Action.CLEAR
        listLoaded -> Action.PUBLISH
        otherProfile -> Action.CLEAR
        else -> Action.KEEP
    }

    /** The ranking seed: one value per day, so the row stays the same while the viewer uses the TV and changes the next day. */
    fun daySeed(nowMs: Long): Long = nowMs / 86_400_000L

    /** The activity is exported, so a card id is only believed when this app published it for the profile that is active now. */
    fun accepts(id: String, published: Set<String>, shownProfile: Int, activeProfile: Int): Boolean =
        shownProfile == activeProfile && id in published
}
