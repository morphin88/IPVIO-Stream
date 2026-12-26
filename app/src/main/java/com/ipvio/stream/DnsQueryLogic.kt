package com.ipvio.stream

import java.util.concurrent.ConcurrentHashMap

/**
 * T-544: the two questions of one lookup, A (IPv4) and AAAA (IPv6), and what is kept when the second one fails. No Android imports.
 * A server that answers A but not AAAA (time-out) is taken at its A answer. Its AAAA question is then left out for [PAUSE_MS],
 * so that not every new name waits for the time-out. [ask] sends one question; it returns null for a reply without
 * addresses and throws when no reply comes.
 */
class DnsQueryLogic(
    private val now: () -> Long = System::currentTimeMillis,
    private val ask: (server: String, host: String, type: Int) -> DnsLogic.Answer?,
) {
    /** Server to the time until which its AAAA question is left out. */
    private val pause = ConcurrentHashMap<String, Long>()

    fun clear() = pause.clear()

    /** The addresses of [host], IPv4 first; null when there are none. Throws when the A question gets no reply: the server is not reachable. */
    fun query(server: String, host: String): DnsLogic.Answer? {
        val a = ask(server, host, DnsLogic.TYPE_A) ?: return ask(server, host, DnsLogic.TYPE_AAAA)   // only IPv6 can help: always asked
        val left = (pause[server] ?: 0L) - now()
        if (left in 1..PAUSE_MS) return short(a)      // the upper limit: the clock of the device was set back
        val aaaa = try {
            ask(server, host, DnsLogic.TYPE_AAAA).also { pause.remove(server) }
        } catch (e: Exception) {
            pause[server] = now() + PAUSE_MS
            return short(a)
        }
        return if (aaaa == null) a else DnsLogic.Answer(a.addresses + aaaa.addresses, minOf(a.ttlSec, aaaa.ttlSec))
    }

    /** Without the IPv6 half the answer is kept no longer than the pause, so the IPv6 addresses come back soon. */
    private fun short(a: DnsLogic.Answer) = DnsLogic.Answer(a.addresses, minOf(a.ttlSec, (PAUSE_MS / 1000).toInt()))

    companion object {
        const val PAUSE_MS = 5 * 60_000L
    }
}
