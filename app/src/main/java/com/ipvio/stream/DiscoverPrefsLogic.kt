package com.ipvio.stream

/**
 * T-275b: settings and profile of IPVIO Discover, pure part (no Android imports, JVM-testable). [DiscoverStore] reads and
 * writes them in the per-profile preferences file `ipvio_discover` (decision D1). Not called anywhere yet.
 *
 * Rules (plan T-275, section 6):
 * - Switching Discover off keeps every setting and the profile; only a reset or a clear removes data.
 * - With [Settings.learn] off nothing is written: every update function returns its input unchanged.
 */
object DiscoverPrefsLogic {

    /** Name of the preferences file, opened per profile through `Profiles.sp`. New name, nothing renamed. */
    const val FILE = "ipvio_discover"

    // ---- Keys in FILE. Stored data: do not rename (CLAUDE.md section 5). ----
    const val K_ON = "on"
    const val K_MENU_OFF = "menuOff"
    const val K_PICKER = "picker"
    const val K_PERSONAL = "personal"
    const val K_LEARN = "learn"
    const val K_EXPLAIN = "explain"
    const val K_AUTO_UPDATE = "autoUpdate"
    const val K_USE_HISTORY = "useHistory"
    const val K_LIKED = "liked"
    const val K_DISLIKED = "disliked"
    const val K_MOODS = "moods"
    const val K_HISTORY = "history"

    /** T-275f: the last picker choice (`DiscoverScreenLogic.encodeChoice`), written only while learning is allowed. */
    const val K_LAST = "last"

    /** Keys of the profile data (removed by [resetProfile] in the store). */
    val PROFILE_KEYS = listOf(K_LIKED, K_DISLIKED, K_MOODS)

    /** Result history: the last results, newest first. */
    const val HISTORY_MAX = 50

    /** Upper bound of liked and disliked titles each; the oldest entry drops out. */
    const val SIGNALS_MAX = 500

    /**
     * The switches. Defaults follow plan section 6. [on] is null while nothing is stored: then [effectiveOn] decides
     * (decision D3). Changing [on] never touches the profile data.
     */
    data class Settings(
        val on: Boolean? = null,
        val menuOff: Boolean = true,
        val picker: Boolean = true,
        val personal: Boolean = true,
        val learn: Boolean = true,
        val explain: Boolean = true,
        val autoUpdate: Boolean = false,
        val useHistory: Boolean = true
    )

    /**
     * Decision D3 as read on 14 Dec 2026 (**to be confirmed** by the maintainer, visible only from T-275e/g): a stored
     * choice wins; without one, an existing user with a working TMDB key gets Discover on, a new user gets it off until the
     * setup step asks.
     */
    fun effectiveOn(stored: Boolean?, keyWorks: Boolean, existingUser: Boolean): Boolean =
        stored ?: (existingUser && keyWorks)

    /** True when Discover may store learning data: switched on and [Settings.learn] on. */
    fun mayLearn(s: Settings, on: Boolean): Boolean = on && s.learn

    /** One liked or disliked title: its TMDB key ("m:603", "t:1399") and its TMDB genre ids for the genre affinity. */
    data class Signal(val tmdbKey: String, val genreIds: List<Int> = emptyList())

    /** The learned part, per profile. [history] holds item ids of shown results, newest first. */
    data class Profile(
        val liked: List<Signal> = emptyList(),
        val disliked: List<Signal> = emptyList(),
        val moods: Map<String, Int> = emptyMap(),
        val history: List<String> = emptyList()
    )

    // ---- Updates. Each returns the profile unchanged when learning is not allowed. ----

    /** Likes a title: moves it to the front of [Profile.liked] and removes it from [Profile.disliked]. */
    fun like(p: Profile, sig: Signal, allowed: Boolean): Profile {
        if (!allowed || !validKey(sig.tmdbKey)) return p
        return p.copy(
            liked = (listOf(sig) + p.liked.filter { it.tmdbKey != sig.tmdbKey }).take(SIGNALS_MAX),
            disliked = p.disliked.filter { it.tmdbKey != sig.tmdbKey }
        )
    }

