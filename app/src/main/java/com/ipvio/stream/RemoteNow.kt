package com.ipvio.stream

import androidx.media3.common.C
import androidx.media3.common.Player
import androidx.media3.common.TrackSelectionOverride
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeoutOrNull

/** T-382: the Android side of [RemoteNowLogic] for [RemoteHub]. */
object RemoteNow {
    /** Guide of an Xtream or Stalker channel: after an unanswered request wait this long before asking again. */
    private const val EPG_RETRY_MS = 60_000L
    @Volatile private var askedId = ""
    @Volatile private var askedAt = 0L

    /** Picture and guide of the running title, added to the state. Not on the main thread (may load the guide). */
    fun extras(state: String, id: String, live: Boolean): String {
        val item = PlaylistStore.channels.firstOrNull { it.id == id } ?: return state
        val (now, next) = if (live) RemoteNowLogic.nowNext(guide(item), System.currentTimeMillis() / 1000) else null to null
        return RemoteNowLogic.withNow(state, id, RemoteBrowse.poster(item), now, next)
    }

    private fun guide(i: Item): List<EpgEntry> {
        if (Xmltv.hasItem(i)) return Xmltv.forItem(i)
        Epg.peek(i)?.let { return it }
        if (!Epg.supported(i)) return emptyList()
        val t = System.currentTimeMillis()
        if (askedId == i.id && t - askedAt < EPG_RETRY_MS) return emptyList()
        askedId = i.id
        askedAt = t
        return runCatching { runBlocking { withTimeoutOrNull(1_500) { Epg.now(i) } } }.getOrNull().orEmpty()
    }

    private fun list(p: Player, type: Int): List<RemoteNowLogic.Track> = collectTracks(p, type).map {
        val f = it.group.getTrackFormat(it.idx)
        RemoteNowLogic.Track(f.label.orEmpty(), f.language?.takeIf { l -> l != "und" }.orEmpty(), f.channelCount, it.selected,
            it.group.isTrackSupported(it.idx))
    }

    /** Main thread only. */
    fun tracks(p: Player): String = RemoteNowLogic.tracks(list(p, C.TRACK_TYPE_AUDIO), list(p, C.TRACK_TYPE_TEXT),
        p.trackSelectionParameters.disabledTrackTypes.contains(C.TRACK_TYPE_TEXT))

    /**
     * Main thread only. [kind] "a" audio or "s" subtitles, [index] as in [tracks]; -1 switches subtitles off.
     * The same selection as in the track menu of the player. False when there is no such track.
     */
    fun select(p: Player, kind: String, index: Int): Boolean {
        val type = when (kind) { "a" -> C.TRACK_TYPE_AUDIO; "s" -> C.TRACK_TYPE_TEXT; else -> return false }
        if (type == C.TRACK_TYPE_TEXT && index == -1) {
            p.trackSelectionParameters = p.trackSelectionParameters.buildUpon().setTrackTypeDisabled(type, true).build()
            return true
        }
        val t = collectTracks(p, type).getOrNull(index) ?: return false
        var b = p.trackSelectionParameters.buildUpon()
        if (type == C.TRACK_TYPE_TEXT) b = b.setTrackTypeDisabled(type, false)
        p.trackSelectionParameters = b.setOverrideForType(TrackSelectionOverride(t.group.mediaTrackGroup, t.idx)).build()
        return true
    }
}
