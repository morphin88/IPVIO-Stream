package com.ipvio.stream

import java.security.SecureRandom

/**
 * T-648: the phone page of `POST /send` stays open and moves to the content choice (`/choose`) of the TV. No Android imports.
 *
 * One handover exists at a time, for the load the phone itself started:
 * 1. [start] when the playlist is accepted: the phone page gets a random ticket.
 * 2. [offer] when the TV asks for the content of that very playlist: port and code of the choice server.
 * 3. [poll] by the phone page with its ticket: the address is given out once.
 * It ends with [withdraw] (the question is closed), [finish] (the load is over), [clear] or after [ttlMs].
 * All calls are synchronized: the phone server threads and the main thread use it.
 */
class PhoneHandover(
    private val ttlMs: Long = TTL_MS,
    private val clock: () -> Long = System::currentTimeMillis,
    private val newTicket: () -> String = ::randomTicket
) {
    /** What the phone page is told. */
    sealed class Answer {
        /** The TV has not asked yet: ask again. */
        object Wait : Answer()
        /** The content choice is served on [port] and needs [code]. */
        data class Go(val port: Int, val code: String) : Answer()
        /** Nothing to wait for: the page says to look at the TV. */
        object Tv : Answer()
    }

    private class Entry(val ticket: String, val url: String, val at: Long) {
        var port = 0
        var code = ""
        var delivered = false
        var over = false
    }

    private var entry: Entry? = null

    private fun live(e: Entry) = !e.over && clock() - e.at < ttlMs

    /** A playlist with the (normalized) address [url] came from the phone. Replaces an earlier handover; returns its ticket. */
    @Synchronized fun start(url: String): String = newTicket().also { entry = Entry(it, url, clock()) }

    /** Ticket of the handover for [url], or null. */
    @Synchronized fun ticketFor(url: String): String? = entry?.takeIf { it.url == url && live(it) }?.ticket

    /** True while [ticket] is the latest handover (also after its end: the page then still gets "look at the TV"). */
    @Synchronized fun knows(ticket: String?): Boolean = ticket != null && ticket == entry?.ticket

    /** The TV asks for the content of [url]; false = no phone waits for this playlist. */
    @Synchronized fun offer(url: String?, port: Int, code: String): Boolean {
        val e = entry ?: return false
        if (url != e.url || !live(e) || e.port != 0) return false
        e.port = port
        e.code = code
        return true
    }

    /** The choice server on [port] stops (answered or cancelled). */
    @Synchronized fun withdraw(port: Int) { entry?.takeIf { it.port == port }?.over = true }

    /** The load of the handover [ticket] is over (done, failed, cancelled). A newer handover is not touched. */
    @Synchronized fun finish(ticket: String?) { entry?.takeIf { it.ticket == ticket }?.over = true }

    @Synchronized fun clear() { entry = null }

    /** True when the phone was sent to the choice server on [port]. */
    @Synchronized fun delivered(port: Int): Boolean = entry?.let { it.delivered && it.port == port } == true

    @Synchronized fun poll(ticket: String?): Answer {
        val e = entry ?: return Answer.Tv
        if (ticket != e.ticket || !live(e) || e.delivered) return Answer.Tv
        if (e.port == 0) return Answer.Wait
        e.delivered = true
        return Answer.Go(e.port, e.code)
    }

    companion object {
        /** How long a phone page waits for the question; a very large list is downloaded within this time. */
        const val TTL_MS = 15 * 60_000L

        /** The handover of the running app: the "Add playlist" screen fills it, the content choice offers into it. */
        val shared = PhoneHandover()

        private fun randomTicket(): String {
            val b = ByteArray(16)
            SecureRandom().nextBytes(b)
            return b.joinToString("") { "%02x".format(it) }
        }

        /** Body of `GET /send/status`. */
        fun json(a: Answer): String = when (a) {
            Answer.Wait -> "{\"s\":\"wait\"}"
            is Answer.Go -> "{\"s\":\"go\",\"port\":${a.port},\"code\":\"${a.code.filter { it.isDigit() }}\"}"
            Answer.Tv -> "{\"s\":\"tv\"}"
        }

        /** Polls in a row without an answer after which the page gives up (the TV's server stops when the load is done). */
        const val MAX_MISSES = 5

        /**
         * The page after `POST /send`: the playlist loads; the script asks `/send/status` every two seconds and opens `/choose`
         * on the port the TV names (same host as this page). [loading] and [hint] are shown while waiting, [done] afterwards.
         * [code] is digits only and [ticket] hex only, so both are safe inside the script.
         */
        fun page(langCode: String, loading: String, hint: String, done: String, code: String, ticket: String): String {
            val c = code.filter { it.isDigit() }
            val t = ticket.filter { it.isLetterOrDigit() }
            val polls = TTL_MS / 2000 + 30
            return """<!doctype html><html lang="$langCode"><head><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1"><title>IPVIO Stream</title></head>
<body style="font-family:system-ui,sans-serif;background:#0B0F19;color:#fff;padding:24px;max-width:560px">
<div id="w" role="status"><h2>$loading</h2><p style="color:#9aa4b8">$hint</p></div><h2 id="d" hidden>$done</h2>
<script>(function(){var n=0,miss=0;
function tv(){document.getElementById('w').hidden=true;document.getElementById('d').hidden=false}
function again(){if(++n>$polls){tv()}else{setTimeout(ask,2000)}}
function ask(){var stop=window.AbortController?new AbortController():null,tm=setTimeout(function(){if(stop)stop.abort()},8000);
fetch('/send/status?code=$c&t=$t',{cache:'no-store',signal:stop?stop.signal:undefined})
.then(function(r){if(r.status===429)return {s:'wait'};if(!r.ok)return {s:'tv'};return r.json()})
.then(function(j){clearTimeout(tm);miss=0;
if(j.s==='go'){location.replace(location.protocol+'//'+location.hostname+':'+j.port+'/choose?code='+j.code)}else if(j.s==='wait'){again()}else{tv()}})
.catch(function(){clearTimeout(tm);if(++miss>=$MAX_MISSES){tv()}else{again()}})}
ask()})();</script></body></html>"""
        }
    }
}
