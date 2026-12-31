package com.ipvio.stream

import android.content.Context
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * T-684 (#558): runs [DeadRetryLogic] while the app is open and "Retry broken channels" is on ([DeadLinks.retry], off by default): it takes the marked channels from the loaded list (DeadLinks
 * stores only hashes of the addresses) and tries them with the identifier and headers the player would send.
 */
object DeadRetry {
    private val scope = CoroutineScope(SupervisorJob() + BgWork.io + BgWork.guard)
    private var job: Job? = null

    /** First look after the start (the list, covers and guide come first). */
    private const val START_DELAY_MS = 3 * 60_000L
    private const val LOOK_EVERY_MS = 15 * 60_000L
    /** How often a running try looks whether something needs the account now. */
    private const val WATCH_MS = 100L

    @Synchronized
    fun start(c: Context) {
        if (job?.isActive == true) return
        val ctx = c.applicationContext
        job = scope.launch {
            delay(START_DELAY_MS)
            while (true) {
                try { look(ctx) } catch (e: CancellationException) { throw e } catch (e: Exception) {
                    Diag.note("T-684 retry of broken channels stopped: ${e.javaClass.simpleName}")
                }
                delay(LOOK_EVERY_MS)
            }
        }
    }

    /** The switch is off, something uses the provider account, the app is not in front, or there is no internet. */
    private suspend fun blocked(c: Context): Boolean =
        !DeadLinks.retry || AppNav.playing || AppNav.smallPlayers.get() > 0 || !Reminders.foreground || DemoMode.active ||
            PlaylistStore.loading || StalkerFind.progress != null || !DeviceCaps.online(c) ||
            withContext(Dispatchers.Main) { LiveTimeshift.active || Recorder.active.any { it.running } || DownloadStore.downloading() }

    private suspend fun look(c: Context) {
        DeadLinks.init(c)
        if (!DeadLinks.retry) return
        val now = System.currentTimeMillis()
        val last = DeadLinks.retryRunAt(c)
        if (now - last < DeadRetryLogic.RUN_EVERY_MS && last <= now) return
        if (DeadLinks.count == 0 || blocked(c)) return
        val live = withContext(Dispatchers.Main) { PlaylistStore.unfilteredChannels() }
        val channels = DeadRetryLogic.candidates(
            live.asSequence().filter { it.kind == Kind.LIVE }.map { it.url }, DeadLinks.marked(), DeadLinks.triedAt(c), now,
        ) { StalkerLogic.isItem(it) || StreamHeaderLogic.clean(it).startsWith("http", ignoreCase = true) }
        if (channels.isEmpty()) return
        val result = try {
            DeadRetryLogic.run(
                channels, blocked = { blocked(c) }, probe = { probe(c, it.url) },
                revive = { DeadLinks.revive(c, it.url) }, tried = { DeadLinks.tried(c, it.url) },
            )
        } finally {
            // Also when the run ends early: channels that answered show again with "Hide broken titles" on
            DeadLinks.refreshShown()
        }
        if (result.end != DeadRetryLogic.End.INTERRUPTED) DeadLinks.setRetryRunAt(c, System.currentTimeMillis())
        Diag.note(DeadRetryLogic.logLine(result))
    }

    /** One try of the channel [url]; stopped as soon as [blocked] turns true. */
    private suspend fun probe(c: Context, url: String): DeadRetryLogic.Answer = coroutineScope {
        val client = Net.withTimeouts(8, 10)
        val probe = DeadRetryProbe(client)
        val work = async(Dispatchers.IO) {
            val address = if (StalkerLogic.isItem(url)) StalkerApi.resolve(c, url) ?: return@async DeadRetryLogic.Answer(false) else url
            val (clean, own) = StreamHeaderLogic.split(address)
            val sources = PlayerUaHttp.sources(c)
            val host = PlayerUaLogic.hostOf(clean)
            val headers = HashMap<String, String>(own)
            if (headers.keys.none { it.equals("User-Agent", true) })
                headers["User-Agent"] = BrowserUa.get(host) ?: PlayerUaLogic.forStream(clean, sources, BuildConfig.VERSION_NAME)
            if (headers.keys.none { it.equals("Cookie", true) })
                StalkerStreamLogic.cookieFor(clean, sources.map { it.url })?.let { headers["Cookie"] = it }
            probe.probe(clean, headers)
        }
        while (!work.isCompleted) {
            if (blocked(c)) {
                probe.cancel()
                work.cancel()
                throw DeadRetryLogic.Interrupted()
            }
            delay(WATCH_MS)
        }
        work.await()
    }
}
