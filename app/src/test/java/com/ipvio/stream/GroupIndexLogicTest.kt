package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * T-264: the group index gives the same groups, the same order and the same counts as the code it replaces.
 * The "old" functions below are the previous code, copied as it was (HomeScreen `providerGroups`, LiveTab source filter and
 * category column, the per-channel recount of a group).
 */
class GroupIndexLogicTest {
    private class Ch(val id: Int, val group: String, val src: Int, val kind: String = "live")

    // --- the code before T-264 ---
    private fun oldProviderGroups(list: List<Ch>, order: Map<String, Int>): Map<String, List<Ch>> {
        val g = list.groupBy { it.group }
        if (order.isEmpty()) return g
        return g.entries.sortedBy { order[it.key] ?: 1_000_000 }.associate { it.key to it.value }
    }

    private fun oldSourceFilter(groupsAll: Map<String, List<Ch>>, srcK: Set<Int>): Map<String, List<Ch>> =
        LinkedHashMap<String, List<Ch>>().also { m ->
            for ((g, l) in groupsAll) { val f = l.filter { it.src in srcK }; if (f.isNotEmpty()) m[g] = f }
        }

    /** The count a recount over the whole channel list gives (what the reference app did before its index). */
    private fun recount(list: List<Ch>, group: String) = list.count { it.group == group }

    // --- sample data ---
    private val sample: List<Ch> = run {
        var n = 0
        fun c(g: String, s: Int) = Ch(n++, g, s)
        listOf(
            c("News", 0), c("Sport", 0), c("News", 1), c("Kids", 1), c("Sport", 1), c("Movies", 0), c("News", 0),
            c("Sport", 0), c("Music", 1), c("Kids", 0), c("", 0), c("Sport", 1), c("Movies", 1), c("Adult", 0)
        )
    }
    // duplicates: the same channel id twice (a playlist listing a channel twice) and two channels of one name in one group
    private val withDuplicates: List<Ch> = sample + listOf(sample[0], sample[1], sample[0])

    private val orders: List<Map<String, Int>> = listOf(
        emptyMap(),
        mapOf("Sport" to 0, "News" to 1, "Kids" to 2),                                  // some groups ranked, the rest at the end
        mapOf("Music" to 5, "Adult" to 4, "Movies" to 3, "Kids" to 2, "News" to 1, "Sport" to 0),   // every group ranked, reversed alphabet
        mapOf("Sport" to 1, "News" to 1, "Kids" to 1),                                  // equal positions: stable order of first channel
        mapOf("Unknown" to 0)                                                           // a ranked group that does not exist
    )

    private fun same(expected: Map<String, List<Ch>>, actual: Map<String, List<Ch>>) {
        assertEquals("group order", expected.keys.toList(), actual.keys.toList())
        for ((g, l) in expected) assertEquals("channels of '$g'", l.map { it.id }, actual.getValue(g).map { it.id })
    }

    @Test fun groupsAndOrderEqualTheOldComputation() {
        for (list in listOf(sample, withDuplicates, emptyList(), sample.take(1)))
            for (o in orders) same(oldProviderGroups(list, o), GroupIndexLogic.byGroup(list, { it.group }, o))
    }

    @Test fun indexBuildGivesTheSameGroups() {
        for (o in orders) same(oldProviderGroups(withDuplicates, o), GroupIndex.build(withDuplicates, { it.group }, o).groups)
    }

    @Test fun channelsKeepThePlaylistOrderInsideAGroup() {
        val idx = GroupIndex.build(sample, { it.group }, orders[1])
        assertEquals(listOf(1, 4, 7, 11), idx.channels("Sport").map { it.id })
        assertEquals(listOf(0, 2, 6), idx.channels("News").map { it.id })
    }

    @Test fun countsEqualARecountOverTheWholeList() {
        for (list in listOf(sample, withDuplicates)) for (o in orders) {
            val idx = GroupIndex.build(list, { it.group }, o)
            for (g in idx.groups.keys) assertEquals("count of '$g'", recount(list, g), idx.count(g))
            assertEquals(list.size, idx.groups.keys.sumOf { idx.count(it) })
        }
    }

