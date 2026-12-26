package com.ipvio.stream

import com.ipvio.stream.LiveMergeLogic.Channel
import com.ipvio.stream.LiveMergeLogic.Copy
import com.ipvio.stream.LiveMergeLogic.Kind
import com.ipvio.stream.SyncLogic.Category
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test
import java.util.concurrent.Callable
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicInteger
import kotlin.random.Random

/** T-559: the live sync works on a copy of the lists. Same result as before, and nothing that changes meanwhile is lost. */
class LiveMergeLogicTest {
    private val cats = setOf(Category.FAVORITES, Category.HISTORY)
    private val key = { ch: Channel -> name(ch) + "/" + ch.key }
    private fun name(ch: Channel) = ch.file + "_p2"

    /** Preference files in memory: every file and the bases are maps that are replaced as a whole, like Android's memory copy. */
    private class Prefs {
        val files = HashMap<String, Map<String, Any?>>()
        var bases: Map<String, Any?> = emptyMap()
        @Synchronized fun file(f: String): Map<String, Any?> = files[f].orEmpty()
        @Synchronized fun set(f: String, put: Map<String, Any?>, remove: Set<String> = emptySet()) { files[f] = file(f) - remove + put }
        @Synchronized fun putBases(put: Map<String, Any?>) { bases = bases + put }
        @Synchronized fun copy() = Copy(LiveMergeLogic.FILES.associateWith { file(it) }, bases)
        fun twin() = Prefs().also { it.files += files; it.bases = bases }
    }

    private fun apply(p: Prefs, plan: LiveMergeLogic.Plan) {
        for (w in plan.writes) p.set(w.ch.file, w.put, w.remove)
        p.putBases(plan.bases)
    }

    // ---- The code of LiveSync before T-559, on maps instead of SharedPreferences ----

    private class Old(val p: Prefs, val cats: Set<Category>, val logKey: (Channel) -> String) {
        private fun lines(s: String?) = (s ?: "").split("\n").filter { it.isNotBlank() }
        private fun readList(ch: Channel) = lines(p.file(ch.file)[ch.key] as? String ?: "")
        private fun readRecords(ch: Channel): LinkedHashMap<String, String> {
            val m = LinkedHashMap<String, String>()
            if (ch.kind == Kind.FILE) {
                for ((k, v) in p.file(ch.file)) if (v is String && k.isNotEmpty()) m[k] = v
            } else runCatching {
                val a = JSONArray(p.file(ch.file)[ch.key] as? String ?: "[]")
                for (i in 0 until a.length()) {
                    val o = a.optJSONObject(i) ?: continue
                    val id = o.optString("i")
                    if (id.isNotEmpty() && id !in m) m[id] = o.toString()
                }
            }
            return m
        }
        private fun track(ch: Channel, base: LiveSyncLogic.Log, now: Long) = when (ch.kind) {
            Kind.SET -> LiveSyncLogic.trackSet(base, readList(ch), now)
            Kind.RECENT -> LiveSyncLogic.trackRecent(base, readList(ch), now)
            Kind.WATCH, Kind.FILE -> LiveSyncLogic.trackRecords(base, readRecords(ch), now)
        }
        private fun loadBase(k: String) = LiveSyncLogic.fromJsonText(p.bases[k] as? String)

        fun liveLogs(now: Long): JSONObject {
            val e = HashMap<String, String>()
            for (ch in LiveMergeLogic.CHANNELS) {
                if (ch.cat !in cats) continue
                val k = logKey(ch)
                e[k] = LiveSyncLogic.toJson(track(ch, loadBase(k), now)).toString()
            }
            p.putBases(e)
            val logs = JSONObject()
            for ((k, v) in p.bases) {
                if (v !is String) continue
                val ch = LiveMergeLogic.channelOf(k) ?: continue
                if (ch.cat !in cats) continue
                logs.put(k, LiveSyncLogic.fromJsonText(v).let { LiveSyncLogic.toJson(it) })
            }
            return logs
        }

