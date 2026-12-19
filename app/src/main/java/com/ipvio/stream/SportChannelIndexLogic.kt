package com.ipvio.stream

/**
 * T-322 step A: word index over the folded names of the sports channels, so a game no longer checks every sports channel.
 * Pure logic, no Android imports (`SportChannelIndexLogicTest`).
 *
 * The match of a channel name is [SportMatchLogic.both]: a home key and an away key each appear in the folded name as whole
 * words (`" name "` contains `" key "`). Then the first word of that key is a whole word of the name too. So only channels
 * that hold the first word of some home key AND the first word of some away key can match; [matching] runs the unchanged
 * [SportMatchLogic.both] on exactly those and returns their positions in list order. Same result as checking every name.
 */
class SportChannelIndex private constructor(
    /** [SportMatchLogic.norm] of every name, by position (the same folding the full scan used). */
    val folded: Array<String>
) {
    /** Folds every name with [SportMatchLogic.norm]. */
    constructor(names: List<String>) : this(Array(names.size) { SportMatchLogic.norm(names[it]) })

    companion object {
        /** T-322 step F: an index over texts that are already folded with [SportMatchLogic.norm] (guide shows). */
        fun ofFolded(folded: List<String>): SportChannelIndex = SportChannelIndex(folded.toTypedArray())
    }

    private val byWord: HashMap<String, IntArray>

    init {
        val tmp = HashMap<String, IntList>()
        for (i in folded.indices) {
            val seen = HashSet<String>()
            for (w in folded[i].split(' ')) if (w.isNotEmpty() && seen.add(w)) tmp.getOrPut(w) { IntList() }.add(i)
        }
        byWord = HashMap<String, IntArray>(tmp.size * 2)
        for ((w, l) in tmp) byWord[w] = l.toArray()
    }

    val size: Int get() = folded.size
    val words: Int get() = byWord.size

    /** Positions of the names that hold any of the first words of [keys] (ascending, no duplicates). */
    fun candidates(keys: List<String>): IntArray {
        val firsts = HashSet<String>()
        for (k in keys) SportChannelIndexLogic.firstWord(k)?.let { firsts.add(it) }
        val lists = firsts.mapNotNull { byWord[it] }
        if (lists.isEmpty()) return IntArray(0)
        if (lists.size == 1) return lists[0]
        val mark = java.util.BitSet(folded.size)
        for (l in lists) for (i in l) mark.set(i)
        val out = IntArray(mark.cardinality())
        var j = 0
        var i = mark.nextSetBit(0)
        while (i >= 0) { out[j++] = i; i = mark.nextSetBit(i + 1) }
        return out
    }

    /** Positions (in list order) whose folded name names both teams: the same as `both(folded[i], home, away)` over all i. */
    fun matching(home: List<String>, away: List<String>): List<Int> {
        val h = candidates(home)
        if (h.isEmpty()) return emptyList()
        val a = candidates(away)
        if (a.isEmpty()) return emptyList()
        val out = ArrayList<Int>()
        // both lists ascending: walk them together, keep the positions in both, check the rule only there
        var x = 0
        var y = 0
        while (x < h.size && y < a.size) {
            when {
                h[x] < a[y] -> x++
                h[x] > a[y] -> y++
                else -> { val i = h[x]; if (SportMatchLogic.both(folded[i], home, away)) out.add(i); x++; y++ }
            }
        }
        return out
    }

    private class IntList {
        var a = IntArray(4)
        var n = 0
        fun add(v: Int) { if (n == a.size) a = a.copyOf(n * 2); a[n++] = v }
        fun toArray(): IntArray = a.copyOf(n)
    }
}

/**
 * T-322 step F: word index over the guide shows of one scan. [gate] tells for a show whether it can match a game with these
 * keys: a show of this scan only when its folded text holds the first word of one of the keys (the same argument as
 * [SportChannelIndex]); a show that does not belong to this scan (the shown list comes from another scan for a moment) is
 * always let through, so it is checked in full. The caller passes every key the rule may use: the normal and the strong
 * keys of both teams. Pure logic (`SportChannelIndexLogicTest`).
 */
class GuideWordIndex<T : Any>(items: List<T>, folded: List<String>) {
    private val words = SportChannelIndex.ofFolded(folded)
    private val pos = java.util.IdentityHashMap<T, Int>(items.size * 2).also { m -> items.forEachIndexed { i, t -> if (!m.containsKey(t)) m[t] = i } }

    val size: Int get() = words.size

    /** A test "may this show match?" for the [keys] of one game. */
    fun gate(keys: List<String>): (T) -> Boolean {
        val bits = java.util.BitSet(words.size)
        for (i in words.candidates(keys)) bits.set(i)
        return { t -> val p = pos[t]; p == null || bits.get(p) }
    }
}

object SportChannelIndexLogic {
    /** The first non-empty word of [key], or null for an empty key (an empty key never matches, see [SportMatchLogic.has]). */
    fun firstWord(key: String): String? = key.split(' ').firstOrNull { it.isNotEmpty() }
}
