package com.ipvio.stream

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.ipvio.stream.SmartCatFetchLogic.Act
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * T-276c: loads the TMDB lists of the smart categories into [SmartCatStore], one request at a time at background priority. It
 * pauses while something plays and while the viewer presses keys. Every page is stored at once, so after the app was closed or
 * the connection was lost the next start goes on with the next page.
 *
 * Nothing is requested, and the database is not even created, until the smart categories are on **and** the user agreed
 * ([SmartCatPrefsLogic.Settings.mayLoad]). The question is in `SmartCatSettingsBlock.kt`.
 */
object SmartCatFetch {
    private val scope = CoroutineScope(SupervisorJob() + BgWork.io + BgWork.guard)
    private var job: Job? = null

    var running by mutableStateOf(false)
        private set
    /** Pages loaded in this pass. */
    var pages by mutableIntStateOf(0)
        private set
    /** Steps when stored lists changed, so the rows are built again. */
    var version by mutableIntStateOf(0)
        private set

    /** T-276g: age ratings asked and to ask in this pass, for the settings page. */
    var agesDone by mutableIntStateOf(0)
        private set
    var agesAll by mutableIntStateOf(0)
        private set
    /** T-276g: steps when age ratings arrived, so the Kids hub is built again (the other rows do not depend on them). */
    var ageVersion by mutableIntStateOf(0)
        private set

    /** The country whose age ratings count: the one of the TMDB language. */
    fun country(): String = AgeRatingLogic.country(Lang.tmdb())

    /**
     * T-276g: the titles the app knows that could be in the Kids hub ([SmartCatLogic.kidsCandidate]), from the genre
     * detection, best known first. Only these are asked for an age rating. Background thread only.
     */
    fun kidsCandidates(): List<KidsHubLogic.Ref> {
        val out = HashMap<KidsHubLogic.Ref, Int>()
        for (k in MetaRepo.knownKeys()) {
            val isTv = k.startsWith(Kind.SERIES.name + "|")
            if (!isTv && !k.startsWith(Kind.MOVIE.name + "|")) continue
            val m = MetaRepo.cachedKey(k) ?: continue
            if (m.tmdbId > 0 && SmartCatLogic.kidsCandidate(m.genreIds)) out[KidsHubLogic.Ref(isTv, m.tmdbId)] = m.votes
        }
        return KidsHubLogic.bestKnownFirst(out)
    }

    /**
     * T-276g: the number of requests shown before the Kids hub starts: the lists as if the hub were agreed to, and one request
     * for every title that needs an age rating. Background thread only.
     */
    fun kidsRequests(ctx: Context, s: SmartCatPrefsLogic.Settings): Int {
        val lists = SmartCatLogic.maxRequests(s.copy(kids = true).lists(kidsLists = true))
        val country = country()
        // The database exists only after a consent
        val store = if (s.consent) SmartCatStore.get(ctx) else null
        return lists + KidsHubLogic.due(kidsCandidates(), { store?.ages(it, country).orEmpty() }, System.currentTimeMillis()).size
    }

    /** Starts or continues the loading with the current settings. A running pass ends first. Also call it after a change of the settings. [refresh]: load complete lists again. */
    @Synchronized
    fun restart(ctx: Context, refresh: Boolean = false) {
        val app = ctx.applicationContext
        val old = job
        job = scope.launch {
            old?.cancelAndJoin()
            val s = SmartCatSettings.settings(app)
            if (s.mayLoad(MetaRepo.enabled())) {
                val store = SmartCatStore.get(app)
                val skip = HashSet<Pair<String, Boolean>>()
                if (!s.kidsHub(true)) {
                    run(store, s.lists(), refresh, skip)
                } else if (run(store, s.lists(), refresh, skip, beforeAges = true)) {
                    // T-661: the age ratings do not wait for the rest of the lists (up to 2,950 requests): the Kids hub is
                    // empty until they come
                    ages(store)
                    // also after the ratings gave up: one title that always fails must not leave the lists unfinished for good
                    if (run(store, s.lists(), false, skip)) {
                        // T-666: titles whose genre was detected after the ratings had started are asked now, not at the next loading
                        Classifier.awaitDetection()
                        ages(store)
                    }
                }
            }
        }
    }

    /** Ends a running pass; what is stored stays. */
    @Synchronized
    fun stop() { job?.cancel() }

