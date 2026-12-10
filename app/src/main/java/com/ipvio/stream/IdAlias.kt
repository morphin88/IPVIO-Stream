package com.ipvio.stream

import android.content.Context

/**
 * T-170 (issue #227): holds the aliases of [IdAliasLogic] (kept in the `ipvio` preferences under the new additive key
 * `id_alias_enc`, encrypted like the playlist list, because it contains logins). Read once at the start of [PlaylistStore];
 * [list] is empty for every playlist that never had its login changed.
 */
object IdAlias {
    private const val KEY = "id_alias_enc"
    private const val KEY_PLAIN = "id_alias"
    @Volatile private var aliases: List<IdAliasLogic.Alias> = emptyList()
    @Volatile private var waiting: String? = null   // stored token that could not be read yet (keystore late after a box start)
    @Volatile private var lastTry = 0L
    @Volatile private var appCtx: Context? = null

    private fun prefs(c: Context) = c.applicationContext.getSharedPreferences("ipvio", Context.MODE_PRIVATE)

    /** Fast path for the parser: empty list = no rewriting. */
    fun list(): List<IdAliasLogic.Alias> {
        val w = waiting
        if (w != null && System.currentTimeMillis() - lastTry > 2_000L) retry()
        return aliases
    }

    /** True while stored aliases exist that cannot be read yet; they must not be overwritten then. */
    fun isWaiting(): Boolean { if (waiting != null) retry(); return waiting != null }

    fun idOf(url: String): String = IdAliasLogic.idOf(url, list())

    fun load(c: Context) {
        appCtx = c.applicationContext
        val p = prefs(c)
        val enc = p.getString(KEY, null)
        if (enc != null) {
            val json = Secrets.decrypt(enc)
            if (json != null) { aliases = IdAliasLogic.decode(json); waiting = null }
            else { waiting = enc; lastTry = System.currentTimeMillis(); Diag.report("The stored id aliases could not be decrypted yet") }
        } else aliases = IdAliasLogic.decode(p.getString(KEY_PLAIN, null))
    }

    private fun retry() {
        val c = appCtx ?: return
        lastTry = System.currentTimeMillis()
        val w = waiting ?: return
        val json = Secrets.decrypt(w) ?: return
        aliases = IdAliasLogic.decode(json)
        waiting = null
    }

    /** Sets the aliases in memory (before a new address is loaded, so its ids come out right). */
    fun setMemory(l: List<IdAliasLogic.Alias>) { aliases = l; waiting = null }

    /** Writes the aliases (encrypted when the keystore works, as plain text otherwise, like the playlist list). */
    fun save(c: Context, l: List<IdAliasLogic.Alias> = aliases) {
        aliases = l
        val e = prefs(c).edit()
        if (l.isEmpty()) e.remove(KEY).remove(KEY_PLAIN)
        else {
            val token = Secrets.encrypt(IdAliasLogic.encode(l))
            if (token != null) e.putString(KEY, token).remove(KEY_PLAIN) else e.putString(KEY_PLAIN, IdAliasLogic.encode(l)).remove(KEY)
        }
        e.commit()
    }
}
