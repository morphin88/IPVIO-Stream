package com.ipvio.stream

import org.json.JSONArray
import org.json.JSONObject

/**
 * T-170 (issue #227): ids of movies and live channels are the hash of their stream address, and the address contains the
 * server and the login. Changing the server, user name or password of a playlist would give every title a new id and
 * lose favourites, history and resume points. An alias keeps the id: the address is rewritten to the login that the
 * playlist had when it was first added before the hash is taken. Playlists without an alias are not touched. No Android imports.
 */
object IdAliasLogic {
    /** [cur] = login of the playlist now, [orig] = login that its ids were made from. */
    data class Alias(val cur: XtreamLogic.Acct, val orig: XtreamLogic.Acct)

    /** The address as it was when the ids were made; [url] itself when no alias fits. */
    fun stable(url: String, aliases: List<Alias>): String {
        for (a in aliases) {
            if (!url.startsWith(a.cur.base + "/")) continue
            var s = a.orig.base + url.substring(a.cur.base.length)
            val from = "/${XtreamLogic.pathPart(a.cur.user)}/${XtreamLogic.pathPart(a.cur.pass)}/"
            val i = s.indexOf(from)
            if (i >= 0) s = s.substring(0, i) + "/${XtreamLogic.pathPart(a.orig.user)}/${XtreamLogic.pathPart(a.orig.pass)}/" + s.substring(i + from.length)
            return s
        }
        return url
    }

    /** Id of a movie or channel at [url]. */
    fun idOf(url: String, aliases: List<Alias>): String =
        (if (aliases.isEmpty()) url else stable(url, aliases)).hashCode().toString()

    /** The aliases after the login of a playlist changed from [old] to [new]; a chain of changes keeps the first login as origin. */
    fun extend(aliases: List<Alias>, old: XtreamLogic.Acct, new: XtreamLogic.Acct): List<Alias> {
        if (old == new) return aliases
        val orig = aliases.firstOrNull { it.cur == old }?.orig ?: old
        val rest = aliases.filter { it.cur != old && it.cur != new }
        return if (new == orig) rest else rest + Alias(new, orig)
    }

    fun encode(aliases: List<Alias>): String {
        val a = JSONArray()
        for (x in aliases) a.put(JSONObject()
            .put("cb", x.cur.base).put("cu", x.cur.user).put("cp", x.cur.pass)
            .put("ob", x.orig.base).put("ou", x.orig.user).put("op", x.orig.pass))
        return a.toString()
    }

    /** Damaged text or entries give fewer aliases, never an error. */
    fun decode(text: String?): List<Alias> {
        if (text == null) return emptyList()
        val a = try { JSONArray(text) } catch (e: Exception) { return emptyList() }
        val out = ArrayList<Alias>()
        for (i in 0 until a.length()) {
            val o = a.optJSONObject(i) ?: continue
            val cb = o.optString("cb"); val cu = o.optString("cu"); val cp = o.optString("cp")
            val ob = o.optString("ob"); val ou = o.optString("ou"); val op = o.optString("op")
            if (cb.isEmpty() || ob.isEmpty()) continue
            out.add(Alias(XtreamLogic.Acct(cb, cu, cp), XtreamLogic.Acct(ob, ou, op)))
        }
        return out
    }
}
