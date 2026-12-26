package com.ipvio.stream

import com.ipvio.stream.LiveSyncLogic.EMPTY
import com.ipvio.stream.LiveSyncLogic.Log
import com.ipvio.stream.LiveSyncLogic.Rec
import org.junit.Assert.*
import org.junit.Test

class LiveSyncLogicTest {
    private val day = 24L * 60 * 60 * 1000

    // ---- Favorites (plain lists) ----

    @Test fun newFavoritesGetTheCurrentTime() {
        val l = LiveSyncLogic.trackSet(EMPTY, listOf("a", "b"), 100)
        assertEquals(mapOf("a" to Rec(100), "b" to Rec(100)), l.items)
        assertTrue(l.gone.isEmpty())
    }

    @Test fun knownFavoritesKeepTheirTimeAndDeletedOnesBecomeTombstones() {
        val base = LiveSyncLogic.trackSet(EMPTY, listOf("a", "b"), 100)
        val l = LiveSyncLogic.trackSet(base, listOf("b", "c"), 200)   // a deleted, c added, b moved
        assertEquals(mapOf("b" to Rec(100), "c" to Rec(200)), l.items)
        assertEquals(mapOf("a" to 200L), l.gone)
    }

    @Test fun reAddedFavoriteLosesItsTombstone() {
        val base = Log(emptyMap(), mapOf("a" to 100L))
        val l = LiveSyncLogic.trackSet(base, listOf("a"), 200)
        assertEquals(mapOf("a" to Rec(200)), l.items)
        assertTrue(l.gone.isEmpty())
    }

    @Test fun favoritesFromBothDevicesAreJoined() {
        val a = LiveSyncLogic.trackSet(EMPTY, listOf("x", "y"), 100)
        val b = LiveSyncLogic.trackSet(EMPTY, listOf("x", "z"), 150)
        val m = LiveSyncLogic.merge(listOf(a, b), 200)
        assertEquals(setOf("x", "y", "z"), m.items.keys)
        assertEquals(Rec(150), m.items["x"])   // the newer time wins
    }

    @Test fun deletedFavoriteDoesNotComeBackFromAnOtherDevice() {
        val shared = LiveSyncLogic.trackSet(EMPTY, listOf("x", "y"), 100)
        val a = LiveSyncLogic.trackSet(shared, listOf("y"), 200)      // device A deletes x
        val b = shared                                                // device B has not changed anything
        val m = LiveSyncLogic.merge(listOf(b, a), 300)
        assertEquals(setOf("y"), m.items.keys)
        assertEquals(mapOf("x" to 200L), m.gone)
    }

    @Test fun addingAgainAfterTheDeleteWins() {
        val a = Log(emptyMap(), mapOf("x" to 200L))
        val b = Log(mapOf("x" to Rec(250)), emptyMap())
        assertEquals(setOf("x"), LiveSyncLogic.merge(listOf(a, b), 300).items.keys)
    }

    @Test fun onATieTheEntryStays() {
        val a = Log(emptyMap(), mapOf("x" to 200L))
        val b = Log(mapOf("x" to Rec(200)), emptyMap())
        val m = LiveSyncLogic.merge(listOf(a, b), 300)
        assertEquals(setOf("x"), m.items.keys)
        assertTrue(m.gone.isEmpty())
    }

    @Test fun localOrderStaysAndNewEntriesComeFirst() {
        val m = Log(mapOf("a" to Rec(100), "b" to Rec(100), "n1" to Rec(300), "n2" to Rec(400)), emptyMap())
        assertEquals(listOf("n2", "n1", "b", "a"), LiveSyncLogic.orderedIds(m, listOf("b", "gone", "a")))
    }

    // ---- Recently watched (recency list) ----

    @Test fun rewatchedEntryMovesUpWithANewTime() {
        val base = Log(mapOf("a" to Rec(30), "b" to Rec(20), "c" to Rec(10)), emptyMap())
        val l = LiveSyncLogic.trackRecent(base, listOf("c", "a", "b"), 100)
        assertEquals(Rec(100), l.items["c"])
        assertEquals(Rec(30), l.items["a"])
        assertEquals(Rec(20), l.items["b"])
        assertTrue(l.gone.isEmpty())
    }

