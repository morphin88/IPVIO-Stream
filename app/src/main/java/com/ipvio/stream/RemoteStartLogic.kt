package com.ipvio.stream

/** T-602: small rules of the phone remote, the VPN address and the downloaded update. No Android imports (`RemoteStartLogicTest`). */
object PlayRequestLogic {
    /**
     * How long a "Play" from the phone may wait until the TV takes it up. In front this is at once; an app in the background takes
     * it up only when it is opened again.
     */
    const val TAKE_UP_MS = 60_000L

    fun tooLate(waitedMs: Long): Boolean = waitedMs > TAKE_UP_MS
}

/**
 * The searches sent by the phone. While someone types, every pause sends the longer (or shortened) text: the pass for the older
 * text ends. A search for another text, for example from a second phone, is left alone.
 */
class SearchPasses {
    @Volatile private var newest = ""

    /** Starts the pass for [text]; the returned check is true once typing went on from it. */
    fun start(text: String): () -> Boolean {
        val mine = text.trim().lowercase()
        newest = mine
        return { overtaken(mine, newest) }
    }

    private fun overtaken(mine: String, now: String): Boolean =
        mine.isNotEmpty() && now.isNotEmpty() && mine != now && (now.startsWith(mine) || mine.startsWith(now))
}

/** The address for the QR codes: [found] = (point-to-point, address) in the order of the system. A tunnel only when nothing else is there. */
object LanAddressLogic {
    fun <T> pick(found: List<Pair<Boolean, T>>): T? = (found.firstOrNull { !it.first } ?: found.firstOrNull())?.second
}

/** A downloaded update is done with when the installed app has its version or a newer one. 0 = a version could not be read. */
object UpdateCacheLogic {
    fun done(downloaded: Long, installed: Long): Boolean = downloaded in 1..installed
}
