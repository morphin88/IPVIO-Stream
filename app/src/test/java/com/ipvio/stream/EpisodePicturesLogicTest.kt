package com.ipvio.stream

import android.content.Context
import android.content.ContextWrapper
import android.content.SharedPreferences
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

/** T-631 (issue #513): hidden episode pictures per series and profile, through a new start and backup/restore; the texts. */
class EpisodePicturesLogicTest {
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

    private fun newProcess() {
        Profiles.javaClass.getDeclaredField("ready").apply { isAccessible = true }.setBoolean(Profiles, false)
        Profiles.list.clear()
    }

    /** The app started again with profile [id] active. */
    private fun start(c: Ctx, id: Int) {
        c.mem(Profiles.META).putAll(mapOf("ids" to "0,1", "active" to id))
        newProcess()
        Profiles.init(c)
    }

    @Before fun before() = newProcess()

    @After fun after() {
        Profiles.init(Ctx(folder.newFolder()))
        newProcess()
    }

    @Test fun nothingStoredShowsThePictures() {
        val c = Ctx(folder.newFolder())
        start(c, 0)
        assertFalse(EpisodePicturesPref.hidden(c, "s_dark"))
    }

    @Test fun theChoiceIsPerSeriesAndPerProfile() {
        val c = Ctx(folder.newFolder())
        start(c, 0)
        EpisodePicturesPref.set(c, "s_dark", true)
        assertTrue(EpisodePicturesPref.hidden(c, "s_dark"))
        assertFalse(EpisodePicturesPref.hidden(c, "s_office"))
        start(c, 1)
        assertFalse(EpisodePicturesPref.hidden(c, "s_dark"))
        start(c, 0)
        assertTrue(EpisodePicturesPref.hidden(c, "s_dark"))
    }

    @Test fun showingThemAgainRemovesTheEntryAndKeepsTheSourceChoice() {
        val c = Ctx(folder.newFolder())
        start(c, 0)
        VariantPref.set(c, "s_dark", "HD", "DE", null)
        EpisodePicturesPref.set(c, "s_dark", true)
        assertEquals(Triple("HD", "DE", null), VariantPref.get(c, "s_dark"))
        EpisodePicturesPref.set(c, "s_dark", false)
        assertEquals(setOf("s_dark"), c.mem("ipvio_variants").keys)
        assertNotEquals("s_dark", EpisodePicturesLogic.key("s_dark"))
    }

    @Test fun theChoiceComesBackWithARestoreInItsProfile() {
        val c = Ctx(folder.newFolder())
        start(c, 1)
        EpisodePicturesPref.set(c, "s_dark", true)
        start(c, 0)
        EpisodePicturesPref.set(c, "s_office", true)
        val text = Backup.exportText(c, false)!!
        val other = Ctx(folder.newFolder())
        start(other, 0)
        assertTrue(Backup.restoreText(other, text) > 0)
        start(other, 0)
        assertTrue(EpisodePicturesPref.hidden(other, "s_office"))
        assertFalse(EpisodePicturesPref.hidden(other, "s_dark"))
        start(other, 1)
        assertTrue(EpisodePicturesPref.hidden(other, "s_dark"))
    }

    @Test fun theButtonSaysWhatItDoesNextInEveryLanguage() {
        Lang.registerDictionaries()
        assertNotEquals(EpisodePicturesLogic.label(true), EpisodePicturesLogic.label(false))
        val rows = DictT631.lineSequence().filter { it.isNotBlank() }.map { it.split("\u00a6") }.toList()
        assertEquals(setOf(EpisodePicturesLogic.label(true), EpisodePicturesLogic.label(false)), rows.map { it[0] }.toSet())
        for (r in rows) assertEquals(r[0], I18nCore.CODES.size, r.size)
        for (h in listOf(true, false)) for (code in I18nCore.CODES - "de") {
            val de = EpisodePicturesLogic.label(h)
            assertNotEquals(code, de, I18nCore.translate(de, I18nCore.CODES.indexOf(code)))
        }
        assertEquals("Hide episode pictures", I18nCore.translate(EpisodePicturesLogic.label(false), I18nCore.CODES.indexOf("en")))
        assertEquals("Show episode pictures", I18nCore.translate(EpisodePicturesLogic.label(true), I18nCore.CODES.indexOf("en")))
    }
}
