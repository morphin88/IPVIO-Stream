package com.ipvio.stream

import java.io.DataInputStream
import java.io.DataOutputStream
import java.io.InputStream
import java.io.OutputStream

/**
 * T-093: stored copy of the parsed XMLTV guide, so the TV guide is there right after a start and the guide file
 * (often tens of MB) is not downloaded and parsed again at every start. Before, [Xmltv.start] downloaded and parsed the
 * whole file 6 s after every start, on the same CPU and network as the first screens and the live stream.
 *
 * The file lives in the app's cache folder: Android may delete it at any time, and the app then loads the guide from the
 * network as before. No user data is in it. Pure logic (no Android), covered by EpgCacheLogicTest.
 */
object EpgCacheLogic {
    /** File name in the cache folder. */
    const val FILE = "xmltv_guide.bin"
    private const val MAGIC = 0x45504731   // "EPG1"
    /** T-153: version 2 adds the guide's channel logos; a version-1 copy is simply loaded again from the network. */
    const val VERSION = 2

    /** Guide data older than this is loaded again from the network (it holds shows from −1 h to +36 h). */
    const val MAX_AGE_MS = 12 * 3_600_000L

    /** What [Xmltv.start] does with the stored copy. */
    enum class Use {
        /** Stored copy is for these addresses and channels and is fresh: no download. */
        ONLY_CACHE,
        /** Stored copy is shown at once, then the guide is loaded from the network (old, or channels changed). */
        CACHE_THEN_NETWORK,
        /** No usable copy (other addresses, missing, damaged, or a reload asked for by the user). */
        NETWORK
    }

    class Data(
        val urlsKey: Long,
        val channelSig: Long,
        val savedAt: Long,
        val progs: Map<String, List<EpgEntry>>,
        val redirect: Map<String, String>,
        val byItem: Map<String, String>,
        val truncated: Boolean,
        /** T-132: this read was ended early by its memory check ([read] with [stop]); never written to the file. */
        val stopped: Boolean = false,
        /** T-153: guide ID (lower case) → logo address, only for the channels the guide was loaded for. */
        val icons: Map<String, String> = emptyMap()
    )

    /** Key of the guide addresses (order does not matter). */
    fun urlsKey(urls: List<String>): Long {
        var h = 1125899906842597L
        for (u in urls.map { it.trim() }.distinct().sorted()) for (ch in u) h = 31 * h + ch.code
        return h
    }

    /** Key of the live channels the guide is wanted for (ID, name, tvg-id); a different set means matching again. */
    fun channelSig(chans: List<EpgMatchLogic.Channel>): Long {
        // T-566: one hash per channel, added up, so the order does not matter (before: a text per channel, all of them sorted)
        var sum = 0L
        for (c in chans) sum += mix(add(add(add(add(HASH_START, c.id), c.name), c.tvgId?.lowercase()), c.lang))
        return (sum * 31 + chans.size) * 31 + EpgMatchLogic.RULES
    }

    private const val HASH_START = -3750763034362895579L   // FNV-1a, 64 bit
    private const val HASH_PRIME = 1099511628211L

    /** Adds a text and a mark for its end to the hash. */
    private fun add(hash: Long, s: String?): Long {
        var h = hash
        if (s != null) for (ch in s) h = (h xor ch.code.toLong()) * HASH_PRIME
        return (h xor 1L) * HASH_PRIME
    }

    /** Spreads a hash over all 64 bits, so that differences of two channels cannot cancel out in a sum. */
    private fun mix(hash: Long): Long {
        var h = hash
        h = (h xor (h ushr 33)) * -49064778989728563L
        h = (h xor (h ushr 33)) * -4265267296055464877L
        return h xor (h ushr 33)
    }

    /** [header] = (addresses key, channels key, save time) from [readHeader], null if there is no stored copy. */
    fun decide(header: Triple<Long, Long, Long>?, urlsKey: Long, channelSig: Long, nowMs: Long, force: Boolean): Use {
        if (force || header == null || header.first != urlsKey) return Use.NETWORK
        val age = nowMs - header.third
        if (age < 0 || age >= MAX_AGE_MS) return Use.CACHE_THEN_NETWORK
        return if (header.second == channelSig) Use.ONLY_CACHE else Use.CACHE_THEN_NETWORK
    }

    /** T-566: a guide that is not complete counts as fresh this long, so a later start loads it again, but not every start. */
    const val PART_AGE_MS = 3_600_000L

    /**
     * T-566: is a guide of which a file failed only a part, to be loaded again soon? [brokeOff] = a download ended in the middle:
     * always. Another failure (address does not answer, damaged file): only while something is missing that the guide before had
     * ([filled] channels came from it), or when there was none to compare with. An address that is dead for good therefore goes
     * back to the normal time once the old shows are over.
     */
    fun isPart(brokeOff: Boolean, failed: Boolean, hadBefore: Boolean, filled: Int): Boolean =
        brokeOff || failed && (!hadBefore || filled > 0)

    /** T-566: save time for the guide: now, or for a [part] so long ago that [decide] loads it again after [PART_AGE_MS]. */
    fun savedAt(nowMs: Long, part: Boolean): Long = if (part) nowMs - MAX_AGE_MS + PART_AGE_MS else nowMs

    // ------------------------------------------------------------------------------------------------------------ file

