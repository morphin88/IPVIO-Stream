package com.ipvio.stream

import android.content.Context
import android.content.ContextWrapper
import android.content.SharedPreferences
import org.json.JSONObject
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

/**
 * T-625 (B-930 to B-932): the own TV guide in a backup. The two switches travel in every backup, the address (it can hold a
 * login) only in the encrypted part of a sync, and no restore removes or replaces the address of a device. Invented values.
 */
class GuideSettingsBackupTest {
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
    }

    private val address = "http://guide.invalid/xmltv.php?username=invented-user&password=invented-pass"
    private val other = "http://other.invalid/guide.xml"
    private val phrase = "invented passphrase"

    private fun newProcess() {
        Profiles.javaClass.getDeclaredField("ready").apply { isAccessible = true }.setBoolean(Profiles, false)
        Profiles.list.clear()
    }

    @Before fun before() = newProcess()

    @After fun after() {
        Profiles.init(Ctx(folder.newFolder()))
        newProcess()
    }

    private fun device(vararg guide: Pair<String, Any>): Ctx {
        val c = Ctx(folder.newFolder())
        c.mem("ipvio_epg").putAll(guide)
        c.mem("ipvio_general")["font"] = 1
        newProcess()
        Profiles.init(c)
        return c
    }

    private fun source() = device("custom" to address, "own_first" to true, "guide_logos" to true)

    private fun guide(c: Ctx): Map<String, Any?> = c.mem("ipvio_epg")

    @Test fun everyBackupCarriesTheSwitchesAndNoReadableAddress() {
        val c = source()
        val texts = listOf(
            Backup.exportText(c, false)!!, Backup.exportText(c, true, phrase)!!,
            Backup.exportSync(c, null)!!, Backup.exportSync(c, phrase)!!,
            Backup.export(c)!!.readText(),
        )
        for (text in texts) {
            assertFalse(text.contains("guide.invalid"))
            assertFalse(text.contains("invented-pass"))
            val o = JSONObject(text).getJSONObject("files").getJSONObject("ipvio_epg")
            assertEquals(setOf("own_first", "guide_logos"), o.keys().asSequence().toSet())
        }
    }

    @Test fun theSafetyCopiesDoNotHoldTheAddress() {
        val c = source()
        assertTrue(Backup.saveAutoSafety(c))
        Backup.restoreText(c, Backup.exportText(c, false)!!)
        val copies = c.dir.listFiles().orEmpty().filter { it.name.startsWith("ipvio_before") }
        assertEquals(2, copies.size)
        for (f in copies) assertFalse(f.name, f.readText().contains("guide.invalid"))
    }

    @Test fun aRestoreBringsTheSwitchesAndKeepsTheLocalAddress() {
        val text = Backup.exportText(source(), false)!!
        val to = device("custom" to other)
        assertTrue(Backup.restoreText(to, text) > 0)
        assertEquals(mapOf("custom" to other, "own_first" to true, "guide_logos" to true), guide(to))
    }

    @Test fun anOldBackupLeavesTheGuideAsItIs() {
        // As written before T-625: no guide file
        val old = """{"v":1,"at":1,"files":{"ipvio_general":{"font":["i",2]}}}"""
        val to = device("custom" to other, "own_first" to true)
        assertEquals(1, Backup.restoreText(to, old))
        assertEquals(mapOf("custom" to other, "own_first" to true), guide(to))
        assertEquals(2, to.mem("ipvio_general")["font"])
    }

    @Test fun theSealedPartBringsTheAddressToADeviceWithoutOne() {
        val text = Backup.exportSync(source(), phrase)!!
        val to = device()
        assertTrue(Backup.restoreText(to, text, passphrase = phrase) > 0)
        assertEquals(mapOf("custom" to address, "own_first" to true, "guide_logos" to true), guide(to))
    }

    @Test fun theSealedAddressNeverReplacesTheLocalOne() {
        val text = Backup.exportSync(source(), phrase)!!
        val to = device("custom" to other)
        assertTrue(Backup.restoreText(to, text, passphrase = phrase) > 0)
        assertEquals(other, guide(to)["custom"])
    }

    @Test fun theAddressNeedsThePassphraseAndThePlaylistsChoice() {
        val text = Backup.exportSync(source(), phrase)!!
        val noPhrase = device()
        assertTrue(Backup.restoreText(noPhrase, text) > 0)
        assertNull(guide(noPhrase)["custom"])
        val noLists = device()
        assertTrue(Backup.restoreText(noLists, text, withPlaylists = false, passphrase = phrase) > 0)
        assertNull(guide(noLists)["custom"])
    }

    @Test fun aReadableAddressInABackupIsNotTaken() {
        val made = """{"v":1,"at":1,"files":{"ipvio_epg":{"custom":["s","http://made.invalid/g.xml"],"own_first":["b",true]}}}"""
        val to = device()
        assertEquals(1, Backup.restoreText(to, made))
        assertEquals(mapOf<String, Any?>("own_first" to true), guide(to))
    }

    @Test fun undoPutsTheSwitchesBack() {
        val text = Backup.exportText(source(), false)!!
        val to = device("custom" to other, "own_first" to false)
        Backup.restoreText(to, text)
        assertTrue(Backup.undoLastRestore(to) > 0)
        assertEquals(mapOf("custom" to other, "own_first" to false), guide(to))
    }
}
