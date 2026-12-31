package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** T-731 (B-1143): what a content choice hides is counted and named, and an old choice does not apply to a playlist added anew. */
class ContentLeftOutTest {
    private val text = """
        #EXTM3U
        #EXTINF:-1 group-title="DE | Sport",Sky Sport 1
        http://h/live/u/p/2.ts
        #EXTINF:-1 group-title="EN | Sport",Sky Sports Main Event
        http://h/live/u/p/3.ts
        #EXTINF:-1 group-title="DE | Filme",Film (2020)
        http://h/movie/u/p/4.mp4
        #EXTINF:-1 group-title="DE | Filme",Film (2021)
        http://h/movie/u/p/5.mp4
    """.trimIndent()

    @Test fun entriesLeftOutAreCountedApartFromLanguageAndMode() {
        val cut = CategoryCut.register(setOf("DE | Filme"))!!
        val p = M3uParser.parseStream(text.reader(), hidden = setOf("en", cut))
        assertEquals(listOf(4, 2, 1, 0), p.report.let { listOf(it.entries, it.leftOut, it.hiddenLang, it.hiddenMode) })
        assertEquals(1, p.items.size)
    }

    @Test fun theLogNamesTheChoiceFirst() {
        val line = LoadReportLogic.line("h", ParseReport(62430, 374, 72, 0, 6, 59214), 2758, 6, 6, 2770, 2770, listOf("ar"))
        assertTrue(line, "left out: 59214 by the content choice of the playlist, 374 divider lines, 72 by the language filter (ar)" in line)
    }

    @Test fun aChoiceIsOldOnlyWhenThePlaylistIsAddedAnew() {
        assertTrue(ContentChoiceLogic.isOld(save = true, resumed = false, listed = false, unfinished = false))
        assertFalse("reload", ContentChoiceLogic.isOld(save = false, resumed = false, listed = false, unfinished = false))
        assertFalse("continued", ContentChoiceLogic.isOld(save = true, resumed = true, listed = false, unfinished = false))
        assertFalse("already in the list", ContentChoiceLogic.isOld(save = true, resumed = false, listed = true, unfinished = false))
        assertFalse("second try, already answered", ContentChoiceLogic.isOld(save = true, resumed = false, listed = false, unfinished = true))
    }

    @Test fun textsHaveAllLanguages() {
        val rows = DictT731.lineSequence().filter { it.isNotBlank() }.map { it.split("\u00A6") }.toList()
        assertEquals(listOf(CUT_ENTRIES, CUT_CATEGORIES), rows.map { it[0] })
        rows.forEach { r ->
            assertEquals(I18nCore.CODES.size, r.size)
            assertTrue(r[0], r.all { "{#0}" in it })
        }
    }
}
