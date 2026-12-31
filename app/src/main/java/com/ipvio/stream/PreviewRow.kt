package com.ipvio.stream

import android.content.ContentUris
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.media.tv.TvContract
import android.net.Uri
import android.os.Build
import android.os.SystemClock
import androidx.annotation.RequiresApi
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import com.ipvio.stream.DiscoverScreenLogic as S

/**
 * T-383: the Discover picks as a preview channel ("Recommended for you") of the Android TV home screen, with its own switch.
 * Only the framework API (`TvContract`, API 26). A card carries the title id, never a stream address; selecting it opens the
 * title's page. The rules are in [PreviewRowLogic].
 *
 * Nothing here marks a title as shown in Discover and nothing starts a network request: the picks come from the Discover pool
 * (built only when the viewer leaves the app or switches this on), ranked with the "Surprise me" choice and a seed of the day.
 */
object PreviewRow {
    private const val EXTRA_ID = "recommend_id"
    private const val PREFS = "ipvio_previewrow"
    private const val KEY_PROFILE = "profile"
    private const val KEY_IDS = "ids"
    private const val KEY_CHANNEL = "channel"

    /** A card was selected; [at] is the elapsed time of the selection. */
    data class Request(val id: String, val at: Long)

    var request by mutableStateOf<Request?>(null)

    private val scope = CoroutineScope(SupervisorJob() + BgWork.io + BgWork.guard)
    private val writeLock = Any()
    @Volatile private var job: Job? = null

    fun supported(c: Context): Boolean = WatchNext.supported(c)

    fun fromIntent(intent: Intent) {
        val id = intent.getStringExtra(EXTRA_ID) ?: return
        intent.removeExtra(EXTRA_ID)
        request = Request(id, SystemClock.elapsedRealtime())
    }

    /**
     * The title of a selected card, or null when it is not one this app published for the active profile, no longer exists, or is
     * hidden by the parental or private-category settings. Off the main thread.
     */
    fun resolve(c: Context, id: String): Item? {
        val p = c.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val published = p.getStringSet(KEY_IDS, emptySet()) ?: emptySet()
        if (!PreviewRowLogic.accepts(id, published, p.getInt(KEY_PROFILE, -1), Profiles.active)) return null
        val item = PlaylistStore.channels.firstOrNull { it.id == id } ?: DiscoverPool.items(listOf(id)).firstOrNull() ?: return null
        if (item.kind == Kind.LIVE) return null
        if (S.restricted(item.kind == Kind.SERIES, item.group, item.title, PrivateCats.keys, PrivateCats.parental)) return null
        if (Parental.adultOffHome && ParentalLogic.isAdult(item.group, item.title)) return null
        return item
    }

