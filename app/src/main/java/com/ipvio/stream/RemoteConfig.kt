package com.ipvio.stream

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.Request

/**
 * T-169 (issue #226): optional address of a JSON file with the login of an Xtream playlist (rules in [RemoteConfigLogic]).
 * The playlist stays a normal Xtream playlist with its own address. Before it is refreshed, the file is read; when the login
 * in it differs, the existing address change ([PlaylistStore.replaceAddress]) runs: the new login is checked first, the stored
 * list stays when that fails, and the ids of movies and channels stay ([IdAlias]). The setting is stored encrypted in the
 * `ipvio` preferences under the new additive key `rc_enc_<key>` (it can hold a token in the address).
 */
object RemoteConfig {
    private const val PREFIX = "rc_enc_"
    private const val PLAIN = "rc_"
    private const val MIN_GAP_MS = 30_000L
    private val last = HashMap<Int, Long>()

    private fun prefs(c: Context) = c.applicationContext.getSharedPreferences("ipvio", Context.MODE_PRIVATE)

    fun get(c: Context, playlistUrl: String): RemoteConfigLogic.Setting? {
        val p = prefs(c)
        val k = PlaylistStore.key(playlistUrl)
        val enc = p.getString(PREFIX + k, null)
        val text = if (enc != null) Secrets.decrypt(enc) else p.getString(PLAIN + k, null)
        return RemoteConfigLogic.decode(text)
    }

    /** Stores the setting; an empty address removes it. */
    fun set(c: Context, playlistUrl: String, s: RemoteConfigLogic.Setting?) {
        val k = PlaylistStore.key(playlistUrl)
        val e = prefs(c).edit().remove(PREFIX + k).remove(PLAIN + k)
        if (s != null) {
            val text = RemoteConfigLogic.encode(s)
            val token = Secrets.encrypt(text)
            if (token != null) e.putString(PREFIX + k, token) else e.putString(PLAIN + k, text)
        }
        e.commit()
        synchronized(last) { last.remove(k) }   // a new setting is tried at the next refresh at once
    }

    /** The setting moves with the playlist to a new address. */
    fun move(c: Context, from: String, to: String) {
        val s = get(c, from) ?: return
        set(c, to, s)
        set(c, from, null)
    }

    /** Reads the file. Null on every failure (no network, wrong status, too large, not allowed, not valid). Values are never logged. */
    suspend fun fetch(s: RemoteConfigLogic.Setting): RemoteConfigLogic.Result = withContext(Dispatchers.IO) {
        if (!RemoteConfigLogic.mayRead(s.address, s.allowHttp)) return@withContext RemoteConfigLogic.Result.Bad("not allowed")
        try {
            // No redirect from https to http (and no other change of scheme): the login must not leave the encrypted connection
            val client = Net.base.newBuilder().followSslRedirects(false).build()
            val req = Request.Builder().url(s.address).header("Accept", "application/json").build()
            client.newCall(req).execute().use { r ->
                if (!r.isSuccessful) return@withContext RemoteConfigLogic.Result.Bad("status " + r.code)
                // Same rule for the address that answered after redirects inside the same scheme
                if (!RemoteConfigLogic.mayRead(r.request.url.toString(), s.allowHttp)) return@withContext RemoteConfigLogic.Result.Bad("not allowed")
                val src = r.body?.source() ?: return@withContext RemoteConfigLogic.Result.Bad("empty")
                src.request(RemoteConfigLogic.MAX_BYTES + 1L)
                if (src.buffer.size > RemoteConfigLogic.MAX_BYTES) return@withContext RemoteConfigLogic.Result.Bad("too large")
                RemoteConfigLogic.parse(src.buffer.readUtf8())
            }
        } catch (e: Exception) {
            RemoteConfigLogic.Result.Bad("network " + e.javaClass.simpleName)
        }
    }

    /**
     * Called before a refresh of a playlist. True when the login of the playlist was changed and the new list is loaded (the
     * caller then does not load again). False in every other case, also when the file cannot be read: the stored list stays.
     */
    suspend fun sync(c: Context, playlistUrl: String): Boolean {
        val s = get(c, playlistUrl) ?: return false
        val k = PlaylistStore.key(playlistUrl)
        val now = System.currentTimeMillis()
        synchronized(last) { if (now - (last[k] ?: 0L) < MIN_GAP_MS) return false; last[k] = now }
        val r = fetch(s)
        if (r !is RemoteConfigLogic.Result.Ok) {
            Diag.note("Login file could not be used (" + (r as RemoteConfigLogic.Result.Bad).reason + "); the stored playlist stays")
            PlaylistStore.reportRefreshError(MSG_UNREADABLE)
            return false
        }
        val newUrl = RemoteConfigLogic.changedAddress(playlistUrl, r.login) ?: return false
        val i = PlaylistStore.lists.indexOfFirst { PlaylistLogic.normalizeUrl(it.url) == PlaylistLogic.normalizeUrl(playlistUrl) }
        if (i < 0) return false
        val err = PlaylistStore.replaceAddress(c, i, newUrl)
        if (err != null) {
            Diag.note("Login from the file was not accepted; the stored playlist stays")
            PlaylistStore.reportRefreshError(MSG_UNREADABLE)
            return false
        }
        Diag.note("Login of the playlist was renewed from the login file")
        return true
    }

    const val MSG_UNREADABLE = "Die Zugangsdaten-Datei konnte nicht gelesen werden. Die Playlist bleibt unverändert."
}
