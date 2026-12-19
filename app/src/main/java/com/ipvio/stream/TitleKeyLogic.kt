package com.ipvio.stream

/**
 * T-227a: identity key of a movie or series, so that the same title under different names ("Der Pate", "The Godfather")
 * is one card. Pure logic, no Android imports, covered by JVM tests.
 *
 * Order: the TMDB id the provider sent ("movie:238" / "tv:1396", exact, no network), then a trusted TMDB id from the metadata
 * cache ([trustedCachedId], off for now), then the title key `Item.mk` (title + year). Only the first two are TMDB based:
 * titles that share such a key are the same work. A title key alone keeps today's rule (T-099, T-067).
 */
object TitleKeyLogic {
    /**
     * TMDB id from the metadata cache that may be used as identity, or 0. Returns 0 until T-227g adds the `exact` flag to the
     * cache: a cached id can come from a wrong match (a remake, a title with the same name), and a wrong id would merge two
     * different titles into one card.
     */
    @Suppress("UNUSED_PARAMETER")
    fun trustedCachedId(cachedId: Int, exact: Boolean): Int = 0

    /** TMDB key of the provider's id, or null when the provider sent none. Same format as [TopRatedLogic.tmdbKey]. */
    fun providerKey(isTv: Boolean, providerTmdb: Int): String? = TopRatedLogic.tmdbKey(providerTmdb, isTv)

    /** TMDB based key of a title (provider id, else trusted cached id), or null when there is none. */
    fun tmdbKeyOf(isTv: Boolean, providerTmdb: Int, cachedId: Int = 0, cachedExact: Boolean = false): String? =
        providerKey(isTv, providerTmdb) ?: TopRatedLogic.tmdbKey(trustedCachedId(cachedId, cachedExact), isTv)

    /** Identity key: TMDB key when there is one, otherwise [mk]. */
    fun identity(isTv: Boolean, providerTmdb: Int, cachedId: Int, cachedExact: Boolean, mk: String): String =
        tmdbKeyOf(isTv, providerTmdb, cachedId, cachedExact) ?: mk
}
