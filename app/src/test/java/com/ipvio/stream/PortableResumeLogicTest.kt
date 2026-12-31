package com.ipvio.stream

import android.content.Context
import android.content.ContextWrapper
import android.content.SharedPreferences
import org.json.JSONArray
import org.json.JSONObject
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

/**
 * T-622: resume points leave the device without their stream address; what is stored here stays, and nothing that comes back
 * without an address takes it away. All logins and addresses are invented.
 */
class PortableResumeLogicTest {
    @get:Rule val folder = TemporaryFolder()

    private class Prefs : SharedPreferences {
        val mem = HashMap<String, Any?>()
        override fun getAll(): MutableMap<String, *> = HashMap(mem)
        override fun getString(k: String, d: String?) = mem[k] as String? ?: d
        @Suppress("UNCHECKED_CAST")
        override fun getStringSet(k: String, d: MutableSet<String>?) = mem[k] as MutableSet<String>? ?: d
        override fun getInt(k: String, d: Int) = mem[k] as Int? ?: d
        override fun getLong(k: String, d: Long) = mem[k] as Long? ?: d
        override fun getFloat(k: String, d: Float) = mem[k] as Float? ?: d
        override fun getBoolean(k: String, d: Boolean) = mem[k] as Boolean? ?: d
        override fun contains(k: String) = k in mem
        override fun registerOnSharedPreferenceChangeListener(l: SharedPreferences.OnSharedPreferenceChangeListener?) {}
        override fun unregisterOnSharedPreferenceChangeListener(l: SharedPreferences.OnSharedPreferenceChangeListener?) {}
        override fun edit() = object : SharedPreferences.Editor {
            val put = HashMap<String, Any?>()
            val gone = HashSet<String>()
            var all = false
            override fun putString(k: String, v: String?) = apply { put[k] = v }
            override fun putStringSet(k: String, v: MutableSet<String>?) = apply { put[k] = v }
            override fun putInt(k: String, v: Int) = apply { put[k] = v }
            override fun putLong(k: String, v: Long) = apply { put[k] = v }
            override fun putFloat(k: String, v: Float) = apply { put[k] = v }
            override fun putBoolean(k: String, v: Boolean) = apply { put[k] = v }
            override fun remove(k: String) = apply { gone += k }
            override fun clear() = apply { all = true }
            override fun apply() { if (all) mem.clear(); gone.forEach { mem.remove(it) }; mem.putAll(put) }
            override fun commit(): Boolean { apply(); return true }
        }
    }

    private class Ctx(val dir: File) : ContextWrapper(null) {
        val files = HashMap<String, Prefs>()
        override fun getApplicationContext(): Context = this
        override fun getFilesDir(): File = dir
        override fun getExternalFilesDir(type: String?): File = dir
        override fun getSharedPreferences(name: String, mode: Int): SharedPreferences = files.getOrPut(name) { Prefs() }
        /** Asked for by the player settings that choose the version of an episode. */
        override fun getSystemService(name: String): Any? = null
        fun mem(name: String) = (getSharedPreferences(name, 0) as Prefs).mem
    }

    private fun newProcess() {
        Profiles.javaClass.getDeclaredField("ready").apply { isAccessible = true }.setBoolean(Profiles, false)
        Profiles.list.clear()
    }

    @Before fun before() = newProcess()

    @After fun after() {
        Profiles.init(Ctx(folder.newFolder()))
        newProcess()
    }

    private fun address(id: String) = "http://tv.example:8080/movie/SECRETUSER/SECRETPASS/$id.mp4"

    /** One entry as `WatchStore.persist` has always written it. */
    private fun entry(id: String, url: String = address(id), pos: Long = 600_000, ts: Long = 1_000, s: Int = 0, e: Int = 0) =
        JSONObject().put("i", id).put("t", "Title $id").put("u", url).put("p", pos).put("d", 6_000_000L).put("ts", ts)
            .put("s", s).put("e", e).put("n", false)

    private fun list(vararg e: JSONObject) = JSONArray().apply { e.forEach { put(it) } }.toString()

    private fun entries(text: String?): Map<String, JSONObject> {
        val a = JSONArray(text)
        return (0 until a.length()).map { a.getJSONObject(it) }.associateBy { it.getString("i") }
    }

    private fun device(watch: String?): Ctx {
        val c = Ctx(folder.newFolder())
        c.mem(Profiles.META).putAll(mapOf("ids" to "0,1", "active" to 0))
        if (watch != null) {
            c.mem("ipvio_watch")["e"] = watch
            c.mem("ipvio_watch_p1")["e"] = watch
        }
        newProcess()
        Profiles.init(c)
        return c
    }

