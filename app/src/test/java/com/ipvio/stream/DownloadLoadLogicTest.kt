package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Test

/** T-476: stored downloads are known right after the engine has read them (menu, buttons, Downloads page). */
class DownloadLoadLogicTest {
    @Test fun runningPausedAndFailedDownloadsAreKnownAfterAStart() = assertEquals(
        mapOf("vod:a" to 40, "vod:b" to 0, "vod:c" to DownloadStore.FAILED),
        DownloadLoadLogic.progressAfterLoad(listOf("vod:a" to 40, "vod:b" to 0, "vod:c" to DownloadStore.FAILED), emptyList())
    )

    @Test fun finishedDownloadsOfTheOwnListAreKnown() =
        assertEquals(mapOf("vod:a" to DownloadStore.DONE), DownloadLoadLogic.progressAfterLoad(emptyList(), listOf("vod:a")))

    @Test fun theEngineWins() =
        assertEquals(mapOf("vod:a" to 7), DownloadLoadLogic.progressAfterLoad(listOf("vod:a" to 7), listOf("vod:a")))

    @Test fun nothingStoredStaysEmpty() = assertEquals(emptyMap<String, Int>(), DownloadLoadLogic.progressAfterLoad(emptyList(), emptyList()))
}
