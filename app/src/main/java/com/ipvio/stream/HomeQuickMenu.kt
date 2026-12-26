package com.ipvio.stream

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/** Series marking runs after the episodes are loaded; it must outlive the menu, which closes first. */
private val quickScope = CoroutineScope(SupervisorJob() + BgWork.io + BgWork.guard)

/**
 * Quick menu of a title card on the Home screen (Menu key or long OK, long press on touch): favorite, my list, seen.
 * Opened by [RowPosterCard] and [LandscapeCard] when they are given `quick = true`.
 */
@Composable
fun HomeQuickMenu(item: Item, onClose: () -> Unit) {
    val ctx = LocalContext.current
    val isSeries = item.kind == Kind.SERIES
    val prog = EpProgress.of(ctx, item.id)
    // A series that is not loaded yet has no episodes here: it shows "Serie gesehen" and loads them on the action
    val seen = if (isSeries) HomeQuickLogic.allSeen(LazySeries.full(item).episodes.map { ResumeLogic.key(it.season, it.num) }) { prog[it]?.done == true }
    else prog[ResumeLogic.key(0, 0)]?.done == true
    val acts: List<Triple<String, AIcon?, () -> Unit>> = listOf(
        Triple(HomeQuickLogic.favLabel(Library.isFav(item.id)), AIcon.Star) { Library.toggleFav(ctx, item.id) },
        Triple(HomeQuickLogic.listLabel(Library.isWatch(item.id)), AIcon.Plus) { Library.toggleWatch(ctx, item.id) },
        Triple(HomeQuickLogic.seenLabel(isSeries, seen), AIcon.Check) { markSeen(ctx, item, seen) }
    ) + (if (MetaRepo.enabled() && item.kind != Kind.LIVE) listOf(Triple("Trailer", AIcon.Play) { Billboard.ask(item) }) else emptyList())   // T-643: last
    OptionPopup(acts.map { it.first }, -1, onClose, acts.map { it.second }) { i -> onClose(); acts[i].third() }
}

/** Marks a movie or every episode of a series as seen (or not seen), like the detail page does. */
private fun markSeen(ctx: Context, item: Item, seen: Boolean) {
    if (item.kind != Kind.SERIES) {
        EpProgress.mark(ctx, item.id, listOf(ResumeLogic.key(0, 0)), !seen)
        if (!seen) WatchStore.remove(ctx, item.id)   // a finished movie no longer offers "Continue"
        return
    }
    quickScope.launch {
        val full = LazySeries.load(ctx, item) ?: return@launch
        val keys = full.episodes.map { ResumeLogic.key(it.season, it.num) }
        if (keys.isNotEmpty()) EpProgress.mark(ctx, item.id, keys, !seen)
    }
}
