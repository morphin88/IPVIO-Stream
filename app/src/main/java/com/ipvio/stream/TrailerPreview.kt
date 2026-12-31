package com.ipvio.stream

import android.content.Context
import android.content.ContextWrapper
import android.media.MediaCodecList
import android.net.http.SslError
import android.os.Build
import android.os.SystemClock
import android.view.ViewGroup
import android.webkit.ConsoleMessage
import android.webkit.RenderProcessGoneDetail
import android.webkit.SslErrorHandler
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.FrameLayout
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Spacer
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.ClipOp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

/** Time a way gets to report "playing" before the next way is tried (T-032). */
private const val PREVIEW_ATTEMPT_MS = 10_000L

/** After "playing", wait a moment before the hole opens: YouTube may still show a spinner or pause symbol. */
private const val REVEAL_DELAY_MS = 800L

/**
 * The WebView is taller than the visible place: the 16:9 video fills the place and YouTube's own overlays (title bar at
 * the top, logo and "More videos" at the bottom) lie in the extra space above and below, which the page covers.
 */
private const val EXTRA_HEIGHT = 0.6f

/** T-586: when creating the WebView last failed (elapsed time), null = never; see [TrailerWebLogic.mayTry]. Main thread only. */
private var webViewFailedAt: Long? = null

private fun activityOf(c: Context): ComponentActivity? =
    generateSequence(c) { (it as? ContextWrapper)?.baseContext }.filterIsInstance<ComponentActivity>().firstOrNull()

/** Diagnose lines about the WebView version and the video decoders (T-032: sound plays, picture stays black). */
private suspend fun reportDeviceForTrailer() = withContext(Dispatchers.Default) {
    runCatching {
        val ver = if (Build.VERSION.SDK_INT >= 26) WebView.getCurrentWebViewPackage()?.let { "${it.packageName} ${it.versionName}" } else null
        Diag.report("Trailer: WebView ${ver ?: "unknown"}, Android ${Build.VERSION.SDK_INT}")
    }
    runCatching {
        val dec = MediaCodecList(MediaCodecList.REGULAR_CODECS).codecInfos.filter { !it.isEncoder }
            .map { TrailerLogic.Decoder(it.name, it.supportedTypes.toList()) }
        Diag.report(TrailerLogic.decoderLine(dec))
    }
}

/** Place of the trailer (root coordinates) while it plays under the page; backgrounds leave it out. */
object TrailerHole {
    var rect by mutableStateOf<Rect?>(null)
}

/**
 * Background in [color] with a hole where the trailer plays under the page ([TrailerHole]).
 * T-296: with [skipWhenCovered] the fill is left out in a frame in which the baked billboard picture paints the whole rect opaque
 * ([BillboardCover]); it is decided while drawing, from the same states the billboard reads, so a frame never shows a gap.
 */
fun Modifier.holeBackground(color: Color, skipWhenCovered: Boolean = false): Modifier = composed {
    var origin by remember { mutableStateOf(Offset.Zero) }
    this.onGloballyPositioned { origin = it.positionInRoot() }
        .drawBehind {
            val h = TrailerHole.rect
            if (h == null) {
                if (skipWhenCovered && !BbSwitch.off(BillboardPerfLogic.DRAW_HIDDEN) && BillboardCover.covers?.invoke(Rect(origin, size)) == true) return@drawBehind
                drawRect(color)
            }
            else clipRect(h.left - origin.x, h.top - origin.y, h.right - origin.x, h.bottom - origin.y, ClipOp.Difference) { drawRect(color) }
        }
}

/**
 * Trailer behind the header, like Prime Video: starts [TrailerLogic.PREVIEW_DELAY_MS] after [active] turns true.
 *
 * The WebView is a plain Android view in the activity's content frame UNDER the Compose view: inside Compose the video
 * stays black on TV devices (Fire TV, Shield: sound only; T-032). While it plays, the app's backgrounds leave a hole at
 * [modifier]'s place ([TrailerHole], [holeBackground]); the picture behind steps aside, and the page's gradients, text and
 * buttons are drawn on top of the video. Until then the page stays as it is.
 *
 * Ends silently: when the trailer is over, when [active] turns false, when the app goes to the background, when no way
 * plays within 10 s each, or when the device has no working WebView (T-586). Never opens YouTube outside the app and
 * never takes focus.
 *
 * T-400, T-401: this is the only player of trailers in the app. A trailer started by a button passes [delayMs] = 0,
 * [asked] and [onEnded] (failed = it never played), so the page can leave the trailer view and, if nothing played, open
 * it outside the app. Both kinds switch the sound on once the player reports "playing" ([TrailerLogic.embedHtml]).
 */
