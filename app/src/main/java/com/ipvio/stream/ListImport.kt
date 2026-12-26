package com.ipvio.stream

import java.io.ByteArrayInputStream
import java.util.zip.ZipInputStream

/**
 * Import of lists exported from other services (Letterboxd ZIP/CSV, MyAnimeList XML). Trakt JSON is not supported. Pure Kotlin so it can be unit tested.
 * The parsers are tolerant: unknown columns/fields are ignored, anything without a title is skipped.
 */
object ListImportLogic {
    enum class Status { WATCHED, WATCHLIST }

    data class Row(val title: String, val year: Int?, val status: Status, val series: Boolean?)

    /** Entry point: detects the format from the content (ZIP magic, leading '<' or '[' / '{', else CSV). */
    fun parse(fileName: String, bytes: ByteArray): List<Row> {
        val lname = fileName.lowercase()
        if (bytes.size > 3 && bytes[0] == 'P'.code.toByte() && bytes[1] == 'K'.code.toByte()) return parseZip(bytes)
        val text = String(bytes, Charsets.UTF_8).removePrefix("﻿")
        val t = text.trimStart()
        val defaultStatus = if (lname.contains("watchlist") || lname.contains("plan")) Status.WATCHLIST else Status.WATCHED
        return when {
            t.startsWith("<") -> parseMal(t)
            t.startsWith("[") || t.startsWith("{") -> emptyList()  // Trakt JSON files are not supported
            else -> parseCsv(t, defaultStatus)
        }
    }

    /** S16-11: the lists of one ZIP may take this much unpacked, as much as a picked file. */
    const val MAX_BYTES = 16 * 1024 * 1024

    private fun parseZip(bytes: ByteArray): List<Row> {
        val out = ArrayList<Row>()
        var left = MAX_BYTES
        ZipInputStream(ByteArrayInputStream(bytes)).use { z ->
            while (true) {
                val e = z.nextEntry ?: break
                val n = e.name.substringAfterLast('/').lowercase()
                if (e.isDirectory || !n.endsWith(".csv")) continue
                // Letterboxd: watchlist.csv = to watch; watched.csv and ratings.csv = seen; other files are ignored
                val st = when (n) { "watchlist.csv" -> Status.WATCHLIST; "watched.csv", "ratings.csv" -> Status.WATCHED; else -> null } ?: continue
                // Too large: no list at all, half of one would replace the lists imported before
                val b = BackupCheckLogic.readLimited(z, left) ?: return emptyList()
                left -= b.size
                val text = String(b, Charsets.UTF_8).removePrefix("﻿")
                out += parseCsv(text, st)
            }
        }
        return out
    }

    /** CSV with a header row; needs a "Name" or "Title" column, optional "Year". */
    fun parseCsv(text: String, status: Status): List<Row> {
        val rows = csvRows(text)
        if (rows.isEmpty()) return emptyList()
        val head = rows[0].map { it.trim().lowercase() }
        val ti = head.indexOfFirst { it == "name" || it == "title" }
        if (ti < 0) return emptyList()
        val yi = head.indexOf("year")
        return rows.drop(1).mapNotNull { r ->
            val title = r.getOrNull(ti)?.trim().orEmpty()
            if (title.isEmpty()) null else Row(title, r.getOrNull(yi)?.trim()?.toIntOrNull(), status, null)
        }
    }

    /** Minimal CSV reader: quotes, doubled quotes, commas and line breaks inside quotes. */
    fun csvRows(text: String): List<List<String>> {
        val rows = ArrayList<List<String>>()
        var cur = ArrayList<String>()
        val sb = StringBuilder()
        var q = false
        var i = 0
        while (i < text.length) {
            val c = text[i]
            if (q) {
                if (c == '"') { if (i + 1 < text.length && text[i + 1] == '"') { sb.append('"'); i++ } else q = false } else sb.append(c)
            } else when (c) {
                '"' -> q = true
                ',' -> { cur.add(sb.toString()); sb.setLength(0) }
                '\n' -> { cur.add(sb.toString()); sb.setLength(0); rows.add(cur); cur = ArrayList() }
                '\r' -> Unit
                else -> sb.append(c)
            }
            i++
        }
        if (sb.isNotEmpty() || cur.isNotEmpty()) { cur.add(sb.toString()); rows.add(cur) }
        return rows.filter { r -> r.any { it.isNotBlank() } }
    }

    private fun element(name: String) = Regex("<$name>(.*?)</$name>", RegexOption.DOT_MATCHES_ALL)
    private val ANIME = element("anime")
    private val TITLE = element("series_title")
    private val STATUS = element("my_status")
    private val TYPE = element("series_type")

    private fun tag(block: String, element: Regex): String? = element.find(block)?.let { unxml(it.groupValues[1]) }

