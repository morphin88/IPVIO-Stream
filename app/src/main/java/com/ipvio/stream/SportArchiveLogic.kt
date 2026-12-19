package com.ipvio.stream

/**
 * T-262g: pure rules of the Sports Hub Archive tab (no Android imports, covered by JVM tests).
 * A finished game is listed when a show of the TV guide that names the game can be played from the archive of a channel.
 * The catch-up rules themselves stay in [CatchupLogic]; the player is started through the existing archive hand-over of the Live TV Archive page.
 */
object SportArchiveLogic {
    /** The tab offers at most this many days back (the archive of the provider may be shorter, see [range]). */
    const val MAX_DAYS = 7

    /** At most this many channels have their guide read per day (cost limit on big playlists, unmeasured). */
    const val MAX_CHANNELS = 120

    /** A show belongs to a game when it starts at most this long before or after the kick-off (same as Watch Live). */
    const val START_TOLERANCE_SEC = 3 * 3600L

    /** Day offsets the tab can show: today back to [archiveDays] (at most [MAX_DAYS]); today alone without any archive. */
    fun range(archiveDays: Int): IntRange = -archiveDays.coerceIn(0, MAX_DAYS)..0

    /** Day chips, newest first (Today, Yesterday, ...). */
    fun chips(range: IntRange): List<Int> = range.toList().sortedDescending()

    /** The chosen day kept inside the range (it can leave it when the archive of the playlist gets shorter). */
    fun clampDay(day: Int, range: IntRange): Int = day.coerceIn(range)

    /** A game is a candidate when it is finished: state 2 (as `SportData.Game.state`) and not postponed or canceled (status kind 2). */
    fun isCandidate(state: Int, statusKind: Int): Boolean = state == 2 && statusKind == 2

    /** Is the start of a show close enough to the kick-off of the game? */
    fun startsNear(showStart: Long, gameStart: Long): Boolean = kotlin.math.abs(showStart - gameStart) <= START_TOLERANCE_SEC

    /**
     * The show of one channel that belongs to the game: finished at [now], starting near [gameStart], playable from the archive
     * ([playable]) and named by the game ([matches] gets the show and its distance to the kick-off in seconds). The nearest start wins.
     */
    fun bestShow(shows: List<EpgEntry>, gameStart: Long, now: Long, playable: (EpgEntry) -> Boolean, matches: (EpgEntry, Long) -> Boolean): EpgEntry? =
        shows.asSequence()
            .filter { it.end > it.start && it.end <= now && startsNear(it.start, gameStart) }
            .filter { playable(it) && matches(it, kotlin.math.abs(it.start - gameStart)) }
            .minByOrNull { kotlin.math.abs(it.start - gameStart) }

    /** One way to watch a game from the archive: a channel and its show. [diff] = distance of the show start to the kick-off in seconds. */
    class Hit<C>(val channel: C, val show: EpgEntry, val diff: Long)

    /** Hits of one game: the nearest start first, each channel once (its nearest show). */
    fun <C> rank(hits: List<Hit<C>>, idOf: (C) -> String): List<Hit<C>> =
        hits.sortedWith(compareBy({ it.diff }, { it.show.start })).distinctBy { idOf(it.channel) }

    /** Channels to read: [first] (channels already known for the game) before [rest], each once, at most [max]. Order is kept. */
    fun <T> channelsToRead(first: List<T>, rest: List<T>, idOf: (T) -> String, max: Int = MAX_CHANNELS): List<T> =
        (first + rest).distinctBy(idOf).take(max)

    /** List order: latest kick-off first, then popularity of the competition (lower first), then competition name. */
    fun <T> order(items: List<T>, startOf: (T) -> Long, popularityOf: (T) -> Int, groupOf: (T) -> String): List<T> =
        items.sortedWith(compareBy<T>({ -startOf(it) }, popularityOf, groupOf))

    /** Text of the day chip: 0 today, 1 yesterday, 2 by its date (offsets <= 0). */
    fun dayKind(offset: Int): Int = when (offset) { 0 -> 0; -1 -> 1; else -> 2 }
}
