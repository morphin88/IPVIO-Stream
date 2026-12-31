package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** T-721 (B-1127): the drawn profile pictures, and the texts of T-720 and T-721. */
class ProfilePicLogicTest {
    @Test fun storedNumbersKeepTheirPicture() {
        // Only append: the position is stored
        assertEquals(
            listOf("Katze", "Hund", "Fuchs", "Panda", "Bär", "Eule", "Frosch", "Pinguin", "Roboter", "Gespenst", "Außerirdischer", "Rakete"),
            ProfilePicLogic.PICS.take(12).map { it.name }
        )
        assertEquals("Katze", ProfilePicLogic.pic(1)?.name)
        for (bad in listOf(-1, 0, ProfilePicLogic.PICS.size + 1, 999)) { assertEquals(ProfilePicLogic.NONE, ProfilePicLogic.valid(bad)); assertNull(ProfilePicLogic.pic(bad)) }
    }

    @Test fun everyShapeIsCompleteAndInsideThePicture() = ProfilePicLogic.PICS.forEach { p ->
        assertTrue(p.name, p.shapes.isNotEmpty())
        for (s in p.shapes) {
            val n = s.n
            when (s.kind) {
                ProfilePicLogic.Kind.POLY -> { assertTrue(p.name, n.size >= 6 && n.size % 2 == 0); assertTrue(p.name, n.all { it in 0f..100f }) }
                ProfilePicLogic.Kind.OVAL -> assertEquals(p.name, 4, n.size)
                ProfilePicLogic.Kind.ARC -> assertEquals(p.name, 7, n.size)
            }
            if (s.kind != ProfilePicLogic.Kind.POLY) assertTrue(p.name, n[0] - n[2] >= 0 && n[0] + n[2] <= 100 && n[1] - n[3] >= 0 && n[1] + n[3] <= 100)
        }
    }

    @Test fun everyTextHasAllLanguages() {
        val rows = DictT720.lineSequence().filter { it.isNotBlank() }.map { it.split("¦") }.toList()
        rows.forEach { r ->
            assertEquals("row: " + r[0], I18nCore.CODES.size, r.size)
            assertTrue("empty text in row: " + r[0], r.all { it.isNotBlank() })
        }
        val keys = rows.map { it[0] }.toSet()
        ProfilePicLogic.PICS.forEach { assertTrue(it.name, it.name in keys) }
        assertTrue(ColourKeyLogic.Action.INCOGNITO.de in keys)
    }
}
