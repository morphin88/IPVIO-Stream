package com.ipvio.stream

import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** T-690 (#576): merge of the further live sync areas. Two or three simulated devices with their own stored files. */
class ExtSyncLogicTest {
    private val all = ExtSyncLogic.Category.values().toSet()

    /** A device: its preference files, its bases and what it last published. */
    private class Device(val profiles: List<Int> = listOf(0)) {
        val store = HashMap<String, MutableMap<String, Any?>>()
        var bases: Map<String, LiveSyncLogic.Log> = emptyMap()
        var published: Map<String, LiveSyncLogic.Log> = emptyMap()

        fun put(file: String, key: String, v: Any?) {
            val f = store.getOrPut(file) { LinkedHashMap() }
            if (v == null) f.remove(key) else f[key] = v
        }

        fun get(file: String, key: String): Any? = store[file]?.get(key)

        private fun files() = ExtSyncLogic.Files { store[it].orEmpty() }

        private fun run(cats: Set<ExtSyncLogic.Category>, from: List<Device>, now: Long, merge: Boolean, keep: Set<String>): ExtSyncLogic.Plan {
            val x = ExtSyncLogic.instances(cats, profiles, true)
            // Through JSON, as in the live file
            val others = from.map { ExtSyncLogic.logsFromJson(JSONObject(ExtSyncLogic.logsToJson(it.published).toString())) }
            val plan = ExtSyncLogic.plan(files(), x, bases, others, now, merge, keep)
            bases = bases + plan.bases
            published = published + plan.published
            return plan
        }

        /** While the app runs: only record and publish. */
        fun record(cats: Set<ExtSyncLogic.Category>, now: Long, vararg from: Device) = run(cats, from.toList(), now, false, emptySet())

        /** The start of the app: merge and write. */
        fun start(cats: Set<ExtSyncLogic.Category>, now: Long, vararg from: Device, keep: Set<String> = emptySet()): ExtSyncLogic.Plan {
            val plan = run(cats, from.toList(), now, true, keep)
            for ((file, values) in plan.writes) for ((k, v) in values) put(file, k, v)
            return plan
        }
    }

    private fun lines(d: Device, file: String, key: String) = (d.get(file, key) as? String).orEmpty().split("\n").filter { it.isNotBlank() }

    @Test fun recordingWritesNothing() {
        val a = Device().apply { put("ipvio_hidecats", "k", "News") }
        val b = Device()
        a.record(all, 100)
        val p = b.record(all, 200, a)
        assertTrue(p.writes.isNotEmpty())
        assertNull(b.get("ipvio_hidecats", "k"))
    }

    @Test fun hiddenCategoriesOfBothDevicesAreJoinedAndUnhidingTravels() {
        val a = Device().apply { put("ipvio_hidecats", "k", "News") }
        val b = Device().apply { put("ipvio_hidecats", "k", "Sport") }
        a.record(all, 100)
        b.start(all, 200, a)
        a.start(all, 300, b)
        assertEquals(setOf("News", "Sport"), lines(a, "ipvio_hidecats", "k").toSet())
        assertEquals(setOf("News", "Sport"), lines(b, "ipvio_hidecats", "k").toSet())
        a.put("ipvio_hidecats", "k", "Sport")   // News is shown again on A
        a.record(all, 400, b)
        b.start(all, 500, a)
        assertEquals(listOf("Sport"), lines(b, "ipvio_hidecats", "k"))
        // Nothing comes back with the next round
        a.start(all, 600, b)
        assertEquals(listOf("Sport"), lines(a, "ipvio_hidecats", "k"))
    }

    @Test fun independentChangesOfTwoDevicesBothStay() {
        val a = Device().apply { put("ipvio_ignored", "k", "one") }
        val b = Device()
        a.record(all, 100)
        b.start(all, 200, a)
        a.put("ipvio_ignored", "k", "one\ntwo")
        b.put("ipvio_ignored", "k", "one\nthree")
        a.record(all, 300, b)
        b.start(all, 400, a)
        a.start(all, 500, b)
        for (d in listOf(a, b)) assertEquals(setOf("one", "two", "three"), lines(d, "ipvio_ignored", "k").toSet())
    }

    @Test fun joiningDeviceTakesTheSettingsOfTheOthersAndTheNewerChangeWinsLater() {
        val a = Device().apply { put("ipvio_settings", "seek_step", 30) }
        val b = Device().apply { put("ipvio_settings", "seek_step", 10); put("ipvio_settings", "auto_next", false) }
        a.record(all, 100)
        b.start(all, 5000, a)
        assertEquals(30, b.get("ipvio_settings", "seek_step"))
        a.start(all, 5100, b)
        assertEquals(false, a.get("ipvio_settings", "auto_next"))
        b.put("ipvio_settings", "seek_step", 60)
        b.record(all, 6000, a)
        a.start(all, 7000, b)
        assertEquals(60, a.get("ipvio_settings", "seek_step"))
    }

    @Test fun removedSettingStaysRemovedHereAndUntouchedElsewhere() {
        val a = Device().apply { put("ipvio_settings", "seek_step", 30) }
        val b = Device()
        a.record(all, 100)
        b.start(all, 200, a)
        b.put("ipvio_settings", "seek_step", null)   // reset on B
        b.record(all, 300, a)
        a.start(all, 400, b)
        assertEquals(30, a.get("ipvio_settings", "seek_step"))
        b.start(all, 500, a)
        assertNull(b.get("ipvio_settings", "seek_step"))
    }

    @Test fun deviceOnlySettingsNeverTravel() {
        val a = Device().apply {
            put("ipvio_general", "fit_x", 5); put("ipvio_general", "parental_hash", "x"); put("ipvio_general", "auto_start", true)
            put("ipvio_settings", "look_scale", 3); put("ipvio_settings", "search_hist", "a")
            put("ipvio_playback", "tunneling", true); put("ipvio_boomer", "on", true); put("ipvio_boomer", "lock", true)
            put("ipvio_privatecats", "parental", true); put("ipvio_vpn", "cfg", "secret")
        }
        a.record(all, 100)
        val b = Device()
        assertTrue(b.start(all, 200, a).writes.values.none { w ->
            w.keys.any { it in setOf("fit_x", "parental_hash", "auto_start", "look_scale", "search_hist", "tunneling", "on", "lock", "parental", "cfg") }
        })
    }

    private fun playlists(vararg urls: String) = JSONArray().also { a -> urls.forEach { a.put(JSONObject().put("name", "n $it").put("url", it)) } }.toString()

    private fun urls(d: Device) = JSONArray(d.get(ExtSyncLogic.PLAYLIST_FILE, "list") as? String ?: "[]").let { a ->
        (0 until a.length()).map { a.getJSONObject(it).getString("url") }
    }

    @Test fun playlistsAreAddedButNeverRemoved() {
        val a = Device().apply { put(ExtSyncLogic.PLAYLIST_FILE, "list", playlists("http://a", "file:///x.m3u")) }
        val b = Device().apply { put(ExtSyncLogic.PLAYLIST_FILE, "list", playlists("http://b")) }
        a.record(all, 100)
        b.start(all, 200, a)
        a.start(all, 300, b)
        assertEquals(listOf("http://b", "http://a"), urls(b))
        assertTrue(urls(a).containsAll(listOf("http://a", "http://b")))
        assertFalse(urls(b).any { it.startsWith("file:") })
        // A removes its playlist: B keeps it, A does not get it back
        a.put(ExtSyncLogic.PLAYLIST_FILE, "list", playlists("file:///x.m3u", "http://b"))
        a.record(all, 400, b)
        b.start(all, 500, a)
        assertTrue("http://a" in urls(b))
        a.start(all, 600, b)
        assertFalse("http://a" in urls(a))
        // A new device still gets it from B
        val c = Device()
        c.start(all, 700, a, b)
        assertTrue(urls(c).containsAll(listOf("http://a", "http://b")))
    }

    @Test fun renamedPlaylistTravels() {
        val a = Device().apply { put(ExtSyncLogic.PLAYLIST_FILE, "list", playlists("http://a")) }
        val b = Device()
        a.record(all, 100)
        b.start(all, 200, a)
        a.put(ExtSyncLogic.PLAYLIST_FILE, "list", JSONArray().put(JSONObject().put("name", "Home").put("url", "http://a").put("ua", "x")).toString())
        a.record(all, 300, b)
        b.start(all, 400, a)
        val o = JSONArray(b.get(ExtSyncLogic.PLAYLIST_FILE, "list") as String).getJSONObject(0)
        assertEquals("Home", o.getString("name"))
        assertEquals("x", o.getString("ua"))
    }

    @Test fun secretAreasCarryNoLoginWhenSecretsAreOff() {
        val x = ExtSyncLogic.instances(all, listOf(0), false)
        assertTrue(x.none { it.ch.secret })
        val secret = ExtSyncLogic.CHANNELS.filter { it.secret }.map { it.name }.toSet()
        assertEquals(setOf("playlists", "keys", "epgurl"), secret)
    }

    @Test fun nothingIsSyncedForACategoryThatIsOff() {
        assertTrue(ExtSyncLogic.instances(emptySet(), listOf(0), true).isEmpty())
        val x = ExtSyncLogic.instances(setOf(ExtSyncLogic.Category.HIDDEN), listOf(0, 2), true)
        assertTrue(x.all { it.ch.cat == ExtSyncLogic.Category.HIDDEN })
        assertTrue(x.any { it.file == "ipvio_hidecats_p2" })
    }

    @Test fun ownListsMergeChannelByChannel() {
        fun enc(vararg l: ChList) = ChannelListLogic.encode(l.toList())
        val a = Device().apply { put("ipvio_chlists", "l", enc(ChList(1, "Kids", listOf("c1")))) }
        val b = Device().apply { put("ipvio_chlists", "l", enc(ChList(1, "Music", listOf("m1")))) }
        a.record(all, 100)
        b.start(all, 200, a)
        a.start(all, 300, b)
        a.put("ipvio_chlists", "l", enc(*ChannelListLogic.decode(a.get("ipvio_chlists", "l") as String)
            .map { if (it.name == "Kids") it.copy(ids = it.ids + "c2") else it }.toTypedArray()))
        b.put("ipvio_chlists", "l", enc(*ChannelListLogic.decode(b.get("ipvio_chlists", "l") as String)
            .map { if (it.name == "Kids") it.copy(ids = it.ids + "c3") else it }.toTypedArray()))
        a.record(all, 400, b)
        b.start(all, 500, a)
        a.start(all, 600, b)
        for (d in listOf(a, b)) {
            val l = ChannelListLogic.decode(d.get("ipvio_chlists", "l") as String)
            assertEquals(setOf("Kids", "Music"), l.map { it.name }.toSet())
            assertEquals(l.size, l.map { it.id }.toSet().size)
            assertEquals(setOf("c1", "c2", "c3"), l.first { it.name == "Kids" }.ids.toSet())
        }
        // Deleting a list removes it on the other device
        a.put("ipvio_chlists", "l", enc(*ChannelListLogic.decode(a.get("ipvio_chlists", "l") as String).filter { it.name != "Music" }.toTypedArray()))
        a.record(all, 700, b)
        b.start(all, 800, a)
        assertEquals(listOf("Kids"), ChannelListLogic.decode(b.get("ipvio_chlists", "l") as String).map { it.name })
    }

    @Test fun favoriteOrderTravelsWithoutAddingOrRemoving() {
        val a = Device().apply { put("ipvio_lib", "favs", "x\ny\nz") }
        val b = Device().apply { put("ipvio_lib", "favs", "y\nx\nw") }
        a.record(all, 100)
        b.start(all, 200, a)
        assertEquals(listOf("x", "y", "w"), lines(b, "ipvio_lib", "favs"))
        // No time stamp ping-pong: a second round writes nothing
        a.start(all, 300, b)
        assertEquals(listOf("x", "y", "z"), lines(a, "ipvio_lib", "favs"))
        assertTrue(b.start(all, 400, a).writes.isEmpty())
        assertTrue(a.start(all, 500, b).writes.isEmpty())
    }

    @Test fun profilesAreAddedAndRenamedButNeverRemoved() {
        val a = Device(listOf(0, 1)).apply { put("ipvio_profiles", "ids", "0,1"); put("ipvio_profiles", "name_1", "Kim") }
        val b = Device().apply { put("ipvio_profiles", "ids", "0") }
        a.record(all, 100)
        b.start(all, 200, a)
        assertEquals("0,1", b.get("ipvio_profiles", "ids"))
        assertEquals("Kim", b.get("ipvio_profiles", "name_1"))
        a.put("ipvio_profiles", "ids", "0"); a.put("ipvio_profiles", "name_1", null)   // removed on A
        a.record(all, 300, b)
        b.start(all, 400, a)
        assertEquals("0,1", b.get("ipvio_profiles", "ids"))
        a.start(all, 500, b)
        assertEquals("0", a.get("ipvio_profiles", "ids"))
    }

    @Test fun aKidsProfileNeitherLeavesNorIsChanged() {
        val ids = listOf(0, 1, 2)
        assertEquals(listOf(0, 1), ExtSyncLogic.syncedProfiles(ids, "2"))
        assertEquals(ids, ExtSyncLogic.syncedProfiles(ids, null))
        assertEquals(ids, ExtSyncLogic.syncedProfiles(ids, ""))
        // A: profile 1 is a Kids profile. B: profile 1 is a normal one, profile 2 only exists there
        val a = Device(ExtSyncLogic.syncedProfiles(listOf(0, 1), "1")).apply {
            put("ipvio_profiles", "ids", "0,1"); put("ipvio_profiles", "name_1", "Kids"); put("ipvio_profiles", "kids", "1")
            put("ipvio_hidecats_p1", "k", "LIVE\tNews")
        }
        val c = Device().apply { put("ipvio_profiles", "ids", "0") }
        a.record(all, 100)
        assertTrue(a.published.keys.none { "_p1/" in it })
        assertEquals(setOf("0"), a.published.getValue("ipvio_profiles/x.profiles").items.keys)
        c.start(all, 200, a)
        assertEquals("0", c.get("ipvio_profiles", "ids"))
        val b = Device(ids).apply {
            put("ipvio_profiles", "ids", "0,1,2"); put("ipvio_profiles", "name_1", "Kim"); put("ipvio_profiles", "name_2", "Alex")
            put("ipvio_hidecats_p1", "k", "LIVE\tSport")
        }
        b.record(all, 300)
        a.start(all, 400, b)
        assertEquals("0,1,2", a.get("ipvio_profiles", "ids"))   // the normal profile 2 still arrives
        assertEquals("Alex", a.get("ipvio_profiles", "name_2"))
        assertEquals("Kids", a.get("ipvio_profiles", "name_1"))
        assertEquals("1", a.get("ipvio_profiles", "kids"))
        assertEquals("LIVE\tNews", a.get("ipvio_hidecats_p1", "k"))
    }

    @Test fun privateCategoriesOfAProfileWithPinStayPrivate() {
        val a = Device().apply { put("ipvio_privatecats", "k", "LIVE\tAdult") }
        val b = Device()
        a.record(all, 100)
        b.start(all, 200, a)
        a.put("ipvio_privatecats", "k", "")
        a.record(all, 300, b)
        b.start(all, 400, a, keep = setOf("ipvio_privatecats/x.private"))
        assertEquals("LIVE\tAdult", b.get("ipvio_privatecats", "k"))
    }

    @Test fun guideMappingAndFallbacksTravelAndReturnToAutomaticTravels() {
        val a = Device().apply { put("ipvio_epgmap", "map", "ch1\tard"); put("ipvio_fallbacks", "ch1", "ch2\tTwo") }
        val b = Device()
        a.record(all, 100)
        b.start(all, 200, a)
        assertEquals("ch1\tard", b.get("ipvio_epgmap", "map"))
        assertEquals("ch2\tTwo", b.get("ipvio_fallbacks", "ch1"))
        a.put("ipvio_epgmap", "map", ""); a.put("ipvio_fallbacks", "ch1", null)
        a.record(all, 300, b)
        b.start(all, 400, a)
        assertEquals("", b.get("ipvio_epgmap", "map"))
        assertNull(b.get("ipvio_fallbacks", "ch1"))
    }

    /** T-728: the offsets share the file of the manual choices, each keeps to its own key. */
    @Test fun guideOffsetsTravelNextToTheManualChoice() {
        val a = Device().apply { put("ipvio_epgmap", "map", "ch1\tard"); put("ipvio_epgmap", "shift", "ch2\t-15") }
        val b = Device()
        a.record(all, 100)
        b.start(all, 200, a)
        assertEquals("ch1\tard", b.get("ipvio_epgmap", "map")); assertEquals("ch2\t-15", b.get("ipvio_epgmap", "shift"))
        a.put("ipvio_epgmap", "shift", "")
        a.record(all, 300, b)
        b.start(all, 400, a)
        assertEquals("", b.get("ipvio_epgmap", "shift")); assertEquals("ch1\tard", b.get("ipvio_epgmap", "map"))
    }

    @Test fun restoreNeverRemovesOnOtherDevicesAndTheRestoredValueCounts() {
        val a = Device().apply { put("ipvio_hidecats", "k", "News\nSport") }
        val b = Device()
        a.record(all, 100)
        b.start(all, 200, a)
        a.put("ipvio_hidecats", "k", "News")   // a backup without Sport is restored on A
        a.bases = a.bases + ExtSyncLogic.basesAfterRestore(a.bases, mapOf("ipvio_hidecats" to mapOf("k" to "News")))
        a.record(all, 300, b)
        b.start(all, 400, a)
        assertEquals(setOf("News", "Sport"), lines(b, "ipvio_hidecats", "k").toSet())
    }

    @Test fun olderVersionsAndUnknownAreasAreIgnored() {
        assertNull(ExtSyncLogic.channelOf("ipvio_lib/favs"))
        assertNull(ExtSyncLogic.channelOf("ipvio_future/x.thing"))
        // An old version knows none of the new keys
        ExtSyncLogic.instances(all, listOf(0, 1), true).forEach { assertNull(it.logKey, LiveMergeLogic.channelOf(it.logKey)) }
        assertTrue(ExtSyncLogic.logsFromJson(null).isEmpty())
    }

    @Test fun sealedPartOpensOnlyWithTheSyncPassword() {
        val a = Device().apply { put(ExtSyncLogic.PLAYLIST_FILE, "list", playlists("http://host/get.php?username=u&password=p")) }
        a.record(setOf(ExtSyncLogic.Category.PLAYLISTS), 100)
        val json = JSONObject().put("logs", ExtSyncLogic.logsToJson(a.published))
        val enc = java.util.Base64.getEncoder()
        val block = BackupPasswordLogic.block(json, "correct horse") { enc.encodeToString(it) }
        assertFalse(block.toString().contains("username"))
        val text = JSONObject().put("secure", block).toString()
        val dec = { s: String -> java.util.Base64.getDecoder().decode(s) }
        assertTrue(BackupPasswordLogic.opens(text, "correct horse", dec))
        assertFalse(BackupPasswordLogic.opens(text, "wrong password", dec))
        assertFalse(BackupPasswordLogic.opens(text, null, dec))
    }
}
