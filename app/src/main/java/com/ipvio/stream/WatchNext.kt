package com.ipvio.stream

import android.content.ContentUris
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.tv.TvContract
import android.net.Uri
import android.os.Build
import android.os.SystemClock
import androidx.annotation.RequiresApi
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import java.util.concurrent.Executors

/**
 * T-361 (issue #285): writes "Continue watching" to the Watch Next row of the Android TV home screen and takes the selection of
 * a card back into the app. Only the framework API (`TvContract`, API 26). A card carries the title id, never a stream address.
 * The rules are in [WatchNextLogic].
 */
object WatchNext {
    private const val EXTRA_ID = "watch_next_id"
    private const val PREFS = "ipvio_watchnext"
    private const val KEY_PROFILE = "profile"

    /** A card was selected; [at] is the elapsed time of the selection. */
    data class Request(val id: String, val at: Long)

    var request by mutableStateOf<Request?>(null)

    // One thread: two updates never run at the same time
    private val io = Executors.newSingleThreadExecutor()

    /** Android TV / Google TV with a TV provider; false on phones, tablets and devices without it (for example Fire TV). */
    fun supported(c: Context): Boolean = Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && runCatching {
        c.packageManager.hasSystemFeature(PackageManager.FEATURE_LEANBACK) &&
            c.packageManager.resolveContentProvider(TvContract.AUTHORITY, 0) != null
    }.getOrDefault(false)

    fun fromIntent(intent: Intent) {
        val id = intent.getStringExtra(EXTRA_ID) ?: return
        intent.removeExtra(EXTRA_ID)
        request = Request(id, SystemClock.elapsedRealtime())
    }

