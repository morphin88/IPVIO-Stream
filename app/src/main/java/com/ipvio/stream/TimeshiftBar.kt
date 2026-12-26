package com.ipvio.stream

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.media3.exoplayer.ExoPlayer
import kotlinx.coroutines.delay

/**
 * T-527c (issue #495): the live controls above [below] (the recently watched channels) with the rewind bar on top,
 * while a live buffer runs. Without the bar the layout is that of [below] alone.
 * The bar takes the focus only from [below] (Up), so Up from the keys keeps reaching the recent channels first.
 */
@Composable
internal fun TimeshiftSection(
    player: ExoPlayer,
    channel: Item?,
    epg: () -> List<EpgEntry>,
    limitMs: Long,
    spaceLimited: () -> Boolean,
    catchup: Boolean,
    open: () -> Boolean,
    below: @Composable () -> Unit
) {
    val shown = TimeshiftBarLogic.shown(live = true, catchup = catchup, buffer = LiveTimeshift.active, simple = Boomer.enabled)
    var belowHeight by remember { mutableIntStateOf(0) }
    var belowFocused by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxWidth()) {
        // A new buffer (other channel) drops a position chosen before
        if (shown) key(LiveTimeshift.version) {
            TimeshiftBar(player, channel, epg, limitMs, spaceLimited, open) { belowFocused || belowHeight == 0 }
        }
        Box(Modifier.onSizeChanged { belowHeight = it.height }.onFocusChanged { belowFocused = it.hasFocus }) { below() }
    }
}

/**
 * The rewindable span, the position and how far back the buffer reaches. Left and Right (or a finger) only move a
 * preview; one jump follows on OK, on lifting the finger or after a short pause, because every jump reopens the stream.
 * Everything that changes every second is read in here only.
 */
