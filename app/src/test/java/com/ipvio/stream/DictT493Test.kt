package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** T-493: the autostart guide and the Google Drive note, in all sixteen languages. */
class DictT493Test {
    private fun rows(block: String) = block.lineSequence().filter { it.isNotBlank() }.map { it.split("¦") }.toList()
    private val main = rows(DictT493)
    private val columns = listOf(DictT493Nl, DictT493Ar, DictT493Pl, DictT493Zh, DictT493Pt, DictT493He, DictT493Uk)

    @Test fun everyLanguageHasEveryRow() {
        assertEquals(16, I18nCore.CODES.size)
        main.forEach { r -> assertEquals("row: " + r[0], 9, r.size); assertTrue(r.all { it.isNotBlank() }) }
        columns.forEach { block ->
            assertEquals(main.map { it[0] }, rows(block).map { it[0] })
            rows(block).forEach { r -> assertEquals(2, r.size); assertTrue(r[1].isNotBlank()) }
        }
    }

    @Test fun theTextsOfTheCodeHaveARow() {
        val keys = main.map { it[0].replace("\\n", "\n") }
        assertTrue(BackupFlowLogic.DRIVE_NOT_SET_UP in keys)
        assertTrue(BackupFlowLogic.DRIVE_NOT_SET_UP_NO_FILE in keys)
    }
}
