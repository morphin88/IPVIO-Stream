package com.ipvio.stream

import org.json.JSONArray
import org.json.JSONObject

/**
 * T-211 phase B: pure logic for MDBList lists as categories in Movies and Series (no Android imports, tested by
 * MdbListListsLogicTest).
 *
 * API (OpenAPI schema at https://api.mdblist.com/schema/?format=json, read 2026-12-10):
 * - list info: `GET /lists/{username}/{listname}` or `GET /lists/{listid}` → `id`, `name`, `slug`, `user_name`, `items`;
 * - list items: `GET /lists/{username}/{listname}/items` or `GET /lists/{listid}/items` with `limit` (max 1,000 with `cursor`)
 *   and `cursor` → `movies` and `shows` arrays with `title`, `release_year`, `mediatype`, `imdb_id`, `ids`.
 * The schema types `pagination` as a plain object; where `next_cursor` sits is **unverified**: [parseItems] reads it at the
 * top level and inside `pagination`.
 */
object MdbListListsLogic {
    /** At most this many lists (daily quota of the free tier: 1,000 requests). */
    const val MAX_LISTS = 10
    /** Items per request (the API maximum with a cursor). */
    const val PAGE_LIMIT = 1000
    /** At most this many pages per list and refresh (5,000 titles). */
    const val MAX_PAGES = 5
    /** Automatic refresh at most once a day. */
    const val REFRESH_MS = 24L * 60 * 60 * 1000
    /** Prefix of the category names (brand name, not translated). */
    const val TITLE_PREFIX = "MDBList · "
    /** Key prefix of the matched title IDs in "ipvio_importedlists" (new keys; the existing ones are not touched). */
    const val KEY_PREFIX = "MDBList|"

    /** A list: by user name and list slug, or by its numeric MDBList ID. [name] = shown name (from the list info). */
    data class ListRef(val user: String?, val slug: String?, val id: Long?, val name: String = "") {
        /** Stable key, e.g. "u:jdoe/top-horror" or "id:12345". */
        val key: String get() = if (id != null) "id:$id" else "u:$user/$slug"
    }

    data class Page(val rows: List<ListImportLogic.Row>, val nextCursor: String?)

    private val PART = Regex("^[A-Za-z0-9][A-Za-z0-9._-]{0,63}$")
    private val NUMBER = Regex("^[0-9]{1,12}$")

    /**
     * What the user typed: `https://mdblist.com/lists/<user>/<list>` (with or without scheme, `www.`, trailing slash, query),
     * `<user>/<list>`, or a numeric list ID. Anything else gives null. User and list parts: letters, digits, `.`, `_`, `-`.
     */
    fun parseListRef(input: String): ListRef? {
        var s = input.trim()
        if (s.isEmpty() || s.length > 300) return null
        if (NUMBER.matches(s)) return s.toLongOrNull()?.takeIf { it > 0 }?.let { ListRef(null, null, it) }
        s = s.substringBefore('?').substringBefore('#').trimEnd('/')
        val lower = s.lowercase()
        for (p in listOf("https://", "http://")) if (lower.startsWith(p)) { s = s.substring(p.length); break }
        if (s.lowercase().startsWith("www.")) s = s.substring(4)
        val parts = s.split('/')
        val rest = when {
            parts.size == 4 && parts[0].equals("mdblist.com", true) && parts[1].equals("lists", true) -> parts.drop(2)
            parts.size == 2 && !parts[0].contains('.') -> parts
            else -> return null
        }
        if (!PART.matches(rest[0]) || !PART.matches(rest[1])) return null
        return ListRef(rest[0], rest[1], null)
    }

    /** Address of the list info (name), or null without a key. */
    fun infoUrl(r: ListRef, key: String): String? {
        val k = MdbListLogic.cleanKey(key).ifEmpty { return null }
        return MdbListLogic.API_URL + basePath(r) + "?apikey=" + k
    }

    /** Address of one page of list items, or null without a key. The cursor is URL-encoded by the caller's rules here. */
    fun itemsUrl(r: ListRef, key: String, cursor: String?): String? {
        val k = MdbListLogic.cleanKey(key).ifEmpty { return null }
        val c = cursor?.takeIf { it.isNotEmpty() }?.let { "&cursor=" + encode(it) } ?: ""
        return MdbListLogic.API_URL + basePath(r) + "items?apikey=" + k + "&limit=" + PAGE_LIMIT + c
    }

    private fun basePath(r: ListRef): String = if (r.id != null) "/lists/${r.id}/" else "/lists/${r.user}/${r.slug}/"

    /** Percent-encoding of everything except unreserved characters (RFC 3986), without java.net. */
    fun encode(s: String): String = buildString {
        for (b in s.toByteArray(Charsets.UTF_8)) {
            val ch = b.toInt() and 0xFF
            val c = ch.toChar()
            if (c in 'A'..'Z' || c in 'a'..'z' || c in '0'..'9' || c == '-' || c == '_' || c == '.' || c == '~') append(c)
            else append('%').append("0123456789ABCDEF"[ch shr 4]).append("0123456789ABCDEF"[ch and 15])
        }
    }

