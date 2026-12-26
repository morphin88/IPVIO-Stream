package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Test

/** T-554: the entries of exactly one profile. */
class ProfileFilesLogicTest {
    private val keys = listOf(0, 1, 2, 10, 11, 12, 21, 101).flatMap { id ->
        val s = if (id == 0) "" else "_p$id"
        listOf("ipvio_lib$s/favs", "ipvio_lib$s/watch", "ipvio_catfavs$s/c", "ipvio_hist$s/ids", "ipvio_watch$s/e", "ipvio_eprog$s/*")
    }

    @Test
    fun logsOfOneProfileOnly() {
        for (id in listOf(1, 2, 10, 11, 12, 21, 101)) {
            val own = ProfileFilesLogic.liveLogKeys(keys, id)
            assertEquals(
                listOf("ipvio_lib_p$id/favs", "ipvio_lib_p$id/watch", "ipvio_catfavs_p$id/c", "ipvio_hist_p$id/ids", "ipvio_watch_p$id/e", "ipvio_eprog_p$id/*"),
                own
            )
        }
    }

    @Test
    fun nothingForTheMainProfileOrAnUnknownNumber() {
        for (id in listOf(0, -1, 3, 100)) assertEquals(emptyList<String>(), ProfileFilesLogic.liveLogKeys(keys, id))
    }

    @Test
    fun theNumberCountsInTheFileNameOnly() {
        assertEquals(emptyList<String>(), ProfileFilesLogic.liveLogKeys(listOf("ipvio_lib/x_p1", "x_p1", "", "/", "ipvio_p1_lib/favs"), 1))
    }

    @Test
    fun storedNumbers() {
        assertEquals(listOf(0), ProfileFilesLogic.ids(null))
        assertEquals(listOf(0), ProfileFilesLogic.ids(""))
        assertEquals(listOf(0, 1, 3), ProfileFilesLogic.ids("0, 1,x,3"))
    }
}
