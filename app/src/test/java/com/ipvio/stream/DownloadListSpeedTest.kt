package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertSame
import org.junit.Test

/** T484 (B-884, T-604): the download list reads the stored list once and compares rows by content. */
class DownloadListSpeedTest {
    private fun item(n: Int) = DoneListLogic.Item("id$n", "Title & $n\t", "http://x/$n.mkv?a=1&b=2", n * 1000L)

    @Test fun memoGivesWhatDecodingGives() {
        val memo = DoneListMemo()
        val one = DoneListLogic.encode(listOf(item(1)))
        val two = DoneListLogic.encode(listOf(item(1), item(2)))
        for (text in listOf(null, "", one, one, two, "broken", one, null)) assertEquals(DoneListLogic.decode(text), memo.decode(text))
    }

    @Test fun sameTextIsDecodedOnce() {
        val memo = DoneListMemo()
        val text = DoneListLogic.encode(listOf(item(1), item(2)))
        assertSame(memo.decode(text), memo.decode(String(text.toCharArray())))
    }

    private fun row(percent: Int = 10, bytes: Long = 5, state: Int = 2, missing: Boolean = false) =
        DownloadStore.Entry("id", "Title", state, bytes, "http://x/1.mkv", percent, missing)

    @Test fun rowsAreEqualOnlyWithTheSameContent() {
        assertEquals(row(), row())
        for (other in listOf(row(percent = 11), row(bytes = 6), row(state = 3), row(missing = true))) assertNotEquals(row(), other)
    }
}