    @Test fun emptyAndUnknownGroupsCountZero() {
        val idx = GroupIndex.build(sample, { it.group }, emptyMap())
        assertEquals(0, idx.count("Nothing"))
        assertTrue(idx.channels("Nothing").isEmpty())
        val none = GroupIndex.build(emptyList<Ch>(), { it.group }, orders[1])
        assertTrue(none.groups.isEmpty())
        assertEquals(0, none.count("News"))
    }

    @Test fun aChannelWithoutAGroupIsKeptInTheEmptyNamedGroup() {
        // Same as groupBy: the group is "", not dropped
        val idx = GroupIndex.build(sample, { it.group }, emptyMap())
        assertEquals(listOf(10), idx.channels("").map { it.id })
    }

    @Test fun sourceFilterEqualsTheOldFilter() {
        for (o in orders) {
            val all = oldProviderGroups(withDuplicates, o)
            val idx = GroupIndex.of(all)
            for (keys in listOf(setOf(0), setOf(1), setOf(0, 1), setOf(2), setOf(1, 2)))
                same(oldSourceFilter(all, keys), idx.forSources(keys) { it.src })
        }
    }

    @Test fun sourceFilterDropsGroupsWithoutAChannelOfThatSource() {
        val idx = GroupIndex.of(oldProviderGroups(sample, emptyMap()))
        val s1 = idx.forSources(setOf(1)) { it.src }
        assertFalse("Adult" in s1)          // only source 0
        assertFalse("" in s1)
        assertTrue("Music" in s1)           // only source 1
        assertTrue(idx.forSources(setOf(7) ) { it.src }.isEmpty())
    }

    @Test fun anEmptySourceSetMeansAllSourcesAndGivesTheSameMap() {
        val all = oldProviderGroups(sample, emptyMap())
        assertSame(all, GroupIndex.of(all).forSources(emptySet()) { it.src })
    }

    @Test fun aSourceSetIsComputedOnceAndHandedOutAgain() {
        val idx = GroupIndex.of(oldProviderGroups(sample, emptyMap()))
        var calls = 0
        val a = idx.forSources(setOf(0)) { calls++; it.src }
        val firstRunCalls = calls
        val b = idx.forSources(setOf(0)) { calls++; it.src }
        assertSame(a, b)
        assertEquals("no second pass", firstRunCalls, calls)
        // an equal set built another way is the same key
        assertSame(a, idx.forSources(HashSet(listOf(0))) { calls++; it.src })
        assertEquals(firstRunCalls, calls)
    }

    @Test fun onlyTheLastFewSourceSetsAreKept() {
        val idx = GroupIndex.of(oldProviderGroups(sample, emptyMap()))
        val first = idx.forSources(setOf(0)) { it.src }
        for (k in 1..GroupIndex.MAX_SOURCE_SETS) idx.forSources(setOf(10 + k)) { it.src }
        // the first one was pushed out: a new, equal map
        val again = idx.forSources(setOf(0)) { it.src }
        assertNotEquals(System.identityHashCode(first), System.identityHashCode(again))
        same(first, again)
    }

    @Test fun usingASetKeepsItAndEvictsTheLeastRecentOne() {
        val idx = GroupIndex.of(oldProviderGroups(sample, emptyMap()))
        val a = idx.forSources(setOf(0)) { it.src }
        idx.forSources(setOf(11)) { it.src }
        idx.forSources(setOf(12)) { it.src }
        assertSame(a, idx.forSources(setOf(0)) { it.src })   // touched again: now the most recent
        idx.forSources(setOf(13)) { it.src }                  // pushes out {11}, not {0}
        assertSame(a, idx.forSources(setOf(0)) { it.src })
    }

    @Test fun sourceFilteringDoesNotChangeTheIndexItself() {
        val all = oldProviderGroups(sample, orders[1])
        val idx = GroupIndex.of(all)
        idx.forSources(setOf(1)) { it.src }
        same(all, idx.groups)
        assertSame(all, idx.groups)
    }

    // --- identity key ---
    @Test fun identityKeyComparesObjectsNotContent() {
        val a = listOf(1, 2, 3)
        val b = listOf(1, 2, 3)
        assertEquals(IdentityKey(a), IdentityKey(a))
        assertEquals(IdentityKey(a).hashCode(), IdentityKey(a).hashCode())
        assertNotEquals(IdentityKey(a), IdentityKey(b))
    }