    @Test fun severalNewEntriesKeepTheirOrder() {
        val base = Log(mapOf("a" to Rec(30)), emptyMap())
        val l = LiveSyncLogic.trackRecent(base, listOf("n1", "n2", "a"), 100)
        assertEquals(listOf("n1", "n2", "a"), LiveSyncLogic.recentIds(l, 80))
        assertEquals(Rec(30), l.items["a"])
    }

    @Test fun unchangedRecencyListKeepsAllTimes() {
        val base = Log(mapOf("a" to Rec(30), "b" to Rec(20)), emptyMap())
        assertEquals(base, LiveSyncLogic.trackRecent(base, listOf("a", "b"), 100))
    }

    @Test fun recencyListsOfTwoDevicesAreSortedByTime() {
        val a = Log(mapOf("x" to Rec(100), "y" to Rec(50)), emptyMap())
        val b = Log(mapOf("z" to Rec(80), "y" to Rec(120)), emptyMap())
        val m = LiveSyncLogic.merge(listOf(a, b), 200)
        assertEquals(listOf("y", "x", "z"), LiveSyncLogic.recentIds(m, 80))
        assertEquals(listOf("y", "x"), LiveSyncLogic.recentIds(m, 2))
    }

    @Test fun removedFromRecentlyWatchedStaysRemoved() {
        val base = Log(mapOf("a" to Rec(30), "b" to Rec(20)), emptyMap())
        val a = LiveSyncLogic.trackRecent(base, listOf("a"), 100)    // b removed on device A
        val m = LiveSyncLogic.merge(listOf(base, a), 200)
        assertEquals(listOf("a"), LiveSyncLogic.recentIds(m, 80))
    }

    // ---- Records (resume points, episode progress) ----

    @Test fun changedRecordGetsTheCurrentTime() {
        val base = Log(mapOf("s1" to Rec(10, "p=5"), "s2" to Rec(10, "p=9")), emptyMap())
        val l = LiveSyncLogic.trackRecords(base, mapOf("s1" to "p=5", "s2" to "p=20"), 100)
        assertEquals(Rec(10, "p=5"), l.items["s1"])
        assertEquals(Rec(100, "p=20"), l.items["s2"])
    }

    @Test fun newerRecordWins() {
        val a = Log(mapOf("s1" to Rec(100, "p=20")), emptyMap())
        val b = Log(mapOf("s1" to Rec(150, "p=40")), emptyMap())
        val m = LiveSyncLogic.merge(listOf(a, b), 200)
        assertEquals(Rec(150, "p=40"), m.items["s1"])
        assertEquals(listOf("s1" to "p=40"), LiveSyncLogic.newestRecords(m, 30))
    }

    @Test fun finishedResumePointIsRemovedOnAllDevices() {
        val base = Log(mapOf("m1" to Rec(10, "p=5")), emptyMap())
        val a = LiveSyncLogic.trackRecords(base, emptyMap(), 100)    // watched to the end on device A
        val m = LiveSyncLogic.merge(listOf(base, a), 200)
        assertTrue(m.items.isEmpty())
    }

    @Test fun sameTimeTwoValuesGivesTheSameResultEverywhere() {
        val a = Log(mapOf("s1" to Rec(100, "aaa")), emptyMap())
        val b = Log(mapOf("s1" to Rec(100, "bbb")), emptyMap())
        assertEquals(LiveSyncLogic.merge(listOf(a, b), 200), LiveSyncLogic.merge(listOf(b, a), 200))
        assertEquals("bbb", LiveSyncLogic.merge(listOf(a, b), 200).items["s1"]?.value)
    }

    // ---- First sync of a device (T-558) ----

    private fun resume(id: String, pos: Long, ts: Long) = """{"i":"$id","t":"Title","u":"","p":$pos,"d":6000000,"ts":$ts}"""