        private class Plan(val ch: Channel, val key: String, val base: LiveSyncLogic.Log, val write: Any, val changed: Boolean)

        private fun plan(remote: List<Map<String, LiveSyncLogic.Log>>, ch: Channel, now: Long): Plan {
            val k = logKey(ch)
            val local = track(ch, loadBase(k), now)
            val merged = LiveSyncLogic.merge(listOf(local) + remote.mapNotNull { it[k] }, now)
            return when (ch.kind) {
                Kind.SET -> { val cur = readList(ch); val out = LiveSyncLogic.orderedIds(merged, cur); Plan(ch, k, merged, out, out != cur) }
                Kind.RECENT -> {
                    val cur = readList(ch); val out = LiveSyncLogic.recentIds(merged, ch.limit)
                    Plan(ch, k, LiveSyncLogic.keepOnly(merged, out), out, out != cur)
                }
                Kind.WATCH -> {
                    val cur = readRecords(ch)
                    val out = byOwnTime(merged, ch) { id, v -> runCatching { JSONObject(v).optString("i") == id }.getOrDefault(false) }
                    Plan(ch, k, LiveSyncLogic.keepOnly(merged, out.map { it.first }), out, out != cur.toList())
                }
                Kind.FILE -> {
                    val cur = readRecords(ch)
                    val out = byOwnTime(merged, ch) { _, _ -> true }.toMap()
                    Plan(ch, k, LiveSyncLogic.keepOnly(merged, out.keys), out, out != cur)
                }
            }
        }

        private fun byOwnTime(merged: LiveSyncLogic.Log, ch: Channel, ok: (String, String) -> Boolean): List<Pair<String, String>> {
            fun own(v: String): Long = if (ch.kind == Kind.WATCH) runCatching { JSONObject(v).optLong("ts") }.getOrDefault(0L)
            else v.substringBefore('|').toLongOrNull() ?: 0L
            return merged.items.entries.filter { ok(it.key, it.value.value) }
                .sortedWith(compareByDescending<Map.Entry<String, LiveSyncLogic.Rec>> { own(it.value.value) }.thenBy { it.key })
                .take(ch.limit).map { it.key to it.value.value }
        }

        @Suppress("UNCHECKED_CAST")
        fun merge(remote: List<Map<String, LiveSyncLogic.Log>>, now: Long): Boolean {
            val plans = LiveMergeLogic.CHANNELS.filter { it.cat in cats }.map { plan(remote, it, now) }
            for (q in plans) {
                p.putBases(mapOf(q.key to LiveSyncLogic.toJson(q.base).toString()))
                if (!q.changed) continue
                when (q.ch.kind) {
                    Kind.SET, Kind.RECENT -> p.set(q.ch.file, mapOf(q.ch.key to (q.write as List<String>).joinToString("\n")))
                    Kind.WATCH -> {
                        val a = JSONArray()
                        for ((_, v) in q.write as List<Pair<String, String>>) a.put(JSONObject(v))
                        p.set(q.ch.file, mapOf(q.ch.key to a.toString()))
                    }
                    Kind.FILE -> {
                        val out = q.write as Map<String, String>
                        p.set(q.ch.file, out, p.file(q.ch.file).keys.filterTo(HashSet()) { it !in out })
                    }
                }
            }
            return plans.any { it.changed }
        }
    }

    // ---- Generated data ----

    private fun resume(id: String, pos: Int, ts: Long) =
        JSONObject().put("i", id).put("t", "T $id \"ä\"").put("u", "").put("p", pos).put("d", 6000).put("ts", ts).put("s", 0).put("e", 0).put("n", false)

