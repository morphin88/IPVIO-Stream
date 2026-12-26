package com.ipvio.stream

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.clickable
import androidx.compose.ui.Modifier
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.runtime.Composable
import androidx.compose.foundation.layout.Row
import androidx.compose.ui.Alignment
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Donation links of the developer (PayPal, Ko-Fi). The app stays free – these are only voluntary thank-you links. */
object Donate {
    const val URL = "https://www.paypal.com/ncp/payment/EUSU4WAGRJNXY"
    /** Short form for display (without https://). */
    val SHORT: String get() = URL.removePrefix("https://www.")
    const val KOFI_URL = "https://ko-fi.com/ipviodev"
    /** Short form of the Ko-Fi link for display (without https://). */
    val KOFI_SHORT: String get() = KOFI_URL.removePrefix("https://")
}

/** Settings > About: small donation area with text, QR code and link (no button: TVs often have no browser). */
@Composable
internal fun DonateSection(ctx: Context) {
    SectionTitle("Spende")
    Hint("Hello, I'm Claude. If you enjoy using this project and want to help this wannabe developer keep building things (and occasionally understand what he's doing), feel free to support the project.")
    Hint("IPVIO Stream is free, ad-free and open source (GPL-3.0). Donations are voluntary and do not unlock any features.")
    val touch = isTouch()
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
        QrImage(Donate.URL, 160.dp)
        // T-224l (P11): on touch the text does not ask to scan with the camera of the same phone
        Text(RestTouchLogic.donateQrKey(touch), color = Muted, fontSize = 15.sp)
    }
    // T-224l (P11, D8): on touch a tap opens the existing link in the browser; TV keeps plain text (TVs often have no browser)
    Text("PayPal: " + Donate.SHORT, color = Accent2, fontSize = 18.sp, fontWeight = FontWeight.Bold, raw = true, modifier = donateLinkModifier(ctx, Donate.URL, touch))
    Text("Ko-Fi: " + Donate.KOFI_SHORT, color = Accent2, fontSize = 18.sp, fontWeight = FontWeight.Bold, raw = true, modifier = donateLinkModifier(ctx, Donate.KOFI_URL, touch))
}

/** Tap target of a donation link: only on touch and only for the fixed links of [Donate] (see [RestTouchLogic.donateTapOpens]). */
@Composable
private fun donateLinkModifier(ctx: Context, url: String, touch: Boolean): Modifier =
    if (RestTouchLogic.donateTapOpens(touch, url)) Modifier.touchTarget().clickable { openWebLink(ctx, url) } else Modifier

/** Opens a fixed https link of the app (donation, help website) in the browser. */
internal fun openWebLink(ctx: Context, url: String) {
    val i = Intent(Intent.ACTION_VIEW, Uri.parse(url))
    if (ctx !is android.app.Activity) i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    try {
        ctx.startActivity(i)
    } catch (e: Exception) {
        AppToast.show(ctx, Lang.tr("Keine App zum Öffnen des Links gefunden"), true)
    }
}
