package com.ipvio.stream

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/**
 * T-543 (#504): the address a Stalker portal gives for a channel or title is valid only briefly. The player fetched it once and
 * every automatic reconnect asked the same address again, up to 50 times for a live channel. Now each round of a reconnect
 * first asks the portal for a new one. Pure logic (no Android), covered by PortalRetryLogicTest.
 */
object PortalRetryLogic {
    /** What the player reads from: the server itself, its own live buffer, or a buffer a recording reads from as well. */
    enum class Buffer { NONE, OWN, SHARED }

    /**
     * Whether round [round] (1 = first) of an automatic reconnect asks the portal for a new address first. Only for a [portal] item.
     * For the player a new address means a new buffer: the first round lets the old one reconnect by itself, so a short break keeps
     * what can be rewound. A recording keeps its one connection; a second one could end the first. Its buffer asks by itself
     * ([LiveTapLogic.asksPortal], T-546).
     */
    fun renew(portal: Boolean, buffer: Buffer, round: Int): Boolean = portal && when (buffer) {
        Buffer.NONE -> true
        Buffer.OWN -> round > 1
        Buffer.SHARED -> false
    }

    /** The address an error is judged by: for a portal item the one the portal gave ([resolved]), because the item itself has no real host. */
    fun judged(url: String, resolved: String): String = if (StalkerLogic.isItem(url)) resolved else url

    /** Whether [url] runs on the provider's own server ([StreamAccessLogic]). A portal item always does, whatever host the portal sends the player to. */
    fun ownProvider(url: String, sources: List<PlayerUaLogic.Source>): Boolean =
        StalkerLogic.isItem(url) || StreamAccessLogic.isProviderHost(StreamHeaderLogic.split(url).first, sources)
}

/** T-543: the request for a new portal address during a reconnect, one at a time. [resolve] is `StalkerApi.resolve`. */
class PortalRenewal(private val scope: CoroutineScope, private val resolve: suspend (String) -> String?) {
    private var job: Job? = null
    private var asked = ""
    private var wanted: () -> Boolean = { false }
    private var done: (String?) -> Unit = {}
    val running: Boolean get() = job?.isActive == true

    /**
     * Asks for a new address of [item] and hands it to [done]; null = the portal gave none. [done] is not called when [wanted] no longer
     * holds as the answer comes (the viewer has moved on, or the picture is back).
     *
     * A request for the same item that still runs is kept, because a second login can end the first one's session. Its answer then goes
     * to the caller that asked last: a stall can turn into an error while the portal is asked, and only the error is still wanted.
     * [restart] sends a new request anyway (a new network: the old one may hang until its time limit).
     */
    fun ask(item: String, restart: Boolean = false, wanted: () -> Boolean, done: (String?) -> Unit) {
        this.wanted = wanted; this.done = done
        if (running && asked == item && !restart) return
        job?.cancel()
        asked = item
        job = scope.launch {
            val url = try { resolve(item) } catch (e: CancellationException) { throw e } catch (e: Exception) { null }
            if (this@PortalRenewal.wanted()) this@PortalRenewal.done(url)
        }
    }

    fun cancel() { job?.cancel(); job = null }
}