    /** The user changes something on this device. Now and then a value that is damaged or of another type. */
    private fun change(p: Prefs, r: Random, now: Long) {
        fun id() = "id" + r.nextInt(130)
        fun list(f: String, k: String) = (p.file(f)[k] as? String).orEmpty().split("\n").filter { it.isNotBlank() }
        when (r.nextInt(9)) {
            0, 1 -> { val k = if (r.nextBoolean()) "favs" else "watch"; val l = list("ipvio_lib", k); val i = id()
                p.set("ipvio_lib", mapOf(k to (if (i in l) l - i else listOf(i) + l).joinToString("\n"))) }
            2 -> { val l = list("ipvio_catfavs", "c"); val i = id(); p.set("ipvio_catfavs", mapOf("c" to (if (i in l) l - i else listOf(i) + l).joinToString("\n"))) }
            3, 4 -> { val i = id(); p.set("ipvio_hist", mapOf("ids" to (listOf(i) + (list("ipvio_hist", "ids") - i)).take(80).joinToString("\n"))) }
            5 -> {
                val a = JSONArray(p.file("ipvio_watch")["e"] as? String ?: "[]"); val i = id()
                val l = (0 until a.length()).map { a.getJSONObject(it) }.filter { it.getString("i") != i }
                val n = if (r.nextInt(5) == 0) l else listOf(resume(i, r.nextInt(5000), now)) + l
                p.set("ipvio_watch", mapOf("e" to JSONArray(n.take(30)).toString()))
            }
            6, 7 -> { val i = id(); if (r.nextInt(6) == 0) p.set("ipvio_eprog", emptyMap(), setOf(i)) else p.set("ipvio_eprog", mapOf(i to "$now|${r.nextInt(9)}:60/60")) }
            else -> when (r.nextInt(6)) {
                0 -> p.set("ipvio_eprog", mapOf("odd" to r.nextInt()))
                1 -> p.set("ipvio_eprog", mapOf(id() to "no time"))
                2 -> p.set("ipvio_hist", emptyMap(), setOf("ids"))
                3 -> p.putBases(mapOf("ipvio_lib_p2/favs" to "{damaged"))
                4 -> p.putBases(mapOf("ipvio_hist_p1/ids" to """{"i":{"x":[5],"y":"bad"},"g":{"z":7}}""", "other" to "text", "number" to 5))
                else -> p.set("ipvio_lib", mapOf("favs" to "a\n\n a\na\n"))
            }
        }
    }

    private fun parse(logs: JSONObject): Map<String, LiveSyncLogic.Log> =
        JSONObject(logs.toString()).let { o -> o.keys().asSequence().associateWith { LiveSyncLogic.fromJson(o.getJSONObject(it)) } }

    /** JSON as maps and lists, so that the order of the keys does not count. */
    private fun plain(v: Any?): Any? = when (v) {
        is JSONObject -> v.keys().asSequence().associateWith { plain(v.get(it)) }
        is JSONArray -> (0 until v.length()).map { plain(v.get(it)) }
        else -> v
    }

    private fun logs(bases: Map<String, *>) = bases.mapValues { (_, v) -> LiveSyncLogic.fromJsonText(v as? String) }

    private fun same(old: Prefs, new: Prefs, hint: String) {
        assertEquals(hint, old.files, new.files)
        assertEquals(hint, logs(old.bases), logs(new.bases))
    }