    @Test fun noBackupCarriesAnAddressAndTheStoredListStays() {
        val stored = list(entry("11"), entry("22", s = 2, e = 3))
        val c = device(stored)
        for (text in listOf(Backup.exportText(c, false)!!, Backup.exportText(c, true, "full backup password")!!, Backup.exportSync(c, null)!!)) {
            assertFalse(text, text.contains("SECRET"))
            val files = JSONObject(text).getJSONObject("files")
            for (f in listOf("ipvio_watch", "ipvio_watch_p1")) {
                val out = entries(files.getJSONObject(f).getJSONArray("e").getString(1))
                assertEquals(setOf("11", "22"), out.keys)
                // The key stays, older versions require it
                assertEquals("", out.getValue("22").getString("u"))
                assertEquals(600_000L, out.getValue("22").getLong("p"))
                assertEquals(3, out.getValue("22").getInt("e"))
            }
        }
        assertEquals(stored, c.mem("ipvio_watch")["e"])
    }

    @Test fun aListThatCannotBeReadDoesNotLeaveTheDevice() {
        assertEquals("[]", PortableResumeLogic.strip("[{\"u\":\"" + address("1")))
    }

    @Test fun restoringKeepsTheAddressStoredHere() {
        val c = device(list(entry("11"), entry("22", s = 1, e = 1)))
        val backup = Backup.exportText(c, false)!!
        // Watched on since: another position in the movie, the next episode of the series
        c.mem("ipvio_watch")["e"] = list(entry("11", pos = 900_000), entry("22", url = address("ep2"), s = 1, e = 2))
        assertTrue(Backup.restoreText(c, backup) > 0)
        val now = entries(c.mem("ipvio_watch")["e"] as String)
        assertEquals(address("11"), now.getValue("11").getString("u"))
        assertEquals(600_000L, now.getValue("11").getLong("p"))
        // Another episode than the stored one: its address would play the wrong one, it is looked up from the list
        assertEquals("", now.getValue("22").getString("u"))
    }

    @Test fun undoingARestoreBringsTheAddressesBack() {
        val here = list(entry("11"))
        val c = device(here)
        val other = Backup.exportText(device(list(entry("33"))), false)!!
        newProcess()
        Profiles.init(c)
        Backup.restoreText(c, other)
        assertEquals("", entries(c.mem("ipvio_watch")["e"] as String).getValue("33").getString("u"))
        assertTrue(Backup.undoLastRestore(c) > 0)
        assertEquals(here, c.mem("ipvio_watch")["e"])
    }

    @Test fun anOldBackupWithAddressesIsRestoredAsItIs() {
        val old = list(entry("44"))
        val text = JSONObject().put("v", 1).put(
            "files", JSONObject().put("ipvio_watch", JSONObject().put("e", JSONArray().put("s").put(old)))
        ).toString()
        val c = device(null)
        assertEquals(1, Backup.restoreText(c, text))
        assertEquals(old, c.mem("ipvio_watch")["e"])
    }

    // ---- Live sync ----

    /** One device of the live sync: its lists and bases. */
    private class Device(watch: String) {
        val lists = HashMap<String, HashMap<String, Any?>>().apply { put("ipvio_watch", hashMapOf<String, Any?>("e" to watch)) }
        val bases = HashMap<String, Any?>()
        var watch: String
            get() = lists.getValue("ipvio_watch")["e"] as String
            set(v) { lists.getValue("ipvio_watch")["e"] = v }

        private val cats = setOf(SyncLogic.Category.HISTORY)
        private val key = { ch: LiveMergeLogic.Channel -> ch.file + "/" + ch.key }
        private fun copy() = LiveMergeLogic.Copy(lists.mapValues { HashMap(it.value) }, HashMap(bases))

        /** The logs of the live file of this device, as text and read back. */
        fun upload(now: Long): Pair<String, Map<String, LiveSyncLogic.Log>> {
            val t = LiveMergeLogic.track(copy(), cats, now, key)
            bases.putAll(t.bases)
            val logs = t.logs.keys().asSequence().associateWith { LiveSyncLogic.fromJson(t.logs.getJSONObject(it)) }
            return t.logs.toString() to logs
        }

        /** True = the list was written. */
        fun merge(other: Map<String, LiveSyncLogic.Log>, now: Long): Boolean {
            val plan = LiveMergeLogic.plan(copy(), listOf(other), cats, now, key)
            for (w in plan.writes) lists.getValue(w.ch.file).putAll(w.put)
            bases.putAll(plan.bases)
            return plan.writes.any { it.ch.file == "ipvio_watch" }
        }
    }

