package com.ipvio.stream

import android.app.Activity
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.platform.LocalContext

private const val VPN_DENIED = "Die VPN-Berechtigung wurde nicht erteilt."

/**
 * T-736: the window for a dropped or silent VPN, above every screen. Playback goes on behind it. Not shown in the small picture
 * window; there and while the app is away [VpnNotice] tells it.
 * T-737: while the kill switch blocks the app, the window says so instead: "Reconnect" (cursor there) or "Continue without
 * VPN"; Back closes it and the app stays blocked.
 */
@Composable
internal fun VpnWarningHost() {
    val ctx = LocalContext.current
    fun denied() = AppToast.show(ctx, Lang.tr(VPN_DENIED), long = true)
    // Kept while no window is open: the answer of the system's permission window arrives after the warning closed
    val consent = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { r ->
        if (r.resultCode == Activity.RESULT_OK) AppVpn.reconnect(ctx) else denied()
    }
    val warning = AppVpn.warning
    val connecting = AppVpn.state == AppVpn.St.CONNECTING || AppVpn.connectingAtStart
    val window = VpnLogic.window(AppVpn.blocked, connecting, AppVpn.blockDismissed, warning)
    if (window == VpnLogic.Window.NONE || !AppVpn.inFront || Pip.active) return
    LaunchedEffect(window, warning) { VpnNotice.cancel(ctx) }
    fun reconnect() {
        // After another VPN app took over, Android asks again; a device without that window must not close the app
        try {
            val i = AppVpn.consentIntent(ctx)
            if (i == null) AppVpn.reconnect(ctx) else consent.launch(i)
        } catch (e: Exception) { denied() }
    }
    if (window == VpnLogic.Window.BLOCKED) {
        // The first button has the cursor: the safe one. A stray OK never opens the app without the VPN
        AskDialog(
            title = if (warning == VpnLogic.Warning.GONE) VPN_GONE_TITLE else VPN_BLOCKED_TITLE, text = VPN_BLOCKED_TEXT,
            yes = VPN_CONTINUE, onNo = { reconnect() }, no = VPN_RECONNECT, onDismiss = { AppVpn.dismissBlocked() }
        ) { AppVpn.continueWithout(ctx) }
    } else if (warning != null) {
        AskDialog(
            title = VpnNotice.title(warning), text = VpnNotice.text(warning), yes = VPN_RECONNECT,
            onNo = { AppVpn.dismissWarning() }, no = "Schließen", danger = false
        ) {
            AppVpn.dismissWarning()
            reconnect()
        }
    }
}

/** T-736: the same as a system notification, only when the permission is already there. */
internal object VpnNotice {
    private const val CHANNEL = "ipvio_vpn"
    private val ID = "vpn:warning".hashCode()

    fun title(w: VpnLogic.Warning): String = if (w == VpnLogic.Warning.GONE) VPN_GONE_TITLE else VPN_SILENT_TITLE

    fun text(w: VpnLogic.Warning): String = when {
        NetGate.blocked -> VPN_BLOCKED_TEXT
        w == VpnLogic.Warning.GONE -> VPN_GONE_TEXT
        else -> VPN_SILENT_TEXT
    }

    fun show(c: Context, w: VpnLogic.Warning) {
        runCatching {
            val nm = c.getSystemService(NotificationManager::class.java) ?: return
            if (Build.VERSION.SDK_INT >= 33 && c.checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) return
            if (Build.VERSION.SDK_INT >= 26) nm.createNotificationChannel(
                NotificationChannel(CHANNEL, "VPN", NotificationManager.IMPORTANCE_DEFAULT)
            )
            val open = Intent(c, AppActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            val pi = PendingIntent.getActivity(c, ID, open, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
            @Suppress("DEPRECATION")
            val b = if (Build.VERSION.SDK_INT >= 26) Notification.Builder(c, CHANNEL) else Notification.Builder(c)
            nm.notify(
                ID,
                b.setSmallIcon(android.R.drawable.ic_popup_reminder)
                    .setContentTitle(Lang.tr(title(w))).setContentText(Lang.tr(text(w)))
                    .setContentIntent(pi).setAutoCancel(true).build()
            )
        }
    }

    fun cancel(c: Context) {
        runCatching { c.getSystemService(NotificationManager::class.java)?.cancel(ID) }
    }
}
