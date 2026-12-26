package com.ipvio.stream

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.concurrent.ConcurrentHashMap

/**
 * Series with a placeholder (round 21): when loading an Xtream playlist via the API, each series has only one
 * entry in the list. The app fetches its episodes here when the series is opened or played – one request instead of
 * tens of thousands while loading. The result is remembered for the session.
 */
object LazySeries {
    private class Hit(val item: Item, val at: Long) { @Volatile var used = RecentLogic.next() }

    private val done = ConcurrentHashMap<String, Hit>()

    /** T-356: cache key per language version (Stalker series versions share their id). */
    private fun ck(i: Item) = LangMergeLogic.versionKey(i.id, i.lang)

    fun isStub(i: Item): Boolean = XtreamLogic.isLazy(i) || StalkerLogic.isLazy(i) || fromDb(i) || XtreamLogic.hasPlaceholder(i)

    /**
     * T-108 (R2): a series read from the playlist database for a list (search, Top lists, person pages …) comes without its
     * episodes; they are read from the database when it is opened or played, like a placeholder's from the provider.
     */
    private fun fromDb(i: Item): Boolean = i.kind == Kind.SERIES && i.episodes.isEmpty() && PlaylistStore.dbKey != null

    /** The series with its real episodes if already loaded; otherwise the series itself. */
    fun full(i: Item): Item {
        if (!isStub(i)) return i
        val h = done[ck(i)] ?: return i
        if (!LazyCacheLogic.fresh(h.at, System.currentTimeMillis())) return i
        h.used = RecentLogic.next()
        return h.item
    }

    fun loaded(i: Item): Boolean = !isStub(i) || full(i) !== i

    /** Remembers the loaded episodes of [i]; entries that are no longer used leave the memory (T-589). */
    private fun keep(i: Item, loaded: Item) {
        val now = System.currentTimeMillis()
        LazyCacheLogic.dropOld(done, now) { it.at }
        done[ck(i)] = Hit(loaded, now)
    }

    /** T-606: new list or low memory: only the series used last stay (one of them may be open). */
    fun trim() = RecentLogic.keepRecent(done) { it.used }

    /** Load episodes. null = the provider does not respond (network, login). */
    suspend fun load(ctx: Context, i: Item): Item? {
        val have = full(i)
        if (have !== i) return have
        if (fromDb(i)) {
            // R2: the episodes from the database; a provider placeholder among them is then loaded as before
            val r = withContext(Dispatchers.IO) { DbMatch.byId(i.id) } ?: return null
            if (r.episodes.isEmpty()) return null
            if (XtreamLogic.isLazy(r) || StalkerLogic.isLazy(r)) return load(ctx, r)?.also { keep(i, it) }
            // #104: a placeholder the login cannot be read from is not an episode: report "not loaded" instead of showing it
            if (XtreamLogic.hasPlaceholder(r)) { Diag.note("Series episodes: placeholder could not be resolved (database)"); return null }
            keep(i, r)
            return r
        }
        // Stalker portal: seasons and episodes via the portal's API
        val sUrls = StalkerLogic.lazyUrls(i)
        if (sUrls.isNotEmpty()) return withContext(Dispatchers.IO) {
            var eps: List<Episode>? = null
            for ((url, label) in sUrls) {
                val l = StalkerApi.episodeList(url) ?: continue
                eps = if (eps == null) l else MultiLogic.mergeEpisodes(eps, l, label.ifBlank { "2" })
            }
            val e = eps ?: return@withContext null
            if (e.isEmpty()) return@withContext null
            val r = i.copy(episodes = e)
            keep(i, r)
            r
        }
        val parts = XtreamLogic.lazyParts(i)
        if (parts.isEmpty()) {
            // #104: the placeholder is still there but its login cannot be read: not loaded, never shown as an episode
            if (XtreamLogic.hasPlaceholder(i)) { Diag.note("Series episodes: placeholder could not be resolved"); return null }
            return i
        }
        return withContext(Dispatchers.IO) {
            val api = PlaylistStore.xtreamApi(ctx)
            var eps: List<Episode>? = null
            for ((url, label, season) in parts) {
                val (acct, sid) = XtreamLogic.parseLazy(url) ?: continue
                // #151: a combined series has one placeholder per season; episodes numbered from season 1 move to that season
                val l = SeasonMergeLogic.remap(api.episodeList(acct, sid) ?: continue, season)
                eps = if (eps == null) l else MultiLogic.mergeEpisodes(eps, l, label.ifBlank { "2" })
            }
            val e = eps ?: return@withContext null
            if (e.isEmpty()) return@withContext null
            val r = i.copy(episodes = e)
            keep(i, r)
            r
        }
    }
}
