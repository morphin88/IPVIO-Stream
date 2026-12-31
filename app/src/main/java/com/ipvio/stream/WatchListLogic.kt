package com.ipvio.stream

import java.util.Locale

/** T-701 (#614): words that set reminders by themselves. Pure logic. */
object WatchListLogic {
    val HOURS = listOf(6, 12, 24, 48)
    const val DEFAULT_HOURS = 24
    const val MAX_WORDS = 30
    /** At most this many waiting reminders per word. */
    const val PER_WORD = 5
    /** Longest entry; a programme title added from the guide is cut here. */
    const val MAX_LENGTH = 60

    /** A programme of a channel. */
    class Show(val chId: String, val chTitle: String, val title: String, val desc: String, val start: Long, val end: Long) {
        val reminderKey: String get() = chId + "@" + start
        /** The same broadcast on another channel (quality variant) has the same signature. */
        val signature: String get() = tokens(title).joinToString(" ") + "@" + start
    }

    /** What the watchlist set: for which word, under which reminder key, and when the show starts. */
    class Auto(val signature: String, val word: String, val reminderKey: String, val start: Long)

    fun tokens(s: String): List<String> {
        val out = ArrayList<String>()
        val b = StringBuilder()
        for (c in s.lowercase(Locale.ROOT)) {
            if (c.isLetterOrDigit()) b.append(c)
            else if (b.isNotEmpty()) { out.add(b.toString()); b.setLength(0) }
        }
        if (b.isNotEmpty()) out.add(b.toString())
        return out
    }

    /** [s] in at most [max] characters, cut between two words: a half word would never be found in a title. */
    fun cut(s: String, max: Int): String {
        if (s.length <= max) return s
        val head = s.take(max)
        return (if (s[max].isLetterOrDigit()) head.dropLastWhile { it.isLetterOrDigit() }.ifBlank { head } else head).trim()
    }

    /** A programme title for a menu row. */
    fun short(title: String): String = cut(title.trim(), 40).let { if (it.length < title.trim().length) "$it …" else it }

    /** Whole words only: "art" does not match "Party"; several words must stand next to each other. */
    fun matches(text: String, word: List<String>): Boolean {
        if (word.isEmpty() || !text.contains(word[0], ignoreCase = true)) return false
        val t = tokens(text)
        for (i in 0..t.size - word.size) if (word.indices.all { t[i + it] == word[it] }) return true
        return false
    }

    /** The list with [word] added, unchanged when the word is too short, already there or the list is full. */
    fun add(words: List<String>, word: String): List<String> {
        val w = word.replace('\n', ' ').replace('\t', ' ').trim().let { cut(it, MAX_LENGTH) }
        val key = tokens(w)
        if (key.sumOf { it.length } < 2 || words.size >= MAX_WORDS || words.any { tokens(it) == key }) return words
        return words + w
    }

    /**
     * The shows to set a reminder for now. [shows] in the order of preference of the channels (favorites first).
     * A show counts once however many channels send it; what was set before ([before], also when it was cancelled by hand)
     * or is already reminded ([reminded], reminder keys) is left alone.
     */
    fun pick(
        words: List<String>, shows: Iterable<Show>, nowSec: Long, hours: Int, inDesc: Boolean,
        reminded: Set<String>, before: List<Auto>
    ): List<Pair<Show, String>> {
        val keys = words.map { it to tokens(it) }
        val horizon = nowSec + hours * 3600L
        val hits = ArrayList<Pair<Show, String>>()
        val coveredSig = before.mapTo(HashSet()) { it.signature }
        for (s in shows) {
            if (s.start <= nowSec + 60 || s.start > horizon) continue
            val word = keys.firstOrNull { matches(s.title, it.second) || (inDesc && matches(s.desc, it.second)) }?.first ?: continue
            hits.add(s to word)
        }
        for ((s, _) in hits) if (s.reminderKey in reminded) coveredSig.add(s.signature)
        val waiting = HashMap<String, Int>()
        for (b in before) if (b.reminderKey in reminded) waiting.merge(b.word, 1, Int::plus)
        val out = ArrayList<Pair<Show, String>>()
        for ((s, word) in hits.sortedBy { it.first.start }) {
            val n = waiting[word] ?: 0
            if (n >= PER_WORD || !coveredSig.add(s.signature)) continue
            waiting[word] = n + 1
            out.add(s to word)
        }
        return out
    }

    fun encode(list: List<Auto>): String =
        list.joinToString("\n") { listOf(it.signature, it.word, it.reminderKey, it.start.toString()).joinToString("\t") }

    fun decode(s: String?): List<Auto> = s.orEmpty().split('\n').mapNotNull { line ->
        val p = line.split('\t')
        val start = p.getOrNull(3)?.toLongOrNull()
        if (p.size != 4 || start == null) null else Auto(p[0], p[1], p[2], start)
    }
}
