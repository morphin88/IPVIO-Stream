package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/** T-740: the app icon to choose from. */
class AppIconLogicTest {
    private val aliases = File("src/main/AndroidManifest.xml").readText().split("<activity-alias").drop(1).map { it.substringBefore("</activity-alias>") }
    private fun value(alias: String, key: String) = Regex("android:$key=\"([^\"]*)\"").find(alias)?.groupValues?.get(1)

    /** A device that uses a removed entry could not start the app any more: extend this list, never shorten it. */
    @Test fun noEntryIsEverRemoved() {
        val shipped = listOf("MainActivity", "IconGold", "IconPlatinum", "IconCrimson", "IconIce", "IconLight", "IconSoft", "IconNight")
        assertTrue(AppIconLogic.ALL.map { it.alias }.containsAll(shipped))
    }

    @Test fun manifestHasOneStartEntryPerIconAndOnlyTheOriginalIsOn() {
        assertEquals(AppIconLogic.ALL.map { "." + it.alias }, aliases.map { value(it, "name") })
        assertEquals(listOf(".MainActivity"), aliases.filter { value(it, "enabled") != "false" }.map { value(it, "name") })
        for (a in aliases) {
            assertEquals(".AppActivity", value(a, "targetActivity"))
            assertTrue("android.intent.category.LAUNCHER" in a && "android.intent.category.LEANBACK_LAUNCHER" in a)
        }
        val activity = File("src/main/AndroidManifest.xml").readText().substringAfter("android:name=\".AppActivity\"").substringBefore("<activity")
        assertFalse("the activity itself must not be a second start entry", "LAUNCHER" in activity.substringBefore("/>"))
    }

    @Test fun everyIconHasItsPictures() {
        for (i in AppIconLogic.ALL) assertTrue(File("src/main/res/drawable-nodpi/icon_pic_${i.id}.webp").exists())
        for (i in AppIconLogic.ALL - AppIconLogic.DEFAULT) {
            val a = aliases.first { value(it, "name") == "." + i.alias }
            assertEquals("@mipmap/ic_launcher_${i.id}", value(a, "icon"))
            assertEquals("@mipmap/ic_launcher_${i.id}_round", value(a, "roundIcon"))
            assertEquals("@drawable/banner_${i.id}", value(a, "banner"))
        }
    }

    @Test fun aSwitchTurnsTheNewEntryOnFirstAndLeavesExactlyOne() {
        for (from in AppIconLogic.ALL) for (to in AppIconLogic.ALL) {
            val on = mutableSetOf(from)
            for ((icon, state) in AppIconLogic.steps(to)) {
                if (state) on += icon else on -= icon
                assertTrue(on.isNotEmpty())
            }
            assertEquals(setOf(to), on)
            assertEquals(to, AppIconLogic.current { it in on })
        }
    }

    @Test fun aCutOffSwitchKeepsTheChosenIcon() {
        val gold = AppIconLogic.byId("gold")
        assertEquals(gold, AppIconLogic.current { it == gold || it == AppIconLogic.DEFAULT })
        assertEquals(AppIconLogic.DEFAULT, AppIconLogic.current { false })
        assertEquals(AppIconLogic.DEFAULT, AppIconLogic.byId("unknown"))
    }

    @Test fun everyTextHasAllLanguages() {
        val rows = DictT740.trim().lines().map { it.split("¦") }
        for (r in rows) { assertEquals(r[0], 16, r.size); assertTrue(r[0], r.none { it.isBlank() }) }
        assertTrue(rows.map { it[0] }.containsAll(listOf(APP_ICON_HINT, APP_ICON_WAIT, "App-Symbol")))
    }
}
