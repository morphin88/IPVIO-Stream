package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** T-180: the installer text is translated into every language of the app, and the key matches the one the code uses. */
class DictT180Test {
    private fun rows(block: String) = block.lineSequence().filter { it.isNotBlank() }.map { it.split("¦") }.toList()
    private val columns = listOf(DictT180Nl, DictT180Ar, DictT180Pl, DictT180Zh, DictT180Pt, DictT180He)

    @Test
    fun mainRowHasAllNineLanguages() {
        rows(DictT180).forEach { r ->
            assertEquals(9, r.size)
            assertTrue(r.all { it.isNotBlank() })
        }
    }

    @Test
    fun columnRowsHaveTheSameKeyAndOneTranslation() {
        val key = UpdateLogic.installStatus(UpdateLogic.InstallResult.LAUNCH_FAILED)
        assertEquals(key, rows(DictT180)[0][0])
        columns.forEach { b -> rows(b).forEach { r -> assertEquals(key, r[0]); assertEquals(2, r.size); assertTrue(r[1].isNotBlank()) } }
    }
}
