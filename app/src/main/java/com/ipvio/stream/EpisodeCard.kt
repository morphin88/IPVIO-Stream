package com.ipvio.stream

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage

/** Width of an episode card in design pixels: about four and a half fit on the screen. */
private const val CARD_W = 380

/** T-717: an episode as a card of the "Episode cards" layout (TV): picture, title, one quiet line. Keys as on [EpisodeRow]. */
@Composable
internal fun EpisodeCard(
    ep: Episode, em: EpMeta?, quality: String?, prog: ResumeLogic.EpPos?, dlState: Int?, hidePicture: Boolean, modifier: Modifier,
    onFocus: () -> Unit, onToggleSeen: () -> Unit, onDownload: () -> Unit, onClick: () -> Unit
) {
    var f by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(DS.RadiusCard)
    val quiet = if (f) Tok.TextHi else Muted
    FocusInkScope(f) {
        Column(
            modifier.width(dpx(CARD_W)).keyClip(shape) { f }.background(focusFill(f, Tok.Card))
                // the focus colour also frames the picture, not only the text below it
                .border(DS.PictureFocusBorder, focusFill(f), shape).focusOutline(f, shape)
                .onFocusChanged { f = it.isFocused; if (it.isFocused) onFocus() }
                .favKeys(onToggleSeen)
                .onPreviewKeyEvent { ev -> if (ev.type == KeyEventType.KeyDown && ev.key == Key.Menu) { onDownload(); true } else false }
                .clickable(onClick = onClick)
        ) {
            Box(
                Modifier.fillMaxWidth().aspectRatio(16f / 9f).background(Brush.linearGradient(listOf(lerp(Surf2, Accent1, 0.22f), Surf2))),
                contentAlignment = Alignment.Center
            ) {
                if (hidePicture) Box(Modifier.fillMaxSize().background(Color.Black))   // T-631
                else if (em?.still != null) AsyncImage(em.still, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                else FocusInkScope(false) { Text(raw = true, text = "E${ep.num}", color = Color.White, fontSize = spx(40), fontWeight = FontWeight.ExtraBold) }
                if (prog != null && prog.done) Box(Modifier.align(Alignment.TopEnd).padding(dpx(10))) { Badge("Gesehen", DS.Scrim, Accent2, AIcon.Check) }
                else if (prog != null && prog.fraction > 0.02f) Box(Modifier.align(Alignment.BottomStart).fillMaxWidth().height(DS.ProgressHeight)) {
                    Box(Modifier.fillMaxWidth(prog.fraction).fillMaxHeight().background(Accent2))
                }
            }
            Column(Modifier.padding(horizontal = dpx(16), vertical = dpx(10)), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(raw = true, text = "E${ep.num}. ${em?.name ?: ep.title}", color = Tok.TextHi, fontSize = spx(18),
                    fontWeight = if (f) FontWeight.Bold else FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                // always one line high, so all cards of a row are equally tall
                Row(horizontalArrangement = Arrangement.spacedBy(dpx(12)), verticalAlignment = Alignment.CenterVertically) {
                    val facts = listOfNotNull(em?.runtime?.let { "$it Min" }, em?.imdb?.let { "IMDb $it" }, quality)
                    Text(raw = true, text = facts.joinToString("  ·  ").ifEmpty { " " }, color = quiet, fontSize = spx(15), maxLines = 1)
                    if (dlState == DownloadStore.DONE) Text("Heruntergeladen", color = if (f) Tok.TextHi else Accent2, fontSize = spx(15), maxLines = 1)
                    else if (dlState != null && dlState >= 0) Text(raw = true, text = Lang.tr("Lädt {0} %").replace("{0}", dlState.toString()), color = if (f) Tok.TextHi else Accent2, fontSize = spx(15), maxLines = 1)
                }
            }
        }
    }
}
