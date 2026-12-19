package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** T-234: the screen line in Settings > Diagnostics (with the density value) is translated into every language. */
class DictT234Test {
    private fun keys(block: String) = block.lineSequence().filter { it.contains('¦') }.map { it.substringBefore('¦') }.toList()

    private val line = "1920 × 1080 dp · Dichte 2.00"

    @Test
    fun everyLanguageHasEveryRow() {
        val main = keys(DictT234)
        assertEquals(1, main.size)
        for (l in DictT234.lineSequence().filter { it.contains('¦') }) assertEquals(l.substringBefore('¦'), 9, l.split('¦').size)
        for (col in listOf(DictT234Nl, DictT234Ar, DictT234Pl, DictT234Zh, DictT234Pt, DictT234He, DictT234Uk)) assertEquals(main, keys(col))
    }

    @Test
    fun olderRowAloneLeavesTheLineGerman() {
        // The bug T-234 fixes: the row without the value does not match the line the code builds
        val p = Regex("""^\{0\} × \{1\} dp · Dichte¦""")
        val older = DictD.lineSequence().first { p.containsMatchIn(it) }.substringBefore('¦')
        val re = Regex("^" + Regex.escape(older).replace("\\{0\\}", "\\E(.+?)\\Q").replace("\\{1\\}", "\\E(.+?)\\Q") + "$")
        assertTrue(!re.matches(line))
    }

    @Test
    fun densityLineIsTranslated() {
        // DictD holds the older row "{0} × {1} dp · Dichte" (without the value); both are registered in the app
        I18nCore.load(DictD, DictT234)
        for ((code, col) in listOf("nl" to DictT234Nl, "ar" to DictT234Ar, "pl" to DictT234Pl, "zh" to DictT234Zh, "pt" to DictT234Pt, "he" to DictT234He, "uk" to DictT234Uk))
            I18nCore.loadColumn(I18nCore.CODES.indexOf(code), col)
        assertEquals("1920 × 1080 dp · density 2.00", I18nCore.translate(line, 1))
        for (li in 1 until I18nCore.CODES.size) {
            val t = I18nCore.translate(line, li)
            assertTrue(I18nCore.CODES[li], t.contains("2.00") && t.contains("1920 × 1080 dp"))
            assertNotEquals(I18nCore.CODES[li], line, t)
        }
    }
}
