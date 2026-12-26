package com.ipvio.stream

import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.compose.LocalLifecycleOwner

internal fun canStartFromBoot(ctx: Context): Boolean =
    android.os.Build.VERSION.SDK_INT < 29 || Settings.canDrawOverlays(ctx)

/** The window with the manual way, shown by [AutoStartGuideHost] above whatever page is open. */
internal object AutoStartGuide {
    var open by mutableStateOf(false)
}

private val handler = Handler(Looper.getMainLooper())
private var pending: Runnable? = null

/**
 * Opens the page on which the permission can be given (see [AutoStartLogic]); where no page of this device leads there,
 * the guide is shown instead.
 */
internal fun openOverlaySettings(ctx: Context) {
    pending?.let { handler.removeCallbacks(it) }
    pending = null
    val owner = generateSequence(ctx) { (it as? ContextWrapper)?.baseContext }.filterIsInstance<LifecycleOwner>().firstOrNull()
    fun attempt(index: Int) {
        val target = AutoStartLogic.TARGETS.getOrNull(index)
        if (target == null) {
            AutoStartGuide.open = true
            return
        }
        if (!start(ctx, intentFor(ctx, target))) {
            attempt(index + 1)
            return
        }
        // Without a lifecycle there is no way to tell whether a page came up: trust the start
        if (owner == null) return
        val check = Runnable {
            pending = null
            val inFront = owner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)
            if (AutoStartLogic.tryNext(inFront, canStartFromBoot(ctx))) attempt(index + 1)
        }
        pending = check
        handler.postDelayed(check, AutoStartLogic.CHECK_AFTER_MS)
    }
    attempt(0)
}

private fun intentFor(ctx: Context, t: AutoStartLogic.Target): Intent {
    val i = Intent()
    t.action?.let { i.action = it }
    t.component?.let { i.setClassName(it.first, it.second) }
    if (t.withPackage) i.data = Uri.parse("package:" + ctx.packageName)
    return i
}

/** Starts [intent] unless it would only reach a placeholder. */
private fun start(ctx: Context, intent: Intent): Boolean {
    val info = ctx.packageManager.resolveActivity(intent, 0)?.activityInfo
    if (info != null && !AutoStartLogic.usable(info.packageName, info.name)) return false
    return try {
        ctx.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        true
    } catch (e: Exception) {
        false
    }
}

/** [canStartFromBoot], looked up again every time the app comes back to the front (and when [key] changes). */
@Composable
internal fun rememberBootPermission(ctx: Context, key: Any? = Unit): Boolean {
    var granted by remember(key) { mutableStateOf(canStartFromBoot(ctx)) }
    val owner = LocalLifecycleOwner.current
    DisposableEffect(owner, key) {
        val o = LifecycleEventObserver { _, e -> if (e == Lifecycle.Event.ON_RESUME) granted = canStartFromBoot(ctx) }
        owner.lifecycle.addObserver(o)
        onDispose { owner.lifecycle.removeObserver(o) }
    }
    return granted
}

/** Place once in the app root. */
@Composable
internal fun AutoStartGuideHost() {
    if (!AutoStartGuide.open) return
    val ctx = LocalContext.current
    val granted = rememberBootPermission(ctx)
    LaunchedEffect(granted) {
        if (granted) {
            AutoStartGuide.open = false
            reportOverlayState(ctx)
        }
    }
    AppDialog({ AutoStartGuide.open = false }) { AutoStartGuideCard(ctx) { AutoStartGuide.open = false } }
}

@Composable
internal fun AutoStartGuideCard(ctx: Context, onClose: () -> Unit) {
    val start = rememberStartFocus()
    // The general settings of the device, offered only where they are more than a placeholder
    val settings = remember { Intent(Settings.ACTION_SETTINGS) }
    val hasSettings = remember {
        ctx.packageManager.resolveActivity(settings, 0)?.activityInfo?.let { AutoStartLogic.usable(it.packageName, it.name) } == true
    }
    WindowCard(720.dp, scroll = true, gap = 10.dp) {
        WindowTitle("Berechtigung selbst erteilen")
        WindowText("Öffnet sich die Seite dafür nicht von selbst, erlaubst du den Autostart so:")
        WindowText("1. Öffne die Einstellungen des Geräts.\n2. Apps > Besonderer App-Zugriff > Über anderen Apps einblenden\n3. IPVIO Stream erlauben.")
        WindowText("Gibt es den Punkt nicht (oft bei Fire TV und TV-Boxen), geht es von einem Computer aus mit diesem adb-Befehl:")
        WindowText(AutoStartLogic.adbCommand(ctx.packageName), raw = true)
        WindowText("Sobald du zurück bist, prüft die App die Berechtigung selbst.")
        WindowButtons {
            if (hasSettings) PillButton("Einstellungen des Geräts öffnen", light = true, modifier = Modifier.focusRequester(start)) {
                start(ctx, Intent(Settings.ACTION_SETTINGS))
            }
            PillButton("Schließen", modifier = if (hasSettings) Modifier else Modifier.focusRequester(start), onClick = onClose)
        }
    }
}

/** Shows the result of the permission check so the "Prüfen" button gives visible feedback. */
internal fun reportOverlayState(ctx: Context) {
    val msg = if (canStartFromBoot(ctx)) "Berechtigung erteilt. Der Autostart ist bereit."
    else "Berechtigung fehlt noch. Bitte „Einstellung öffnen“ wählen und IPVIO Stream erlauben."
    AppToast.show(ctx, Lang.tr(msg), true)
}
