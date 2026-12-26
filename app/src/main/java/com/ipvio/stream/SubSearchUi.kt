package com.ipvio.stream

import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.media3.common.Player
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** Most hits shown; the best come first ([SubSearchLogic.rank]). */
private const val MAX_HITS = 40

/**
 * "Search subtitles online" in the player (like Kodi): asks OpenSubtitles and SubDL, OK on a hit downloads it and
 * attaches it to the running stream. [key] = title (or episode) the subtitle is remembered for. The search term can be
 * changed in the field above the hits (issue #557); [q] is what the player itself would search for.
 */
@Composable
fun BoxScope.SubSearchPanel(
    q: SubSearchLogic.Query, key: String, player: Player, focus: FocusRequester, hint: String,
    onClose: () -> Unit, onAttached: (SubSearch.Sub) -> Unit
) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    // A new title (next episode) starts again with its own term
    var term by remember(q) { mutableStateOf(SubSearchLogic.editText(q)) }
    var active by remember(q) { mutableStateOf(q) }
    var result by remember(active) { mutableStateOf<SubSearch.Result?>(null) }
    var loading by remember { mutableStateOf<String?>(null) }
    var error by remember(active) { mutableStateOf<String?>(null) }

    // Hits must not pull the cursor out of the field while someone types; after "Done" they take it as usual
    var inField by remember { mutableStateOf(false) }
    var searched by remember { mutableStateOf(false) }

    LaunchedEffect(active) { result = SubSearch.search(active) }
    // Focus on the first row as soon as there is something to show
    LaunchedEffect(result) {
        if (inField && !searched) return@LaunchedEffect
        repeat(8) {
            delay(80)
            if (runCatching { focus.requestFocus() }.getOrDefault(false)) {
                if (result != null) searched = false
                return@LaunchedEffect
            }
        }
    }

    PSimplePanel(640.dp, "Untertitel online suchen", hint, onClose) {
        // Without a key there is nothing to search, so no field either
        if (SubSearch.hasKeys()) Field(
            term, { term = it.take(120) }, "Untertitel online suchen",
            Modifier.padding(start = 6.dp, end = 6.dp, bottom = 12.dp).onFocusChanged { inField = it.hasFocus }, height = touchHeight(46.dp), textSize = 16.sp,
            phone = PhoneKeyboardLogic.Mode.SHARED,
            onDone = {
                val next = SubSearchLogic.typed(term, q)
                searched = next != active
                active = next
                if (term.isBlank()) term = SubSearchLogic.editText(q)
            }
        )
        val r = result
        when {
            r == null -> LoadingLine("Suche …", Modifier.focusRequester(focus).focusable().padding(16.dp))
            r.hits.isEmpty() -> Text(
                r.error ?: "Keine Untertitel gefunden", color = Tok.TextMid, fontSize = 16.sp,
                modifier = Modifier.focusRequester(focus).focusable().padding(16.dp)
            )
            else -> LazyColumn(verticalArrangement = Arrangement.spacedBy(PT.RowGap)) {
                itemsIndexed(r.hits.take(MAX_HITS)) { i, h ->
                    val tag = (if (h.hi) "CC · " else "") + SubSearchLogic.downloadsShort(h.downloads).let { if (it.isEmpty()) "" else "↓$it · " } + h.provider
                    PPanelRow(
                        SubSearchLogic.label(h), false, if (i == 0) Modifier.focusRequester(focus) else Modifier,
                        trailing = if (loading == h.provider + h.ref) Lang.tr("lädt …") else tag, raw = true,
                        nameSize = 15.sp
                    ) {
                        if (loading != null) return@PPanelRow
                        loading = h.provider + h.ref; error = null
                        scope.launch {
                            val (sub, err) = SubSearch.download(ctx, key, h, active.season, active.episode)
                            loading = null
                            if (sub != null && SubSearch.attach(player, sub)) onAttached(sub)
                            else error = err ?: "Untertitel konnte nicht geladen werden"
                        }
                    }
                }
            }
        }
        result?.details?.takeIf { it.isNotBlank() }?.let { Text(it, color = Muted, fontSize = 13.sp, raw = true, modifier = Modifier.padding(start = 16.dp, top = 8.dp)) }
        error?.let { Text(it, color = PT.Gold, fontSize = 15.sp, modifier = Modifier.padding(start = 16.dp, top = 8.dp)) }
    }
}
