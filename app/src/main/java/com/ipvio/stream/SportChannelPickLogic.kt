package com.ipvio.stream

/**
 * T-490: the channels chosen by hand for a game ([SportFix]) and the channel window ("Assign channel"). No Android imports
 * (`SportChannelPickLogicTest`).
 */
object SportFixLogic {
    /**
     * The stored text (prefs `ipvio_sportfix`, key `m`): one line "game TAB channel id" per chosen channel. Before T-490 there was
     * one line per game, so old text reads the same. The channels of a game keep the order of their lines.
     */
    fun parse(text: String): Map<String, List<String>> {
        val out = LinkedHashMap<String, ArrayList<String>>()
        text.split("\n").forEach { l ->
            val i = l.indexOf('\t')
            if (i > 0 && i < l.length - 1) out.getOrPut(l.substring(0, i)) { ArrayList() }.let { ids -> l.substring(i + 1).let { if (it !in ids) ids.add(it) } }
        }
        return out
    }

    fun encode(map: Map<String, List<String>>): String =
        map.entries.flatMap { e -> e.value.map { e.key + "\t" + it } }.joinToString("\n")

    /** Adds [id] at the end, or removes it when it is chosen already. */
    fun toggle(ids: List<String>, id: String): List<String> = if (id in ids) ids - id else ids + id

    /** The chosen channels of [live] in the order they were chosen; a channel the playlist no longer has is left out. One pass. */
    fun <T> pick(ids: List<String>, live: List<T>, id: (T) -> String): List<T> {
        if (ids.isEmpty()) return emptyList()
        val wanted = ids.toHashSet()
        val found = HashMap<String, T>()
        for (c in live) { val k = id(c); if (k in wanted && k !in found) found[k] = c }
        return ids.mapNotNull { found[it] }
    }
}

object SportChannelPickLogic {
    /**
     * The channels of the window: the ones chosen when it opened, then the sports channels, then all others, each id once. Ticking
     * a channel does not move it, so this order is built once per opening.
     */
    fun <T> order(chosen: List<String>, sports: List<T>, all: List<T>, id: (T) -> String): List<T> {
        val seen = HashSet<String>(all.size * 2)
        val out = ArrayList<T>(all.size)
        for (c in SportFixLogic.pick(chosen, all, id)) if (seen.add(id(c))) out.add(c)
        for (c in sports) if (seen.add(id(c))) out.add(c)
        for (c in all) if (seen.add(id(c))) out.add(c)
        return out
    }

    /** Without a search: the chosen and the sports channels; the whole playlist only when it has no sports channel. */
    fun <T> withoutSearch(ordered: List<T>, chosen: List<String>, sports: List<T>, id: (T) -> String): List<T> {
        if (sports.isEmpty()) return ordered
        val shown = HashSet<String>(sports.size * 2)
        sports.forEach { shown.add(id(it)) }
        shown.addAll(chosen)
        return ordered.filter { id(it) in shown }
    }

    /** Every word of [query] stands in the channel's [haystacks] entry (name and category, [SportShowGroupLogic.haystack]). Order stays. */
    fun <T> search(ordered: List<T>, haystacks: List<String>, query: String): List<T> {
        val match = SportShowGroupLogic.matcher(query)
        val out = ArrayList<T>()
        for (i in ordered.indices) if (match(haystacks[i])) out.add(ordered[i])
        return out
    }
}