    @Test fun mergeAndUploadGiveTheSameResultAsBefore() {
        var merges = 0; var writes = 0
        for (seed in 1..40) {
            val r = Random(seed)
            val on = when (seed % 5) { 0 -> setOf(Category.FAVORITES); 1 -> setOf(Category.HISTORY); else -> cats }
            // Three devices, each once with the old and once with the new code
            val old = List(3) { Prefs() }
            val new = List(3) { Prefs() }
            val sent = arrayOfNulls<Map<String, LiveSyncLogic.Log>>(3)
            var now = 1_700_000_000_000L
            repeat(60) { step ->
                now += r.nextLong(1, 40_000_000)
                val d = r.nextInt(3)
                val hint = "seed $seed step $step"
                repeat(r.nextInt(8)) { val s = r.nextInt(); change(old[d], Random(s), now); change(new[d], Random(s), now) }
                if (r.nextBoolean()) {
                    val a = Old(old[d], on, key).liveLogs(now)
                    val t = LiveMergeLogic.track(new[d].copy(), on, now, key)
                    new[d].putBases(t.bases)
                    assertEquals(hint, plain(a), plain(t.logs))
                    sent[d] = parse(a)
                } else {
                    val remote = sent.filterIndexed { i, m -> i != d && m != null }.map { it!! }
                    val wrote = Old(old[d], on, key).merge(remote, now)
                    val plan = LiveMergeLogic.plan(new[d].copy(), remote, on, now, key)
                    assertEquals(hint, wrote, plan.writes.isNotEmpty())
                    apply(new[d], plan)
                    merges++; if (wrote) writes++
                }
                same(old[d], new[d], hint)
            }
        }
        assertTrue("$writes of $merges merges wrote something", writes > 150 && merges > writes)
    }

    @Test fun fullListsGiveTheSameResultAsBefore() {
        val now = 1_700_000_000_000L
        fun device(from: Int, shift: Long) = Prefs().also { p ->
            p.set("ipvio_lib", mapOf("favs" to (from until from + 600).joinToString("\n") { "f$it" }, "watch" to ""))
            p.set("ipvio_hist", mapOf("ids" to (from until from + 80).joinToString("\n") { "h$it" }))
            p.set("ipvio_watch", mapOf("e" to JSONArray((from until from + 30).map { resume("w$it", it, now - it * 1000 + shift) }).toString()))
            p.set("ipvio_eprog", (from until from + 400).associate { "s$it" to "${now - it * 1000 + shift}|" + (1..40).joinToString(",") { e -> "$e:60/60" } })
        }
        val other = parse(LiveMergeLogic.track(device(20, 500).copy(), cats, now, key).logs)
        val old = device(0, 0); val new = old.twin()
        assertTrue(Old(old, cats, key).merge(listOf(other), now + 5))
        val plan = LiveMergeLogic.plan(new.copy(), listOf(other), cats, now + 5, key)
        apply(new, plan)
        same(old, new, "full lists")
        assertEquals(400, new.file("ipvio_eprog").size)
    }

    // ---- Nothing to do ----

    @Test fun aMergeThatChangesNothingWritesNothing() {
        val p = Prefs(); val r = Random(7)
        repeat(200) { change(p, r, 1000L + it) }
        val first = LiveMergeLogic.track(p.copy(), cats, 5000, key)
        p.putBases(first.bases)
        val again = LiveMergeLogic.track(p.copy(), cats, 6000, key)
        assertTrue(again.bases.isEmpty())
        assertEquals(plain(first.logs), plain(again.logs))
        apply(p, LiveMergeLogic.plan(p.copy(), listOf(parse(first.logs)), cats, 7000, key))
        val plan = LiveMergeLogic.plan(p.copy(), listOf(parse(first.logs)), cats, 8000, key)
        assertTrue(plan.writes.isEmpty())
        assertTrue(plan.bases.isEmpty())
    }

    // ---- Changes while the merge is worked out ----

    private fun remote(vararg fav: String) = listOf(mapOf("ipvio_lib_p2/favs" to LiveSyncLogic.Log(fav.associateWith { LiveSyncLogic.Rec(50) }, emptyMap())))

    @Test fun aListChangedMeanwhileStopsTheWriting() {
        val p = Prefs()
        p.set("ipvio_lib", mapOf("favs" to "a"))
        val copy = p.copy()
        val plan = LiveMergeLogic.plan(copy, remote("b"), cats, 100, key)
        assertTrue(LiveMergeLogic.unchanged(plan, copy, p::file))
        p.set("ipvio_hist", mapOf("ids" to "x"))      // another list, which this merge does not write
        assertTrue(LiveMergeLogic.unchanged(plan, copy, p::file))
        p.set("ipvio_lib", mapOf("favs" to "c\na"))
        assertFalse(LiveMergeLogic.unchanged(plan, copy, p::file))
    }