    /** Device A is synced and has more episodes; device B with an old state joins: the marks of A stay on both. */
    @Test fun firstSyncOfAnOldDeviceDoesNotResetNewerProgress() {
        val now = 100 * day
        val newer = "${now - day}|1:60/60,2:60/60,3:60/60"
        val a = LiveSyncLogic.trackRecords(Log(mapOf("other" to Rec(1, "1|x")), emptyMap()), mapOf("series" to newer), now - day)
        val b = LiveSyncLogic.trackRecords(EMPTY, mapOf("series" to "${now - 30 * day}|1:60/60", "mine" to "${now - 40 * day}|1:60/60"), now)
        for (order in listOf(listOf(a, b), listOf(b, a))) {
            val m = LiveSyncLogic.merge(order, now)
            assertEquals(newer, m.items["series"]?.value)
            assertEquals(setOf("series", "mine"), m.items.keys)   // nothing of B is lost
        }
    }

    @Test fun firstSyncDoesNotSetAResumePointBack() {
        val now = 100 * day
        val a = Log(mapOf("m1" to Rec(now - day, resume("m1", 3_000_000, now - day))), mapOf("done" to now - day))
        val b = LiveSyncLogic.trackRecords(EMPTY, mapOf("m1" to resume("m1", 60_000, now - 9 * day), "done" to resume("done", 5, now - 9 * day)), now)
        val m = LiveSyncLogic.merge(listOf(b, a), now)
        assertTrue(m.items.getValue("m1").value.contains("3000000"))
        assertFalse("watched to the end elsewhere after B's record", "done" in m.items)
    }

    @Test fun firstSyncStillWinsWithTheNewerRecord() {
        val now = 100 * day
        val a = Log(mapOf("m1" to Rec(now - 9 * day, resume("m1", 60_000, now - 9 * day))), emptyMap())
        val b = LiveSyncLogic.trackRecords(EMPTY, mapOf("m1" to resume("m1", 3_000_000, now - day)), now)
        assertTrue(LiveSyncLogic.merge(listOf(a, b), now).items.getValue("m1").value.contains("3000000"))
    }

    @Test fun aRecordFromTheFutureCountsAsNow() {
        val now = 100 * day
        val l = LiveSyncLogic.trackRecords(EMPTY, mapOf("a" to "${now + day}|1:60/60", "b" to resume("b", 1, now + day)), now)
        assertEquals(listOf(now, now), l.items.values.map { it.ts })
    }

    @Test fun aRecordWithoutATimeCountsAsTheOldest() {
        val l = LiveSyncLogic.trackRecords(EMPTY, mapOf("a" to "1:60/60", "b" to "{broken", "c" to "", "d" to "-5|x"), 1000)
        assertEquals(setOf(0L), l.items.values.map { it.ts }.toSet())
        assertEquals(4, l.items.size)
    }

    /** Recently watched has no times: the newest entries of both devices stay, in the order each device had. */
    @Test fun firstSyncKeepsTheNewestRecentlyWatchedOfBothDevices() {
        val now = 100 * day
        val a = Log((0 until 80).associate { "a$it" to Rec(now - it * day / 8) }, emptyMap())   // eight titles a day
        val b = LiveSyncLogic.trackRecent(EMPTY, (0 until 80).map { "b$it" }, now)
        val m = LiveSyncLogic.recentIds(LiveSyncLogic.merge(listOf(b, a), now), 80)
        assertTrue((0 until 30).all { "a$it" in m })
        assertTrue((0 until 10).all { "b$it" in m })
        assertEquals(m.filter { it[0] == 'a' }, m.filter { it[0] == 'a' }.sortedBy { it.drop(1).toInt() })
        assertEquals(m.filter { it[0] == 'b' }, m.filter { it[0] == 'b' }.sortedBy { it.drop(1).toInt() })
        assertTrue(b.items.values.all { it.ts <= now })
        // Tracked again without a change: the same times, nothing counts as new
        assertEquals(b, LiveSyncLogic.trackRecent(b, (0 until 80).map { "b$it" }, now + 5000))
    }

    // ---- After a restore (T-558) ----

    private fun text(l: Log) = LiveSyncLogic.toJson(l).toString()

    /** Base of one list after the restore, as the app reads it at the next start. */
    private fun restoredBase(key: String, base: Log, content: Map<String, String>): Log {
        val r = LiveSyncLogic.basesAfterRestore(mapOf(key to text(base)), mapOf(key.substringBeforeLast('/') to content))
        assertEquals(setOf(key), r.keys)
        return LiveSyncLogic.fromJsonText(r[key])
    }

