package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** T-707 (B-1117): texts and manifest of planned recordings. */
class DictT707Test {
    private val rows = DictT707.lineSequence().filter { it.isNotBlank() }.map { it.split("¦") }.toList()

    @Test fun everyRowHasAllLanguages() {
        rows.forEach { r ->
            assertEquals("row: " + r[0], I18nCore.CODES.size, r.size)
            assertTrue("empty text in row: " + r[0], r.all { it.isNotBlank() })
        }
    }

    @Test fun theAlarmReceiverIsDeclaredAndTheListStaysOnTheDevice() {
        val dir = listOf("src/main/java/com/ipvio/stream", "app/src/main/java/com/ipvio/stream").map { java.io.File(it) }.first { it.isDirectory }
        val text = java.io.File(dir, "../../../../AndroidManifest.xml").readText()
        org.junit.Assert.assertFalse("ipvio_plannedrec" in java.io.File(dir, "Backup.kt").readText())
        assertTrue("android:name=\".PlannedRecordingReceiver\"" in text)
    }
}
