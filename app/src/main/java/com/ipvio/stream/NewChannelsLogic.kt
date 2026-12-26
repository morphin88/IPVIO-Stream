package com.ipvio.stream

import java.io.DataInputStream
import java.io.DataOutputStream
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream

/**
 * T-632 (issue #512): which live channels the provider added. No Android imports.
 *
 * A channel is new when neither its name nor its stream was in the playlist before. The stream is the address without server
 * and Xtream login, so a changed password, server or backup server marks nothing; a renamed channel keeps its stream and a
 * renumbered one keeps its name. Only 64-bit hashes are stored, never a name or an address.
 *
 * The known channels add up over the loads (an entry is forgotten after [FORGET_DAYS] days without it), so a channel that a
 * partly failed update left out is not new when it comes back.
 */
object NewChannelsLogic {
    /** A channel stays new for this long. */
    const val NEW_MS = 7L * 86_400_000L
    /** A channel that was missing this long is forgotten (and would be new again). */
    const val FORGET_DAYS = 90
    /** More new names than this and than half of the list: another list under the same address, nothing is marked. */
    const val MANY = 20
    /** Upper limit of remembered keys; above it only the channels of the current load are kept. */
    const val MAX_KNOWN = 600_000
    private const val MAX_MARKS = 300_000
    private const val MAGIC = 0x4E455743   // "NEWC"
    private const val VERSION = 1

    private const val FNV = -3750763034362895579L
    private const val PRIME = 1099511628211L
    private fun mix(h: Long, c: Char): Long = (h xor c.code.toLong()) * PRIME

    /** Key of a channel name: case and spaces do not count. */
    fun nameKey(name: String): Long {
        var h = mix(FNV, 'n')
        var space = false
        var any = false
        for (c in name) {
            if (c.isWhitespace()) { space = any; continue }
            if (space) { h = mix(h, ' '); space = false }
            h = mix(h, c.lowercaseChar())
            any = true
        }
        return h
    }

    /** Key of the stream behind [url], without server and Xtream login; 0 = the address says nothing about the channel. */
    fun streamKey(url: String): Long {
        val bare = url.substringBefore('|')   // header suffix
        val at = bare.indexOf("://")
        val slash = bare.indexOf('/', if (at < 0) 0 else at + 3)
        if (slash < 0) return 0L
        var rest = bare.substring(slash + 1)
        if (rest.isEmpty()) return 0L
        if (rest.indexOf('?') < 0) {
            val parts = rest.split('/')
            val n = parts.size
            val id = parts[n - 1].substringBefore('.')
            // Xtream: live/user/password/123.ts or user/password/123
            if (id.isNotEmpty() && id.all { it.isDigit() } && (n == 3 || (n >= 4 && parts[n - 4] == "live"))) rest = "#$id"
        }
        var h = mix(FNV, 's')
        for (c in rest) h = mix(h, c)
        return h
    }

    /** The live channels of one parsed list, two numbers per channel. */
    class Collector {
        private var keys = LongArray(0)
        private var n = 0
        val channels: Int get() = n / 2
        fun add(name: String, url: String) {
            if (n + 2 > keys.size) keys = keys.copyOf(maxOf(1024, keys.size + keys.size / 2))
            keys[n++] = nameKey(name)
            keys[n++] = streamKey(url)
        }
        /** Before the list is parsed again. */
        fun clear() { keys = LongArray(0); n = 0 }
        internal fun name(i: Int) = keys[i * 2]
        internal fun stream(i: Int) = keys[i * 2 + 1]
    }

    /**
     * Stored state of one playlist. [scope] tells which part of the playlist was downloaded (the content choice); [day] = day of
     * the last load; [marks] = name key to the time the channel appeared; [known] sorted, [seen] = last day of each.
     */
    class State(val scope: Long, val day: Int, val marks: Map<Long, Long>, val known: LongArray, val seen: IntArray)

    fun fresh(since: Long, now: Long): Boolean = now - since < NEW_MS && since - now < NEW_MS

    /** Name keys that are new at [now]. */
    fun current(marks: Map<Long, Long>, now: Long): Set<Long> = marks.entries.filter { fresh(it.value, now) }.mapTo(HashSet()) { it.key }