    @Test fun aProgressChangedAddedOrRemovedMeanwhileStopsTheWriting() {
        val p = Prefs()
        p.set("ipvio_eprog", mapOf("s1" to "10|1:60/60"))
        val copy = p.copy()
        val other = listOf(mapOf("ipvio_eprog_p2/*" to LiveSyncLogic.Log(mapOf("s2" to LiveSyncLogic.Rec(20, "20|1:60/60")), emptyMap())))
        val plan = LiveMergeLogic.plan(copy, other, cats, 100, key)
        assertTrue(LiveMergeLogic.unchanged(plan, copy, p::file))
        for (now in listOf(mapOf("s1" to "11|2:60/60"), mapOf("s1" to "10|1:60/60", "s3" to "5|"), emptyMap()))
            assertFalse(LiveMergeLogic.unchanged(plan, copy) { now })
    }

    /** A list that only gets a new base is not looked at: the change must still count as one the next time. */
    @Test fun aChangeNextToANewBaseIsNotLost() {
        val p = Prefs()
        p.set("ipvio_lib", mapOf("favs" to "a\nb"))
        val copy = p.copy()
        val plan = LiveMergeLogic.plan(copy, remote("a"), cats, 100, key)
        assertTrue(plan.writes.isEmpty())
        p.set("ipvio_lib", mapOf("favs" to "c\nb"))   // a removed, c added
        assertTrue(LiveMergeLogic.unchanged(plan, copy, p::file))
        apply(p, plan)
        val next = LiveMergeLogic.plan(p.copy(), remote("a"), cats, 200, key)
        assertTrue(next.writes.isEmpty())
        val log = parse(LiveMergeLogic.track(p.copy(), cats, 200, key).logs).getValue("ipvio_lib_p2/favs")
        assertEquals(setOf("b", "c"), log.items.keys)
        assertEquals(mapOf("a" to 200L), log.gone)
    }

    /**
     * One thread is the main thread (user and writing), one works out uploads and merges, one restores backups. Every id has one
     * owner: the user adds and removes "u", the other device adds "r". [check] = false leaves out the comparison before writing.
     */
    private fun race(seed: Int, check: Boolean): Int {
        val p = Prefs(); val gate = LiveMergeLogic.RestoreGate()
        val main = Executors.newSingleThreadExecutor()
        val truth = HashMap<String, Boolean>()             // favorites, main thread only
        val progress = HashMap<String, String>()           // episode progress, main thread only
        val clock = AtomicInteger(1000)
        val stop = AtomicBoolean()
        val seen = AtomicInteger()
        fun merge(n: Int) {
            val ticket = gate.ticket() ?: return
            val copy = p.copy()
            val others = remote(*Array(n) { "r$it" }).map { it + ("ipvio_eprog_p2/*" to LiveSyncLogic.Log((0 until n).associate { i -> "r$i" to LiveSyncLogic.Rec(50, "50|$i") }, emptyMap())) }
            val plan = LiveMergeLogic.plan(copy, others, cats, clock.incrementAndGet().toLong(), key)
            main.submit {
                gate.write(ticket) {
                    if (check && !LiveMergeLogic.unchanged(plan, copy, p::file)) return@write
                    apply(p, plan)
                    if (plan.writes.isNotEmpty()) seen.incrementAndGet()
                }
            }.get()
        }
        val worker = Executors.newSingleThreadExecutor()
        val job = worker.submit {
            var n = 0
            while (!stop.get()) {
                merge(n++ / 2 % 300)
                val ticket = gate.ticket()!!
                val t = LiveMergeLogic.track(p.copy(), cats, clock.incrementAndGet().toLong(), key)
                gate.write(ticket) { p.putBases(t.bases) }
            }
        }
        val r = Random(seed)
        repeat(3000) {
            main.submit {
                val i = "u" + r.nextInt(200)
                val l = (p.file("ipvio_lib")["favs"] as? String).orEmpty().split("\n").filter { it.isNotBlank() }
                p.set("ipvio_lib", mapOf("favs" to (if (i in l) l - i else listOf(i) + l).joinToString("\n")))
                truth[i] = i !in l
                val s = "u" + r.nextInt(50)
                val v = "${clock.incrementAndGet()}|$it"
                p.set("ipvio_eprog", mapOf(s to v)); progress[s] = v
            }
            if (it % 8 == 0) Thread.sleep(1)
        }
        main.submit { }.get()
        stop.set(true); job.get(30, TimeUnit.SECONDS)
        merge(300)
        worker.shutdown(); main.shutdown()
        assertTrue("merges must run in between", seen.get() > 0)
        val favs = (p.file("ipvio_lib")["favs"] as String).split("\n").toSet()
        return truth.count { (id, on) -> (id in favs) != on } + progress.count { (id, v) -> p.file("ipvio_eprog")[id] != v }
    }

