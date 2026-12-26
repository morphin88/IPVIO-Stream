package com.ipvio.stream

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** T-385: progress of the slow title index under the active Stalker playlist in Settings > Playlists, with a thin bar. */
@Composable
fun CatalogIndexLine() {
    val st = CatalogIndex.state ?: return
    Column {
        Text(CatalogIndexLogic.line(st.read, st.all, st.titles, st.leftMs, st.paused, st.complete, Lang::tr),
            color = if (st.paused) Muted else Accent2, fontSize = 15.sp, maxLines = 1, raw = true)
        if (!st.complete && st.all > 0 && st.read < st.all) {
            Spacer(Modifier.height(6.dp))
            IndexBar(st)
        }
    }
}

/**
 * T-488: the same progress on the search page while its text field is empty, so it is clear there that the index is still
 * being built. Nothing for a playlist without an index (not a Stalker portal) and once the index is complete.
 */
@Composable
fun CatalogIndexSearchNote(size: TextUnit, modifier: Modifier = Modifier) {
    val st = CatalogIndex.state ?: return
    if (DemoMode.active || !StalkerLogic.isSource(PlaylistStore.shownUrl.orEmpty())) return
    val note = CatalogIndexLogic.searchNote(st.read, st.all, st.leftMs, st.complete, Lang::tr) ?: return
    Column(modifier) {
        Text(note, color = Color.White, fontSize = size, maxLines = 2, raw = true)
        Spacer(Modifier.height(6.dp))
        IndexBar(st)
        Spacer(Modifier.height(6.dp))
        Text(Lang.tr(CatalogIndexLogic.SEARCH_HINT), color = Muted, fontSize = size, maxLines = 3, overflow = TextOverflow.Ellipsis, raw = true)
    }
}

/** The thin bar of the index; calm colour while it waits. */
@Composable
private fun IndexBar(st: CatalogIndex.State) {
    Box(Modifier.fillMaxWidth().height(DS.ProgressHeight)) {
        Box(Modifier.fillMaxSize().background(DS.KeyTrack))
        Box(Modifier.fillMaxWidth(StalkerFindLogic.progressFraction(st.read, st.all)).fillMaxHeight().background(if (st.paused) Muted else Accent2))
    }
}
