package com.ipvio.stream

/** T-597: decisions of the add form and the edit window of a playlist. Pure Kotlin, no Android imports. */
object PlaylistFormLogic {
    /**
     * S16-13: "Add" may name a playlist that is saved already ([isNew] false). The form does not show what is stored for it,
     * so its backup servers are written only when the user changed the fields.
     */
    fun writesBackups(isNew: Boolean, typed: List<String>, start: List<String>): Boolean =
        isNew || typed.filter { it.isNotBlank() } != start.filter { it.isNotBlank() }

    /** S16-13: the same rule for the identifier choice ("Identifier: VLC / IPVIO"). */
    fun writesIdentifier(isNew: Boolean, chosen: Boolean, start: Boolean): Boolean = isNew || chosen != start

    /**
     * S16-14: is the new address [to] certainly the same playlist as [from]? An Xtream login with the same user on the same
     * server, or the same user and password on another one; a portal with the same address and MAC; with a login file
     * ([loginFile]) any Xtream login it names. Everything else may be another provider: not certain.
     */
    fun samePlaylist(from: String, to: String, loginFile: Boolean): Boolean {
        val a = XtreamLogic.fromUrl(from)
        val b = XtreamLogic.fromUrl(to)
        if (a != null && b != null)
            return loginFile || (a.user == b.user && (a.base.equals(b.base, ignoreCase = true) || a.pass == b.pass))
        val p = StalkerLogic.parse(from) ?: return false
        val q = StalkerLogic.parse(to) ?: return false
        return p.portal == q.portal && p.mac == q.mac
    }

    /**
     * S16-19: where the playlist [url] stands in [now]. [before] is the list in which it was last found: with the same
     * entries around it, the one at its place is this playlist with a new address. Null = it is gone.
     */
    fun follow(before: List<String>, url: String, now: List<String>): Int? {
        val i = now.indexOf(url)
        if (i >= 0) return i
        val at = before.indexOf(url)
        if (at < 0 || now.size != before.size) return null
        return if (before.indices.all { it == at || before[it] == now[it] }) at else null
    }

    /** A copy this young may belong to a load that has not noted it yet. */
    const val COPY_GRACE_MS = 10 * 60_000L

    /**
     * S16-18: of the playlist files copied since the app started ([made]: address and time), which to delete and which to stop
     * watching. [saved] = addresses of the playlists (they delete their file themselves), [loading] = the remembered and the
     * running load.
     */
    fun leftCopies(made: Map<String, Long>, saved: Set<String>, loading: Set<String>, now: Long): Pair<List<String>, List<String>> {
        val remove = made.filter { (url, at) -> url !in saved && url !in loading && now - at > COPY_GRACE_MS }.keys.toList()
        return remove to (made.keys.filter { it in saved } + remove)
    }

    /** S16-18: the copies of this run that have not been a playlist. Calls come from several threads. */
    class Copies {
        private val made = java.util.concurrent.ConcurrentHashMap<String, Long>()

        fun made(url: String, at: Long) { made[url] = at }

        /** It is a playlist: never deleted here again, also when a restore removes that playlist ("Undo last restore"). */
        fun becamePlaylist(url: String) { made.remove(url) }

        val isEmpty: Boolean get() = made.isEmpty()

        /** The addresses whose files are to be deleted now, see [leftCopies]. */
        fun sweep(saved: Set<String>, loading: Set<String>, now: Long): List<String> {
            val (remove, forget) = leftCopies(made.toMap(), saved, loading, now)
            forget.forEach { made.remove(it) }
            return remove
        }
    }
}