    fun write(out: OutputStream, d: Data) {
        val o = DataOutputStream(out)
        o.writeInt(MAGIC); o.writeInt(VERSION)
        o.writeLong(d.urlsKey); o.writeLong(d.channelSig); o.writeLong(d.savedAt); o.writeBoolean(d.truncated)
        o.writeInt(d.redirect.size); for ((k, v) in d.redirect) { o.writeUTF(k); o.writeUTF(v) }
        o.writeInt(d.byItem.size); for ((k, v) in d.byItem) { o.writeUTF(clip(k)); o.writeUTF(v) }
        o.writeInt(d.icons.size); for ((k, v) in d.icons) { o.writeUTF(clip(k)); o.writeUTF(clip(v)) }
        o.writeInt(d.progs.size)
        for ((k, list) in d.progs) {
            o.writeUTF(k); o.writeInt(list.size)
            for (e in list) { o.writeUTF(clip(e.title)); o.writeUTF(clip(e.desc)); o.writeLong(e.start); o.writeLong(e.end) }
        }
        o.flush()
    }

    /** Header only: (addresses key, channels key) and the save time, or null if the file is not a guide copy of this version. */
    fun readHeader(inp: InputStream): Triple<Long, Long, Long>? = try {
        val i = DataInputStream(inp)
        if (i.readInt() != MAGIC || i.readInt() != VERSION) null else Triple(i.readLong(), i.readLong(), i.readLong())
    } catch (e: Exception) { null }

    /**
     * Whole file, or null if it is damaged. [stop] is asked every 2,000 shows: true ends the read early (memory tight) and
     * keeps what was read, marked as truncated.
     */
    fun read(inp: InputStream, stop: () -> Boolean = { false }): Data? = try {
        val i = DataInputStream(inp)
        if (i.readInt() != MAGIC || i.readInt() != VERSION) null else {
            val uk = i.readLong(); val cs = i.readLong(); val at = i.readLong(); var trunc = i.readBoolean()
            val red = HashMap<String, String>()
            repeat(i.readInt()) { red[i.readUTF()] = i.readUTF() }
            val bi = HashMap<String, String>()
            repeat(i.readInt()) { bi[i.readUTF()] = i.readUTF() }
            val icons = HashMap<String, String>()
            repeat(i.readInt()) { icons[i.readUTF()] = i.readUTF() }
            val pool = HashMap<String, String>()
            val progs = HashMap<String, List<EpgEntry>>()
            val n = i.readInt()
            var seen = 0
            var stopped = false
            for (c in 0 until n) {
                val k = i.readUTF()
                val m = i.readInt()
                val l = ArrayList<EpgEntry>(m)
                for (j in 0 until m) {
                    val t = i.readUTF()
                    l.add(EpgEntry(pool.getOrPut(t) { t }, i.readUTF(), i.readLong(), i.readLong()))
                }
                progs[k] = l
                seen += m
                if (seen >= 2_000) { seen = 0; if (stop()) { trunc = true; stopped = true; break } }
            }
            Data(uk, cs, at, progs, red, bi, trunc, stopped, icons)
        }
    } catch (e: Exception) { null }

    /** T-132: how long the stored copy is tried again after a read that stopped for memory (about 15 min in total). */
    const val RETRY_TOTAL_MS = 15 * 60_000L

    /**
     * T-132: wait before the next read of the stored copy after a read that stopped for memory ([attempt] counts from 1), or
     * null when the tries end. 30 s for the first 3 tries (as F42), then 60 s for 3 tries, then 120 s, until [RETRY_TOTAL_MS]
     * would be passed. Before (F42): 3 tries in 90 s, too short while a database-mode reload fills the memory again.
     */
    fun retryDelayMs(attempt: Int): Long? {
        if (attempt < 1) return null
        var total = 0L
        var d = 0L
        for (a in 1..attempt) {
            d = when { a <= 3 -> 30_000L; a <= 6 -> 60_000L; else -> 120_000L }
            total += d
        }
        return if (total > RETRY_TOTAL_MS) null else d
    }

    // ---------------------------------------------------------------------------------------- T-153: channel list

    /** File name of the guide's channel list (all channels of all guide files, for the channel picker). */
    const val CHANNELS_FILE = "xmltv_channels.bin"
    private const val MAGIC_CH = 0x45504343   // "EPCC"
    /** Version of the channel list file: 3 adds the source host (T-188); 2 (no source) is still read. */
    private const val CH_VERSION = 3

    /** The channel list of the guide files with the addresses key [urlsKey]. */
    fun writeChannels(out: OutputStream, urlsKey: Long, list: List<EpgOverrideLogic.GuideChannel>) {
        val o = DataOutputStream(out)
        o.writeInt(MAGIC_CH); o.writeInt(CH_VERSION); o.writeLong(urlsKey)
        o.writeInt(list.size)
        for (c in list) { o.writeUTF(clip(c.id)); o.writeUTF(clip(c.name)); o.writeUTF(clip(c.icon ?: "")); o.writeUTF(clip(c.source)) }
        o.flush()
    }

    /** (addresses key, channels) or null when the file is missing, damaged or of another version. */
    fun readChannels(inp: InputStream): Pair<Long, List<EpgOverrideLogic.GuideChannel>>? = try {
        val i = DataInputStream(inp)
        val magic = i.readInt()
        val ver = i.readInt()
        if (magic != MAGIC_CH || (ver != CH_VERSION && ver != VERSION)) null else {
            val uk = i.readLong()
            val n = i.readInt()
            val l = ArrayList<EpgOverrideLogic.GuideChannel>(n.coerceIn(0, 200_000))
            repeat(n) { l.add(EpgOverrideLogic.GuideChannel(i.readUTF(), i.readUTF(), i.readUTF().ifEmpty { null }, if (ver >= CH_VERSION) i.readUTF() else "")) }
            uk to l
        }
    } catch (e: Exception) { null }

    /** writeUTF takes at most 65,535 bytes; titles and descriptions are far shorter ([Xmltv] cuts descriptions at 400). */
    private fun clip(s: String): String = if (s.length <= 8_000) s else s.substring(0, 8_000)
}
