package com.ipvio.stream

import android.content.Context
import android.content.ContextWrapper
import android.content.SharedPreferences
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

/**
 * T-607 (S21-02): export, restore and undo of the real [Backup] object over three profiles with invented values: every file
 * of the backup list, every value type. Nothing may be lost or changed; the parental PIN values stay on the device.
 */
class BackupRoundTripTest {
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
        fun mem(name: String) = (getSharedPreferences(name, 0) as Prefs).mem
        /** Every file with content, as a copy. */
        fun snapshot(): Map<String, Map<String, Any?>> = files.filter { it.value.mem.isNotEmpty() }.mapValues { HashMap(it.value.mem) }
    }

    private val ids = listOf(0, 1, 3)

    @Suppress("UNCHECKED_CAST")
    private val names: List<String> =
        Backup.javaClass.getDeclaredField("NAMES").apply { isAccessible = true }.get(Backup) as List<String>

    @Suppress("UNCHECKED_CAST")
    private val typed: Map<String, Map<String, String>> = BackupCheckLogic.javaClass.getDeclaredField("NOT_TEXT")
        .apply { isAccessible = true }.get(BackupCheckLogic) as Map<String, Map<String, String>>

    private fun newProcess() {
        Profiles.javaClass.getDeclaredField("ready").apply { isAccessible = true }.setBoolean(Profiles, false)
        Profiles.list.clear()
    }

    @Before fun before() = newProcess()

    @After fun after() {
        Profiles.init(Ctx(folder.newFolder()))
        newProcess()
    }

    /** A device with three profiles; [mark] makes the values of two devices differ. */
    private fun device(mark: String): Ctx {
        val c = Ctx(folder.newFolder())
        c.mem(Profiles.META).putAll(mapOf("ids" to "0,1,3", "active" to 0))
        for (n in names) for (p in ids) {
            val f = Profiles.scopedName(n, p)
            c.mem(f).putAll(mapOf("text" to "$mark $f line one\nline two \"quoted\" ü 中", "empty" to ""))
            // Every key the restore knows with another type than text, with a value of that type
            for ((k, type) in typed[n].orEmpty()) c.mem(f)[k] = when (type) {
                "b" -> (p == 1) == (mark == "one")
                "i" -> p + mark.length
                "l" -> 1_700_000_000_000L + p + mark.length
                else -> error("type $type of $n/$k is not filled by this test")
            }
            // With a PIN a restore keeps the stricter Kids limits (T-276h, own test below): here both devices have the same
            if (n == SmartCatPrefsLogic.FILE) c.mem(f).putAll(
                mapOf(SmartCatPrefsLogic.K_KIDS_AGE to SmartCatLogic.AGE_DEFAULT, SmartCatPrefsLogic.K_KIDS_UNRATED to false, SmartCatPrefsLogic.K_MARKS to "")
            )
        }
        c.mem("ipvio_general").putAll(mapOf("parental_hash" to "$mark-hash", "parental_salt" to "$mark-salt", "parental_hide" to true))
        c.mem(Profiles.META)["active"] = 0
        newProcess()
        Profiles.init(c)
        return c
    }

    private fun assertSame(expected: Map<String, Map<String, Any?>>, actual: Map<String, Map<String, Any?>>) {
        assertEquals(expected.keys.sorted(), actual.keys.sorted())
        for ((f, v) in expected) assertEquals(f, v, actual[f])
    }

    @Test fun aFileBackupBringsEverythingBack() {
        val c = device("one")
        val before = c.snapshot()
        val text = Backup.exportText(c, false)
        assertNotNull(text)
        assertFalse("the parental PIN stays on the device", text!!.contains("one-hash"))
        for (p in ids) { c.mem(Profiles.scopedName("ipvio_lib", p)).clear(); c.mem(Profiles.scopedName("ipvio_hist", p))["extra"] = "x" }
        c.mem("ipvio_general")["text"] = "changed"
        assertEquals(names.count { SyncLogic.travels(it) } * ids.size + 1, Backup.restoreText(c, text))
        // The live sync may note what it has to know after a restore; that is its own file
        assertSame(before, c.snapshot() - "ipvio_livesync")
    }

    /** T-688: a backup made in a Kids profile does not put the device into it; the mark itself comes back. */
    @Test fun aRestoreNeverEntersAKidsProfile() {
        val c = device("one")
        c.mem(Profiles.META).putAll(mapOf("kids" to "3", "active" to 3))
        val text = Backup.exportText(c, false)!!
        c.mem(Profiles.META)["active"] = 0
        Backup.restoreText(c, text)
        assertEquals("3", c.mem(Profiles.META)["kids"])
        assertEquals(0, c.mem(Profiles.META)["active"])
    }

    @Test fun onAnotherDeviceItsOwnPinStays() {
        val from = device("one")
        val text = Backup.exportText(from, false)!!
        val expected = HashMap(from.snapshot())
        val to = device("two")
        // What stays on a device: its files that never travel, the PIN values and the consent (SyncLogic)
        for ((f, v) in to.snapshot()) expected[f] =
            if (!SyncLogic.travels(f)) v else expected.getValue(f) + v.filterKeys { SyncLogic.deviceOnlyKey(f, it) }
        Backup.restoreText(to, text)
        assertSame(expected, to.snapshot() - "ipvio_livesync")
    }

    @Test fun undoBringsBackWhatWasThereBeforeARestore() {
        val text = Backup.exportText(device("one"), false)!!
        val c = device("two")
        val before = c.snapshot()
        Backup.restoreText(c, text)
        assertTrue(c.mem("ipvio_lib_p3")["text"].toString().startsWith("one"))
        assertTrue(Backup.undoLastRestore(c) > 0)
        assertSame(before, c.snapshot() - "ipvio_livesync")
    }

    @Test fun theSyncTextRestoresWhatTravels() {
        val c = device("one")
        val before = c.snapshot()
        val text = Backup.exportSync(c, null)!!
        for (n in names) for (p in ids) if (SyncLogic.travels(n)) c.mem(Profiles.scopedName(n, p)).remove("text")
        Backup.restoreText(c, text)
        assertSame(before, c.snapshot() - "ipvio_livesync" - "ipvio_sync")
    }

    @Test fun aRestoreDoesNotOpenTheKidsAreaOfAProtectedDevice() {
        val from = device("one")
        from.mem(SmartCatPrefsLogic.FILE)[SmartCatPrefsLogic.K_KIDS_UNRATED] = true
        val text = Backup.exportText(from, false)!!
        val to = device("two")
        Backup.restoreText(to, text)
        assertEquals(false, to.mem(SmartCatPrefsLogic.FILE)[SmartCatPrefsLogic.K_KIDS_UNRATED])
    }

    @Test fun signInsAreSealedAndOnlyMissingOnesAreFilledIn() {
        val from = device("one")
        from.mem("ipvio_keys").putAll(mapOf("tmdb" to "invented-key-one", "omdb" to "invented-key-two"))
        val phrase = "invented passphrase"
        val text = Backup.exportSync(from, phrase)!!
        assertFalse(text.contains("invented-key"))
        val to = device("two")
        to.mem("ipvio_keys")["omdb"] = "kept"
        val before = to.snapshot()
        assertEquals(Backup.ERR_PASSPHRASE, Backup.restoreText(to, text, passphrase = "another passphrase"))
        assertSame(before, to.snapshot())
        assertTrue(Backup.restoreText(to, text, passphrase = phrase) > 0)
        assertEquals("invented-key-one", to.mem("ipvio_keys")["tmdb"])
        assertEquals("kept", to.mem("ipvio_keys")["omdb"])
    }

    @Test fun aFullBackupNeedsItsPasswordAndAnOldPlainOneStillRestores() {
        val from = device("one")
        assertEquals(null, Backup.exportText(from, true))
        assertEquals(null, Backup.exportText(from, true, "short"))
        val phrase = "invented passphrase"
        val text = Backup.exportText(from, true, phrase)!!
        assertTrue(BackupPasswordLogic.needsPassword(text))
        val to = device("two")
        val before = to.snapshot()
        assertEquals(Backup.ERR_PASSPHRASE, Backup.restoreWithStored(to, text))
        assertEquals(Backup.ERR_PASSPHRASE, Backup.restoreText(to, text, passphrase = "another passphrase"))
        assertSame(before, to.snapshot())
        assertTrue(Backup.restoreText(to, text, passphrase = phrase) > 0)
        // A file written before T-668 carries the playlists as plain text and needs no password
        val old = org.json.JSONObject(Backup.exportText(from, false)!!).put("playlists", org.json.JSONArray()).toString()
        assertTrue(Backup.restoreText(device("three"), old) > 0)
    }

    @Test fun aDamagedOrForeignTextChangesNothing() {
        val c = device("one")
        val before = c.snapshot()
        val text = Backup.exportText(c, false)!!
        for (bad in listOf("", "{}", text.dropLast(10), "{\"v\":99,\"files\":{}}")) {
            assertEquals(Backup.ERR_INVALID, Backup.restoreText(c, bad))
        }
        assertSame(before, c.snapshot())
    }
}
