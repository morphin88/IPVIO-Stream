package com.ipvio.stream

import android.content.Context
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * T-124 (DESIGN.md 4.4): short messages as a glass pill at the bottom, like the sports alert. Replaces the system toast.
 * [AppToastHost] sits above the app in `MainActivity`; as long as no host is on screen (or for the player files that stay
 * unchanged) the old system toast is used, so a message is never lost.
 */
object AppToast {
    private var text by mutableStateOf<String?>(null)
    private var stamp by mutableStateOf(0L)
    private var long by mutableStateOf(false)
    @Volatile internal var hosted = false

    fun show(ctx: Context, message: CharSequence, long: Boolean = false) {
        val t = AppToastLogic.clean(message)
        if (t.isEmpty()) return
        if (!hosted) { Toast.makeText(ctx, t, if (long) Toast.LENGTH_LONG else Toast.LENGTH_SHORT).show(); return }
        this.long = long
        text = t
        stamp = System.nanoTime()
    }

    internal val current: String? get() = text
    internal val key: Long get() = stamp
    internal val isLong: Boolean get() = long
    internal fun clear() { text = null }
}

/** The toast pill: bottom centre, takes no focus. */
@Composable
fun AppToastHost() {
    DisposableEffect(Unit) { AppToast.hosted = true; onDispose { AppToast.hosted = false } }
    val t = AppToast.current
    LaunchedEffect(AppToast.key) {
        if (AppToast.current != null) { kotlinx.coroutines.delay(AppToastLogic.durationMs(AppToast.isLong)); AppToast.clear() }
    }
    Box(Modifier.fillMaxSize().padding(bottom = 48.dp), contentAlignment = Alignment.BottomCenter) {
        AnimatedVisibility(visible = t != null, enter = fadeIn(focusTween()), exit = fadeOut(focusTween())) {
            Box(
                Modifier.widthIn(max = 720.dp).clip(RoundedCornerShape(DS.RadiusField)).background(Tok.GlassStrong)
                    .border(DS.Line, DS.GlassLine, RoundedCornerShape(DS.RadiusField)).padding(horizontal = 28.dp, vertical = 12.dp)
            ) {
                Text(raw = true, text = t ?: "", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center, maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}