    /** Brings the home screen in line with the active profile. Call on the main thread; the writing runs in the background. */
    fun publish(c: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O || DemoMode.active || !supported(c)) return
        val app = c.applicationContext
        runCatching {
            WatchStore.init(app)
            val entries = WatchStore.entries.toList()
            val all = PlaylistStore.channels
            val profile = Profiles.active
            val shownProfile = app.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getInt(KEY_PROFILE, profile)
            val action = WatchNextLogic.action(
                enabled = General.watchNext && !Kids.active, hasPlaylist = PlaylistStore.savedUrl(app) != null, hasEntries = entries.isNotEmpty(),
                listLoaded = all.isNotEmpty() && !PlaylistStore.loading && PrivateCats.ready, otherProfile = shownProfile != profile
            )
            if (action == WatchNextLogic.Action.KEEP) return
            app.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putInt(KEY_PROFILE, profile).apply()
            // T-606: the pass over the whole list runs on the writing thread (it was on the main thread at every leave)
            io.execute {
                runCatching {
                    val cards = if (action == WatchNextLogic.Action.CLEAR) emptyList() else {
                        val wanted = entries.mapTo(HashSet()) { it.itemId }
                        val byId = all.filter { it.id in wanted }.associateBy { it.id }
                        WatchNextLogic.row(entries, byId, Parental.adultOffHome, PrivateCats::isPrivate).filter { it.second.kind != Kind.LIVE }.map { (e, item) ->
                            val meta = MetaRepo.cached(item)
                            WatchNextLogic.card(e, item, meta?.backdrop ?: meta?.poster ?: item.logo, wideArt = meta?.backdrop != null)
                        }
                    }
                    write(app, cards, clear = action == WatchNextLogic.Action.CLEAR)
                }.onFailure { Diag.note("Watch Next: could not update the home screen (" + it.javaClass.simpleName + ")") }
            }
        }
    }

    @RequiresApi(Build.VERSION_CODES.O)
    private fun write(c: Context, cards: List<WatchNextLogic.Card>, clear: Boolean) {
        val resolver = c.contentResolver
        val uri = TvContract.WatchNextPrograms.CONTENT_URI
        val rows = ArrayList<WatchNextLogic.Row>()
        // Only the app's own rows are visible to it. No selection: the TV provider refuses one from normal apps.
        resolver.query(
            uri, arrayOf(
                TvContract.WatchNextPrograms._ID, TvContract.WatchNextPrograms.COLUMN_INTERNAL_PROVIDER_ID,
                TvContract.WatchNextPrograms.COLUMN_BROWSABLE, TvContract.WatchNextPrograms.COLUMN_LAST_ENGAGEMENT_TIME_UTC_MILLIS
            ), null, null, null
        )?.use { q ->
            while (q.moveToNext()) rows.add(WatchNextLogic.Row(q.getLong(0), q.getString(1) ?: "", q.getInt(2) != 0, q.getLong(3)))
        }
        fun delete(id: Long) = resolver.delete(ContentUris.withAppendedId(uri, id), null, null)
        if (clear) { rows.forEach { delete(it.rowId) }; return }
        val plan = WatchNextLogic.plan(rows, cards)
        plan.delete.forEach { delete(it) }
        plan.update.forEach { (rowId, card) -> resolver.update(ContentUris.withAppendedId(uri, rowId), values(c, card), null, null) }
        plan.insert.forEach { resolver.insert(uri, values(c, it)) }
    }

    @RequiresApi(Build.VERSION_CODES.O)
    private fun values(c: Context, card: WatchNextLogic.Card): ContentValues {
        val open = Intent(c, AppActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            .putExtra(EXTRA_ID, card.id)
        return ContentValues().apply {
            put(TvContract.WatchNextPrograms.COLUMN_INTERNAL_PROVIDER_ID, card.id)
            put(
                TvContract.WatchNextPrograms.COLUMN_TYPE,
                if (card.series) TvContract.WatchNextPrograms.TYPE_TV_EPISODE else TvContract.WatchNextPrograms.TYPE_MOVIE
            )
            put(
                TvContract.WatchNextPrograms.COLUMN_WATCH_NEXT_TYPE,
                if (card.next) TvContract.WatchNextPrograms.WATCH_NEXT_TYPE_NEXT else TvContract.WatchNextPrograms.WATCH_NEXT_TYPE_CONTINUE
            )
            put(TvContract.WatchNextPrograms.COLUMN_TITLE, card.title)
            put(TvContract.WatchNextPrograms.COLUMN_LAST_ENGAGEMENT_TIME_UTC_MILLIS, card.engagedMs)
            put(TvContract.WatchNextPrograms.COLUMN_INTENT_URI, open.toUri(Intent.URI_INTENT_SCHEME))
            if (card.season > 0) put(TvContract.WatchNextPrograms.COLUMN_SEASON_DISPLAY_NUMBER, card.season.toString())
            if (card.episode > 0) put(TvContract.WatchNextPrograms.COLUMN_EPISODE_DISPLAY_NUMBER, card.episode.toString())
            // No progress bar when the duration is unknown or the episode has not been started
            if (card.durationMs > 0) {
                put(TvContract.WatchNextPrograms.COLUMN_DURATION_MILLIS, card.durationMs.toInt())
                put(TvContract.WatchNextPrograms.COLUMN_LAST_PLAYBACK_POSITION_MILLIS, card.positionMs.toInt())
            } else {
                putNull(TvContract.WatchNextPrograms.COLUMN_DURATION_MILLIS)
                putNull(TvContract.WatchNextPrograms.COLUMN_LAST_PLAYBACK_POSITION_MILLIS)
            }
            card.art?.let {
                put(TvContract.WatchNextPrograms.COLUMN_POSTER_ART_URI, Uri.parse(it).toString())
                put(
                    TvContract.WatchNextPrograms.COLUMN_POSTER_ART_ASPECT_RATIO,
                    if (card.wideArt) TvContract.WatchNextPrograms.ASPECT_RATIO_16_9 else TvContract.WatchNextPrograms.ASPECT_RATIO_2_3
                )
            }
        }
    }
}