    /** Why the base has to change: with the old one, a restore deletes on every device what the backup does not have. */
    @Test fun restoredFavoritesDoNotDeleteOnOtherDevices() {
        val shared = Log(mapOf("old" to Rec(100), "new" to Rec(500)), mapOf("removed" to 400L, "undone" to 450L))
        val list = listOf("old", "undone")   // last week's backup
        val before = LiveSyncLogic.merge(listOf(LiveSyncLogic.trackSet(shared, list, 1000), shared), 1000)
        assertFalse("new" in before.items)
        val base = restoredBase("ipvio_lib/favs", shared, mapOf("favs" to list.joinToString("\n")))
        val m = LiveSyncLogic.merge(listOf(LiveSyncLogic.trackSet(base, list, 1000), shared), 1000)
        assertEquals(setOf("old", "new", "undone"), m.items.keys)
        assertEquals(mapOf("removed" to 400L), m.gone)
    }

    @Test fun restoredProgressJoinsWithoutBeatingNewerProgress() {
        val now = 100 * day
        val newer = "${now - day}|1:60/60,2:60/60"
        val shared = Log(
            mapOf("s1" to Rec(now - day, newer), "s2" to Rec(now - day, "${now - day}|1:60/60")), mapOf("s3" to now - day)
        )
        val backup = mapOf("s1" to "${now - 9 * day}|1:60/60", "s3" to "${now - 9 * day}|4:60/60")
        val l = LiveSyncLogic.trackRecords(restoredBase("ipvio_eprog_p2/*", shared, backup), backup, now)
        val m = LiveSyncLogic.merge(listOf(l, shared), now)
        assertEquals(newer, m.items["s1"]?.value)                 // the newer marks stay
        assertTrue("s2" in m.items)                               // not in the backup, stays everywhere
        assertEquals(backup["s3"], m.items["s3"]?.value)          // deleted since, the restore brings it back
    }

    /** Full lists on both devices: what was watched since the backup stays, what fell off the end stays out. */
    @Test fun restoredHistoryDoesNotPushOutWhatWasWatchedSince() {
        val now = 100 * day
        val ids = (0 until 80).map { "n$it" }
        val fallen = (0 until 10).associate { "o$it" to now - (it + 1) * day / 2 }
        val shared = Log(ids.withIndex().associate { (i, id) -> id to Rec(now - (i + 1) * day / 2) }, fallen)
        val backup = ids.drop(10) + fallen.keys
        val base = restoredBase("ipvio_hist/ids", shared, mapOf("ids" to backup.joinToString("\n")))
        val m = LiveSyncLogic.recentIds(LiveSyncLogic.merge(listOf(LiveSyncLogic.trackRecent(base, backup, now), shared), now), 80)
        assertEquals(ids.toSet(), m.toSet())
    }

    /** History cleared by mistake (and on the other devices with it), then restored: it comes back in its order. */
    @Test fun restoredHistoryComesBackAfterItWasCleared() {
        val now = 100 * day
        val backup = (0 until 40).map { "h$it" }
        val cleared = Log(mapOf("x" to Rec(now - 10)), backup.associateWith { now - 60_000 })
        val base = restoredBase("ipvio_hist/ids", cleared, mapOf("ids" to backup.joinToString("\n")))
        val l = LiveSyncLogic.trackRecent(base, backup, now)
        val m = LiveSyncLogic.merge(listOf(l, cleared), now)
        assertEquals(backup, LiveSyncLogic.recentIds(m, 80).filter { it != "x" })
        assertTrue("x" in m.items)
        assertEquals(l, LiveSyncLogic.trackRecent(l, backup, now + 5000))
    }

