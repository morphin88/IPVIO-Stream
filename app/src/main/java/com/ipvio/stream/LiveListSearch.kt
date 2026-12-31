package com.ipvio.stream

import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.ensureActive

/** T-636: the search inside one Live TV category: which category is searched and what was typed. */
internal class LiveListSearch {
    private var cat by mutableStateOf<String?>(null)
    val text = mutableStateOf("")
    /** Counts up when the viewer ends the search, so the cursor goes back into the full list. */
    var returnTick by mutableIntStateOf(0)
        private set
    /** The search button above the channels. */
    val button = FocusRequester()

    fun on(sel: String): Boolean = cat == sel

    fun open(sel: String) {
        if (cat != sel) { text.value = ""; cat = sel }
    }

    fun close() {
        cat = null; text.value = ""
        returnTick++
    }

    /** Another category is shown: its list is complete again. */
    fun leave(sel: String) {
        if (cat != null && cat != sel) { cat = null; text.value = "" }
    }

    /**
     * [base] (the channels of the category [sel]) narrowed to the hits. Searched in the background like the search of the
     * category column; until the hits of a new letter are there, the previous ones stay.
     */
    @Composable
    fun hits(sel: String, base: List<Item>, hidden: List<String>): List<Item> {
        val q = if (on(sel)) text.value else ""
        // "All channels" and the genre rows also hold channels of hidden categories: they are no hits
        val hide = if (sel == LIVE_ALL || LiveGenre.isGenreKey(sel)) hidden else emptyList()
        val found by produceState<Pair<Any, List<Item>>?>(null, IdentityKey(base), q, hide) {
            if (q.isBlank()) { value = null; return@produceState }
            kotlinx.coroutines.delay(120)   // a new letter cancels the pending search
            value = base to kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Default) {
                LiveListSearchLogic.hits(base, q, hide.toHashSet()) { ensureActive() }
            }
        }
        return if (q.isBlank()) base else ListWorkLogic.forInput(found, base) ?: base
    }
}

/**
 * The buttons above the channels: "Search channels" and, while the list is narrowed, "Close". [onUp], [onDown] and [onLeft]
 * return false to leave the key to the normal cursor movement.
 */
@Composable
internal fun LiveListSearchBar(
    find: LiveListSearch, sel: String, onOpen: () -> Unit, onUp: () -> Boolean, onDown: () -> Boolean, onLeft: () -> Boolean
) {
    val on = find.on(sel)
    fun keys(leftmost: Boolean) = Modifier.onPreviewKeyEvent { e ->
        // The release is noted as in the list, so remotes that send a held key as new presses count as held here too
        if (e.type == KeyEventType.KeyUp && HeldKeyLogic.isDpad(e.nativeKeyEvent.keyCode)) liveChanHeld.release(e.nativeKeyEvent.keyCode, android.os.SystemClock.uptimeMillis())
        if (e.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
        // A held key stops here and does not run on to the other end of the list
        val held = liveChanHeld.isRepeat(e.nativeKeyEvent.keyCode, e.nativeKeyEvent.repeatCount, android.os.SystemClock.uptimeMillis())
        when (e.key) {
            Key.DirectionUp -> held || onUp()
            Key.DirectionDown -> onDown()
            Key.DirectionLeft -> leftmost && onLeft()
            else -> false
        }
    }
    val typed = find.text.value
    KeyGroup { group ->
        Row(
            group.fillMaxWidth().padding(bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            PillButton(
                Lang.tr("Sender suchen") + if (on && typed.isNotBlank()) ": $typed" else "",
                Modifier.weight(1f, fill = false).focusRequester(find.button).then(keys(leftmost = true)),
                icon = AIcon.Search, raw = true, onClick = onOpen
            )
            if (on) PillButton("Schließen", keys(leftmost = false), icon = AIcon.Close) { find.close() }
        }
    }
}