    /** False when the pass was stopped (no connection, key refused), so nothing else should be asked. */
    private suspend fun run(
        store: SmartCatStore, lists: List<CollectionRules.Coll>, refresh: Boolean, skip: MutableSet<Pair<String, Boolean>>,
        beforeAges: Boolean = false
    ): Boolean {
        val t0 = System.currentTimeMillis()
        var stopped = false
        pages = 0
        val steps = SmartCatRefreshLogic.Steps(SmartCatFetchLogic.PAGES_PER_STEP)
        running = true
        try {
            store.prune()
            if (refresh) store.expire()
            val light = DevicePerf.profile.reduceVisuals || DevicePerf.profile.genreDelayMs >= DevicePerfLogic.GENRE_DELAY_LIGHT_MS
            var attempt = 1
            while (true) {
                while (AppNav.playing) delay(2_000)
                Calm.await(CalmLogic.QUIET_MS, CalmLogic.PAUSE_MAX_MS)
                val step = SmartCatLogic.next(store.states(), System.currentTimeMillis(), lists, skip, beforeAges) ?: break
                val coll = lists.first { it.key == step.key }
                val rule = coll.rule(step.isTv)
                val path = rule?.let { CollectionRules.discoverPath(it, step.isTv, step.page) }
                if (rule == null || path == null) { skip += step.key to step.isTv; continue }
                when (val a = SmartCatFetchLogic.act(MetaRepo.discoverPage(path), rule, attempt)) {
                    is Act.Save -> {
                        store.savePage(coll, step.isTv, step.page, a.totalPages, a.ids, System.currentTimeMillis())
                        attempt = 1
                        pages++
                        if (steps.item(System.currentTimeMillis())) version++
                        delay(CalmLogic.genrePauseMs(light))
                    }
                    is Act.Wait -> { attempt++; delay(a.ms) }
                    Act.SkipList -> { attempt = 1; skip += step.key to step.isTv }
                    Act.Stop -> { stopped = true; break }
                }
            }
            if (pages > 0 || skip.isNotEmpty()) note(SmartCatFetchLogic.line("end", pages, skip.size, System.currentTimeMillis() - t0))
        } finally {
            if (pages > 0) version++
            running = false
        }
        return !stopped
    }

    /**
     * T-276g: asks TMDB for the age ratings of the titles that could be in the Kids hub, one request per title at the pace of the
     * lists. Each rating is stored at once. Only the titles known when it is called: [restart] calls it again after the genre
     * detection (T-666).
     */
    private suspend fun ages(store: SmartCatStore) {
        val t0 = System.currentTimeMillis()
        // The titles come from the genre index, which is read at the start of the app
        var wait = 0
        while (!MetaRepo.indexReady && wait++ < 60) delay(1_000)
        val country = country()
        val due = KidsHubLogic.due(kidsCandidates(), { store.ages(it, country) }, System.currentTimeMillis())
        if (due.isEmpty()) return
        agesDone = 0
        agesAll = due.size
        val light = DevicePerf.profile.reduceVisuals || DevicePerf.profile.genreDelayMs >= DevicePerfLogic.GENRE_DELAY_LIGHT_MS
        val steps = SmartCatRefreshLogic.Steps(AGES_PER_STEP)
        try {
            var i = 0
            var attempt = 1
            while (i < due.size) {
                while (AppNav.playing) delay(2_000)
                Calm.await(CalmLogic.QUIET_MS, CalmLogic.PAUSE_MAX_MS)
                val r = due[i]
                when (val a = MetaRepo.ageRatings(r.tmdbId, r.isTv)) {
                    is SmartCatFetchLogic.AgeAnswer.Ratings -> {
                        store.saveAge(r.isTv, r.tmdbId, country, SmartCatLogic.age(a.byCountry, country), System.currentTimeMillis())
                        attempt = 1
                        i++
                        agesDone = i
                        if (steps.item(System.currentTimeMillis())) ageVersion++
                        delay(CalmLogic.genrePauseMs(light))
                    }
                    SmartCatFetchLogic.AgeAnswer.Retry ->
                        if (attempt >= ClassifierLogic.MAX_ATTEMPTS) break else { delay(ClassifierLogic.retryDelayMs(attempt)); attempt++ }
                    SmartCatFetchLogic.AgeAnswer.KeyRejected -> break
                }
            }
            note("Smart categories: $agesDone of $agesAll age ratings asked, ${(System.currentTimeMillis() - t0) / 1000} s")
        } finally {
            ageVersion++
        }
    }

    /** Fewest ratings between two steps of [ageVersion]. */
    private const val AGES_PER_STEP = 100

    private fun note(line: String) { runCatching { Diag.note(line) } }
}
