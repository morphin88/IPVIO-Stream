package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/** T-688: the rules of the Kids profile: who is asked for which PIN, the start, the restore and the search. */
class KidsLogicTest {
    private val kids = setOf(2)

    private fun steps(
        from: Int, to: Int, pins: Set<Int> = setOf(0), locked: Boolean = false, atStart: Boolean = false, strict: Boolean = false,
        marked: Set<Int> = kids
    ) = KidsLogic.pinsToSwitch(from, to, marked, locked, { it in pins }, atStart, strict)

    @Test fun choosingAKidsProfileNeedsNoPin() {
        assertEquals(emptyList<Int>(), steps(0, 2))
        assertEquals(emptyList<Int>(), steps(0, 2, locked = true))
        assertEquals(emptyList<Int>(), steps(2, 2, atStart = true, strict = true, pins = setOf(0, 2)))
    }

    @Test fun leavingAsksForTheMainPin() {
        assertEquals(listOf(0), steps(2, 0))
        assertEquals(listOf(0), steps(2, 1))
        assertEquals(listOf(0, 1), steps(2, 1, pins = setOf(0, 1)))
        assertEquals(listOf(0), steps(2, 3, marked = setOf(2, 3)))
    }

    @Test fun withoutAMainPinThereIsNoLock() {
        assertEquals(emptyList<Int>(), steps(2, 0, pins = emptySet()))
        assertEquals(listOf(1), steps(2, 1, pins = setOf(1)))
    }

    @Test fun otherProfilesBehaveAsBefore() {
        assertEquals(emptyList<Int>(), steps(0, 0, atStart = true))
        assertEquals(emptyList<Int>(), steps(0, 1, pins = setOf(0), marked = emptySet()))
        assertEquals(listOf(1, 0), steps(1, 0, pins = setOf(0, 1), locked = true))
    }

    @Test fun strictStartAlsoAsksTheProfileUsedLast() {
        assertEquals(listOf(0), steps(0, 0, atStart = true, strict = true))
        assertEquals(emptyList<Int>(), steps(0, 0, atStart = false, strict = true))
        assertEquals(emptyList<Int>(), steps(1, 1, atStart = true, strict = true))
    }

    @Test fun theStartScreen() {
        assertTrue(KidsLogic.showPicker(2, ask = true, strict = false, activeHasPin = false))
        assertFalse(KidsLogic.showPicker(1, ask = true, strict = false, activeHasPin = false))
        assertFalse(KidsLogic.showPicker(2, ask = false, strict = false, activeHasPin = true))
        assertTrue(KidsLogic.showPicker(1, ask = false, strict = true, activeHasPin = true))
    }

    @Test fun theMainProfileIsNeverAKidsProfile() {
        assertEquals(setOf(2), KidsLogic.ids("0,2,9", listOf(0, 1, 2)))
        assertEquals(emptySet<Int>(), KidsLogic.ids(null, listOf(0, 1)))
        assertEquals("2,3", KidsLogic.encode(setOf(3, 2)))
    }

    @Test fun aRestoreNeverEntersAKidsProfile() {
        assertEquals(0, KidsLogic.activeAfterRestore(before = 0, restored = 2, restoredKids = kids))
        assertEquals(1, KidsLogic.activeAfterRestore(before = 0, restored = 1, restoredKids = kids))
        assertEquals(2, KidsLogic.activeAfterRestore(before = 2, restored = 2, restoredKids = kids))
    }

    @Test fun pickedChannels() {
        assertEquals(listOf("a", "b"), KidsLogic.liveIds("a\nb\n\na"))
        assertEquals("a\nb", KidsLogic.encodeLive(listOf("a", "b", "a", "")))
        assertEquals(emptyList<String>(), KidsLogic.liveIds(null))
    }

    @Test fun searchFindsOnlyAllowedTitles() {
        val allowed = listOf("Paddington", "Frozen")
        assertEquals(listOf("Paddington"), KidsLogic.search(allowed, " padd ", { it }))
        assertEquals(emptyList<String>(), KidsLogic.search(allowed, "Alien", { it }))
        assertEquals(emptyList<String>(), KidsLogic.search(allowed, "  ", { it }))
    }

    /** The new file of the Kids profile is cleared with the profile and travels in every backup. */
    @Test fun theNewFileIsScopedAndInTheBackup() {
        val dir = listOf("src/main/java/com/ipvio/stream", "app/src/main/java/com/ipvio/stream").map(::File).first { it.isDirectory }
        fun list(file: String, start: String) = File(dir, file).readText().substringAfter(start).substringBefore("\n    )")
        assertTrue(list("Profiles.kt", "val SCOPED = listOf(").contains("\"ipvio_kidslive\""))
        assertTrue(list("Backup.kt", "private val NAMES = listOf(").contains("\"ipvio_kidslive\""))
        assertEquals("b", BackupCheckLogic.typeOf("ipvio_profiles", "strict"))
        assertEquals("s", BackupCheckLogic.typeOf("ipvio_profiles", "kids"))
        assertTrue(SyncLogic.travels("ipvio_kidslive_p2"))
    }
}