    /** "Not interested": moves the title to the front of [Profile.disliked] and removes it from [Profile.liked]. */
    fun dislike(p: Profile, sig: Signal, allowed: Boolean): Profile {
        if (!allowed || !validKey(sig.tmdbKey)) return p
        return p.copy(
            disliked = (listOf(sig) + p.disliked.filter { it.tmdbKey != sig.tmdbKey }).take(SIGNALS_MAX),
            liked = p.liked.filter { it.tmdbKey != sig.tmdbKey }
        )
    }

    /** "Undo" in the profile: removes the title from both lists, so a liked or "Not interested" title can come back. */
    fun undo(p: Profile, tmdbKey: String, allowed: Boolean): Profile {
        if (!allowed) return p
        return p.copy(liked = p.liked.filter { it.tmdbKey != tmdbKey }, disliked = p.disliked.filter { it.tmdbKey != tmdbKey })
    }

    /** Counts one pick of [moodKey]. */
    fun countMood(p: Profile, moodKey: String, allowed: Boolean): Profile {
        if (!allowed || !validToken(moodKey)) return p
        return p.copy(moods = p.moods + (moodKey to (p.moods[moodKey] ?: 0) + 1))
    }

    /** Adds shown results to the front of the history, without doubles, at most [HISTORY_MAX]. */
    fun addHistory(p: Profile, itemIds: List<String>, allowed: Boolean): Profile {
        if (!allowed) return p
        val fresh = itemIds.filter { it.isNotEmpty() && '\n' !in it }.distinct()
        if (fresh.isEmpty()) return p
        return p.copy(history = (fresh + p.history.filter { it !in fresh }).take(HISTORY_MAX))
    }

    /** "Reset recommendation profile": likes, dislikes and mood counts go; the result history and all settings stay. */
    fun resetProfile(p: Profile): Profile = p.copy(liked = emptyList(), disliked = emptyList(), moods = emptyMap())

    /** "Clear recommendation history": only the result history goes. */
    fun clearHistory(p: Profile): Profile = p.copy(history = emptyList())

    // ---- Text formats of the stored values ----

    /** One signal per line: `m:603|28,878`. */
    fun encodeSignals(list: List<Signal>): String =
        list.joinToString("\n") { it.tmdbKey + "|" + it.genreIds.joinToString(",") }

    /** Reads [encodeSignals]; broken lines are skipped, doubles keep the first. */
    fun decodeSignals(s: String?): List<Signal> =
        s.orEmpty().split('\n').mapNotNull { line ->
            val key = line.substringBefore('|').trim()
            if (!validKey(key)) return@mapNotNull null
            val genres = line.substringAfter('|', "").split(',').mapNotNull { it.trim().toIntOrNull() }
            Signal(key, genres)
        }.distinctBy { it.tmdbKey }.take(SIGNALS_MAX)

    /** `funny=3,scary=1`. */
    fun encodeMoods(m: Map<String, Int>): String =
        m.entries.filter { it.value > 0 && validToken(it.key) }.joinToString(",") { it.key + "=" + it.value }

    fun decodeMoods(s: String?): Map<String, Int> {
        val out = LinkedHashMap<String, Int>()
        s.orEmpty().split(',').forEach { part ->
            val k = part.substringBefore('=').trim()
            val v = part.substringAfter('=', "").trim().toIntOrNull()
            if (validToken(k) && v != null && v > 0) out[k] = v
        }
        return out
    }

    /** Item ids, one per line. */
    fun encodeHistory(list: List<String>): String = list.joinToString("\n")

    fun decodeHistory(s: String?): List<String> =
        s.orEmpty().split('\n').filter { it.isNotEmpty() }.distinct().take(HISTORY_MAX)

    /** TMDB key as written by `DiscoverLogic.tmdbKey`: "m:" or "t:" and a positive number. */
    fun validKey(k: String): Boolean {
        if (k.length < 3 || k[1] != ':' || (k[0] != 'm' && k[0] != 't')) return false
        val n = k.substring(2).toIntOrNull() ?: return false
        return n > 0
    }

    private fun validToken(k: String): Boolean = k.isNotEmpty() && k.all { it.isLetterOrDigit() || it == '_' }
}