    // --- category column ---
    /** The category column before T-264, as written in LiveTab. */
    private class OldLayout(val orderKeys: List<String>, val moveKeys: List<String>, val names: List<String>)

    private fun oldLayout(
        genres: Map<String, Any?>, genresOn: Boolean, catFavs: List<String>, hidden: List<String>, groups: Map<String, Any?>,
        groupsAll: Map<String, Any?>, ownLists: List<String>, multi: Boolean, recs: Boolean, sort: (List<String>) -> List<String>
    ): OldLayout {
        val favCats = catFavs.filter { it in groups && it !in hidden }
        val genreKeys = LiveGenreLogic.visible(genres.keys, hidden, genresOn)
        val liveOrderKeys = (genreKeys + favCats + groups.keys.toList()).distinct()
        val liveMoveKeys = (liveOrderKeys + groupsAll.keys.toList()).distinct()
        val names = (if (multi) listOf(LIVE_PL) else emptyList()) + listOf(LIVE_HOME, LIVE_GUIDE, LIVE_SEARCH, LIVE_MULTI, FAV_CAT) + (if (recs) listOf(LIVE_REC) else emptyList()) + ownLists + listOf(LIVE_NEW_ROW, LIVE_ALL) + sort(liveOrderKeys).filter { it !in hidden }.map { if (it in groups) liveGroupKey(it) else it } + (if (hidden.any { it in groups || it in genres }) listOf(LIVE_HIDDEN) else emptyList())
        return OldLayout(liveOrderKeys, liveMoveKeys, names)
    }

    private val groupsAll: Map<String, List<Ch>> = oldProviderGroups(sample, emptyMap())
    private val genres: Map<String, List<Ch>> = linkedMapOf("sport" to listOf(sample[1]), "news" to listOf(sample[0]), "kids" to listOf(sample[3]))
    // a custom order that puts a genre row and a provider group in front, and ignores unknown names
    private val customSort: (List<String>) -> List<String> = { names ->
        val pref = listOf("Kids", "sport", "Music", "Gone")
        names.sortedBy { pref.indexOf(it).let { i -> if (i < 0) 99 else i } }
    }
    private val providerSort: (List<String>) -> List<String> = { it }

    private fun checkLayout(
        genresOn: Boolean, catFavs: List<String>, hidden: List<String>, groups: Map<String, Any?>, ownLists: List<String>,
        multi: Boolean, recs: Boolean, sort: (List<String>) -> List<String>
    ) {
        val old = oldLayout(genres, genresOn, catFavs, hidden, groups, groupsAll, ownLists, multi, recs, sort)
        val new = LiveCatLayoutLogic.build(genres.keys, genresOn, catFavs, hidden, groups, groupsAll.keys, ownLists, multi, recs, sort)
        assertEquals(old.orderKeys, new.orderKeys)
        assertEquals(old.moveKeys, new.moveKeys)
        assertEquals(old.names, new.names)
        assertEquals(LIVE_HIDDEN in old.names, new.anyHiddenShown)
    }

    @Test fun layoutEqualsTheOldColumnInEveryCombination() {
        val filtered = GroupIndex.of(groupsAll).forSources(setOf(1)) { it.src }   // a source filter drops groups
        for (groups in listOf<Map<String, Any?>>(groupsAll, filtered, emptyMap()))
            for (genresOn in listOf(true, false))
                for (hidden in listOf(emptyList(), listOf("Sport"), listOf("sport", "Kids"), listOf("Gone"), listOf("Sport", "Sport")))
                    for (favs in listOf(emptyList(), listOf("Kids", "Movies"), listOf("Adult", "Kids", "Kids"), listOf("Sport")))
                        for (own in listOf(emptyList(), listOf("L:1", "L:2")))
                            for (multi in listOf(true, false)) for (recs in listOf(true, false)) for (sort in listOf(providerSort, customSort))
                                checkLayout(genresOn, favs, hidden, groups, own, multi, recs, sort)
    }

