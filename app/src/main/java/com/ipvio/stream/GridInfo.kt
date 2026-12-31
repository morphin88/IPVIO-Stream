package com.ipvio.stream

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import coil.compose.AsyncImage
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest

/**
 * T-665: small details strip above the grid of a title list: title, facts and the beginning of the description of the
 * highlighted title, its picture at the end. It takes no focus. Own composable, because the highlighted position changes on every step.
 */
@Composable
internal fun GridInfo(state: BrowseState, list: List<Item>) {
    var shown by remember { mutableStateOf<Item?>(null) }
    LaunchedEffect(list) {
        snapshotFlow { if (list is BrowsePaged) list.at(state.focused) else list.getOrNull(state.focused) }.collectLatest { item ->
            if (item == null) return@collectLatest
            if (shown != null) delay(GridInfoLogic.REST_MS)
            shown = item
        }
    }
    Box(Modifier.fillMaxWidth().height(dpx(GridInfoLogic.HEIGHT)).clipToBounds()) {
        Crossfade(shown, animationSpec = tween(if (Look.motion == 0) 0 else 300), label = "gi") { item ->
            if (item != null) GridInfoOf(item)
        }
    }
}

@Composable
private fun GridInfoOf(item: Item) {
    val m = rememberFullMeta(item, rememberMeta(item))
    Box(Modifier.fillMaxSize()) {
        // T-070: no large picture with "Weak device"
        val picture = m?.backdrop?.takeIf { !DevicePerf.reduceVisuals }
        if (picture != null) Box(Modifier.align(Alignment.CenterEnd).fillMaxWidth(0.42f).fillMaxHeight()) {
            AsyncImage(cardBackdrop(picture), null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
            Box(Modifier.fillMaxSize().background(sideGradient(0f to Bg, 0.55f to Bg.copy(alpha = 0.25f), 1f to Bg.copy(alpha = 0f))))
            Box(Modifier.fillMaxSize().background(Brush.verticalGradient(0.6f to Color.Transparent, 1f to Bg)))
        }
        Column(Modifier.fillMaxWidth(0.6f).padding(start = dpx(4), top = dpx(12)), verticalArrangement = Arrangement.spacedBy(dpx(8))) {
            Text(raw = true, text = item.shownTitle, color = Tok.TextHi, fontSize = spx(36), lineHeight = spx(42), fontWeight = FontWeight.ExtraBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            HeroMetaLine(item, m)
            m?.overview?.takeIf { it.isNotBlank() }?.let {
                Text(raw = true, text = it, color = Tok.TextMid, fontSize = spx(19), lineHeight = spx(27), maxLines = GridInfoLogic.DESC_LINES, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}