    /**
     * Brings the home screen in line with the switch, Discover and the active profile. Call on the main thread; picking and
     * writing run in the background. A pick that could not be built (no pool, memory tight) leaves the channel as it is.
     */
    fun publish(c: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O || DemoMode.active || !supported(c)) return
        val app = c.applicationContext
        runCatching {
            val prefs = app.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            val profile = Profiles.active
            val settings = DiscoverStore.settings(app)
            val discoverOn = DiscoverSettingsLogic.effectiveOn(settings.on, MetaRepo.enabled())
            val action = PreviewRowLogic.action(
                enabled = General.recommendRow && !Kids.active, discoverOn = discoverOn, hasPlaylist = PlaylistStore.savedUrl(app) != null,
                listLoaded = PlaylistStore.channels.isNotEmpty() && !PlaylistStore.loading,
                otherProfile = prefs.getInt(KEY_PROFILE, profile) != profile
            )
            if (action == PreviewRowLogic.Action.KEEP) return
            job?.cancel()
            job = scope.launch {
                if (action == PreviewRowLogic.Action.CLEAR) {
                    runCatching { synchronized(writeLock) { clear(app) } }
                        .onFailure { Diag.note("Recommendations: could not clear the home screen (" + it.javaClass.simpleName + ")") }
                    return@launch
                }
                val items = picks(app, settings)
                // T-606: nobody else frees the pool while Discover was not visited; the next use reads it from its file again
                if (DiscoverSession.profile < 0) DiscoverPool.release()
                if (items == null) return@launch
                val cards = PreviewRowLogic.cards(items) { item ->
                    val meta = MetaRepo.cached(item)
                    (meta?.backdrop ?: meta?.poster ?: item.logo) to (meta?.backdrop != null)
                }
                runCatching { synchronized(writeLock) { write(app, cards, profile) } }
                    .onFailure { Diag.note("Recommendations: could not update the home screen (" + it.javaClass.simpleName + ")") }
            }
        }
    }

    /** The best titles of Discover for the active profile, or null when there is no pool. Same ranking as the screen, no network. */
    private suspend fun picks(c: Context, s: DiscoverPrefsLogic.Settings): List<Item>? {
        val pool = DiscoverPool.get(c, true) ?: return null
        if (pool.isEmpty()) return emptyList()
        return withContext(Dispatchers.Default) {
            val keys = PrivateCats.keys
            val par = PrivateCats.parental
            val marked = pool.map { x -> if (!x.restricted && S.restricted(x.isTv, x.group, x.title, keys, par)) x.copy(restricted = true) else x }
            val profile = if (s.personal) DiscoverStore.profile(c) else DiscoverPrefsLogic.Profile()
            val history = if (s.useHistory) History.ids.toList() else emptyList()
            val byId = marked.associateBy { it.itemId }
            val watched = if (s.useHistory) history.mapNotNull { byId[it]?.genreIds } else emptyList()
            val taste = S.taste(s.personal, profile, watched, emptySet())
            val ex = S.exclusions(history, s.useHistory, profile.disliked.map { it.tmdbKey }, s.personal, emptySet(), emptySet(), Parental.adultOffHome)
            val d = S.DEFAULT
            val req = DiscoverLogic.Request(d.mood, d.time, d.type, seed = PreviewRowLogic.daySeed(System.currentTimeMillis()))
            val ranked = DiscoverLogic.rank(marked, req, taste, ex)
            // A few spare picks: a title the playlist no longer has is skipped
            val ids = DiscoverLogic.diverse(ranked, PreviewRowLogic.MAX_CARDS * 2).map { it.candidate.itemId }
            val items = DiscoverPool.items(ids).associateBy { it.id }
            ids.mapNotNull { items[it] }
        }
    }

    // ---- The provider (background thread, under writeLock) ----

    /** The channel of this app, or null. Only the app's own channels are visible to it, so no selection is used. */
    @RequiresApi(Build.VERSION_CODES.O)
    private fun findChannel(c: Context): Long? {
        val resolver = c.contentResolver
        val stored = c.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getLong(KEY_CHANNEL, -1L)
        var found: Long? = null
        resolver.query(
            TvContract.Channels.CONTENT_URI, arrayOf(TvContract.Channels._ID, TvContract.Channels.COLUMN_INTERNAL_PROVIDER_ID), null, null, null
        )?.use { q ->
            while (q.moveToNext()) {
                val id = q.getLong(0)
                if (id == stored || (found == null && q.getString(1) == PreviewRowLogic.CHANNEL_KEY)) found = id
            }
        }
        return found
    }

    @RequiresApi(Build.VERSION_CODES.O)
    private fun clear(c: Context) {
        val channel = findChannel(c)
        if (channel != null) c.contentResolver.delete(ContentUris.withAppendedId(TvContract.Channels.CONTENT_URI, channel), null, null)
        c.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().remove(KEY_CHANNEL).remove(KEY_IDS).remove(KEY_PROFILE).apply()
    }

    @RequiresApi(Build.VERSION_CODES.O)
    private fun write(c: Context, cards: List<PreviewRowLogic.Card>, profile: Int) {
        val resolver = c.contentResolver
        val prefs = c.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        var channel = findChannel(c)
        if (channel == null) {
            if (cards.isEmpty()) return
            val open = Intent(c, AppActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            val values = ContentValues().apply {
                put(TvContract.Channels.COLUMN_TYPE, TvContract.Channels.TYPE_PREVIEW)
                put(TvContract.Channels.COLUMN_DISPLAY_NAME, Lang.tr("Empfohlen für dich"))
                put(TvContract.Channels.COLUMN_INTERNAL_PROVIDER_ID, PreviewRowLogic.CHANNEL_KEY)
                put(TvContract.Channels.COLUMN_APP_LINK_INTENT_URI, open.toUri(Intent.URI_INTENT_SCHEME))
            }
            channel = resolver.insert(TvContract.Channels.CONTENT_URI, values)?.let { ContentUris.parseId(it) } ?: return
        }
        prefs.edit().putLong(KEY_CHANNEL, channel).apply()
        val uri = TvContract.PreviewPrograms.CONTENT_URI
        val rows = ArrayList<PreviewRowLogic.Row>()
        resolver.query(
            uri, arrayOf(TvContract.PreviewPrograms._ID, TvContract.PreviewPrograms.COLUMN_CHANNEL_ID, TvContract.PreviewPrograms.COLUMN_INTERNAL_PROVIDER_ID),
            null, null, null
        )?.use { q ->
            while (q.moveToNext()) if (q.getLong(1) == channel) rows.add(PreviewRowLogic.Row(q.getLong(0), q.getString(2) ?: ""))
        }
        val plan = PreviewRowLogic.plan(rows, cards)
        plan.delete.forEach { resolver.delete(ContentUris.withAppendedId(uri, it), null, null) }
        plan.update.forEach { (rowId, card) -> resolver.update(ContentUris.withAppendedId(uri, rowId), values(c, channel, card), null, null) }
        plan.insert.forEach { resolver.insert(uri, values(c, channel, it)) }
        // The ids a selection is believed for, and the profile they belong to
        prefs.edit().putStringSet(KEY_IDS, cards.mapTo(HashSet()) { it.id }).putInt(KEY_PROFILE, profile).apply()
    }

    @RequiresApi(Build.VERSION_CODES.O)
    private fun values(c: Context, channel: Long, card: PreviewRowLogic.Card): ContentValues {
        val open = Intent(c, AppActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK).putExtra(EXTRA_ID, card.id)
        return ContentValues().apply {
            put(TvContract.PreviewPrograms.COLUMN_CHANNEL_ID, channel)
            put(TvContract.PreviewPrograms.COLUMN_INTERNAL_PROVIDER_ID, card.id)
            put(
                TvContract.PreviewPrograms.COLUMN_TYPE,
                if (card.series) TvContract.PreviewPrograms.TYPE_TV_SERIES else TvContract.PreviewPrograms.TYPE_MOVIE
            )
            put(TvContract.PreviewPrograms.COLUMN_TITLE, card.title)
            put(TvContract.PreviewPrograms.COLUMN_WEIGHT, card.weight)
            put(TvContract.PreviewPrograms.COLUMN_INTENT_URI, open.toUri(Intent.URI_INTENT_SCHEME))
            card.art?.let {
                put(TvContract.PreviewPrograms.COLUMN_POSTER_ART_URI, Uri.parse(it).toString())
                put(
                    TvContract.PreviewPrograms.COLUMN_POSTER_ART_ASPECT_RATIO,
                    if (card.wideArt) TvContract.PreviewPrograms.ASPECT_RATIO_16_9 else TvContract.PreviewPrograms.ASPECT_RATIO_2_3
                )
            }
        }
    }
}
