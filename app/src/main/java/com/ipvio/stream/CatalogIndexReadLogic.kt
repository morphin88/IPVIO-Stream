package com.ipvio.stream

import java.io.BufferedReader
import java.io.InputStream
import java.io.InputStreamReader
import java.util.zip.GZIPInputStream

/**
 * T-581: reading side of the slow title index of a Stalker portal ([CatalogIndex]): the search in the file, the ids kept while
 * categories are refreshed, and when the state file has to be written. Plain Java, no Android.
 */
object CatalogIndexReadLogic {
    /** The lines of the index file [input] until [each] returns false. A read error is thrown. Closes [input]. */
    fun lines(input: InputStream, each: (String) -> Boolean) {
        input.use { i ->
            val r = BufferedReader(InputStreamReader(GZIPInputStream(i.buffered(1 shl 16)), Charsets.UTF_8), 1 shl 16)
            while (true) if (!each(r.readLine() ?: break)) break
        }
    }

    /**
     * Titles whose name contains [text], as M3U lines, each id once. [read] hands over the lines of the index file. S5-15: it is
     * told to stop as soon as [max] titles are found; before, the rest of the file was unpacked for nothing.
     */
    fun find(text: String, max: Int = CatalogIndexLogic.FIND_MAX, read: ((String) -> Boolean) -> Unit): String {
        val sb = StringBuilder()
        val seen = HashSet<String>()
        fun take(l: String) {
            val name = l.split('\t', limit = 7).getOrNull(5) ?: return
            if (!CatalogIndexLogic.matches(name, text)) return
            val row = CatalogIndexLogic.decode(l) ?: return
            if (seen.add(row.id)) sb.append(row.entry).append('\n')
        }
        if (max > 0) read { l -> take(l); seen.size < max }
        return sb.toString()
    }

    /**
     * T-645: titles whose name contains one of [names] as whole words, as M3U lines, each title once. The portal's names carry a
     * language, year or quality ("EN - Dune (2021) 4K"), so this only narrows the file down; the caller compares the parsed title.
     */
    fun findTitles(names: TitleNames, max: Int = TITLES_MAX, read: ((String) -> Boolean) -> Unit): String {
        val sb = StringBuilder()
        val seen = HashSet<String>()
        if (max > 0) read { l ->
            val name = l.split('\t', limit = 7).getOrNull(5)
            if (name != null && names.anyIn(name)) CatalogIndexLogic.decode(l)?.let { if (seen.add(it.type + "\t" + it.id)) sb.append(it.entry).append('\n') }
            seen.size < max
        }
        return sb.toString()
    }

    /** Most titles [findTitles] hands over to be parsed; a short name such as "It" fits many. */
    const val TITLES_MAX = 3_000

    /** Normalised titles ([LibMatch.norm]), looked up by their first two characters: the index can hold 200,000 names. */
    class TitleNames(names: Set<String>) {
        private val byStart = names.filter { it.isNotEmpty() }.groupBy { key(it[0], it.getOrNull(1)) }

        private fun key(a: Char, b: Char?): Int = (a.code shl 16) or (b?.code ?: 0)

        /** True when [name] contains one of the titles, beginning and ending at a word boundary. */
        fun anyIn(name: String): Boolean {
            val low = name.lowercase()
            val norm = StringBuilder(low.length)
            val starts = java.util.BitSet(low.length)
            val ends = java.util.BitSet(low.length)
            for (i in low.indices) {
                if (!low[i].isLetterOrDigit()) continue
                if (i == 0 || !low[i - 1].isLetterOrDigit()) starts.set(norm.length)
                if (i == low.lastIndex || !low[i + 1].isLetterOrDigit()) ends.set(norm.length)
                norm.append(low[i])
            }
            fun fits(t: String, at: Int) = norm.startsWith(t, at) && ends.get(at + t.length - 1)
            var at = starts.nextSetBit(0)
            while (at >= 0) {
                val next = norm.getOrNull(at + 1)
                if (byStart[key(norm[at], next)]?.any { fits(it, at) } == true) return true
                if (next != null && byStart[key(norm[at], null)]?.any { fits(it, at) } == true) return true
                at = starts.nextSetBit(at + 1)
            }
            return false
        }
    }

    /**
     * S5-09: the title ids of the index per category, kept while the index runs. Portal ids are numbers: 8 bytes each instead of a
     * text with type, category and id. An id that is not a plain number stays a text, so the answers are the same as with texts.
     */
    class KnownIds {
        private class Ids {
            var n = 0
            var numbers = LongArray(16)
            var texts: HashSet<String>? = null
        }

        private val cats = HashMap<String, Ids>()

        /** The number [id] stands for, or null when the number would not give the same text again ("007", "a1", too long). */
        private fun number(id: String): Long? = id.toLongOrNull()?.takeIf { it.toString() == id }

        /** [cat] = [CatalogIndexLogic.CatState.key]. An id may be added twice. */
        fun add(cat: String, id: String) {
            val s = cats.getOrPut(cat) { Ids() }
            val x = number(id) ?: run { (s.texts ?: HashSet<String>().also { s.texts = it }).add(id); return }
            if (s.n == s.numbers.size) s.numbers = s.numbers.copyOf(s.n * 2)
            s.numbers[s.n++] = x
        }

        /** Goes through the numbers of one category; asked for the few titles of one page per second. */
        fun has(cat: String, id: String): Boolean {
            val s = cats[cat] ?: return false
            val x = number(id) ?: return s.texts?.contains(id) == true
            for (i in 0 until s.n) if (s.numbers[i] == x) return true
            return false
        }

        fun clear() = cats.clear()
    }

    /**
     * The state file of one run: [write] gets the text only when it differs from the one written last. Before, it was written every
     * 5 seconds while something played, although nothing had changed. A failed write is thrown and tried again the next time.
     */
    class StateFile(private val write: (String) -> Unit) {
        private var cats: List<CatalogIndexLogic.CatState>? = null
        private var bytes = -1L

        fun save(cats: List<CatalogIndexLogic.CatState>, bytes: Long) {
            if (cats == this.cats && bytes == this.bytes) return
            // Not known what is in the file until the write has worked
            this.cats = null
            write(CatalogIndexLogic.encodeState(cats, bytes))
            this.cats = cats
            this.bytes = bytes
        }
    }
}