    @Test fun theLiveFileCarriesNoAddressAlsoFromBasesOfOlderVersions() {
        val a = Device(list(entry("11")))
        // A base as an older version stored it, for a profile that is not active
        a.bases["ipvio_watch_p1/e"] = LiveSyncLogic.toJson(
            LiveSyncLogic.Log(mapOf("55" to LiveSyncLogic.Rec(5, entry("55").toString())), emptyMap())
        ).toString()
        val (text, logs) = a.upload(2_000)
        assertFalse(text, text.contains("SECRET"))
        assertEquals(setOf("55"), logs.getValue("ipvio_watch_p1/e").items.keys)
        assertEquals(address("11"), entries(a.watch).getValue("11").getString("u"))
    }

    @Test fun twoDevicesShareThePositionAndTheFirstKeepsItsAddress() {
        val a = Device(list(entry("11")))
        val b = Device("[]")
        assertTrue(b.merge(a.upload(2_000).second, 3_000))
        assertEquals("", entries(b.watch).getValue("11").getString("u"))
        assertEquals(600_000L, entries(b.watch).getValue("11").getLong("p"))

        // B watches on; A takes the position over and keeps its own address
        b.watch = list(entry("11", url = "", pos = 1_200_000, ts = 4_000))
        assertTrue(a.merge(b.upload(4_000).second, 5_000))
        assertEquals(1_200_000L, entries(a.watch).getValue("11").getLong("p"))
        assertEquals(address("11"), entries(a.watch).getValue("11").getString("u"))

        // Stable afterwards: nothing is written again and nothing gets a new time
        val stored = a.watch
        val first = a.upload(6_000).second.getValue("ipvio_watch/e")
        assertFalse(a.merge(b.upload(7_000).second, 7_000))
        assertEquals(stored, a.watch)
        assertEquals(first, a.upload(8_000).second.getValue("ipvio_watch/e"))
    }

    @Test fun anUnchangedEntryIsNotRewrittenByItsOwnCopyWithoutAddress() {
        val a = Device(list(entry("11")))
        val own = a.upload(2_000).second
        val stored = a.watch
        // The other device has the same record with the same time, without address; also right after a restore (no bases)
        assertFalse(a.merge(own, 3_000))
        a.bases.clear()
        assertFalse(a.merge(own, 4_000))
        assertEquals(stored, a.watch)
    }

    @Test fun theNextEpisodeFromAnotherDeviceComesWithoutTheOldAddress() {
        val a = Device(list(entry("22", s = 1, e = 1)))
        val b = Device("[]")
        b.merge(a.upload(2_000).second, 3_000)
        b.watch = list(entry("22", url = address("ep2"), s = 1, e = 2, ts = 4_000))
        a.merge(b.upload(4_000).second, 5_000)
        val now = entries(a.watch).getValue("22")
        assertEquals(2, now.getInt("e"))
        assertEquals("", now.getString("u"))
    }

    // ---- Resume ----

    private fun movie() = Item("11", Kind.MOVIE, "Title 11", null, address("new"), null, "Movies")

    @Test fun aMovieWithoutStoredAddressResumesFromTheList() {
        val e = Entry("11", "Title 11", "", 600_000, 6_000_000, 1)
        assertEquals("Title 11" to address("new"), WatchStore.target(device(null), movie(), e))
    }

    @Test fun aSeriesWithoutStoredAddressResumesAtItsEpisodeFromTheList() {
        val eps = listOf(Episode(1, 1, "E1", address("e1")), Episode(1, 2, "E2", address("e2")))
        val series = Item("s_x", Kind.SERIES, "Show", null, "", null, "Series", eps)
        val c = device(null)
        val e = Entry("s_x", "Show S1E2", "", 600_000, 3_000_000, 1, 1, 2)
        assertEquals("Show S1E2" to address("e2"), WatchStore.target(c, series, e))
        // An episode the list does not have: nothing to play, the start of playback says so
        val gone = Entry("s_x", "Show S4E1", "", 600_000, 3_000_000, 1, 4, 1)
        assertEquals("", WatchStore.target(c, series, gone).second)
        assertEquals(PortableResumeLogic.Missing.NOT_IN_LIST, PortableResumeLogic.missing(true))
        assertEquals(PortableResumeLogic.Missing.EPISODES_NOT_LOADED, PortableResumeLogic.missing(false))
    }
}
