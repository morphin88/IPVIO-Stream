package com.ipvio.stream

import java.io.IOException
import java.io.Reader

/**
 * T-541: an update of a Stalker portal in which a request failed. What the portal did not answer stays as it is in the stored
 * list, so one failed request no longer makes the list shorter. A part the portal refuses, or answers with nothing, is left
 * out as before. Without Android, testable.
 */
object StalkerKeepLogic {
    /**
     * HTTP [code] of a request that failed for the moment ("too many requests", server error, time-out) and says nothing about
     * what the portal has. Any other code is the portal's answer ("not here", "not allowed").
     */
    fun failed(code: Int): Boolean = code == 408 || code == 429 || code in 500..599

    /**
     * The list stored by an earlier load: [open] its whole text (null = not there), [refs] its categories with further titles,
     * [had] whether it has entries of a type ("itv", "vod", "series"), asked only when the text cannot be read.
     */
    class Stored(val open: () -> Reader?, val refs: () -> List<StalkerLogic.CatRef>, val had: (String) -> Boolean)

    /** Portal area of a list address: "itv", "vod" or "series"; null = not an address of a portal. */
    fun typeOf(url: String): String? = when (url.removePrefix("stalker://").substringAfter('/', "").substringBefore('/')) {
        "live" -> "itv"
        "movie", "mfile" -> "vod"
        "series" -> if (StalkerLogic.seriesRef(url)?.mode == "s") "series" else "vod"   // portals also file series among the movies
        else -> null
    }

    fun groupOf(info: String): String = info.substringAfter(" group-title=\"", "").substringBefore('"')

    /** How an entry is recognised: a series by its name (a load writes each name once), everything else by its address. */
    private fun idOf(info: String, url: String): Int =
        if (url.contains("/series/")) info.substringAfterLast(',').lowercase().hashCode() else url.hashCode()

    /** Notes what one update writes ([wrote]) and adds the stored entries of the parts that failed ([take]). [key] = the login. */
    class Keep(key: Int, private val stored: Stored?) {
        private val prefix = "stalker://$key/"
        private val written = HashSet<Int>()

        /** [entry] = the two lines of an entry that was written. */
        fun wrote(entry: String) {
            if (stored != null) written.add(idOf(entry.substringBefore('\n'), entry.substringAfter('\n')))
        }

        /** Every entry of the stored list, in its order. false = there is no stored list or it cannot be read to the end. */
        private inline fun forEach(each: (info: String, url: String) -> Unit): Boolean {
            val r = (try { stored?.open?.invoke() } catch (e: IOException) { null }) ?: return false
            r.buffered().use { b ->
                var info: String? = null
                while (true) {
                    val line = try { b.readLine() } catch (e: IOException) { return false } ?: return true
                    if (line.startsWith("#EXTINF")) info = line
                    else if (line.startsWith(prefix)) { info?.let { each(it, line) }; info = null }
                }
            }
        }

        /**
         * Stored entries of the [types] and of the categories [cats] (type to group name) that this update has not written, to
         * [put]. Returns how many, or null when the stored list cannot be read.
         */
        fun take(types: Set<String>, cats: Set<Pair<String, String>>, check: () -> Unit, put: (String) -> Unit): Int? {
            var n = 0
            var lines = 0
            val whole = forEach { info, url ->
                if (++lines % 1000 == 0) check()
                val type = typeOf(url)
                if (type != null && (type in types || (type to groupOf(info)) in cats) && written.add(idOf(info, url))) { put(info + "\n" + url); n++ }
            }
            return if (whole) n else null
        }

        /** Group of every stored channel by its address, for a load that got the channels but not their groups. */
        fun channelGroups(check: () -> Unit): (String) -> String? {
            val names = HashMap<String, String>()
            val groups = HashMap<Int, String>()
            var lines = 0
            forEach { info, url ->
                if (++lines % 1000 == 0) check()
                if (typeOf(url) == "itv") groupOf(info).takeIf { it.isNotEmpty() }?.let { g -> groups[url.hashCode()] = names.getOrPut(g) { g } }
            }
            return { groups[it.hashCode()] }
        }

        /** The stored list has entries of [type]: it must not be replaced when they can neither be loaded nor taken over. */
        fun had(type: String): Boolean = stored?.had?.invoke(type) == true

        /** Categories with further titles whose first page was taken over: they keep their place. */
        fun refs(types: Set<String>, catIds: Set<Pair<String, String>>): List<StalkerLogic.CatRef> =
            if (stored == null) emptyList() else stored.refs().filter { it.type in types || (it.type to it.id) in catIds }
    }
}
