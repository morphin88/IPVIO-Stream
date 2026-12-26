package com.ipvio.stream

import android.content.Context
import android.os.SystemClock
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import kotlinx.coroutines.delay

/** T-633: the title removed last from "Continue watching", as long as "Undo" is offered. Main thread only. */
object ResumeUndo {
    class Removed(val entry: Entry, val item: Item, val behind: Int, val until: Long)

    var last by mutableStateOf<Removed?>(null)
        private set

    /** Call before the entry is removed. */
    fun offer(e: Entry, item: Item) {
        last = Removed(e, item, ResumeUndoLogic.behind(WatchStore.entries, e.itemId), SystemClock.elapsedRealtime() + ResumeUndoLogic.SHOW_MS)
    }

    /** Puts the entry back; the button stays until [clear], so the cursor can move to the card first. */
    fun restore(c: Context): Removed? = last?.also { WatchStore.restore(c, it.entry, it.behind) }

    /** By entry, not by object: [extend] makes a new object when the cursor leaves the key. */
    fun clear(r: Removed?) { if (last?.entry === r?.entry) last = null }

    internal fun extend() { last = last?.let { Removed(it.entry, it.item, it.behind, SystemClock.elapsedRealtime() + ResumeUndoLogic.SHOW_MS) } }
}

/** The small key beside the row heading, the same look as "Show all". It goes by itself, but not while the cursor is on it. */
@Composable
fun ResumeUndoKey(modifier: Modifier, onUndo: () -> Unit) {
    val r = ResumeUndo.last ?: return
    var f by remember { mutableStateOf(false) }
    LaunchedEffect(r, f) {
        if (!f) { delay(ResumeUndoLogic.left(r.until, SystemClock.elapsedRealtime())); ResumeUndo.clear(r) }
    }
    val shape = RoundedCornerShape(DS.RadiusKey)
    val touch = isTouch()
    FocusInkScope(f) {
        Row(
            modifier.then(if (touch) Modifier else Modifier.solidKey(shape, f))
                .onFocusChanged { if (f && !it.isFocused) ResumeUndo.extend(); f = it.isFocused }
                .trackFocus()
                .clickable(onClick = onUndo)
                .touchTarget()
                .then(if (touch) Modifier.wrapContentSize().solidKey(shape, f) else Modifier)
                .padding(horizontal = dpx(14), vertical = dpx(4)),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(dpx(8))
        ) {
            val ink = if (f) focusColors().text else Tok.TextMid
            AppIcon(AIcon.Undo, ink, size = dpx(15))
            Text("Rückgängig", color = ink, fontSize = spx(16))
        }
    }
}
