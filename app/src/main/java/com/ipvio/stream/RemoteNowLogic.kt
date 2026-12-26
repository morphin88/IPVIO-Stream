package com.ipvio.stream

/**
 * T-382: "now playing" card, quick start bar and track choice of the phone remote, pure parts without Android.
 */
object RemoteNowLogic {
    /** Most recently watched channels shown before the favorites, and the length of the whole bar. */
    const val QUICK_RECENT = 6
    const val QUICK_MAX = 24

    /**
     * The channels of the quick start bar: the last watched ones first (newest first), then the favorites that are not
     * already there. [history] and [favs] may contain movies and series; only ids in [live] are kept.
     */
    fun quickIds(history: List<String>, favs: List<String>, live: Set<String>): List<String> {
        val recent = history.filter { it in live }.distinct().take(QUICK_RECENT)
        return (recent + favs.filter { it in live }).distinct().take(QUICK_MAX)
    }

    /** The show running at [nowSec] and the one after it (each null if the guide does not know it). */
    fun nowNext(list: List<EpgEntry>, nowSec: Long): Pair<EpgEntry?, EpgEntry?> {
        val cur = list.firstOrNull { nowSec >= it.start && nowSec < it.end }
        val from = cur?.end ?: nowSec
        return cur to list.filter { it.start >= from && it !== cur }.minByOrNull { it.start }
    }

    /** Adds id, picture and the guide of the running channel to the [RemoteLogic.state] text. Without values it stays as it is. */
    fun withNow(state: String, id: String, poster: String?, now: EpgEntry?, next: EpgEntry?): String {
        val b = StringBuilder(state.dropLast(1))
        if (id.isNotEmpty()) b.append(",\"id\":").append(RemoteLogic.q(id))
        if (!poster.isNullOrBlank()) b.append(",\"p\":").append(RemoteLogic.q(poster))
        if (now != null) b.append(",\"np\":").append(RemoteLogic.q(now.title)).append(",\"ns\":").append(now.start).append(",\"ne\":").append(now.end)
        if (next != null) b.append(",\"xp\":").append(RemoteLogic.q(next.title)).append(",\"xs\":").append(next.start)
        return b.append('}').toString()
    }

    /** Position in ms for the phone's seek bar: [sec] seconds, inside the title. Null when the length is unknown. */
    fun seekMs(sec: Long?, durMs: Long): Long? = if (sec == null || durMs <= 0) null else sec.coerceIn(0, durMs / 1000) * 1000

    /** One audio or subtitle track: own name, language code, number of channels, selected, playable on this device. */
    class Track(val name: String, val lang: String, val channels: Int, val selected: Boolean, val ok: Boolean)

    private fun track(t: Track): String = "{\"n\":" + RemoteLogic.q(t.name) + ",\"l\":" + RemoteLogic.q(t.lang) +
        ",\"c\":" + t.channels.coerceAtLeast(0) + ",\"s\":" + t.selected + ",\"ok\":" + t.ok + "}"

    /** All tracks of the running title: "a" audio, "t" subtitles, "off" = subtitles are switched off. */
    fun tracks(audio: List<Track>, subs: List<Track>, subsOff: Boolean): String =
        "{\"a\":" + RemoteLogic.arr(audio.map(::track)) + ",\"t\":" + RemoteLogic.arr(subs.map(::track)) + ",\"off\":" + subsOff + "}"
}
