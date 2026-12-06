package com.ipvio.stream

import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class StalkerEpgTest {
    @Test fun channelNumberFromTheCommand() {
        assertEquals("1234", StalkerLogic.channelId("ffrt http://localhost/ch/1234_"))
        assertEquals("7", StalkerLogic.channelId("http://h/ch/7"))
        assertNull(StalkerLogic.channelId("http://h/live/abc.ts"))
    }

    @Test fun readsShowsFromAListAndFromAnObject() {
        val a = JSONArray("""[{"name":"News","descr":"d","start_timestamp":"2000","stop_timestamp":"3000"},{"name":"Film","start_timestamp":1000,"stop_timestamp":2000}]""")
        val l = StalkerLogic.epgEntries(a)
        assertEquals(listOf("Film", "News"), l.map { it.title })
        assertEquals(2000L, l[1].start)
        assertEquals(l, StalkerLogic.epgEntries(JSONObject().put("data", a)))
    }

    @Test fun badEntriesAreSkipped() {
        assertEquals(0, StalkerLogic.epgEntries(JSONArray("""[{"name":"","start_timestamp":1,"stop_timestamp":2},{"name":"x","start_timestamp":5,"stop_timestamp":5},{}]""")).size)
        assertEquals(0, StalkerLogic.epgEntries(null).size)
        assertEquals(0, StalkerLogic.epgEntries("text").size)
    }
}
