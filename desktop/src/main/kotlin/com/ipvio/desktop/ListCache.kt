package com.ipvio.desktop

import com.ipvio.stream.Item
import com.ipvio.stream.Kind
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.security.MessageDigest

/**
 * The loaded list kept on disk, so the app opens at once and does not fetch everything again: it loads from the
 * network only when an address is entered for the first time or "Reload list" is pressed. Entries can hold logins
 * inside their addresses, so the file is protected with the Windows account like the saved logins (nothing is stored
 * where that is not available).
 */
object ListCache {
    /** One file per saved list: the name comes from a hash, never from the address itself. */
    fun key(s: SavedLists.Saved): String =
        MessageDigest.getInstance("SHA-256").digest((s.kind + "|" + s.value).toByteArray()).joinToString("") { "%02x".format(it) }.take(32)

    fun file(s: SavedLists.Saved, dir: File = defaultDir()): File = File(dir, key(s) + ".dat")

    fun defaultDir(): File = File(File(System.getenv("APPDATA") ?: System.getProperty("user.home"), "IPVIO Stream Desktop"), "cache")

    fun encode(items: List<Item>): String = JSONArray().also { a ->
        for (i in items) a.put(
            JSONObject().put("i", i.id).put("k", i.kind.name).put("t", i.title).put("y", i.year ?: JSONObject.NULL).put("u", i.url)
                .put("l", i.logo ?: JSONObject.NULL).put("g", i.group).put("q", i.quality ?: JSONObject.NULL)
                .put("v", i.tvgId ?: JSONObject.NULL).put("a", i.added).put("m", i.tmdb)
        )
    }.toString()

    /** The list from [encode]; entries that cannot be read are skipped, null when the text is not a list at all. */
    fun decode(s: String): List<Item>? {
        val a = runCatching { JSONArray(s) }.getOrNull() ?: return null
        val out = ArrayList<Item>(a.length())
        for (n in 0 until a.length()) {
            val o = a.optJSONObject(n) ?: continue
            val kind = runCatching { Kind.valueOf(o.getString("k")) }.getOrNull() ?: continue
            out.add(
                Item(
                    id = o.optString("i"), kind = kind, title = o.optString("t"),
                    year = if (o.isNull("y")) null else o.optInt("y"), url = o.optString("u"),
                    logo = if (o.isNull("l")) null else o.optString("l"), group = o.optString("g"),
                    quality = if (o.isNull("q")) null else o.optString("q"), tvgId = if (o.isNull("v")) null else o.optString("v"),
                    added = o.optLong("a"), tmdb = o.optInt("m")
                )
            )
        }
        return out
    }

    fun write(s: SavedLists.Saved, items: List<Item>, dir: File = defaultDir(), p: SavedLists.Protector? = SavedLists.defaultProtector()): Boolean {
        if (p == null || items.isEmpty()) return false
        return runCatching {
            dir.mkdirs()
            file(s, dir).writeBytes(p.protect(encode(items).toByteArray(Charsets.UTF_8)))
            true
        }.getOrDefault(false)
    }

    fun read(s: SavedLists.Saved, dir: File = defaultDir(), p: SavedLists.Protector? = SavedLists.defaultProtector()): List<Item>? {
        if (p == null) return null
        val f = file(s, dir)
        if (!f.isFile) return null
        return runCatching { decode(String(p.unprotect(f.readBytes()), Charsets.UTF_8)) }.getOrNull()?.takeIf { it.isNotEmpty() }
    }

    fun delete(s: SavedLists.Saved, dir: File = defaultDir()) { runCatching { file(s, dir).delete() } }
}
