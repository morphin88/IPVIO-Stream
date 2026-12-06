package com.ipvio.desktop

import android.content.FilePrefs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

/** The desktop stand-in for Android's settings files keeps types and survives a restart. */
class PrefsShimTest {
    @get:Rule val tmp = TemporaryFolder()

    @Test fun storesAllTypesAcrossRestart() {
        val f = tmp.newFile("p.properties")
        FilePrefs(f).edit().putString("s", "a b=c").putInt("i", 7).putLong("l", 5_000_000_000L).putFloat("f", 1.5f)
            .putBoolean("b", true).putStringSet("set", setOf("x", "y")).apply()
        val p = FilePrefs(f)
        assertEquals("a b=c", p.getString("s", null)); assertEquals(7, p.getInt("i", 0)); assertEquals(5_000_000_000L, p.getLong("l", 0))
        assertEquals(1.5f, p.getFloat("f", 0f), 0f); assertTrue(p.getBoolean("b", false)); assertEquals(setOf("x", "y"), p.getStringSet("set", null))
    }

    @Test fun defaultsRemoveAndClear() {
        val p = FilePrefs(tmp.newFile("q.properties"))
        assertEquals(3, p.getInt("none", 3)); assertNull(p.getString("none", null))
        p.edit().putInt("a", 1).putInt("b", 2).apply()
        p.edit().remove("a").apply()
        assertFalse(p.contains("a")); assertTrue(p.contains("b"))
        p.edit().clear().apply()
        assertTrue(p.all.isEmpty())
        // a wrong type reads as the default instead of crashing
        p.edit().putString("t", "text").apply()
        assertEquals(9, p.getInt("t", 9))
    }
}
