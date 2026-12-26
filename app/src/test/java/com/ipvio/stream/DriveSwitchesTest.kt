package com.ipvio.stream

import android.content.SharedPreferences
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** T-621: live sync and the daily Drive backup have their own stored switches. */
class DriveSwitchesTest {

    private class Prefs(vararg stored: Pair<String, Any>) : SharedPreferences {
        val map = LinkedHashMap<String, Any>(mapOf(*stored))
        override fun getAll(): MutableMap<String, *> = LinkedHashMap(map)
        override fun getString(k: String, d: String?) = map[k] as? String ?: d
        @Suppress("UNCHECKED_CAST") override fun getStringSet(k: String, d: MutableSet<String>?) = map[k] as? MutableSet<String> ?: d
        override fun getInt(k: String, d: Int) = map[k] as? Int ?: d
        override fun getLong(k: String, d: Long) = map[k] as? Long ?: d
        override fun getFloat(k: String, d: Float) = map[k] as? Float ?: d
        override fun getBoolean(k: String, d: Boolean) = map[k] as? Boolean ?: d
        override fun contains(k: String) = map.containsKey(k)
        override fun registerOnSharedPreferenceChangeListener(l: SharedPreferences.OnSharedPreferenceChangeListener?) = Unit
        override fun unregisterOnSharedPreferenceChangeListener(l: SharedPreferences.OnSharedPreferenceChangeListener?) = Unit
        override fun edit() = object : SharedPreferences.Editor {
            private val put = LinkedHashMap<String, Any?>()
            private fun set(k: String, v: Any?): SharedPreferences.Editor { put[k] = v; return this }
            override fun putString(k: String, v: String?) = set(k, v)
            override fun putStringSet(k: String, v: MutableSet<String>?) = set(k, v)
            override fun putInt(k: String, v: Int) = set(k, v)
            override fun putLong(k: String, v: Long) = set(k, v)
            override fun putFloat(k: String, v: Float) = set(k, v)
            override fun putBoolean(k: String, v: Boolean) = set(k, v)
            override fun remove(k: String) = set(k, null)
            override fun clear(): SharedPreferences.Editor { map.clear(); return this }
            override fun apply() { for ((k, v) in put) if (v == null) map.remove(k) else map[k] = v }
            override fun commit(): Boolean { apply(); return true }
        }
    }

    @Test fun existingUserWithOnKeepsBoth() {
        val p = Prefs("auto" to true, "rt" to "token")
        assertTrue(DriveSwitches.live(p))
        assertTrue(DriveSwitches.daily(p))
        assertEquals(true, p.map["auto"])
        assertEquals("token", p.map["rt"])
    }

    @Test fun existingUserWithOffKeepsBoth() {
        val p = Prefs("auto" to false)
        assertFalse(DriveSwitches.live(p))
        assertFalse(DriveSwitches.daily(p))
        assertEquals(false, p.map["auto"])
    }

    @Test fun nothingStoredMeansBothOff() {
        val p = Prefs()
        assertFalse(DriveSwitches.live(p))
        assertFalse(DriveSwitches.daily(p))
        assertFalse(p.map.containsKey("auto"))
    }

    /** The daily key may not have been read before live sync is switched: it is filled from the old value first. */
    @Test fun switchingLiveSyncOffKeepsTheDailyBackup() {
        val p = Prefs("auto" to true)
        DriveSwitches.setLive(p, false, true, true)
        assertFalse(DriveSwitches.live(p))
        assertTrue(DriveSwitches.daily(p))
    }

    @Test fun switchingLiveSyncOnDoesNotStartTheDailyBackup() {
        for (p in listOf(Prefs(), Prefs("auto" to false))) {
            DriveSwitches.setLive(p, true, true, false)
            assertTrue(DriveSwitches.live(p))
            assertFalse(DriveSwitches.daily(p))
            assertEquals(false, p.map["auto_hist"])
        }
    }

    @Test fun theDailySwitchDoesNotMoveLiveSync() {
        val on = Prefs()
        DriveSwitches.setDaily(on, true)
        assertFalse(DriveSwitches.live(on))
        assertTrue(DriveSwitches.daily(on))

        val off = Prefs("auto" to true)
        DriveSwitches.setDaily(off, false)
        assertTrue(DriveSwitches.live(off))
        assertFalse(DriveSwitches.daily(off))
    }

    /** `auto` is read for the daily backup only while the new key is missing. */
    @Test fun aStoredDailyValueWinsOverTheOldKey() {
        assertFalse(DriveSwitches.daily(Prefs("auto" to true, "auto_daily" to false)))
        assertTrue(DriveSwitches.daily(Prefs("auto" to false, "auto_daily" to true)))
    }
}
