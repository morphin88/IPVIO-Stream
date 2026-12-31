package com.ipvio.stream

import android.content.Context
import android.content.ContextWrapper
import android.content.SharedPreferences
import android.content.pm.PackageManager
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.File

/**
 * T-554: what [Profiles] does with the stored files when a profile is deleted, added or switched to. Runs the real object on
 * preference files that keep "in memory" and "on the storage" apart, so a process that ends too early can be played through.
 */
class ProfileStoredDataTest {
    /** One preference file: apply() changes the memory at once and the storage later, commit() writes everything that waits. */
    private class Prefs(val disk: HashMap<String, Any?>) : SharedPreferences {
        val mem = HashMap(disk)
        var commits = 0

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
            override fun commit(): Boolean { apply(); disk.clear(); disk.putAll(mem); commits++; return true }
        }
    }

    private class Restart : RuntimeException()

    /** [storage] outlives the context, like the files outlive the process. */
    private class Ctx(val storage: HashMap<String, HashMap<String, Any?>>) : ContextWrapper(null) {
        val open = HashMap<String, Prefs>()
        override fun getApplicationContext(): Context = this
        override fun getSharedPreferences(name: String, mode: Int): SharedPreferences =
            open.getOrPut(name) { Prefs(storage.getOrPut(name) { HashMap() }) }
        /** First call of the restart: ends the switch here. */
        override fun getPackageManager(): PackageManager = throw Restart()
        fun mem(name: String): Map<String, Any?> = (getSharedPreferences(name, 0) as Prefs).mem
        fun commits() = open.values.sumOf { it.commits }
    }

    private val live = "ipvio_livesync"
    private val storage = HashMap<String, HashMap<String, Any?>>()

    private fun file(name: String, vararg v: Pair<String, Any?>) { storage[name] = hashMapOf(*v) }

    private fun newProcess() {
        Profiles.javaClass.getDeclaredField("ready").apply { isAccessible = true }.setBoolean(Profiles, false)
        Profiles.list.clear()
    }

    /** A fresh start of the app: memory is gone, only the storage counts. */
    private fun start(): Ctx { newProcess(); return Ctx(storage).also { Profiles.init(it) } }

    private fun switch(c: Ctx, id: Int) { try { Profiles.switchTo(c, id) } catch (_: Restart) {} }

    @Before
    fun before() = newProcess()

    @After
    fun after() { start(); newProcess() }   // active is 0 again for the other tests

    @Test
    fun deletedProfileTakesItsLiveSyncLogsWithIt() {
        file("ipvio_profiles", "ids" to "0,1,2,10,11,21", "active" to 0)
        val others = listOf("ipvio_lib/favs", "ipvio_eprog/*", "ipvio_lib_p2/favs", "ipvio_lib_p10/favs", "ipvio_hist_p11/ids", "ipvio_watch_p21/e")
        val own = listOf("ipvio_lib_p1/favs", "ipvio_lib_p1/watch", "ipvio_catfavs_p1/c", "ipvio_hist_p1/ids", "ipvio_watch_p1/e", "ipvio_eprog_p1/*")
        file(live, *(others + own).map { it to it as Any? }.toTypedArray())
        val c = start()
        assertTrue(Profiles.remove(c, 1))
        assertEquals(others.associateWith { it }, c.mem(live))
    }

    @Test
    fun onlyTheFilesOfTheDeletedProfileAreCleared() {
        file("ipvio_profiles", "ids" to "0,1,2,10,11", "active" to 0)
        val names = listOf("ipvio_lib", "ipvio_hist", "ipvio_trakt", "ipvio_general")
        for (n in names) for (s in listOf("", "_p1", "_p2", "_p10", "_p11")) file(n + s, "k" to n + s)
        val c = start()
        assertTrue(Profiles.remove(c, 1))
        for (n in names) {
            assertEquals(emptyMap<String, Any?>(), c.mem(n + "_p1"))
            for (s in listOf("", "_p2", "_p10", "_p11")) assertEquals(mapOf("k" to n + s), c.mem(n + s))
        }
    }

    @Test
    fun mainProfileAndActiveProfileCannotBeDeleted() {
        file("ipvio_profiles", "ids" to "0,1", "active" to 1)
        file("ipvio_lib", "favs" to "a"); file("ipvio_lib_p1", "favs" to "b")
        file(live, "ipvio_lib/favs" to "x", "ipvio_lib_p1/favs" to "y")
        val c = start()
        assertFalse(Profiles.remove(c, 0))
        assertFalse(Profiles.remove(c, 1))
        assertEquals(mapOf("favs" to "a"), c.mem("ipvio_lib"))
        assertEquals(mapOf("favs" to "b"), c.mem("ipvio_lib_p1"))
        assertEquals(2, c.mem(live).size)
    }

    /** T-688: the Kids mark is stored, goes with the profile, and a new profile with the same number does not get it. */
    @Test
    fun theKidsMarkBelongsToItsProfile() {
        file("ipvio_profiles", "ids" to "0", "active" to 0)
        val c = start()
        assertEquals(1, Profiles.addKids(c, "Kids"))
        assertEquals("1", storage.getValue("ipvio_profiles")["kids"])
        assertTrue(Profiles.remove(c, 1))
        assertFalse("kids" in storage.getValue("ipvio_profiles"))
        Profiles.add(c)
        assertEquals(emptySet<Int>(), Profiles.kids)
        assertFalse("strict" in storage.getValue("ipvio_profiles"))
    }

    /** T-721: the picture is stored, goes with the profile, and a new profile with the same number does not get it. */
    @Test
    fun thePictureBelongsToItsProfile() {
        file("ipvio_profiles", "ids" to "0,1", "active" to 0, "pic_0" to "999")
        val c = start()
        assertEquals(emptyMap<Int, Int>(), Profiles.pics)   // a number this version does not know
        Profiles.setPicture(c, 1, 3)
        Profiles.rename(c, 1, "Kim")   // commit
        assertEquals("s", BackupCheckLogic.typeOf("ipvio_profiles", "pic_1"))   // else a restore leaves it out
        assertEquals(mapOf(1 to 3), start().let { Profiles.pics })
        val d = start()
        assertTrue(Profiles.remove(d, 1))
        assertFalse("pic_1" in storage.getValue("ipvio_profiles"))
        Profiles.add(d)
        assertEquals(emptyMap<Int, Int>(), Profiles.pics)
    }

    /** S3-15: one write that the click waits for, not one per file. */
    @Test
    fun deletingWaitsForTheProfileListOnly() {
        file("ipvio_profiles", "ids" to "0,1", "active" to 0)
        for (n in listOf("ipvio_lib_p1", "ipvio_hist_p1", "ipvio_watch_p1", "ipvio_trakt_p1")) file(n, "k" to "v")
        file(live, "ipvio_lib_p1/favs" to "x")
        val c = start()
        Profiles.remove(c, 1)
        assertEquals(1, c.commits())
        assertEquals("0", storage.getValue("ipvio_profiles")["ids"])
    }

    /** S3-11: files of a profile that is not in the list (a restored backup, a profile deleted by an older version). */
    @Test
    fun newProfileStartsEmpty() {
        file("ipvio_profiles", "ids" to "0,1", "active" to 0)
        for (s in listOf("", "_p1", "_p2", "_p20")) { file("ipvio_lib$s", "favs" to "a$s"); file("ipvio_trakt$s", "t" to "b$s") }
        file(live, "ipvio_lib/favs" to "0", "ipvio_lib_p1/favs" to "1", "ipvio_lib_p2/favs" to "2", "ipvio_lib_p20/favs" to "20")
        val c = start()
        assertTrue(Profiles.add(c))
        assertEquals(listOf(0, 1, 2), Profiles.list.map { it.id })
        assertEquals(emptyMap<String, Any?>(), c.mem("ipvio_lib_p2"))
        assertEquals(emptyMap<String, Any?>(), c.mem("ipvio_trakt_p2"))
        for (s in listOf("", "_p1", "_p20")) assertEquals(mapOf("favs" to "a$s"), c.mem("ipvio_lib$s"))
        assertEquals(setOf("ipvio_lib/favs", "ipvio_lib_p1/favs", "ipvio_lib_p20/favs"), c.mem(live).keys)
    }

    /** A backup restored in this process already named the profile: its files are not leftovers. */
    @Test
    fun filesOfAProfileInTheStoredListStay() {
        file("ipvio_profiles", "ids" to "0", "active" to 0)
        val c = start()
        c.getSharedPreferences("ipvio_profiles", 0).edit().putString("ids", "0,1").commit()
        c.getSharedPreferences("ipvio_lib_p1", 0).edit().putString("favs", "a").commit()
        assertTrue(Profiles.add(c))
        assertEquals(mapOf("favs" to "a"), c.mem("ipvio_lib_p1"))
    }

    /** The process can end right after "Add profile" and "Switch": nothing of the old profile may come back from the storage. */
    @Test
    fun nothingComesBackWhenTheProcessEndsEarly() {
        file("ipvio_profiles", "ids" to "0,1", "active" to 0)
        file("ipvio_lib_p1", "favs" to "a"); file("ipvio_trakt_p1", "t" to "b"); file(live, "ipvio_lib_p1/favs" to "x", "ipvio_lib/favs" to "0")
        val c = start()
        Profiles.remove(c, 1)
        Profiles.add(c)
        switch(c, 1)
        val next = start()
        assertEquals(1, Profiles.active)
        assertEquals(emptyMap<String, Any?>(), next.mem("ipvio_lib_p1"))
        assertEquals(emptyMap<String, Any?>(), next.mem("ipvio_trakt_p1"))
        assertEquals(mapOf("ipvio_lib/favs" to "0"), next.mem(live))
    }

    /** The same when it ends right after "Delete", before the files are written: the next new profile clears them. */
    @Test
    fun nothingComesBackWhenTheProcessEndsAfterDeleting() {
        file("ipvio_profiles", "ids" to "0,1", "active" to 0)
        file("ipvio_lib_p1", "favs" to "a"); file(live, "ipvio_lib_p1/favs" to "x")
        Profiles.remove(start(), 1)
        val c = start()
        assertEquals(listOf(0), Profiles.list.map { it.id })
        Profiles.add(c)
        assertEquals(emptyMap<String, Any?>(), c.mem("ipvio_lib_p1"))
        assertEquals(emptyMap<String, Any?>(), c.mem(live))
    }

    /** S1-08: until the old process has ended, its writes belong to the old profile. */
    @Test
    fun writesDuringASwitchStayInTheOldProfile() {
        file("ipvio_profiles", "ids" to "0,1,2", "active" to 1)
        file("ipvio_lib_p2", "favs" to "c")
        val c = start()
        switch(c, 2)
        Profiles.sp(c, "ipvio_lib").edit().putString("favs", "b").commit()
        assertEquals(1, Profiles.active)
        assertEquals("b", c.mem("ipvio_lib_p1")["favs"])
        assertEquals("c", c.mem("ipvio_lib_p2")["favs"])
        start()
        assertEquals(2, Profiles.active)
    }

    /** Saving the profile list once more in the ending process must not undo the switch, and its target cannot be deleted. */
    @Test
    fun theSwitchSurvivesALaterSave() {
        file("ipvio_profiles", "ids" to "0,1", "active" to 0)
        file("ipvio_lib_p1", "favs" to "a")
        val c = start()
        switch(c, 1)
        Profiles.setAsk(c, false)
        Profiles.rename(c, 0, "X")
        assertFalse(Profiles.remove(c, 1))
        assertEquals(mapOf("favs" to "a"), c.mem("ipvio_lib_p1"))
        start()
        assertEquals(1, Profiles.active)
    }

    /** The file of the logs is opened by its name in Profiles.kt; it must be the one that LiveSync writes. */
    @Test
    fun liveSyncWritesTheFileThatIsCleaned() {
        val dir = listOf("src/main/java/com/ipvio/stream", "app/src/main/java/com/ipvio/stream").map(::File).first { it.isDirectory }
        assertTrue(File(dir, "LiveSync.kt").readText().contains("private const val PREFS = \"$live\""))
        assertTrue(File(dir, "LiveSync.kt").readText().contains("private fun logKey(scopedFile: String, key: String) = \"\$scopedFile/\$key\""))
    }

    /** Why the logs have to go: an empty list against an old log counts as "everything deleted", also on the other device. */
    @Test
    fun aNewProfileWithoutOldLogDeletesNothingOnTheOtherDevice() {
        val other = LiveSyncLogic.trackSet(LiveSyncLogic.EMPTY, listOf("a", "b"), 1_000L)
        val left = LiveSyncLogic.trackSet(other, emptyList(), 2_000L)
        assertEquals(emptySet<String>(), LiveSyncLogic.merge(listOf(other, left), 3_000L).items.keys)
        val clean = LiveSyncLogic.trackSet(LiveSyncLogic.fromJsonText(null), emptyList(), 2_000L)
        assertEquals(LiveSyncLogic.EMPTY, clean)
        assertEquals(setOf("a", "b"), LiveSyncLogic.merge(listOf(other, clean), 3_000L).items.keys)
    }
}
