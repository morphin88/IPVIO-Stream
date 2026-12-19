package com.ipvio.stream

import android.os.SystemClock
import android.util.Log

/**
 * T-322 step 0: measures how long the Sports Hub Overview takes to appear (test builds only: debug and bench, see
 * [TestBuildLogic]). In the build for users every call returns at once and nothing is logged. Lines go to logcat (tag
 * [SportPerfLogic.TAG]) and to Settings > Diagnostics. Times are milliseconds after the hub's feed start.
 */
object SportPerf {
    private val on: Boolean get() = TestBuildLogic.allowed(BuildConfig.DEBUG, BuildConfig.BUILD_TYPE)

    private var t0 = 0L
    private var total = 0
    private var builds = 0
    private var shown = false
    private val leagueMs = HashMap<String, Long>()

    fun now(): Long = SystemClock.uptimeMillis()

    private fun emit(s: String) {
        Log.d(SportPerfLogic.TAG, s)
        Diag.note(s)
    }

    /** The hub's feed starts (hub opened, retry or leagues changed): [peeked] leagues with stored games, [cachedGames] games. */
    @Synchronized fun feedStart(peeked: Int, total: Int, cachedGames: Int, sportReady: Boolean) {
        if (!on) return
        t0 = now(); this.total = total; builds = 0; shown = false; leagueMs.clear()
        emit(SportPerfLogic.line("feed", t0, t0, listOf("leagues" to total, "peeked" to peeked, "games" to cachedGames, "sportCh" to sportReady)))
    }

    /** First answer of a league in this feed run ([ms] = its fetch time, [games] = games today). */
    @Synchronized fun leagueDone(path: String, ms: Long, games: Int) {
        if (!on || t0 == 0L || leagueMs.containsKey(path)) return
        leagueMs[path] = ms
        val t = now()
        if (leagueMs.size == 1) emit(SportPerfLogic.line("first-league", t0, t, listOf("league" to path, "fetch" to ms, "games" to games)))
        if (leagueMs.size == total) {
            val slow = SportPerfLogic.slowest(leagueMs)
            emit(SportPerfLogic.line("all-leagues", t0, t, listOf("n" to total, "slowest" to slow?.first, "ms" to slow?.second, "ok" to SportData.lastOk)))
        }
    }

    /** One overview build: [ms] in total, [chMs] of it in the channel match of [checked] games, sports channels ready at its start. */
    @Synchronized fun build(ms: Long, games: Int, checked: Int, chMs: Long, sportReady: Boolean) {
        if (!on || t0 == 0L) return
        builds++
        if (builds > SportPerfLogic.MAX_BUILDS) return
        emit(SportPerfLogic.line("build#$builds", t0, now(), listOf("ms" to ms, "games" to games, "checked" to checked, "chMs" to chMs, "sportCh" to sportReady)))
    }

    /** The Overview shows its first model (the "Loading games" text is gone). */
    @Synchronized fun shown(games: Int) {
        if (!on || t0 == 0L || shown) return
        shown = true
        emit(SportPerfLogic.line("shown", t0, now(), listOf("games" to games, "builds" to builds)))
    }

    /** The sports channel filter ran ([ms]) over [live] channels and found [sport]; may run before the hub opens ("+?"). */
    @Synchronized fun filter(ms: Long, live: Int, sport: Int) {
        if (!on) return
        emit(SportPerfLogic.line("sport-filter", t0, now(), listOf("ms" to ms, "live" to live, "sport" to sport)))
    }

    /** T-322 step A: the word index of the sports channels was built ([ms]) over [channels] names with [words] distinct words. */
    @Synchronized fun index(ms: Long, channels: Int, words: Int) {
        if (!on) return
        emit(SportPerfLogic.line("chan-index", t0, now(), listOf("ms" to ms, "channels" to channels, "words" to words)))
    }

    /** The scan of the TV guide for sports shows ([ms] in total, [slots] found, [foldMs] folding the show texts, [indexMs] the word index). */
    @Synchronized fun guideSlots(ms: Long, slots: Int, foldMs: Long, indexMs: Long) {
        if (!on) return
        emit(SportPerfLogic.line("guide-slots", t0, now(), listOf("ms" to ms, "slots" to slots, "fold" to foldMs, "index" to indexMs)))
    }

    /** T-322 step C: an Overview build was stopped (hub left or a newer build) after [ms]. */
    @Synchronized fun buildStopped(ms: Long) {
        if (!on || t0 == 0L) return
        emit(SportPerfLogic.line("build-stopped", t0, now(), listOf("ms" to ms)))
    }
}
