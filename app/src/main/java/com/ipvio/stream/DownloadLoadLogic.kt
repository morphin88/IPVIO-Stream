package com.ipvio.stream

/** T-476: what the app knows about the stored downloads once the engine has read them. Pure logic without Android imports. */
object DownloadLoadLogic {
    /**
     * Progress per download id after a start: [engine] = id and progress of every download the engine lists, [finishedListed]
     * = ids of the app's own list of finished downloads whose files are there. What the engine says wins.
     */
    fun progressAfterLoad(engine: List<Pair<String, Int>>, finishedListed: List<String>): Map<String, Int> =
        finishedListed.associateWith { DownloadStore.DONE } + engine
}
