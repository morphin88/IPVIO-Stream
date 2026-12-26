package com.ipvio.stream

/**
 * T-300: which way an Xtream login loads first. Pure Kotlin, no Android imports.
 *
 * The provider's `get.php` list holds every episode of every series as its own entry (about 78 % of the entries in the
 * maintainer's test list). The API (`player_api.php`) writes one placeholder per series; the episodes come when a series is
 * opened (`LazySeries`). So a login loads through the API first, unless this login is known to need `get.php`.
 *
 * Stored value of `xt_api_<key>` (existing key, new meaning of a missing value):
 * - `true`: the API is the known-good path (as before T-300).
 * - `false` (new value): the API delivered an incomplete list or refused with HTTP 401/403 and `get.php` worked; this login stays on `get.php`.
 * - missing: not decided yet; API first (before T-300 a missing key meant `get.php` first).
 *
 * Origin of the "nothing would be lost" idea: VesperTV `PlaylistManager._switchToXtream` / `xtreamSwitchBlocker`
 * (https://github.com/NoXqc/VesperTV, GPL-3.0-only), rewritten here for IPVIO's address format.
 */
object XtreamFirstLogic {
    enum class Way { API_KNOWN, API_FIRST, LIST }

    /** Query parameters of a `get.php` address that the API path reproduces (the API ignores `output`). */
    private val PLAIN = setOf("username", "password", "type", "output")

    /**
     * An address with a parameter the API cannot reproduce (a filter such as a category or an own option) stays on `get.php`:
     * the user asked for exactly that list, a switch would lose the restriction.
     */
    fun keepsListPath(url: String): Boolean {
        val q = url.substringAfter('?', "")
        if (q.isEmpty()) return false
        return q.split('&').any { p ->
            val k = p.substringBefore('=').trim().lowercase()
            k.isNotEmpty() && k !in PLAIN
        }
    }

    /**
     * @param stored value of `xt_api_<key>`: null when the key is missing
     * @param url the playlist address
     */
    fun wayFor(stored: Boolean?, url: String): Way = when {
        stored == true -> Way.API_KNOWN
        stored == false -> Way.LIST
        keepsListPath(url) -> Way.LIST
        else -> Way.API_FIRST
    }

    /**
     * After an API-first load failed: may the marker `false` be written once `get.php` has worked? Only when the provider's API is
     * the problem, not the network (incomplete list or [apiBlocked]), and nothing was decided meanwhile.
     */
    fun markListAfterFallback(apiProblem: Boolean, markerPresent: Boolean): Boolean = apiProblem && !markerPresent

    /**
     * The login itself was refused (`user_info` says so): the same refusal would follow on `get.php`, so no fallback (some panels
     * block after a few tries). An HTTP 401 or 403 ([status] not 0) is not that: some providers block only `player_api.php` and
     * still serve `get.php` (#478), so `get.php` is tried.
     */
    fun isRefusal(message: String?, status: Int): Boolean = status == 0 && message?.startsWith("Zugang abgelehnt") == true

    /** The API answered HTTP 401 or 403. Once `get.php` has worked, this login stays on it (see [markListAfterFallback]). */
    fun apiBlocked(status: Int): Boolean = status == 401 || status == 403

    /**
     * S2-17: a login known to load through the API ([Way.API_KNOWN]) was answered with [status]. `get.php` is tried then too,
     * unless it has refused this login already ([listRefused]).
     */
    fun triesListAfterBlock(status: Int, listRefused: Boolean): Boolean = apiBlocked(status) && !listRefused

    /**
     * S2-17: may the answer of `get.php` replace what this login loaded through the API? It must be a list ([isList]), and one
     * without movies and series ([hasVod] false) must not replace a stored copy: the block may pass.
     */
    fun takesListAfterBlock(isList: Boolean, hasVod: Boolean, hasStored: Boolean): Boolean = isList && (hasVod || !hasStored)
}