    private fun unxml(s: String): String {
        var t = s.trim()
        if (t.startsWith("<![CDATA[") && t.endsWith("]]>")) t = t.substring(9, t.length - 3)
        return t.replace("&amp;", "&").replace("&lt;", "<").replace("&gt;", ">").replace("&quot;", "\"").replace("&apos;", "'").replace("&#39;", "'").trim()
    }

    /** MyAnimeList export: &lt;anime&gt; blocks with series_title, series_type, my_status. */
    fun parseMal(xml: String): List<Row> =
        ANIME.findAll(xml).mapNotNull { m ->
            val b = m.groupValues[1]
            val title = tag(b, TITLE)?.takeIf { it.isNotEmpty() } ?: return@mapNotNull null
            val status = tag(b, STATUS).orEmpty().lowercase()
            val st = if (status.contains("plan")) Status.WATCHLIST else Status.WATCHED
            val movie = tag(b, TYPE).orEmpty().lowercase() == "movie"
            Row(title, null, st, !movie)
        }.toList()

    enum class Outcome { STORE, NO_TITLES, NO_PLAYLIST }

    /**
     * S16-03: whether an import may replace the lists stored before. A file without a readable title (a wrong or broken file)
     * must not empty them, nor a comparison that found nothing because no playlist was there ([compared] = false).
     */
    fun outcome(rows: Int, hits: Int, compared: Boolean): Outcome = when {
        rows == 0 -> Outcome.NO_TITLES
        hits == 0 && !compared -> Outcome.NO_PLAYLIST
        else -> Outcome.STORE
    }

    /** Matches rows against the library; returns pairs of (item, status). Same normalized title and (if both known) year ±1. */
    fun match(rows: List<Row>, items: List<Item>): List<Pair<Item, Status>> = matchChunks(rows, sequenceOf(items))

    /**
     * T-108e (E20): [match] over a playlist given in parts in playlist order ([chunks]; the database mode reads it page by
     * page). Same result as [match] on the whole list: each row takes the first fitting title in playlist order.
     */
    fun matchChunks(rows: List<Row>, chunks: Sequence<List<Item>>): List<Pair<Item, Status>> = pairs(rows, hitsChunks(rows, chunks))

    /** The hits of [matchChunks] in a list as found, one per row (null = not in the playlist), before duplicates are removed. */
    fun pairs(rows: List<Row>, hits: Array<Item?>): List<Pair<Item, Status>> {
        val out = ArrayList<Pair<Item, Status>>()
        val seen = HashSet<String>()
        for ((n, r) in rows.withIndex()) {
            val hit = hits[n] ?: continue
            if (seen.add(hit.id + r.status)) out.add(hit to r.status)
        }
        return out
    }

    /**
     * S16-12: [items] in the same order, but private titles after all others: a row that fits both takes the normal title.
     * The private one is still found where it is the only one, so an import or a sync does not drop it from the stored list;
     * [ImportedLists.groups] does not show it.
     */
    fun privateLast(items: List<Item>, isPrivate: ((Item) -> Boolean)?): List<Item> {
        if (isPrivate == null) return items
        val (priv, normal) = items.partition(isPrivate)
        return if (priv.isEmpty()) items else normal + priv
    }

    /**
     * T-108 (E20): the title each row finds (first fitting title in playlist order over [chunks]); null = none.
     * With [isPrivate] the result is that of [privateLast] over the whole list, still in one pass.
     */
    fun hitsChunks(rows: List<Row>, chunks: Sequence<List<Item>>, isPrivate: ((Item) -> Boolean)? = null): Array<Item?> {
        val keys = rows.map { MatchLogic.norm(it.title) }
        val hits = arrayOfNulls<Item>(rows.size)
        val privateHits = if (isPrivate == null) null else arrayOfNulls<Item>(rows.size)
        for (items in chunks) {
            val byTitle = HashMap<String, MutableList<Item>>()
            for (i in items) if (i.kind != Kind.LIVE) byTitle.getOrPut(MatchLogic.norm(MatchLogic.searchTitle(i.title))) { ArrayList() }.add(i)
            for ((n, r) in rows.withIndex()) {
                if (hits[n] != null) continue
                val c = byTitle[keys[n]] ?: continue
                val fits = { i: Item ->
                    (r.year == null || i.year == null || Math.abs(r.year - i.year) <= 1) &&
                        (r.series == null || (i.kind == Kind.SERIES) == r.series)
                }
                if (isPrivate == null || privateHits == null) { hits[n] = c.firstOrNull(fits); continue }
                hits[n] = c.firstOrNull { fits(it) && !isPrivate(it) }
                if (hits[n] == null && privateHits[n] == null) privateHits[n] = c.firstOrNull(fits)
            }
        }
        if (privateHits != null) for (n in hits.indices) if (hits[n] == null) hits[n] = privateHits[n]
        return hits
    }
}