    /** Name of the list from the list info; null when the body is not a list (the list then is not added). */
    fun parseInfoName(body: String): String? {
        val o = runCatching { JSONObject(body) }.getOrNull() ?: return null
        if (!o.has("id") && !o.has("name")) return null
        val n = o.optString("name", "").trim().take(80)
        return n.ifEmpty { o.optString("slug", "").trim().take(80).ifEmpty { null } }
    }

    /**
     * One page of list items as rows for [ListImportLogic.hitsChunks] (title, year, movie or series). Movies first, then
     * shows, each in the list's order. null = not a JSON object.
     */
    fun parseItems(body: String): Page? {
        val o = runCatching { JSONObject(body) }.getOrNull() ?: return null
        val rows = ArrayList<ListImportLogic.Row>()
        addRows(o.optJSONArray("movies"), false, rows)
        addRows(o.optJSONArray("shows"), true, rows)
        val pag = o.optJSONObject("pagination")
        val cursor = sequenceOf(o.optString("next_cursor", ""), pag?.optString("next_cursor", "").orEmpty())
            .map { it.trim() }.firstOrNull { it.isNotEmpty() && it != "null" }
        // has_more = false ends the paging even when a cursor is sent along
        val more = pag?.takeIf { it.has("has_more") }?.optBoolean("has_more", true) ?: true
        return Page(rows, if (more) cursor else null)
    }

    private fun addRows(arr: JSONArray?, series: Boolean, out: MutableList<ListImportLogic.Row>) {
        if (arr == null) return
        for (i in 0 until arr.length()) {
            val it = arr.optJSONObject(i) ?: continue
            val title = it.optString("title", "").trim()
            if (title.isEmpty()) continue
            val year = it.optInt("release_year", 0).takeIf { y -> y in 1870..2100 }
            val type = it.optString("mediatype", "")
            val isShow = when (type) { "show" -> true; "movie" -> false; else -> series }
            // The status is not used for MDBList lists; WATCHLIST is only a placeholder of the shared row type
            out.add(ListImportLogic.Row(title, year, ListImportLogic.Status.WATCHLIST, isShow))
        }
    }

    /** Title IDs of the hits in list order, each once (null = not in the playlist). */
    fun hitIds(hits: Array<Item?>): List<String> {
        val seen = LinkedHashSet<String>()
        for (h in hits) if (h != null) seen.add(h.id)
        return seen.toList()
    }

    /** Due for the automatic refresh: never done, a day ago, or a time in the future (clock changed). */
    fun refreshDue(nowMs: Long, lastMs: Long): Boolean = lastMs <= 0L || nowMs - lastMs >= REFRESH_MS || nowMs < lastMs

    fun categoryTitle(r: ListRef): String = TITLE_PREFIX + r.name.ifEmpty { r.slug ?: r.id?.toString().orEmpty() }

    fun storeKey(r: ListRef): String = KEY_PREFIX + r.key

    // ---- Stored list references (JSON array in "ipvio_mdblist", key "lists") ----

    fun encodeRefs(refs: List<ListRef>): String {
        val a = JSONArray()
        for (r in refs) {
            val o = JSONObject().put("name", r.name)
            if (r.id != null) o.put("id", r.id) else o.put("user", r.user).put("slug", r.slug)
            a.put(o)
        }
        return a.toString()
    }

    /** Reads the stored references; entries that would not pass [parseListRef] are dropped, at most [MAX_LISTS]. */
    fun decodeRefs(text: String?): List<ListRef> {
        val a = runCatching { JSONArray(text ?: return emptyList()) }.getOrNull() ?: return emptyList()
        val out = ArrayList<ListRef>()
        for (i in 0 until a.length()) {
            val o = a.optJSONObject(i) ?: continue
            val name = o.optString("name", "").take(80)
            val r = if (o.has("id")) parseListRef(o.optLong("id", 0L).toString())
                else parseListRef(o.optString("user", "") + "/" + o.optString("slug", ""))
            if (r != null && out.none { it.key == r.key }) out.add(r.copy(name = name))
            if (out.size >= MAX_LISTS) break
        }
        return out
    }

    /** Result of adding a list to [refs]: the new list, or why not. */
    enum class AddResult { OK, INVALID, DUPLICATE, FULL }

    fun canAdd(refs: List<ListRef>, r: ListRef?): AddResult = when {
        r == null -> AddResult.INVALID
        refs.any { it.key == r.key } -> AddResult.DUPLICATE
        refs.size >= MAX_LISTS -> AddResult.FULL
        else -> AddResult.OK
    }
}