    @Test fun hiddenCategoriesLeaveTheColumnButStayInTheMoveOrder() {
        val l = LiveCatLayoutLogic.build(genres.keys, true, emptyList(), listOf("Sport", "sport"), groupsAll, groupsAll.keys, emptyList(), false, false, providerSort)
        assertFalse("Sport" in l.names)
        assertFalse("sport" in l.names)
        assertTrue(LIVE_HIDDEN in l.names)
        assertEquals(LIVE_HIDDEN, l.names.last())
        // a move saves the whole order: the hidden group is still in it
        assertTrue("Sport" in l.moveKeys)
        // the hidden genre row is not in the move keys of this list when it is hidden (as before: genre rows come from the visible ones)
        assertFalse("sport" in l.orderKeys)
    }

    @Test fun favouriteCategoriesComeAfterGenreRowsAndAreNotRepeated() {
        val l = LiveCatLayoutLogic.build(genres.keys, true, listOf("Kids", "Movies"), emptyList(), groupsAll, groupsAll.keys, emptyList(), false, false, providerSort)
        assertEquals(listOf("sport", "news", "kids", "Kids", "Movies"), l.orderKeys.take(5))
        assertEquals(l.orderKeys.size, l.orderKeys.toSet().size)
    }

    @Test fun groupsOfOtherSourcesStayInTheMoveKeys() {
        val filtered = GroupIndex.of(groupsAll).forSources(setOf(1)) { it.src }
        assertFalse("Adult" in filtered)
        val l = LiveCatLayoutLogic.build(genres.keys, true, emptyList(), emptyList(), filtered, groupsAll.keys, emptyList(), false, false, providerSort)
        assertFalse("Adult" in l.names)
        assertTrue("Adult" in l.moveKeys)
    }

    @Test fun providerNamesThatLookLikeReservedKeysAreEscaped() {
        val groups = mapOf("ALL" to null, "HOME" to null, "NEW" to null, "REC" to null, "PL" to null, "HIDDEN" to null, "GEN:news" to null, "L:1" to null, "#FAV" to null, "News" to null)
        val l = LiveCatLayoutLogic.build(emptySet(), false, emptyList(), emptyList(), groups, groups.keys, listOf("L:2"), true, true, { it }, true)
        assertEquals("no duplicate row keys", l.names.size, l.names.toSet().size)
        for (raw in groups.keys) assertTrue(raw, liveGroupKey(raw) in l.names)
        assertEquals(groups.keys.toList(), l.orderKeys)   // raw names stay for CatOrder, HiddenCats and CatFavs
        assertEquals("#G:ALL", liveGroupKey("ALL"))   // the plain name is the old key of the internal row
        // the remembered row of a provider category stays that category, whatever its name is
        for (raw in groups.keys + listOf("GUIDE", "SEARCH", "MULTI")) assertEquals(raw, liveGroupName(liveSelFromOld(liveGroupKey(raw))))
        assertEquals("#G:#ALL", liveGroupKey("#ALL"))
        assertEquals("#G:#FAV", liveGroupKey("#FAV"))
        assertEquals("GEN:news", liveGroupName(liveGroupKey("GEN:news")))
        assertTrue(liveIsGroupKey(liveGroupKey("L:1")))
        assertFalse(liveIsGroupKey(LIVE_ALL))
        assertFalse(liveIsGroupKey(LIVE_NEW_ROW))
        assertFalse(liveIsGroupKey("L:2"))
        assertFalse(liveIsGroupKey("GEN:sport"))
        assertFalse(liveIsGroupKey(FAV_CAT))
        assertEquals(LIVE_ALL, liveSelFromOld("ALL"))
        assertEquals("News", liveSelFromOld("News"))
    }

    @Test fun aGenreRowAndAProviderGroupWithTheSameNameBothStay() {
        val l = LiveCatLayoutLogic.build(listOf("GEN:news"), true, emptyList(), emptyList(), mapOf("GEN:news" to null), listOf("GEN:news"), emptyList(), false, false, { it })
        assertTrue("GEN:news" in l.names)
        assertTrue(liveGroupKey("GEN:news") in l.names)
        assertEquals(l.names.size, l.names.toSet().size)
    }
}