    /**
     * The state after a load that brought [got]. [prev] null = first load: nothing is marked. Another [scope] than before: the
     * channels are taken in without a mark. null = the load had no live channel, [prev] stays as it is.
     */
    fun apply(prev: State?, got: Collector, scope: Long, now: Long): State? {
        val count = got.channels
        if (count == 0) return null
        val day = (now / 86_400_000L).toInt()
        val marks = LinkedHashMap<Long, Long>()
        if (prev != null) for ((k, t) in prev.marks) if (fresh(t, now)) marks[k] = t
        if (prev != null && prev.scope == scope) {
            val added = LinkedHashSet<Long>()
            for (i in 0 until count) {
                val name = got.name(i)
                val stream = got.stream(i)
                if (prev.known.binarySearch(name) < 0 && (stream == 0L || prev.known.binarySearch(stream) < 0)) added.add(name)
            }
            if (!(added.size > MANY && added.size * 2 > count)) for (k in added) marks[k] = now
        }
        var cur = LongArray(count * 2)
        var c = 0
        for (i in 0 until count) {
            cur[c++] = got.name(i)
            val s = got.stream(i)
            if (s != 0L) cur[c++] = s
        }
        cur.sort(0, c)
        var u = 0
        for (i in 0 until c) if (u == 0 || cur[u - 1] != cur[i]) cur[u++] = cur[i]
        cur = cur.copyOf(u)
        // Old entries: kept unless they were already missing for too long at the last load
        val old = prev?.known ?: LongArray(0)
        val keepOld = { i: Int -> prev!!.day - prev.seen[i] <= FORGET_DAYS }
        var known = LongArray(u + old.size)
        var seen = IntArray(known.size)
        var i = 0
        var j = 0
        var n = 0
        while (i < u || j < old.size) {
            if (j >= old.size || (i < u && cur[i] <= old[j])) {
                if (j < old.size && cur[i] == old[j]) j++
                known[n] = cur[i++]; seen[n++] = day
            } else {
                if (keepOld(j)) { known[n] = old[j]; seen[n++] = prev!!.seen[j] }
                j++
            }
        }
        if (n > MAX_KNOWN) { known = cur; seen = IntArray(u) { day }; n = u }
        return State(scope, day, marks, if (known.size == n) known else known.copyOf(n), if (seen.size == n) seen else seen.copyOf(n))
    }

    /** The marks come first, so the screens do not have to read the known channels. */
    fun write(out: OutputStream, s: State) {
        val o = DataOutputStream(out)
        o.writeInt(MAGIC); o.writeInt(VERSION)
        o.writeLong(s.scope); o.writeInt(s.day)
        o.writeInt(s.marks.size)
        for ((k, t) in s.marks) { o.writeLong(k); o.writeLong(t) }
        o.writeInt(s.known.size)
        for (i in s.known.indices) { o.writeLong(s.known[i]); o.writeInt(s.seen[i]) }
        o.flush()
    }

    private class Head(val scope: Long, val day: Int, val marks: Map<Long, Long>)

    private fun head(d: DataInputStream): Head {
        if (d.readInt() != MAGIC || d.readInt() != VERSION) throw IOException("not a channel state")
        val scope = d.readLong()
        val day = d.readInt()
        val m = d.readInt()
        if (m < 0 || m > MAX_MARKS) throw IOException("damaged")
        val marks = LinkedHashMap<Long, Long>()
        repeat(m) { val k = d.readLong(); marks[k] = d.readLong() }
        return Head(scope, day, marks)
    }

    fun readMarks(input: InputStream): Map<Long, Long> = head(DataInputStream(input)).marks

    fun read(input: InputStream): State {
        val d = DataInputStream(input)
        val h = head(d)
        val n = d.readInt()
        if (n < 0 || n > MAX_KNOWN) throw IOException("damaged")
        val known = LongArray(n)
        val seen = IntArray(n)
        for (i in 0 until n) { known[i] = d.readLong(); seen[i] = d.readInt() }
        return State(h.scope, h.day, h.marks, known, seen)
    }
}