    @Test fun nothingTheUserChangesDuringAMergeIsLost() {
        for (seed in 1..5) assertEquals(0, race(seed, check = true))
    }

    /** Shows that [race] finds the fault: without the comparison changes do get lost. */
    @Test fun theRaceLosesChangesWithoutTheComparison() {
        assertTrue((1..20).any { race(it, check = false) > 0 })
    }

    // ---- Restore of a backup ----

    @Test fun aMergeFromBeforeARestoreIsNotWritten() {
        val g = LiveMergeLogic.RestoreGate()
        val before = g.ticket()!!
        assertTrue(g.write(before) {})
        g.restore {
            assertNull(g.ticket())
            assertFalse(g.write(before) { fail() })
            g.restore { }                       // two at once: the gate opens after the last one
            assertNull(g.ticket())
        }
        assertFalse(g.write(before) { fail() })
        assertTrue(g.write(g.ticket()!!) {})
    }

    @Test fun aFailedRestoreOpensTheGateAgain() {
        val g = LiveMergeLogic.RestoreGate()
        fun early(): Int { g.restore { return 1 } }
        assertEquals(1, early())
        assertNotNull(g.ticket())
        runCatching { g.restore { error("x") } }
        assertNotNull(g.ticket())
    }

    /** Restores and merges in several threads: after every restore all files hold exactly the backup until it has ended. */
    @Test fun nothingIsWrittenOverRestoredLists() {
        val p = Prefs(); val g = LiveMergeLogic.RestoreGate()
        val pool = Executors.newFixedThreadPool(4)
        val stop = AtomicBoolean(); val written = AtomicInteger()
        val main = Any()
        val jobs = List(3) { t ->
            pool.submit {
                var n = t
                while (!stop.get()) {
                    val ticket = g.ticket() ?: continue
                    val copy = p.copy()
                    val plan = LiveMergeLogic.plan(copy, remote("r${n++ % 50}"), cats, 100, key)
                    synchronized(main) { if (g.write(ticket) { apply(p, plan) }) written.incrementAndGet() }
                }
            }
        }
        val restores = pool.submit(Callable {
            repeat(400) { i ->
                g.restore {
                    val backup = mapOf("favs" to "backup$i", "watch" to "")
                    p.set("ipvio_lib", backup)
                    Thread.sleep(0, 200_000)
                    p.putBases(mapOf("ipvio_lib_p2/favs" to null))
                    assertEquals(backup, p.file("ipvio_lib"))
                    assertNull(p.bases["ipvio_lib_p2/favs"])
                }
                Thread.sleep(0, 300_000)
                // What is merged afterwards starts from the restored list
                assertTrue("backup$i" in (p.file("ipvio_lib")["favs"] as String).split("\n"))
            }
        })
        restores.get(60, TimeUnit.SECONDS)
        stop.set(true)
        jobs.forEach { it.get(30, TimeUnit.SECONDS) }
        pool.shutdown()
        assertTrue(written.get() > 0)
    }
}
