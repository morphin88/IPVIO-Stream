package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/**
 * T-358: the Categories page in database mode with a Stalker portal. The database holds only the first portal page of
 * each category (14 titles); further titles arrive later in memory ([StalkerMore]). Count and preview must include them.
 */
class CatStalkerLogicTest {
    private val o = CatStalkerLogic

    @Test
    fun `database count is raised to the portal total while the category is not fully loaded`() {
        assertEquals(43, o.count(db = 14, portalTotal = 43, added = 0, loaded = 14))
    }

    @Test
    fun `database count adds the titles loaded later once the portal total is gone`() {
        // fully loaded: StalkerMore forgets the total, the database still says 14, 29 more arrived in memory
        assertEquals(43, o.count(db = 14, portalTotal = null, added = 29, loaded = 14))
    }

    @Test
    fun `database count never shows less than the database itself`() {
        assertEquals(20, o.count(db = 20, portalTotal = 12, added = 0, loaded = 20))
    }

    @Test
    fun `without database the old order is kept - portal total, then loaded size`() {
        assertEquals(43, o.count(db = null, portalTotal = 43, added = 5, loaded = 19))
        assertEquals(19, o.count(db = null, portalTotal = null, added = 5, loaded = 19))
    }

    @Test
    fun `preview without database result stays null so the in-memory preview is used`() {
        assertNull(o.preview(null, listOf("x"), 40) { it })
    }

    @Test
    fun `preview keeps the database cards first and appends the titles loaded later`() {
        // added is kept newest portion first; the old path showed them after the first page, oldest portion first
        val db = listOf("a3", "a2", "a1")
        val added = listOf("c1", "c2", "b1", "b2")
        assertEquals(listOf("a3", "a2", "a1", "b2", "b1", "c2", "c1"), o.preview(db, added, 40) { it })
    }

    @Test
    fun `preview drops titles already in the database and stops at the limit`() {
        val db = listOf("a2", "a1")
        val added = listOf("b3", "a1", "b2", "b1")
        assertEquals(listOf("a2", "a1", "b1"), o.preview(db, added, 3) { it })
    }

    @Test
    fun `preview without loaded titles is the database preview`() {
        assertEquals(listOf("a2", "a1"), o.preview(listOf("a2", "a1"), emptyList(), 40) { it })
    }
}
