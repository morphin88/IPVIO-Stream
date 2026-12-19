package com.ipvio.stream

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

/**
 * T-222: the live chip in its own recomposition scope. [behind] is read only here, so the change of the distance to the live
 * picture (about once a second on HLS channels) no longer recomposes the whole live control bar.
 */
@Composable
internal fun LiveChipSlot(behind: () -> Long) {
    PLiveChip(behindSec = behind())
}

/** Timeline at the bottom while seeking and the big control bar is not open. */
@Composable
internal fun BoxScope.MiniSeekDock(
    visible: () -> Boolean, pos: () -> Long, dur: () -> Long, buffered: () -> Long, segs: () -> List<Seg>
) {
    if (!visible()) return
    Box(
        Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(200.dp)
            .background(Brush.verticalGradient(listOf(Color.Transparent, PT.ScrimBottom)))
    )
    PMiniSeek(
        pos, dur, buffered, segs,
        Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(horizontal = PT.MarginX, vertical = PT.MarginY)
    )
}

/**
 * "Next episode" as the only pill in the style of "Skip intro". If automatic continuation is running,
 * it counts down in the last 10 seconds. OK starts the episode immediately.
 */
@Composable
internal fun NextPill(remain: () -> Long, auto: Boolean, showOk: Boolean, onClick: () -> Unit) {
    val r = remain()
    val label = if (auto && r in 1..10_000L) Lang.tr("Nächste Folge") + " · " + ((r + 999) / 1000) + " s" else Lang.tr("Nächste Folge")
    PSkipPill(label + (if (showOk) "  (OK)" else ""), onClick = onClick)
}
