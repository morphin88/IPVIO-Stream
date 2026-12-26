package com.ipvio.stream

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.platform.LocalContext

/**
 * T-401: the trailer a page without an automatic trailer plays on a button (Discover). Same player and same view as on
 * the detail page: [PageTrailerPlayer] under the page content, [PageTrailerControls] over it. The page hides its content
 * while [open], puts [trailerGuard] on its root and attaches [button] to the button that asks.
 */
class PageTrailer {
    class Ask(val id: String, val key: String, val title: String, val lang: String?, val play: () -> Unit)

    private var asked by mutableStateOf<Ask?>(null)
    private var run by mutableIntStateOf(0)
    val ask: Ask? get() = asked
    val runId: Int get() = run
    val button = FocusRequester()
    val guard = TrailerGuard()

    /** The picture is on the screen. */
    val open: Boolean get() = asked != null && TrailerHole.rect != null

    /** Asked for, but no picture yet. */
    val loading: Boolean get() = asked != null && TrailerHole.rect == null

    fun ask(a: Ask) { run++; asked = a }
    fun stop() { asked = null }
    fun closeByKey() { guard.closed(); asked = null }
    fun keepOnly(id: String) { if (asked?.id != id) asked = null }
}

@Composable
fun PageTrailerPlayer(t: PageTrailer) {
    val ctx = LocalContext.current
    val a = t.ask ?: return
    Box(Modifier.fillMaxSize()) {
        androidx.compose.runtime.key(t.runId) {
            TrailerPreview(a.key, active = true, modifier = Modifier.align(Alignment.Center).fillMaxWidth(0.8f).aspectRatio(16f / 9f),
                trailerLang = a.lang, delayMs = 0L, asked = true,
                onEnded = { failed ->
                    if (failed) openTrailer(ctx, a.key, a.title)
                    t.stop()
                })
        }
    }
}

@Composable
fun PageTrailerControls(t: PageTrailer) {
    // Composed after the page's own back handlers, so Back ends the trailer first
    if (t.ask != null) BackHandler { t.closeByKey() }
    // The view closed: the cursor returns to the button that asked
    var wasOpen by remember { mutableStateOf(false) }
    val open = t.open
    LaunchedEffect(open) {
        if (open) { wasOpen = true; return@LaunchedEffect }
        if (!wasOpen) return@LaunchedEffect
        wasOpen = false
        focusSoon(600) { runCatching { t.button.requestFocus() }.getOrDefault(false) }
    }
    val a = t.ask ?: return
    if (open) TrailerControls(
        start = TrailerViewLogic.STOP, playText = "Abspielen", padStart = dpx(104), padBottom = dpx(64),
        onSelect = {}, onPlay = { t.closeByKey(); a.play() }, onStop = { t.closeByKey() }
    )
}
