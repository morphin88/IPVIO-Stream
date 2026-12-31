package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** T-674: the text of a possibly used-up connection limit in every language. */
class DictT674Test {
    private val rows = DictT674.lineSequence().filter { it.isNotBlank() }.map { it.split("¦") }.toList()

    @Test fun everyRowHasAllLanguagesAndMatchesTheText() {
        assertEquals(1, rows.size)
        assertEquals(LiveRecoverLogic.MSG_IN_USE, rows[0][0])
        assertEquals(I18nCore.CODES.size, rows[0].size)
        assertTrue(rows[0].all { it.isNotBlank() })
    }
}