@Composable
private fun TimeshiftBar(
    player: ExoPlayer,
    channel: Item?,
    epg: () -> List<EpgEntry>,
    limitMs: Long,
    spaceLimited: () -> Boolean,
    open: () -> Boolean,
    mayFocus: () -> Boolean
) {
    val tap = LiveTimeshift.tap ?: return
    var now by remember { mutableLongStateOf(tap.nowMs()) }
    var oldest by remember { mutableLongStateOf(tap.oldestMs()) }
    var pos by remember { mutableLongStateOf(LiveTimeshift.posMs(player)) }
    var short by remember { mutableStateOf(spaceLimited()) }
    /** Chosen position in buffer time, null = none. */
    var target by remember { mutableStateOf<Long?>(null) }
    /** Counts the steps: each one starts the pause anew. */
    var steps by remember { mutableIntStateOf(0) }
    var focused by remember { mutableStateOf(false) }
    var dragging by remember { mutableStateOf(false) }
    val stepper = remember { TimeshiftBarLogic.Stepper() }

    fun refresh() {
        now = tap.nowMs()
        oldest = tap.oldestMs()
        pos = LiveTimeshift.posMs(player)
        short = spaceLimited()   // plain field of the buffer, no Compose state: read again here
    }
    LaunchedEffect(Unit) { while (true) { refresh(); delay(500) } }

    fun commit() {
        val t = target ?: return
        target = null
        // Dropped when the controls closed or the channel changed meanwhile
        if (!open() || LiveTimeshift.tap !== tap || tap.closed) return
        refresh()
        if (!TimeshiftBarLogic.seekable(oldest, now)) return
        val at = TimeshiftBarLogic.clamp(t, oldest, now)
        if (at >= now) { if (TimeshiftBarLogic.needsJump(at, pos, now)) LiveTimeshift.goLive(player); player.play() }
        else LiveTimeshift.seekBy(player, at - LiveTimeshift.posMs(player))
        refresh()
    }
    LaunchedEffect(steps, dragging) {
        if (target != null && !dragging) { delay(TimeshiftBarLogic.COMMIT_MS); commit() }
    }

    fun move(dir: Int, repeat: Boolean) {
        refresh()
        if (!TimeshiftBarLogic.seekable(oldest, now)) return
        val delta = stepper.press(System.currentTimeMillis(), repeat, dir, AppSettings.seekStep * 1000L, now - oldest)
        if (delta != 0L) target = TimeshiftBarLogic.clamp((target ?: pos) + delta, oldest, now)
        // Also a skipped repeat keeps the pause from running out while the key is held
        steps++
    }

    // Programme starts: only what is already loaded, no request to the provider
    var starts by remember(channel?.id) { mutableStateOf<List<Long>>(emptyList()) }
    val guide = epg()
    LaunchedEffect(channel?.id, guide) {
        starts = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Default) {
            val more = channel?.let { Xmltv.forItem(it) + EpgFull.peek(it).orEmpty() }.orEmpty()
            (guide + more).map { it.start }.distinct()
        }
    }

    val at = target?.let { TimeshiftBarLogic.clamp(it, oldest, now) } ?: pos
    val span = (now - oldest).coerceAtLeast(1L)
    Column(Modifier.fillMaxWidth().padding(bottom = 10.dp)) {
        // Time runs from left to right in every language, like the film timeline
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Box(
                Modifier.fillMaxWidth().height(touchHeight(32.dp))
                    .pointerInput(Unit) {
                        detectTapGestures { o ->
                            refresh()
                            target = TimeshiftBarLogic.targetAt(o.x, size.width, oldest, now)
                            commit()
                        }
                    }
                    .pointerInput(Unit) {
                        detectHorizontalDragGestures(
                            onDragStart = { dragging = true },
                            onDragEnd = { dragging = false; commit() },
                            onDragCancel = { dragging = false; target = null }
                        ) { ch, _ -> ch.consume(); target = TimeshiftBarLogic.targetAt(ch.position.x, size.width, oldest, now) }
                    }
                    .focusProperties { canFocus = focused || mayFocus() }
                    .onFocusChanged {
                        // Leaving the bar by remote cancels what was not confirmed yet
                        if (focused && !it.isFocused) target = null
                        focused = it.isFocused
                    }
                    .onKeyEvent { e ->
                        if (e.type != KeyEventType.KeyDown) return@onKeyEvent false
                        when (e.key) {
                            Key.DirectionLeft -> { move(-1, e.nativeKeyEvent.repeatCount > 0); true }
                            Key.DirectionRight -> { move(1, e.nativeKeyEvent.repeatCount > 0); true }
                            Key.DirectionCenter, Key.Enter -> { if (e.nativeKeyEvent.repeatCount == 0) commit(); true }
                            // Any other key (media keys, Up, Down) acts as usual; the preview is given up first
                            else -> { target = null; false }
                        }
                    }
                    .focusable()
            ) {
                Canvas(Modifier.fillMaxSize()) {
                    val w = 2.dp.toPx()
                    val h = 14.dp.toPx()
                    for (f in TimeshiftBarLogic.marks(starts, tap.startedWall, oldest, now))
                        drawRect(PT.T2, Offset((f * size.width - w / 2f).coerceIn(0f, size.width - w), (size.height - h) / 2f), Size(w, h))
                }
                PSeekTrack(Modifier.fillMaxSize(), pos = { at - oldest }, dur = { span }, buffered = { 0L }, segs = { emptyList() }, focused = focused || target != null)
                if (focused || target != null) Box(
                    Modifier
                        .layout { m, c ->
                            val p = m.measure(c.copy(minWidth = 0, minHeight = 0))
                            val x = (TimeshiftBarLogic.fraction(at, oldest, now) * c.maxWidth - p.width / 2f).toInt()
                                .coerceIn(0, (c.maxWidth - p.width).coerceAtLeast(0))
                            layout(p.width, p.height) { p.place(x, -(p.height + 6.dp.roundToPx())) }
                        }
                        .playerSurface(DS.RadiusBadge)
                        .height(30.dp).padding(horizontal = 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(raw = true, text = TimeshiftBarLogic.positionText(at, now), color = PT.T2, fontSize = DS.TextBody, fontWeight = FontWeight.Bold, style = TNUM, maxLines = 1)
                }
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            Text(TimeshiftBarLogic.spanText(now - oldest, limitMs), color = PT.T2, fontSize = DS.TextHint, style = TNUM, maxLines = 1)
            if (short) Text("Wenig freier Speicher: kürzer als eingestellt", color = PT.T2, fontSize = DS.TextHint, maxLines = 1)
        }
    }
}