    @Test fun onlyTheBasesOfRestoredFilesChange() {
        val l = text(Log(mapOf("a" to Rec(1)), mapOf("b" to 2L)))
        val stored = mapOf(
            "ipvio_lib/favs" to l, "ipvio_lib/watch" to text(Log(mapOf("a" to Rec(1)), emptyMap())), "ipvio_lib_p1/favs" to l,
            "ipvio_hist/ids" to l, "ipvio_eprog/*" to "not json", "odd" to l, "ipvio_watch/e" to 5
        )
        val r = LiveSyncLogic.basesAfterRestore(stored, mapOf("ipvio_lib" to emptyMap<String, Any>(), "ipvio_eprog" to emptyMap(), "ipvio_watch" to emptyMap()))
        assertEquals(setOf("ipvio_lib/favs", "ipvio_lib/watch", "ipvio_eprog/*", "ipvio_watch/e"), r.keys)
        assertEquals(Log(emptyMap(), mapOf("b" to 2L)), LiveSyncLogic.fromJsonText(r["ipvio_lib/favs"]))
        assertNull(r["ipvio_lib/watch"])
        assertNull(r["ipvio_eprog/*"])
        assertTrue(LiveSyncLogic.basesAfterRestore(emptyMap<String, Any>(), mapOf("ipvio_lib" to emptyMap<String, Any>())).isEmpty())
    }

    // ---- General ----

    @Test fun mergeIsStableAndOrderFree() {
        val a = Log(mapOf("x" to Rec(100), "y" to Rec(50)), mapOf("z" to 90L))
        val b = Log(mapOf("z" to Rec(80), "y" to Rec(120)), mapOf("x" to 60L))
        val m1 = LiveSyncLogic.merge(listOf(a, b), 200)
        assertEquals(m1, LiveSyncLogic.merge(listOf(b, a), 200))
        assertEquals(m1, LiveSyncLogic.merge(listOf(m1, a, b), 200))
        assertEquals(m1, LiveSyncLogic.merge(listOf(m1), 200))
    }

    @Test fun oldTombstonesAreForgotten() {
        val now = 1000 * day
        val l = Log(emptyMap(), mapOf("old" to now - 91 * day, "new" to now - 89 * day))
        assertEquals(setOf("new"), LiveSyncLogic.merge(listOf(l), now).gone.keys)
    }

    @Test fun tombstonesAreCapped() {
        val g = (1..LiveSyncLogic.MAX_TOMBSTONES + 20).associate { "id$it" to it.toLong() }
        val m = LiveSyncLogic.merge(listOf(Log(emptyMap(), g)), 1000)
        assertEquals(LiveSyncLogic.MAX_TOMBSTONES, m.gone.size)
        assertFalse(m.gone.containsKey("id1"))   // the oldest go first
    }

    @Test fun keepOnlyDropsEntriesButKeepsTombstones() {
        val m = Log(mapOf("a" to Rec(3), "b" to Rec(2), "c" to Rec(1)), mapOf("d" to 5L))
        val k = LiveSyncLogic.keepOnly(m, LiveSyncLogic.recentIds(m, 2))
        assertEquals(setOf("a", "b"), k.items.keys)
        assertEquals(mapOf("d" to 5L), k.gone)
    }

    @Test fun jsonRoundTrip() {
        val l = Log(mapOf("a" to Rec(100), "b" to Rec(200, "p|1:2")), mapOf("c" to 300L))
        assertEquals(l, LiveSyncLogic.fromJson(LiveSyncLogic.toJson(l)))
        assertEquals(l, LiveSyncLogic.fromJsonText(LiveSyncLogic.toJson(l).toString()))
    }

    @Test fun brokenJsonIsEmptyOrSkipped() {
        assertEquals(EMPTY, LiveSyncLogic.fromJsonText(null))
        assertEquals(EMPTY, LiveSyncLogic.fromJsonText("not json"))
        val l = LiveSyncLogic.fromJsonText("""{"i":{"a":[100],"b":"x","c":[]},"g":{"d":"x","e":5}}""")
        assertEquals(mapOf("a" to Rec(100)), l.items)
        assertEquals(mapOf("e" to 5L), l.gone)
    }

    @Test fun emptyIdsAreIgnored() {
        assertTrue(LiveSyncLogic.trackSet(EMPTY, listOf("", "a", "a"), 1).items.keys == setOf("a"))
        assertTrue(LiveSyncLogic.trackRecent(EMPTY, listOf("", "a"), 1).items.keys == setOf("a"))
    }
}