@Composable
fun TrailerPreview(
    key: String?, active: Boolean, modifier: Modifier = Modifier, trailerLang: String? = null,
    delayMs: Long = TrailerLogic.PREVIEW_DELAY_MS, asked: Boolean = false, onEnded: ((failed: Boolean) -> Unit)? = null
) {
    if (!TrailerLogic.validKey(key)) return
    // Diagnose: WebView and decoders of the device, when a trailer was asked for
    LaunchedEffect(asked) { if (asked) reportDeviceForTrailer() }
    val ctx = LocalContext.current
    val activity = remember(ctx) { activityOf(ctx) }
    var resumed by remember { mutableStateOf(true) }
    val lifecycle = activity?.lifecycle
    DisposableEffect(lifecycle) {
        val obs = LifecycleEventObserver { _, ev ->
            when (ev) {
                Lifecycle.Event.ON_PAUSE -> resumed = false
                Lifecycle.Event.ON_RESUME -> resumed = true
                else -> {}
            }
        }
        lifecycle?.addObserver(obs)
        onDispose { lifecycle?.removeObserver(obs) }
    }
    val run = active && resumed
    // A new run (focus back on the header, back from the background) starts the trailer again after the delay
    var started by remember(key, run) { mutableStateOf(false) }
    var attempt by remember(key, run) { mutableStateOf(0) }
    var playing by remember(key, run) { mutableStateOf(false) }
    var shown by remember(key, run) { mutableStateOf(false) }
    var done by remember(key) { mutableStateOf(false) }
    LaunchedEffect(key, run) {
        if (!run || done) return@LaunchedEffect
        delay(delayMs)
        // T-636: not in the middle of key presses, creating the web player holds the screen for a moment
        if (!asked) Calm.await(TrailerWarmLogic.KEY_REST_MS, TrailerWarmLogic.KEY_WAIT_MAX_MS)
        // T-586: no WebView on this device a moment ago: the still picture stays
        if (TrailerWebLogic.mayTry(asked, SystemClock.elapsedRealtime(), webViewFailedAt)) started = true else done = true
    }
    LaunchedEffect(key, run, started, attempt) {
        if (!started) return@LaunchedEffect
        delay(PREVIEW_ATTEMPT_MS)
        if (!playing) {
            Diag.report("Trailer preview: way ${attempt + 1} no playback after 10 s")
            if (attempt + 1 < TrailerLogic.ATTEMPTS) attempt++ else done = true
        }
    }
    LaunchedEffect(playing) {
        if (!playing) return@LaunchedEffect
        delay(REVEAL_DELAY_MS)
        shown = true
    }
    // T-737: the WebView does not pass the kill switch: no trailer while blocked. "Not failed", so no other app is opened
    val blocked = AppVpn.blocked
    LaunchedEffect(done) { if (done) onEnded?.invoke(!playing) }
    LaunchedEffect(blocked, asked) {
        if (!blocked || !asked) return@LaunchedEffect
        AppToast.show(ctx, Lang.tr(VPN_BLOCKED_TEXT))
        onEnded?.invoke(false)
    }
    if (!run || !started || done || blocked) return
    val content = remember(activity) { activity?.findViewById<FrameLayout>(android.R.id.content) } ?: return
    androidx.compose.runtime.key(attempt) {
        val n = attempt
        val holder = remember { arrayOfNulls<WebView>(1) }
        var box by remember { mutableStateOf<Rect?>(null) }
        DisposableEffect(Unit) {
            onDispose {
                TrailerHole.rect = null
                holder[0]?.let { w ->
                    (w.parent as? ViewGroup)?.removeView(w)
                    w.stopLoading(); w.loadUrl("about:blank"); w.destroy()
                }
                holder[0] = null
            }
        }
        // Player in the app language; subtitles (app language preferred) when the trailer is in another language
        val ui = Lang.code()
        val way = TrailerLogic.attempt(n, key, preview = true, lang = TrailerLogic.langParams(ui, TrailerLogic.wantCaptions(trailerLang, ui)))
        if (way != null) {
            Spacer(modifier.onGloballyPositioned { lc ->
                // Already over, only not recomposed yet: no second WebView
                if (done) return@onGloballyPositioned
                box = lc.boundsInRoot()
                val b = lc.boundsInWindow()
                val loc = IntArray(2).also { content.getLocationInWindow(it) }
                val extra = (b.height * EXTRA_HEIGHT).toInt()
                val lp = FrameLayout.LayoutParams(b.width.toInt(), b.height.toInt() + extra).apply {
                    leftMargin = b.left.toInt() - loc[0]; topMargin = b.top.toInt() - loc[1] - extra / 2
                }
                // T-586: without a working WebView package the constructor throws; the trailer ends like one that does not play
                val w = holder[0] ?: TrailerWebLogic.create(make = { WebView(content.context) }, prepare = { it.apply {
                    TrailerWarm.done = true
                    isFocusable = false
                    isFocusableInTouchMode = false
                    setBackgroundColor(android.graphics.Color.BLACK)
                    settings.javaScriptEnabled = true
                    settings.domStorageEnabled = true
                    settings.mediaPlaybackRequiresUserGesture = false
                    webViewClient = object : WebViewClient() {
                        override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean =
                            request?.isForMainFrame != false
                        // T-470: without this the system ends the whole app when the WebView's own process dies
                        override fun onRenderProcessGone(view: WebView?, detail: RenderProcessGoneDetail?): Boolean {
                            Diag.report("Trailer: WebView process gone (crashed=${Build.VERSION.SDK_INT >= 26 && detail?.didCrash() == true})")
                            view?.let { (it.parent as? ViewGroup)?.removeView(it); it.destroy() }
                            holder[0] = null
                            done = true
                            return true
                        }
                        // Diagnostics for black-picture trailers (T-032): codes only, no addresses
                        override fun onReceivedError(view: WebView?, request: WebResourceRequest?, error: WebResourceError?) {
                            Diag.report("Trailer: WebView error ${error?.errorCode} (main page=${request?.isForMainFrame != false})")
                        }
                        // Same behaviour as the default (connection is refused); only reports the reason
                        override fun onReceivedSslError(view: WebView?, handler: SslErrorHandler?, error: SslError?) {
                            Diag.report("Trailer: SSL error ${error?.primaryError}")
                            handler?.cancel()
                        }
                        override fun onReceivedHttpError(view: WebView?, request: WebResourceRequest?, errorResponse: WebResourceResponse?) {
                            Diag.report("Trailer: HTTP ${errorResponse?.statusCode} (main page=${request?.isForMainFrame == true})")
                        }
                    }
                    webChromeClient = object : WebChromeClient() {
                        override fun onConsoleMessage(m: ConsoleMessage?): Boolean {
                            val msg = m?.message()
                            TrailerLogic.diagLine(msg)?.let { Diag.report("$it (preview way ${n + 1})") }
                            if (TrailerLogic.isPlaying(msg)) playing = true
                            // Over, or YouTube forbids embedding: back to the still picture
                            if (TrailerLogic.isEnded(msg) || TrailerLogic.isVideoBlocked(TrailerLogic.playerError(msg))) done = true
                            return true
                        }
                    }
                    loadDataWithBaseURL(way.baseUrl, way.html, "text/html", "utf-8", null)
                    holder[0] = this
                    // Index 0: under the Compose view, so the page is drawn on top
                    content.addView(this, 0, lp)
                } }, discard = { holder[0] = null; (it.parent as? ViewGroup)?.removeView(it); it.destroy() }, failed = { e ->
                    Diag.report("Trailer: no WebView on this device (${e.javaClass.simpleName})")
                    webViewFailedAt = SystemClock.elapsedRealtime()
                    done = true
                }) ?: return@onGloballyPositioned
                val old = w.layoutParams as? FrameLayout.LayoutParams
                if (old != null && (old.width != lp.width || old.height != lp.height || old.leftMargin != lp.leftMargin || old.topMargin != lp.topMargin)) w.layoutParams = lp
            })
            // Read in composition (not only inside SideEffect), so a change of "shown" or of the place recomposes and the hole follows
            val hole = if (shown) box else null
            SideEffect { TrailerHole.rect = hole }
            LaunchedEffect(hole != null) { if (hole != null) Diag.report("Trailer preview: picture shown (way ${n + 1})") }
        }
    }
}
