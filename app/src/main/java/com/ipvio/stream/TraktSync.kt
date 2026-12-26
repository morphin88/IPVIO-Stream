package com.ipvio.stream

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject

/**
 * Trakt sync, read-only (T-031 steps 4 and 5). Takes the watched movies and episodes and the watchlist from the connected
 * Trakt account into the app:
 * - categories "Trakt · Gesehen" and "Trakt · Merkliste" in Movies and Series ([ImportedLists], replaced on every sync);
 * - watched marks in the episode lists and on movies ([EpProgress]), added only, never removed or lowered.
 * Nothing is written to Trakt. Runs after the sign-in, at app start at most every 6 hours, and on "Sync now".
 * Tokens never go into logs; the diagnostics line has numbers only.
 */
object TraktSync {
    enum class Result { OK, NOT_CONNECTED, NO_PLAYLIST, SIGN_IN_AGAIN, NETWORK }

    private const val PREFS = "ipvio_trakt"
    private const val LAST = "lastSync"
    private const val SUMMARY = "lastSummary"
    private val JSON = "application/json".toMediaType()
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO + BgWork.guard)   // T-093: errors logged, no app crash

    /** True while a sync runs (the settings page shows it). */
    var running by mutableStateOf(false)
        private set
    /** Short result of the last sync for the settings page ("" = none yet). */
    var status by mutableStateOf("")
        private set

    private fun prefs(c: Context) = Profiles.sp(c, PREFS)

    fun lastSyncMs(c: Context): Long = prefs(c).getLong(LAST, 0L)
    fun lastSummary(c: Context): String = prefs(c).getString(SUMMARY, "") ?: ""

    /** T-075: automatic sync interval in ms (see [TraktSyncLogic.INTERVAL_CHOICES]); default 6 hours. */
    private const val INTERVAL = "autoInterval"
    fun autoInterval(c: Context): Long = prefs(c).getLong(INTERVAL, TraktSyncLogic.AUTO_INTERVAL_MS)
    fun setAutoInterval(c: Context, ms: Long) { prefs(c).edit().putLong(INTERVAL, ms).apply() }

    /** App start: sync when connected, a playlist is loaded and the interval setting says it is due. */
    fun autoSync(c: Context) {
        val app = c.applicationContext
        if (running || TraktAuth.stored(app) == null) return   // T-562: decrypted in the worker, not here on the main thread
        if (!TraktSyncLogic.autoDue(System.currentTimeMillis(), lastSyncMs(app), autoInterval(app))) return
        if (PlaylistStore.channels.isEmpty()) return
        syncAsync(app)
    }

    /** "Sync now" and right after the sign-in. */
    fun syncAsync(c: Context) {
        val app = c.applicationContext
        if (running) return
        running = true
        scope.launch {
            val r = try { runCurrent(app) } catch (e: Exception) { Result.NETWORK } finally { running = false }
            status = when (r) {
                Result.OK -> lastSummary(app)
                Result.NOT_CONNECTED -> "Nicht mit Trakt verbunden."
                Result.NO_PLAYLIST -> "Erst eine Playlist laden, dann synchronisieren."
                Result.SIGN_IN_AGAIN -> "Trakt hat die Anmeldung abgelehnt. Bitte neu verbinden."
                Result.NETWORK -> "Trakt ist gerade nicht erreichbar. Später erneut versuchen."
            }
        }
    }

    /** Disconnect: ends the sign-in at Trakt (best effort), deletes the tokens and the Trakt categories. Marks stay. */
    fun disconnect(c: Context) {
        val app = c.applicationContext
        val signIn = TraktAuth.stored(app)
        TraktAuth.signOut(app)
        for (st in ListImportLogic.Status.values()) ImportedLists.set(app, "Trakt", st, emptyList())
        prefs(app).edit().remove(LAST).remove(SUMMARY).apply()
        status = ""
        if (signIn != null) scope.launch { TraktAuth.read(signIn)?.let { revoke(it.access) } }
    }

    /** Ends an access at Trakt (best effort). */
    private fun revoke(access: String) {
        runCatching {
            val body = JSONObject().put("token", access).put("client_id", BuildConfig.TRAKT_CLIENT_ID.trim()).toString()
            Net.base.newCall(Request.Builder().url(TraktSyncLogic.API_URL + "/oauth/revoke").post(body.toRequestBody(JSON)).build()).execute().close()
        }
    }

    /** T-562: "Disconnect" during a sync ends it without a trace; a new sign-in made in the meantime is synced instead. */
    private suspend fun runCurrent(c: Context): Result {
        while (true) run(c)?.let { return it }
    }

    /** One sync with the stored sign-in. Null when that sign-in was removed or replaced meanwhile; then nothing was written. */
    private suspend fun run(c: Context): Result? {
        val profile = Profiles.active   // T-526: a profile switch must not get this account's titles
        var signIn = TraktAuth.stored(c) ?: return Result.NOT_CONNECTED   // T-562: changes with every renewal
        var t = TraktAuth.read(signIn) ?: return Result.NOT_CONNECTED
        val clientId = BuildConfig.TRAKT_CLIENT_ID.trim()
        if (!TraktLogic.hasClientId(clientId)) return Result.NOT_CONNECTED
        /** Renews the access. Null when it worked, otherwise why not. */
        fun renew(): TraktSignInLogic.Failure? {
            val (code, n) = refresh(t, clientId)
            val enc = n?.let { TraktAuth.renew(c, signIn, it) }
            if (n != null && enc != null) { t = n; signIn = enc; return null }
            val f = TraktSignInLogic.failure(code, same = TraktAuth.stored(c) == signIn)
            if (n != null && f == TraktSignInLogic.Failure.CHANGED) revoke(n.access)   // nobody holds this access any more
            return f
        }
        fun resultOf(f: TraktSignInLogic.Failure): Result? = when (f) {
            TraktSignInLogic.Failure.REFUSED -> Result.SIGN_IN_AGAIN
            TraktSignInLogic.Failure.UNREACHABLE -> Result.NETWORK
            TraktSignInLogic.Failure.CHANGED -> null
        }
        if (!TraktLogic.isAccessValid(System.currentTimeMillis(), t.expiresAtMs)) renew()?.let { return resultOf(it) }
        // S16-12: private titles last, so a title that also exists in a normal category is found there
        val items = ListImportLogic.privateLast(PlaylistStore.channels, if (PrivateCats.active) PrivateCats::isPrivate else null)
        if (items.isEmpty()) return Result.NO_PLAYLIST

        // On 401 the token is renewed once and the list read again
        fun read(path: (Int) -> String): String? {
            val all = org.json.JSONArray()
            var page = 1
            while (true) {
                val r = get(path(page), clientId, t.access) ?: return null
                if (r.code == 401) return null
                val arr = runCatching { org.json.JSONArray(r.body) }.getOrNull() ?: return null
                for (i in 0 until arr.length()) all.put(arr.get(i))
                if (!TraktSyncLogic.hasNextPage(page, r.pageCount, arr.length())) break
                page++
            }
            return all.toString()
        }
        fun readAll(): List<String>? {
            val out = ArrayList<String>(4)
            for (p in listOf<(Int) -> String>(
                { TraktSyncLogic.watchedPath(false, it) }, { TraktSyncLogic.watchedPath(true, it) },
                { TraktSyncLogic.watchlistPath(false, it) }, { TraktSyncLogic.watchlistPath(true, it) }
            )) out.add(read(p) ?: return null)
            return out
        }
        var lists = readAll()
        if (lists == null) {
            // Either the network failed or the token was refused: renew once and try again
            renew()?.let { return resultOf(it) }
            lists = readAll() ?: return Result.NETWORK
        }

        val movies = TraktSyncLogic.parseWatchedMovies(lists[0])
        val shows = TraktSyncLogic.parseWatchedShows(lists[1])
        val watchlist = TraktSyncLogic.parseWatchlist(lists[2], false) + TraktSyncLogic.parseWatchlist(lists[3], true)
        // T-108 (E20): database mode: matched against the whole database in one pass (memory holds only the window)
        val hits = DbMatch.hits(c) ?: { rows: List<ListImportLogic.Row> -> ListImportLogic.hitsChunks(rows, sequenceOf(items)) }
        // S16-12: private titles found stay in the stored lists (not shown), but get no watched mark and are not counted
        val hidden = HashSet<String>()
        val plan = TraktSyncLogic.plan(
            movies, shows, watchlist, { rows -> hits(rows).also { found -> for (i in found) if (i != null && PrivateCats.isPrivate(i)) hidden.add(i.id) } },
            existing = { id -> EpProgress.of(c, id).keys.takeIf { it.isNotEmpty() } },
            stored = EpProgress.count(c),
            capacity = EpProgress.capacity(),
        )
        val nWatched = plan.watchedIds.count { it !in hidden }
        val nWatchlist = plan.watchlistIds.count { it !in hidden }
        val marks = plan.marks.filterKeys { it !in hidden }
        val summary = "$nWatched gesehen · $nWatchlist auf der Merkliste"
        // T-562: checked and written on the main thread, where "Disconnect" runs too, so none of it can follow a disconnect
        val same = withContext(Dispatchers.Main) {
            if (profile != Profiles.active) return@withContext true
            if (TraktAuth.stored(c) != signIn) return@withContext false
            ImportedLists.set(c, "Trakt", ListImportLogic.Status.WATCHED, plan.watchedIds)
            ImportedLists.set(c, "Trakt", ListImportLogic.Status.WATCHLIST, plan.watchlistIds)
            for ((id, keys) in marks) EpProgress.addWatched(c, id, keys)
            PlaylistStore.syncRefs(c)   // T-108 (R3): database mode: the found titles join the in-memory window
            prefs(c).edit().putLong(LAST, System.currentTimeMillis()).putString(SUMMARY, summary).apply()
            true
        }
        if (!same) return null
        if (profile != Profiles.active) return Result.OK
        Diag.note("Trakt sync: ${plan.read} titles read, $nWatched watched and $nWatchlist on the watchlist found in the playlist, ${marks.size} titles got watched marks")
        return Result.OK
    }

    private class Resp(val code: Int, val body: String, val pageCount: Int?)

    private fun get(path: String, clientId: String, access: String): Resp? = try {
        val b = Request.Builder().url(TraktSyncLogic.API_URL + path)
        TraktSyncLogic.headers(clientId, access, "IPVIO Stream/" + BuildConfig.VERSION_NAME).forEach { (k, v) -> b.header(k, v) }
        Net.base.newCall(b.get().build()).execute().use { r ->
            Resp(r.code, r.body?.string().orEmpty(), r.header("X-Pagination-Page-Count")?.trim()?.toIntOrNull())
        }
    } catch (e: Exception) {
        null
    }

    /** Asks Trakt for new tokens: the HTTP code (null = no answer) and the tokens (null = none usable). Stores nothing. */
    private fun refresh(t: TraktLogic.Tokens, clientId: String): Pair<Int?, TraktLogic.Tokens?> {
        val body = TraktSyncLogic.refreshBody(t.refresh, clientId, TraktLogic.REDIRECT_URI).toRequestBody(JSON)
        val (code, raw) = try {
            Net.base.newCall(Request.Builder().url(TraktLogic.TOKEN_URL).header("User-Agent", "IPVIO Stream/" + BuildConfig.VERSION_NAME).post(body).build()).execute().use { r ->
                if (!r.isSuccessful) return r.code to null
                r.code to r.body?.string().orEmpty()
            }
        } catch (e: Exception) {
            return null to null
        }
        val o = runCatching { JSONObject(raw) }.getOrNull() ?: return code to null
        return code to TraktLogic.tokensFrom(o.optString("access_token"), o.optString("refresh_token"), o.optLong("expires_in", 0L), System.currentTimeMillis())
    }
}
