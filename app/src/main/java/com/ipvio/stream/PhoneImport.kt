package com.ipvio.stream

import java.io.ByteArrayOutputStream
import java.io.InputStream
import java.net.Inet4Address
import java.net.NetworkInterface
import java.net.ServerSocket
import java.net.Socket
import java.net.URLDecoder
import kotlin.concurrent.thread

/** A playlist sent from the phone: either an M3U link or Xtream login data. */
class PhoneInput(
    val url: String,
    val host: String,
    val user: String,
    val pass: String,
) {
    val isXtream get() = url.isBlank()
}

/** Pure helper functions (testable, without Android). */
object PhoneImportLogic {
    /**
     * T-134: path of the Diagnostics report page on the phone. The server of Settings > Diagnostics sets only [PhoneImport.crash],
     * so the report must be opened here; `/transfer` needs [PhoneImport.backup] and answered "Input incomplete or invalid".
     */
    const val DIAG_PATH = "/crash"

    /** Splits "a=1&b=x%20y" into a map. */
    fun parseForm(body: String): Map<String, String> =
        body.split('&').filter { it.contains('=') }.associate {
            val k = it.substringBefore('=')
            val v = it.substringAfter('=')
            URLDecoder.decode(k, "UTF-8") to URLDecoder.decode(v, "UTF-8")
        }

    /** Validates input; null = invalid. */
    fun toInput(f: Map<String, String>): PhoneInput? {
        val url = f["url"].orEmpty().trim()
        if (url.isNotEmpty()) return if (url.startsWith("http://") || url.startsWith("https://")) PhoneInput(
            url, "", "", ""
        ) else null
        // T-082: Stalker portal (portal address and MAC address): sent as its stored address, like a list link
        if (f["portal"].orEmpty().isNotBlank()) return PhoneEditLogic.stalkerUrl(f)?.let { PhoneInput(it, "", "", "") }
        val host = f["host"].orEmpty().trim()
        val user = f["user"].orEmpty().trim()
        val pass = f["pass"].orEmpty().trim()
        return if (host.isNotEmpty() && user.isNotEmpty() && pass.isNotEmpty()) PhoneInput(
            "", host, user, pass
        ) else null
    }

    fun newCode(rnd: java.util.Random): String = (100_000 + rnd.nextInt(900_000)).toString()

    /**
     * T-667: a request that another web page made the phone's browser send. It neither uses up a code attempt nor reaches a
     * callback. Guarded are POSTs, requests with a code and `/api/`. "same-site" stays allowed: the waiting page opens
     * `/choose` on another port of the TV (T-648). Browsers send "Sec-Fetch-Site" only over HTTPS or to localhost, so on
     * the home network the "Origin" of a POST is what protects.
     */
    fun foreignRequest(method: String, path: String, query: Map<String, String>, host: String?, origin: String?, fetchSite: String?): Boolean {
        if (method != "POST" && "code" !in query && !path.startsWith("/api/")) return false
        if (fetchSite.equals("cross-site", true)) return true
        return origin != null && (host.isNullOrEmpty() || !origin.equals("http://$host", true))
    }

    /** Language of the phone page from "Accept-Language": the first of the app languages (de, en, tr, bs, hr, sr, es, fr, it), otherwise English. */
    fun langIndex(accept: String): Int {
        for (part in accept.split(',')) {
            val i = I18nCore.CODES.indexOf(part.substringBefore(';').trim().substringBefore('-').lowercase())
            if (i >= 0) return i
        }
        return 1
    }

    /** German text, otherwise translation from the app's dictionaries; if missing, the English text. */
    fun tr(li: Int, de: String, en: String): String = when (li) {
        0 -> de
        1 -> en
        else -> I18nCore.translate(de, li).takeIf { it != de } ?: en
    }

    fun page(de: Boolean): String = page(if (de) 0 else 1)
    fun message(de: Boolean, kind: String): String = message(if (de) 0 else 1, kind)

    /** What the page additionally offers (round 20). */
    class Features(val upload: Boolean = false, val transfer: Boolean = false, val crash: Boolean = false, val epg: Boolean = false, val list: Boolean = false, val keys: Boolean = false, val vpn: Boolean = false,
        /** T-140: only restoring a backup is possible (no download): a link to [restorePage] instead of the transfer page. */
        val restore: Boolean = false)

    private const val CSS = """body{font-family:system-ui,sans-serif;background:#0B0F19;color:#fff;margin:0;padding:20px;max-width:560px}
h1{font-size:22px}h2{font-size:16px;color:#9aa;margin-top:28px}a{color:#86EFAC}pre{white-space:pre-wrap;background:#171a26;padding:12px;border-radius:10px;font-size:13px}
input,textarea{width:100%;box-sizing:border-box;padding:14px;margin:6px 0;border-radius:10px;border:1px solid #333;background:#171a26;color:#fff;font-size:16px}
input[type=checkbox]{width:auto}label{display:block;margin:8px 0}
button{width:100%;padding:14px;margin-top:10px;border:0;border-radius:10px;background:#4ADE80;color:#0B0F19;font-size:17px;font-weight:700}
/* C18: follow the phone's system theme (dark stays the default) */
@media (prefers-color-scheme: light){body{background:#f4f6fb;color:#0b1220}h2{color:#5a6a8a}a{color:#15803d}pre{background:#e3e8f2}input,textarea{background:#fff;color:#0b1220;border-color:#c5cee0}}"""

    /** Small script: send a file as the body and show the response. */
    private fun sendFileJs(fn: String, path: String, codeId: String, fileId: String, statusId: String): String =
        """<script>function $fn(){var f=document.getElementById('$fileId').files[0];var c=document.getElementById('$codeId').value;if(!f){return}
document.getElementById('$statusId').textContent='…';fetch('$path?code='+encodeURIComponent(c)+'&name='+encodeURIComponent(f.name),{method:'POST',body:f})
.then(function(r){return r.text()}).then(function(t){document.open();document.write(t);document.close()}).catch(function(e){document.getElementById('$statusId').textContent='Error: '+((e&&e.message)||e)})}</script>"""

    fun page(li: Int): String = page(li, Features())

    fun page(li: Int, feats: Features): String {
        fun t(a: String, b: String) = tr(li, a, b)
        return """<!doctype html><html lang="${I18nCore.CODES.getOrElse(li) { "en" }}"><head><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1">
<title>IPVIO Stream</title><style>
body{font-family:system-ui,sans-serif;background:#0B0F19;color:#fff;margin:0;padding:20px;max-width:560px}
h1{font-size:22px}h2{font-size:16px;color:#9aa;margin-top:28px}
input,textarea,select{width:100%;box-sizing:border-box;padding:14px;margin:6px 0;border-radius:10px;border:1px solid #333;background:#171a26;color:#fff;font-size:16px}
button{width:100%;padding:14px;margin-top:10px;border:0;border-radius:10px;background:#4ADE80;color:#0B0F19;font-size:17px;font-weight:700}
@media (prefers-color-scheme: light){body{background:#f4f6fb;color:#0b1220}h2{color:#5a6a8a}input,textarea,select{background:#fff;color:#0b1220;border-color:#c5cee0}}
</style></head><body><h1>IPVIO Stream</h1>
<p>${t("Sende deine Playlist an den Fernseher. Den Code siehst du auf dem Bildschirm.", "Send your playlist to the TV. You can see the code on the screen.")}</p>
<form method="post" action="/send"><h2>${t("M3U-Link", "M3U link")}</h2>
<input name="code" inputmode="numeric" maxlength="6" placeholder="${t("Code vom Fernseher", "Code from the TV")}" required>
<textarea name="url" rows="3" placeholder="http://…/playlist.m3u"></textarea>
<button type="submit">${t("An den Fernseher senden", "Send to TV")}</button></form>
<form method="post" action="/send"><h2>${t("oder Xtream-Login", "or Xtream login")}</h2>
<input name="code" inputmode="numeric" maxlength="6" placeholder="${t("Code vom Fernseher", "Code from the TV")}" required>
<input name="host" placeholder="${t("Server (z. B. http://server.tld:8080)", "Server (e.g. http://server.tld:8080)")}">
<input name="user" placeholder="${t("Benutzername", "Username")}" autocapitalize="off">
<input name="pass" placeholder="${t("Passwort", "Password")}" autocapitalize="off">
<button type="submit">${t("An den Fernseher senden", "Send to TV")}</button></form>
<form method="post" action="/send"><h2>${t("oder Stalker-Portal", "or Stalker portal")}</h2>
<input name="code" inputmode="numeric" maxlength="6" placeholder="${t("Code vom Fernseher", "Code from the TV")}" required>
<input name="portal" placeholder="${t("Portal-Adresse (z. B. http://portal.tld:8080/c/)", "Portal address (e.g. http://portal.tld:8080/c/)")}" autocapitalize="off">
<input name="mac" placeholder="${t("MAC-Adresse (z. B. 00:1A:79:12:34:56)", "MAC address (e.g. 00:1A:79:12:34:56)")}" autocapitalize="off">
<input name="sn" placeholder="${t("Seriennummer (optional)", "Serial number (optional)")}" autocapitalize="off">
<input name="id1" placeholder="${t("Device ID (optional)", "Device ID (optional)")}" autocapitalize="off">
<input name="id2" placeholder="${t("Device ID 2 (optional)", "Device ID 2 (optional)")}" autocapitalize="off">
<select name="ids" aria-label="${t("Leere Felder", "Empty fields")}">${PhoneEditLogic.idsOptions(false, t("Leere Felder: Automatisch", "Empty fields: Automatic"), t("Leere Felder: Leer senden", "Empty fields: Send empty"))}</select>
<p>${t(SEND_EMPTY_HINT, "Choose “Send empty” only if your provider requires it or the login fails otherwise.")}</p>
<select name="model" aria-label="${t("Box-Modell (optional)", "STB model (optional)")}">${PhoneEditLogic.modelOptions(StalkerModelLogic.DEFAULT)}</select>
<button type="submit">${t("An den Fernseher senden", "Send to TV")}</button></form>""" +
            (if (feats.upload) """<h2>${t("oder Playlist-Datei vom Handy", "or a playlist file from your phone")}</h2>
<input id="uc" inputmode="numeric" maxlength="6" placeholder="${t("Code vom Fernseher", "Code from the TV")}">
<input id="uf" type="file" accept=".m3u,.m3u8,.txt,audio/x-mpegurl,application/vnd.apple.mpegurl,text/plain">
<button onclick="up()">${t("Datei hochladen", "Upload file")}</button><p id="us"></p>""" + sendFileJs("up", "/upload", "uc", "uf", "us") else "") +
            (if (feats.epg) """<form method="post" action="/epg"><h2>${t("TV-Guide-Adresse (EPG, XMLTV)", "TV guide address (EPG, XMLTV)")}</h2>
<input name="code" inputmode="numeric" maxlength="6" placeholder="${t("Code vom Fernseher", "Code from the TV")}" required>
<textarea name="epg" rows="3" placeholder="http://…/xmltv.php?username=…&amp;password=…"></textarea>
<button type="submit">${t("An den Fernseher senden", "Send to TV")}</button></form>""" else "") +
            (if (feats.list) """<h2>${t("Import & Trakt (Letterboxd, MyAnimeList, Trakt)", "Import & Trakt (Letterboxd, MyAnimeList, Trakt)")}</h2>
<p>${t("Exportdatei wählen: Letterboxd ZIP oder CSV, MyAnimeList XML. Titel, die in deiner Playlist vorkommen, kommen in Merkliste bzw. Verlauf.", "Choose the export file: Letterboxd ZIP or CSV, MyAnimeList XML. Titles found in your playlist go to the watchlist or history.")}</p>
<input id="lc" inputmode="numeric" maxlength="6" placeholder="${t("Code vom Fernseher", "Code from the TV")}">
<input id="lf" type="file">
<button onclick="lu()">${t("Liste hochladen", "Upload list")}</button><p id="ls"></p>""" + sendFileJs("lu", "/listimport", "lc", "lf", "ls") else "") +
            (if (feats.vpn) """<h2>${t("WireGuard-Konfiguration (VPN)", "WireGuard configuration (VPN)")}</h2>
<p>${t("Wähle die .conf-Datei deines VPN-Anbieters. Sie enthält einen privaten Schlüssel: sende sie nur über dein eigenes WLAN.", "Choose the .conf file of your VPN provider. It contains a private key: only send it over your own Wi-Fi.")}</p>
<input id="vc" inputmode="numeric" maxlength="6" placeholder="${t("Code vom Fernseher", "Code from the TV")}">
<input id="vf" type="file" accept=".conf,text/plain">
<button onclick="vp()">${t("Datei hochladen", "Upload file")}</button><p id="vs"></p>""" + sendFileJs("vp", "/vpn", "vc", "vf", "vs") else "") +
            (if (feats.keys) """<h2><a href="/keys">${t("API-Schlüssel eingeben (TMDB, OMDb, Untertitel)", "Enter API keys (TMDB, OMDb, subtitles)")}</a></h2>""" else "") +
            (if (feats.transfer) """<h2><a href="/transfer">${t("Einstellungen auf ein anderes Gerät übertragen", "Transfer settings to another device")}</a></h2>""" else "") +
            (if (feats.restore && !feats.transfer) """<h2><a href="/restore">${t("Sicherung einspielen", "Upload backup")}</a></h2>""" else "") +
            (if (feats.crash) """<h2><a href="/crash">${t("Letzten Absturzbericht anzeigen", "Show the last crash report")}</a></h2>""" else "") +
            "</body></html>"
    }

    /** API keys typed on the phone: trimmed with [SubSearchLogic.cleanKey]; blank fields are left out (they keep the stored key). */
    fun toKeys(f: Map<String, String>): Map<String, String> =
        listOf("tmdb", "omdb", "os", "sd", "mdb").associateWith { if (it == "mdb") MdbListLogic.cleanKey(f[it].orEmpty()) else SubSearchLogic.cleanKey(f[it].orEmpty()) }.filterValues { it.isNotEmpty() }

    /** T-219: the stored keys with the ones the phone sent on top; a key the phone did not send keeps its stored value. */
    fun mergeKeys(stored: Map<String, String>, got: Map<String, String>): Map<String, String> =
        stored + got.filterKeys { it in setOf("tmdb", "omdb", "os", "sd", "mdb") }.filterValues { it.isNotEmpty() }

    /** T-326a: API keys, step 1. Only the code field is served; the keys form is served by [keysPage] after the code is checked. */
    fun keysLoginPage(li: Int): String =
        """<!doctype html><html><head><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1"><title>IPVIO Stream</title><style>$CSS</style></head><body>
<h1>${tr(li, "API-Schlüssel", "API keys")}</h1>
<form method="post" action="/keys/open"><p>Enter the six-digit code shown on the TV.</p>
<input name="code" inputmode="numeric" maxlength="6" placeholder="${tr(li, "Code vom Fernseher", "Code from the TV")}" required><button type="submit">Open</button></form>
</body></html>"""

    /** API keys, step 2: one form with the four keys. Served only after the code was checked; the verified code travels as a hidden field (digits only), like the edit pages. */
    fun keysPage(li: Int, code: String): String {
        fun t(a: String, b: String) = tr(li, a, b)
        val verified = code.filter { it.isDigit() }.take(6)
        return """<!doctype html><html><head><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1"><title>IPVIO Stream</title><style>$CSS</style></head><body>
<h1>${t("API-Schlüssel", "API keys")}</h1>
<p>${t("Füge die Schlüssel hier ein, z. B. aus der Zwischenablage. Leere Felder lassen den gespeicherten Schlüssel unverändert.", "Paste the keys here, e.g. from the clipboard. Empty fields keep the stored key.")}</p>
<form method="post" action="/keys"><input type="hidden" name="code" value="$verified">
<h2>TMDB</h2><input name="tmdb" placeholder="${t("TMDB API-Schlüssel (v3)", "TMDB API key (v3)")}" autocapitalize="off" autocomplete="off" spellcheck="false">
<h2>OMDb</h2><input name="omdb" placeholder="${t("OMDb API-Schlüssel", "OMDb API key")}" autocapitalize="off" autocomplete="off" spellcheck="false">
<h2>OpenSubtitles</h2><input name="os" placeholder="${t("OpenSubtitles API-Schlüssel", "OpenSubtitles API key")}" autocapitalize="off" autocomplete="off" spellcheck="false">
<h2>SubDL</h2><input name="sd" placeholder="${t("SubDL API-Schlüssel", "SubDL API key")}" autocapitalize="off" autocomplete="off" spellcheck="false">
<h2>MDBList</h2><input name="mdb" placeholder="${t("MDBList API-Schlüssel", "MDBList API key")}" autocapitalize="off" autocomplete="off" spellcheck="false">
<button type="submit">${t("An den Fernseher senden", "Send to TV")}</button></form>
<p>${t("Die Schlüssel gehören nur dir. Gib sie nicht weiter.", "The keys are yours alone. Do not share them.")}</p>
</body></html>"""
    }

    /** Transfer: download a backup (optionally with playlists) or restore a backup. */
    fun transferPage(li: Int): String {
        fun t(a: String, b: String) = tr(li, a, b)
        return """<!doctype html><html><head><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1"><title>IPVIO Stream</title><style>$CSS</style></head><body>
<h1>${t("Auf ein anderes Gerät übertragen", "Transfer to another device")}</h1>
<p>${t("1. Auf dem alten Gerät die Sicherung herunterladen. 2. Auf dem neuen Gerät diese Seite öffnen und die Datei einspielen.", "1. Download the backup on the old device. 2. Open this page on the new device and upload the file.")}</p>
<form method="get" action="/backup"><h2>${t("Sicherung herunterladen", "Download backup")}</h2>
<input name="code" inputmode="numeric" maxlength="6" placeholder="${t("Code vom Fernseher", "Code from the TV")}" required>
<label><input type="checkbox" name="pl" value="1"> ${t("Playlists mit Zugangsdaten mitnehmen", "Include playlists with logins")}</label>
<button type="submit">${t("Herunterladen", "Download")}</button></form>
<h2>${t("Sicherung einspielen", "Upload backup")}</h2>
<input id="rc" inputmode="numeric" maxlength="6" placeholder="${t("Code vom Fernseher", "Code from the TV")}">
<input id="rf" type="file" accept=".json,application/json">
<button onclick="rs()">${t("Einspielen", "Restore")}</button><p id="rst"></p>""" + sendFileJs("rs", "/restore", "rc", "rf", "rst") +
            """<p>${t("Die Datei mit Playlists enthält deine Zugangsdaten. Gib sie nicht weiter.", "The file with playlists contains your logins. Do not share it.")}</p></body></html>"""
    }

    /** T-140: only the restore half of the transfer page, for a device that cannot offer a backup download (Add playlist screen). */
    fun restorePage(li: Int): String {
        fun t(a: String, b: String) = tr(li, a, b)
        return """<!doctype html><html><head><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1"><title>IPVIO Stream</title><style>$CSS</style></head><body>
<h1>${t("Sicherung einspielen", "Upload backup")}</h1>
<p>${t("1. Auf dem alten Gerät die Sicherung herunterladen. 2. Auf dem neuen Gerät diese Seite öffnen und die Datei einspielen.", "1. Download the backup on the old device. 2. Open this page on the new device and upload the file.")}</p>
<input id="rc" inputmode="numeric" maxlength="6" placeholder="${t("Code vom Fernseher", "Code from the TV")}">
<input id="rf" type="file" accept=".json,application/json">
<button onclick="rs()">${t("Einspielen", "Restore")}</button><p id="rst"></p>""" + sendFileJs("rs", "/restore", "rc", "rf", "rst") +
            """<p>${t("Die Datei mit Playlists enthält deine Zugangsdaten. Gib sie nicht weiter.", "The file with playlists contains your logins. Do not share it.")}</p></body></html>"""
    }

    /** Crash report: first ask for the code, then show the text (to copy on the phone). */
    fun crashPage(li: Int, text: String?): String {
        fun t(a: String, b: String) = tr(li, a, b)
        val esc = text?.replace("&", "&amp;")?.replace("<", "&lt;")?.replace(">", "&gt;")
        val body = when {
            text == null -> """<form method="get" action="/crash"><input name="code" inputmode="numeric" maxlength="6" placeholder="${t("Code vom Fernseher", "Code from the TV")}" required>
<button type="submit">${t("Anzeigen", "Show")}</button></form>"""
            text.isBlank() -> "<p>" + t("Kein Absturz gespeichert.", "No crash saved.") + "</p>"
            else -> "<p>" + t("Text markieren und kopieren, z. B. für einen Fehlerbericht auf GitHub.", "Select and copy the text, e.g. for a bug report on GitHub.") + "</p><pre>$esc</pre>"
        }
        return """<!doctype html><html><head><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1"><title>IPVIO Stream</title><style>$CSS</style></head><body>
<h1>${t("Absturzbericht", "Crash report")}</h1>$body</body></html>"""
    }

    private fun traktWrap(title: String, body: String): String =
        """<!doctype html><html><head><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1"><title>IPVIO Stream</title><style>$CSS</style></head><body>
<h1>$title</h1>$body</body></html>"""

    /** Trakt sign-in, step 1 on the phone: asks for the 6-digit code shown on the TV. */
    fun traktCodePage(): String = traktWrap("Trakt sign-in",
        """<form method="get" action="/trakt"><input name="code" inputmode="numeric" maxlength="6" placeholder="Code from the TV" required>
<button type="submit">Continue</button></form>""")

    /** Trakt sign-in, step 2: link to Trakt and a field for the copied "code|state" text. */
    fun traktPage(authUrl: String, code: String): String {
        val href = authUrl.replace("&", "&amp;").replace("\"", "&quot;")
        return traktWrap("Sign in to Trakt",
            """<p>1. Tap the button and sign in to Trakt.</p>
<p><a href="$href" target="_blank" rel="noopener">Sign in to Trakt</a></p>
<p>2. Trakt sends you to a page with a code. Copy the whole text shown there (code|state) and paste it below.</p>
<form method="post" action="/trakt" onsubmit="var b=this.querySelector('button');b.disabled=true;b.textContent='Sending...'"><input type="hidden" name="code" value="${code.filter { it.isDigit() }}">
<textarea name="cb" rows="3" style="width:100%" placeholder="code|state" required></textarea>
<button type="submit">Send to TV</button></form>
<p>Paste the text exactly as shown. The address of that page works as well. Tap the button once and wait: it can take up to half a minute.</p>""")
    }

    fun traktResult(text: String): String = traktWrap("Trakt", "<p>" + text.replace("&", "&amp;").replace("<", "&lt;") + "</p>")

    /** Result page of a failed Trakt sign-in: the text and, where another try can work, a link back to the sign-in step. */
    fun traktFailure(text: String, tvCode: String, retry: Boolean): String = traktWrap("Trakt",
        "<p>" + text.replace("&", "&amp;").replace("<", "&lt;") + "</p>" +
            if (retry) """<p><a href="/trakt?code=${tvCode.filter { it.isDigit() }}">Try again</a></p>""" else "")

    fun traktOutcomeText(o: TraktAuth.Outcome): String = when (o) {
        TraktAuth.Outcome.OK -> "Signed in to Trakt. You can go back to the TV."
        TraktAuth.Outcome.NO_KEYSTORE -> "This device cannot store the sign-in securely, so nothing was saved."
        TraktAuth.Outcome.NETWORK -> "Trakt could not be reached or is busy. Wait a moment and send the same text again, or tap Try again."
        TraktAuth.Outcome.REJECTED -> "Trakt did not accept this code. Tap Try again, sign in to Trakt once more and send the new text."
        TraktAuth.Outcome.NO_ATTEMPT -> "No sign-in is open on the TV (the app may have been restarted). Tap Try again."
        TraktAuth.Outcome.EXPIRED -> "The sign-in on the TV ran out after 10 minutes. Tap Try again."
        TraktAuth.Outcome.WRONG_STATE -> "This text belongs to an older sign-in. Tap Try again, sign in to Trakt once more and send the new text."
    }

    /** T-648: the page after `/send` while the TV loads the playlist and may ask for the content ([PhoneHandover.page]). */
    fun waitingPage(li: Int, code: String, ticket: String): String = PhoneHandover.page(
        I18nCore.CODES.getOrElse(li) { "en" },
        tr(li, "Playlist wird geladen", "Loading playlist"),
        tr(li, "Lass diese Seite offen. Fragt der Fernseher nach den Inhalten, kannst du sie gleich hier wählen.",
            "Keep this page open. When the TV asks for the content, you can choose it right here."),
        tr(li, "Gesendet. Schau jetzt auf den Fernseher.", "Sent. Now look at the TV."),
        code, ticket
    )

    fun message(li: Int, kind: String): String {
        val txt = when (kind) {
            "ok" -> tr(li, "Gesendet. Schau jetzt auf den Fernseher.", "Sent. Now look at the TV.")
            "code" -> tr(li, "Falscher Code. Bitte zurück und erneut versuchen.", "Wrong code. Go back and try again.")
            "bad" -> tr(li, "Eingabe unvollständig oder ungültig.", "Input incomplete or invalid.")
            "file" -> tr(li, "Die Datei konnte nicht verwendet werden.", "The file could not be used.")
            "tvfirst" -> tr(li, "Gib zuerst am Fernseher ein Passwort für die Playlists ein.", "First enter a password for the playlists on the TV.")
            "tvpass" -> tr(li, "Gib jetzt am Fernseher das Passwort der Sicherung ein.", "Now enter the password of the backup on the TV.")
            "restored" -> tr(li, "Eingespielt. Die App startet auf dem Fernseher neu.", "Restored. The app restarts on the TV.")
            else -> tr(li, "Zu viele Fehlversuche. Auf dem Fernseher neu starten.", "Too many attempts. Restart on the TV.")
        }
        return """<!doctype html><html><head><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1"></head>
<body style="font-family:system-ui,sans-serif;background:#0B0F19;color:#fff;padding:24px"><h2>$txt</h2></body></html>"""
    }
}

/**
 * T-324: what the phone page `/choose` needs from the TV. [names], [counts] and [langs] are the numbered categories; [current]
 * gives what the TV keeps right now (numbers), [opened] is called when the phone page was opened with the right code, [done]
 * with the numbers the phone keeps. All calls come from the server thread, so the callbacks post to the main thread themselves.
 */
class PhoneChoiceBridge(
    val names: List<String>, val counts: List<Int>, val langs: List<String>,
    val current: () -> Set<Int>, val opened: () -> Unit, val done: (Set<Int>) -> Unit
)

/**
 * Small server in the local network: the phone opens the displayed address and sends the playlist,
 * so nothing has to be typed on the TV. Runs only while the screen for it is open.
 * Protected by a six-digit code and a lock after 5 failed attempts.
 *
 * Round 20: additionally upload a playlist file ([saveUpload]), download/restore a backup ([backup]/[restore],
 * for transfer to another device) and read the last crash report ([crash]). What is not set
 * does not appear on the page.
 */
class PhoneImport(
    /** T-655: code and lock; shared with the phone remote while that runs. A screen whose QR code carries the code passes its own. */
    val gate: PhoneGate = PhoneGate.forNewServer(),
    private val onReceive: (PhoneInput) -> Unit
) {
    @Volatile private var server: ServerSocket? = null
    val code: String get() = gate.code
    @Volatile var port: Int = 0
        private set

    /**
     * T-648: a playlist arrived (`/send`, `/upload`): returns a ticket of [handover] when the TV will ask this phone for the content,
     * null = the plain "Sent" page. Runs on the server thread, before the playlist is handed to the TV.
     */
    var follow: ((PhoneInput) -> String?)? = null
    /** T-648: the handover the phone page asks about under `/send/status`. */
    var handover: PhoneHandover = PhoneHandover.shared

    /** Store an uploaded playlist file: (file name, content) → address "file://…" or null. */
    var saveUpload: ((String, java.io.File) -> String?)? = null
    /** Folder for uploads (temporary), set together with [saveUpload]. */
    var uploadDir: java.io.File? = null
    /** Create the backup as text; parameter = with playlists. */
    var backup: ((Boolean) -> String?)? = null
    /** Restore a backup; true = success. */
    var restore: ((String) -> Boolean)? = null
    /** T-668: true = the file needs a password, which the device now asks for itself; [restore] is then not called. */
    var restoreOnDevice: ((String) -> Boolean)? = null
    /** T-668: true = no password for a backup with playlists was typed on the device yet. */
    var playlistsLocked: () -> Boolean = { false }
    /** Receives a TV guide (XMLTV) address typed on the phone; set = the field appears on the page. */
    var onEpg: ((String) -> Unit)? = null
    /** Receives API keys typed on the phone (keys "tmdb", "omdb", "os", "sd"; only non-blank ones); set = the /keys page is active. Runs on the server thread, so the callback must post to the main thread itself. */
    var onKeys: ((Map<String, String>) -> Unit)? = null
    /** T-655: the phone opened the keys form with the right code; set = the TV shows its API keys page. Runs on the server thread. */
    var onKeysOpened: (() -> Unit)? = null
    /** Last crash report as text, null = none. */
    var crash: (() -> String?)? = null
    /** Phone search: answer a request under /api/<name> (JSON) or null = unknown. Set = the /r page is active. */
    var api: ((String, Map<String, String>) -> String?)? = null
    /** Import of an exported list file (file name, content); runs on the server thread, so the callback must post to the main thread itself. */
    var onList: ((String, ByteArray) -> Unit)? = null
    /** WireGuard configuration sent from the phone (text, checked by [VpnLogic.check] before the callback); set = the section appears on the page. Runs on the server thread, so the callback must post to the main thread itself. */
    var onVpn: ((String) -> Unit)? = null
    /** Trakt sign-in (T-031): starts a sign-in on the TV and returns its authorize URL (null = not available). */
    var traktStart: (() -> String?)? = null
    /** Trakt sign-in (T-031): finishes it with the code and state from the phone. Runs on the server thread (network). */
    var traktFinish: ((String, String) -> TraktAuth.Outcome)? = null
    /** T-082: playlists of the TV for editing on the phone (the /edit pages); set = the pages are active. */
    var playlistEdit: PhoneEditBridge? = null
    /** T-324: the content choice of a new playlist on the phone (the /choose page); set = the page is active. */
    @Volatile var choice: PhoneChoiceBridge? = null

    /** T-591: the server ended by itself, not by [stop] (the phone cannot connect any more). Runs on the server thread. */
    var onEnd: (() -> Unit)? = null

    fun start(): Boolean {
        if (server != null) return true
        val ss = (8765..8775).firstNotNullOfOrNull { p -> runCatching { ServerSocket(p) }.getOrNull() } ?: return false
        server = ss
        port = ss.localPort
        // T-591 (S15-09): a limit of connections, and a failed accept or thread start ends neither the server nor the app
        thread(isDaemon = true, name = "phone-import") {
            val ok = PhoneServerLogic(accept = { ss.accept() }, close = { it.close() }, serve = { handle(it) }, stopped = { ss.isClosed }).run()
            if (!ok) {
                runCatching { ss.close() }
                if (server === ss) { server = null; onEnd?.invoke() }
            }
        }
        return true
    }

    fun stop() { runCatching { server?.close() }; server = null }

    private class Head(
        val method: String, val path: String, val query: Map<String, String>, val len: Long, val lang: String,
        val host: String?, val origin: String?, val fetchSite: String?
    )

    private fun readHead(ins: InputStream): Head? {
        val head = ByteArrayOutputStream()
        var last4 = 0
        while (head.size() < 8192) {
            val b = ins.read()
            if (b < 0) return null
            head.write(b)
            last4 = (last4 shl 8) or b
            if (last4 == 0x0D0A0D0A) break
        }
        val text = head.toString("UTF-8")
        val lines = text.split("\r\n")
        val first = lines.firstOrNull()?.split(' ') ?: return null
        if (first.size < 2) return null
        val len = lines.firstOrNull { it.startsWith("Content-Length:", true) }?.substringAfter(':')?.trim()?.toLongOrNull() ?: 0L
        val lang = lines.firstOrNull { it.startsWith("Accept-Language:", true) }?.substringAfter(':')?.trim().orEmpty()
        val target = first[1]
        val q = if (target.contains('?')) runCatching { PhoneImportLogic.parseForm(target.substringAfter('?')) }.getOrDefault(emptyMap()) else emptyMap()
        fun header(name: String): String? = lines.firstOrNull { it.startsWith("$name:", true) }?.substringAfter(':')?.trim()
        return Head(first[0], target.substringBefore('?'), q, len, lang, header("Host"), header("Origin"), header("Sec-Fetch-Site"))
    }

    private fun readSmall(ins: InputStream, len: Long, max: Long = 8192): String? {
        if (len < 0 || len > max) return null
        val body = ByteArray(len.toInt())
        var n = 0
        while (n < len) { val r = ins.read(body, n, len.toInt() - n); if (r < 0) break; n += r }
        // T-667: a body that stops early is not used
        return if (n == len.toInt()) String(body, Charsets.UTF_8) else null
    }

    /** Body directly into a file (large playlists never sit completely in memory). */
    private fun readToFile(ins: InputStream, len: Long, f: java.io.File): Boolean {
        java.io.FileOutputStream(f).use { out ->
            val buf = ByteArray(64 * 1024)
            var left = len
            while (left > 0) {
                val r = ins.read(buf, 0, minOf(buf.size.toLong(), left).toInt())
                if (r < 0) return false
                out.write(buf, 0, r); left -= r
            }
        }
        return true
    }

    /**
     * Reads up to [len] bytes into memory without reserving [len] bytes up front: memory grows only with the data
     * that actually arrives. If the sender stops early, the bytes received so far are returned.
     */
    private fun readBody(ins: InputStream, len: Long): ByteArray {
        val chunks = ArrayList<ByteArray>()
        var total = 0
        while (total < len) {
            val chunk = ByteArray(minOf(64L * 1024, len - total).toInt())
            var n = 0
            while (n < chunk.size) { val k = ins.read(chunk, n, chunk.size - n); if (k < 0) break; n += k }
            if (n == 0) break
            chunks.add(if (n == chunk.size) chunk else chunk.copyOf(n))
            total += n
            if (n < chunk.size) break
        }
        val out = ByteArray(total)
        var pos = 0
        for (c in chunks) { c.copyInto(out, pos); pos += c.size }
        return out
    }

    private fun codeOk(given: String?): Int = gate.check(given)

    /**
     * T-648: the check of the waiting page, which asks every two seconds. A right code with the page's ticket does not reset the
     * failed attempts (else the asking would lift the lock for someone guessing); everything else counts as on every page.
     */
    private fun waitCodeOk(given: String?, ticket: String?): Int = when {
        gate.locked() -> 429
        given.orEmpty().trim() == code && handover.knows(ticket) -> 200
        else -> codeOk(given)
    }

    /** A playlist from the phone goes to the TV; the answer is the waiting page (T-648) or "Sent". */
    private fun received(li: Int, input: PhoneInput): Reply {
        val ticket = follow?.invoke(input)
        onReceive(input)
        if (ticket == null) return html(200, PhoneImportLogic.message(li, "ok"))
        return html(200, PhoneImportLogic.waitingPage(li, code, ticket))
    }

    /** Input stream that counts the bytes read, so [handle] knows how much of the body is still unread. */
    private class CountingInput(private val inner: InputStream) : InputStream() {
        var count = 0L
            private set
        override fun read(): Int = inner.read().also { if (it >= 0) count++ }
        override fun read(b: ByteArray, off: Int, len: Int): Int = inner.read(b, off, len).also { if (it > 0) count += it }
        override fun available(): Int = inner.available()
    }

    /** Skips up to [left] bytes (at most [MAX_DRAIN]); stops quietly on the end of the stream or a timeout. */
    private fun drain(ins: InputStream, left: Long) {
        if (left <= 0 || left > MAX_DRAIN) return
        runCatching {
            val buf = ByteArray(64 * 1024)
            var rest = left
            while (rest > 0) {
                val r = ins.read(buf, 0, minOf(buf.size.toLong(), rest).toInt())
                if (r < 0) break
                rest -= r
            }
        }
    }

    private class Reply(val status: Int, val body: ByteArray, val type: String = "text/html; charset=utf-8", val extra: String = "", val img: String = IMG_DEFAULT)

    private fun html(status: Int, s: String) = Reply(status, s.toByteArray(Charsets.UTF_8))

    private fun handle(s: Socket) {
        s.soTimeout = 15000
        val ins = CountingInput(s.getInputStream())
        val h = readHead(ins) ?: return
        val afterHead = ins.count
        val li = PhoneImportLogic.langIndex(h.lang)
        val feats = PhoneImportLogic.Features(saveUpload != null, backup != null, crash != null, onEpg != null, onList != null, onKeys != null, onVpn != null, restore != null)
        val r: Reply = if (PhoneImportLogic.foreignRequest(h.method, h.path, h.query, h.host, h.origin, h.fetchSite))
            html(403, PhoneImportLogic.message(li, "bad")) else when (h.method + " " + h.path) {
            "GET /" -> html(200, PhoneImportLogic.page(li, feats).let { if (api != null) RemoteLogic.withNav(li, it) else it })
            "POST /send" -> {
                val f = PhoneImportLogic.parseForm(readSmall(ins, h.len) ?: "")
                when (val c = codeOk(f["code"])) {
                    200 -> {
                        val input = PhoneImportLogic.toInput(f)
                        if (input == null) html(400, PhoneImportLogic.message(li, "bad"))
                        else received(li, input)
                    }
                    403 -> html(403, PhoneImportLogic.message(li, "code"))
                    else -> html(c, PhoneImportLogic.message(li, "lock"))
                }
            }
            // T-648: the waiting page after /send asks whether the TV wants the content choice
            "GET /send/status" -> {
                val c = waitCodeOk(h.query["code"], h.query["t"])
                val body = if (c == 200) PhoneHandover.json(handover.poll(h.query["t"])) else "{}"
                Reply(c, body.toByteArray(Charsets.UTF_8), "application/json; charset=utf-8")
            }
            // TV guide (XMLTV) address typed on the phone
            "POST /epg" -> {
                val f = PhoneImportLogic.parseForm(readSmall(ins, h.len) ?: "")
                val cb = onEpg
                when (val c = codeOk(f["code"])) {
                    200 -> {
                        val u = f["epg"].orEmpty().trim()
                        if (cb == null || !(u.startsWith("http://") || u.startsWith("https://"))) html(400, PhoneImportLogic.message(li, "bad"))
                        else { cb(u); html(200, PhoneImportLogic.message(li, "ok")) }
                    }
                    403 -> html(403, PhoneImportLogic.message(li, "code"))
                    else -> html(c, PhoneImportLogic.message(li, "lock"))
                }
            }
            // API keys typed on the phone. T-326a: GET shows only the code field; the keys form comes from POST /keys/open after the code check.
            "GET /keys" -> if (onKeys != null) html(200, PhoneImportLogic.keysLoginPage(li)) else html(404, PhoneImportLogic.message(li, "bad"))
            "POST /keys/open" -> {
                val f = PhoneImportLogic.parseForm(readSmall(ins, h.len) ?: "")
                if (onKeys == null) html(404, PhoneImportLogic.message(li, "bad"))
                else when (val c = codeOk(f["code"])) {
                    200 -> { onKeysOpened?.invoke(); html(200, PhoneImportLogic.keysPage(li, f["code"].orEmpty())) }
                    403 -> html(403, PhoneImportLogic.message(li, "code"))
                    else -> html(c, PhoneImportLogic.message(li, "lock"))
                }
            }
            // T-082: edit the playlists of the TV (the code is checked on every step)
            "GET /edit" -> html(200, PhoneEditLogic.loginPage())
            "POST /edit" -> {
                val f = readSmall(ins, h.len) ?: ""
                val code = PhoneEditLogic.field(f, "code")
                val b = playlistEdit
                when (val c = codeOk(code)) {
                    200 -> if (b == null) html(404, PhoneEditLogic.failedPage("Not available on the TV.")) else {
                        val modes = PhoneEditLogic.MODE_LABELS
                        html(200, PhoneEditLogic.editPage(b.rows(), code, modes))
                    }
                    403 -> html(403, PhoneEditLogic.failedPage("Wrong code. Go back and try again."))
                    else -> html(c, PhoneEditLogic.failedPage("Too many attempts. Restart the edit on the TV."))
                }
            }
            "POST /edit/save" -> {
                val f = readSmall(ins, h.len) ?: ""
                val b = playlistEdit
                when (val c = codeOk(PhoneEditLogic.field(f, "code"))) {
                    200 -> {
                        val s = PhoneEditLogic.parseSave(f)
                        if (b == null || s == null) html(400, PhoneEditLogic.failedPage("Input incomplete or invalid. Check the name, the address, the content and the backup servers."))
                        else b.save(s)?.let { html(400, PhoneEditLogic.failedPage(it)) } ?: html(200, PhoneEditLogic.savedPage())
                    }
                    403 -> html(403, PhoneEditLogic.failedPage("Wrong code. Go back and try again."))
                    else -> html(c, PhoneEditLogic.failedPage("Too many attempts. Restart the edit on the TV."))
                }
            }
            // T-619: delete a playlist on the same page: same code rules, and a question before anything happens
            "POST /edit/delete" -> {
                val f = readSmall(ins, h.len) ?: ""
                val code = PhoneEditLogic.field(f, "code")
                val b = playlistEdit
                when (val c = codeOk(code)) {
                    200 -> if (b == null) html(404, PhoneEditLogic.failedPage("Not available on the TV.")) else {
                        when (val step = PhoneEditLogic.deleteStep(f, b.rows())) {
                            is PhoneEditLogic.DeleteStep.Ask -> html(200, PhoneEditLogic.confirmDeletePage(step.row, code))
                            is PhoneEditLogic.DeleteStep.Delete ->
                                b.delete(step.index)?.let { html(400, PhoneEditLogic.failedPage(it)) } ?: html(200, PhoneEditLogic.deletedPage(code))
                            PhoneEditLogic.DeleteStep.Gone -> html(400, PhoneEditLogic.failedPage("Not available on the TV."))
                        }
                    }
                    403 -> html(403, PhoneEditLogic.failedPage("Wrong code. Go back and try again."))
                    else -> html(c, PhoneEditLogic.failedPage("Too many attempts. Restart the edit on the TV."))
                }
            }
            // T-324: choose the groups of a new playlist on the phone (the code is checked on every step)
            "GET /choose" -> {
                val b = choice
                val given = h.query["code"]
                if (b == null) html(404, PhoneImportLogic.message(li, "bad"))
                else if (given == null) html(200, PhoneContentPage.codePage(I18nCore.CODES.getOrElse(li) { "en" }) { a, e -> PhoneImportLogic.tr(li, a, e) })
                else when (val c = codeOk(given)) {
                    200 -> {
                        b.opened()
                        html(200, PhoneContentPage.page(I18nCore.CODES.getOrElse(li) { "en" }, { a, e -> PhoneImportLogic.tr(li, a, e) }, code, b.names, b.counts, b.langs, b.current()))
                    }
                    403 -> html(403, PhoneImportLogic.message(li, "code"))
                    else -> html(c, PhoneImportLogic.message(li, "lock"))
                }
            }
            "POST /choose" -> {
                val b = choice
                val f = if (h.len in 1..PhoneContentPage.MAX_BODY) PhoneImportLogic.parseForm(readSmall(ins, h.len, PhoneContentPage.MAX_BODY) ?: "") else null
                if (b == null) html(404, PhoneImportLogic.message(li, "bad"))
                else if (f == null) html(413, PhoneImportLogic.message(li, "bad"))
                else when (val c = codeOk(f["code"])) {
                    200 -> {
                        val keep = PhoneContentLogic.parseKeep(f["keep"], b.names.size)
                        if (keep.isEmpty()) html(400, PhoneImportLogic.message(li, "bad"))
                        else { b.done(keep); html(200, PhoneImportLogic.message(li, "ok")) }
                    }
                    403 -> html(403, PhoneImportLogic.message(li, "code"))
                    else -> html(c, PhoneImportLogic.message(li, "lock"))
                }
            }
            "POST /keys" -> {
                val f = PhoneImportLogic.parseForm(readSmall(ins, h.len) ?: "")
                val cb = onKeys
                when (val c = codeOk(f["code"])) {
                    200 -> {
                        val keys = PhoneImportLogic.toKeys(f)
                        if (cb == null || keys.isEmpty()) html(400, PhoneImportLogic.message(li, "bad"))
                        else { cb(keys); html(200, PhoneImportLogic.message(li, "ok")) }
                    }
                    403 -> html(403, PhoneImportLogic.message(li, "code"))
                    else -> html(c, PhoneImportLogic.message(li, "lock"))
                }
            }
            // Exported lists from other services (parsed on the TV)
            "POST /listimport" -> {
                val cb = onList
                val c = codeOk(h.query["code"])
                if (cb == null) html(404, PhoneImportLogic.message(li, "bad"))
                else if (c != 200) html(c, PhoneImportLogic.message(li, if (c == 403) "code" else "lock"))
                else if (h.len <= 0) html(400, PhoneImportLogic.message(li, "bad"))
                else if (h.len > MAX_LIST_UPLOAD) html(413, PhoneImportLogic.message(li, "file"))
                else {
                    cb(h.query["name"].orEmpty(), readBody(ins, h.len))
                    html(200, PhoneImportLogic.message(li, "ok"))
                }
            }
            // Playlist file: the browser sends the file as the body (small script on the page)
            "POST /upload" -> {
                val save = saveUpload; val dir = uploadDir
                val c = codeOk(h.query["code"])
                if (save == null || dir == null) html(404, PhoneImportLogic.message(li, "bad"))
                else if (c != 200) html(c, PhoneImportLogic.message(li, if (c == 403) "code" else "lock"))
                else if (h.len <= 0 || h.len > MAX_UPLOAD) html(400, PhoneImportLogic.message(li, "bad"))
                else {
                    dir.mkdirs()
                    val tmp = java.io.File(dir, "upload_" + System.currentTimeMillis() + ".part")
                    val ok = runCatching { readToFile(ins, h.len, tmp) }.getOrDefault(false)
                    val url = if (ok) save(h.query["name"].orEmpty(), tmp) else null
                    tmp.delete()
                    if (url == null) html(400, PhoneImportLogic.message(li, "file"))
                    else received(li, PhoneInput(url, "", "", ""))
                }
            }
            // WireGuard configuration (body = the .conf file); checked here, so the phone shows an error at once
            "POST /vpn" -> {
                val cb = onVpn
                val c = codeOk(h.query["code"])
                if (cb == null) html(404, PhoneImportLogic.message(li, "bad"))
                else if (c != 200) html(c, PhoneImportLogic.message(li, if (c == 403) "code" else "lock"))
                else if (h.len <= 0 || h.len > VpnLogic.MAX_BYTES) html(400, PhoneImportLogic.message(li, "file"))
                else {
                    val text = String(readBody(ins, h.len), Charsets.UTF_8)
                    if (VpnLogic.check(text) != null) html(400, PhoneImportLogic.message(li, "file"))
                    else { cb(text); html(200, PhoneImportLogic.message(li, "ok")) }
                }
            }
            "GET /transfer" -> if (backup != null) html(200, PhoneImportLogic.transferPage(li)) else html(404, PhoneImportLogic.message(li, "bad"))
            "GET /restore" -> if (restore != null) html(200, PhoneImportLogic.restorePage(li)) else html(404, PhoneImportLogic.message(li, "bad"))
            "GET /backup" -> {
                val b = backup
                val c = codeOk(h.query["code"])
                if (b == null) html(404, PhoneImportLogic.message(li, "bad"))
                else if (c != 200) html(c, PhoneImportLogic.message(li, if (c == 403) "code" else "lock"))
                else if (h.query["pl"] == "1" && playlistsLocked()) html(409, PhoneImportLogic.message(li, "tvfirst"))
                else {
                    val t = b(h.query["pl"] == "1")
                    if (t == null) html(500, PhoneImportLogic.message(li, "bad"))
                    else Reply(200, t.toByteArray(Charsets.UTF_8), "application/json; charset=utf-8", "Content-Disposition: attachment; filename=\"ipvio_backup.json\"\r\n")
                }
            }
            "POST /restore" -> {
                val rs = restore
                val c = codeOk(h.query["code"])
                if (rs == null) html(404, PhoneImportLogic.message(li, "bad"))
                else if (c != 200) html(c, PhoneImportLogic.message(li, if (c == 403) "code" else "lock"))
                else if (h.len <= 0 || h.len > 4L * 1024 * 1024) html(400, PhoneImportLogic.message(li, "bad"))
                else {
                    val bytes = ByteArray(h.len.toInt())
                    var n = 0
                    while (n < bytes.size) { val k = ins.read(bytes, n, bytes.size - n); if (k < 0) break; n += k }
                    val text = String(bytes, 0, n, Charsets.UTF_8)
                    if (restoreOnDevice?.invoke(text) == true) html(200, PhoneImportLogic.message(li, "tvpass"))
                    else if (rs(text)) html(200, PhoneImportLogic.message(li, "restored"))
                    else html(400, PhoneImportLogic.message(li, "file"))
                }
            }
            "GET /crash" -> {
                val cr = crash
                val given = h.query["code"]
                if (cr == null) html(404, PhoneImportLogic.message(li, "bad"))
                else if (given == null) html(200, PhoneImportLogic.crashPage(li, null))
                else when (val c = codeOk(given)) {
                    200 -> html(200, PhoneImportLogic.crashPage(li, cr() ?: ""))
                    403 -> html(403, PhoneImportLogic.message(li, "code"))
                    else -> html(c, PhoneImportLogic.message(li, "lock"))
                }
            }
            // Trakt sign-in (T-031): the TV starts it; the phone opens Trakt and sends back the "code|state" text
            "GET /trakt" -> {
                val start = traktStart
                val given = h.query["code"]
                if (start == null) html(404, PhoneImportLogic.message(li, "bad"))
                else if (given == null) html(200, PhoneImportLogic.traktCodePage())
                else when (val c = codeOk(given)) {
                    200 -> {
                        val url = start()
                        if (url == null) html(503, PhoneImportLogic.traktResult("Trakt is not set up in this build."))
                        else html(200, PhoneImportLogic.traktPage(url, given))
                    }
                    403 -> html(403, PhoneImportLogic.message(li, "code"))
                    else -> html(c, PhoneImportLogic.message(li, "lock"))
                }
            }
            "POST /trakt" -> {
                val fin = traktFinish
                val f = PhoneImportLogic.parseForm(readSmall(ins, h.len) ?: "")
                if (fin == null) html(404, PhoneImportLogic.message(li, "bad"))
                else when (val c = codeOk(f["code"])) {
                    200 -> {
                        val parsed = TraktLogic.parseCallback(f["cb"].orEmpty())
                        if (parsed == null) html(400, PhoneImportLogic.traktResult("Paste the text from the helper page exactly (code|state), or the whole address of that page."))
                        else {
                            val o = fin(parsed.first, parsed.second)
                            val text = PhoneImportLogic.traktOutcomeText(o)
                            if (o == TraktAuth.Outcome.OK) html(200, PhoneImportLogic.traktResult(text))
                            else html(200, PhoneImportLogic.traktFailure(text, f["code"].orEmpty(), o != TraktAuth.Outcome.NO_KEYSTORE))
                        }
                    }
                    403 -> html(403, PhoneImportLogic.message(li, "code"))
                    else -> html(c, PhoneImportLogic.message(li, "lock"))
                }
            }
            // T-160d: the remote page shows posters, which the phone loads straight from TMDB or the provider
            "GET /r" -> if (api != null) Reply(200, RemoteLogic.page(li).toByteArray(Charsets.UTF_8), img = IMG_REMOTE) else html(404, PhoneImportLogic.message(li, "bad"))
            // T-502: text typed on the phone for a field on the TV. In the body, so it is not part of an address.
            "POST /api/type" -> {
                val a = api
                val json = "application/json; charset=utf-8"
                val body = if (a != null && h.len in 1..MAX_TYPE_BODY) readSmall(ins, h.len, MAX_TYPE_BODY) else null
                val f = body?.let { runCatching { PhoneImportLogic.parseForm(it) }.getOrNull() }
                if (a == null) html(404, PhoneImportLogic.message(li, "bad"))
                else if (f == null) Reply(if (h.len > MAX_TYPE_BODY) 413 else 400, "{}".toByteArray(), json)
                else {
                    val c = codeOk(f["code"])
                    if (c != 200) Reply(c, "{}".toByteArray(), json)
                    else {
                        val j = a("type", f - "code")
                        if (j == null) Reply(400, "{}".toByteArray(), json) else Reply(200, j.toByteArray(Charsets.UTF_8), json)
                    }
                }
            }
            else -> {
                val a = api
                if (h.method == "GET" && a != null && h.path.startsWith("/api/") && h.path != "/api/type") {
                    val c = codeOk(h.query["code"])
                    if (c != 200) Reply(c, "{}".toByteArray(), "application/json; charset=utf-8")
                    else {
                        val j = a(h.path.removePrefix("/api/"), h.query)
                        if (j == null) Reply(404, "{}".toByteArray(), "application/json; charset=utf-8")
                        else Reply(200, j.toByteArray(Charsets.UTF_8), "application/json; charset=utf-8")
                    }
                } else html(404, PhoneImportLogic.message(li, "bad"))
            }
        }
        // Read the rest of an unread body (e.g. a file sent with a wrong code): if the socket closes while the phone is
        // still sending, the connection is reset and the browser shows only "Error" instead of the message.
        drain(ins, h.len - (ins.count - afterHead))
        val out = s.getOutputStream()
        val reason = when (r.status) { 200 -> "OK"; 400 -> "Bad Request"; 403 -> "Forbidden"; 404 -> "Not Found"; 409 -> "Conflict"; 413 -> "Payload Too Large"; 429 -> "Too Many Requests"; else -> "Error" }
        out.write(("HTTP/1.1 ${r.status} $reason\r\nContent-Type: ${r.type}\r\nCache-Control: no-store\r\nX-Content-Type-Options: nosniff\r\n" +
            "Content-Security-Policy: default-src 'none'; style-src 'unsafe-inline'; script-src 'unsafe-inline'; connect-src 'self'; form-action 'self'; img-src ${r.img}; frame-ancestors 'none'\r\n" +
            r.extra + "Content-Length: ${r.body.size}\r\nConnection: close\r\n\r\n").toByteArray())
        out.write(r.body)
        out.flush()
    }

    companion object {
        /** Image sources of the pages (CSP img-src): embedded images only. */
        private const val IMG_DEFAULT = "data:"
        /** T-160d: the remote page also loads posters over the network (images only; scripts stay inline-only). */
        private const val IMG_REMOTE = "data: http: https:"

        /** T-502: largest body of `POST /api/type` (500 characters, percent-encoded). */
        const val MAX_TYPE_BODY = 8192L

        /** Largest uploadable playlist file. */
        const val MAX_UPLOAD = 400L * 1024 * 1024

        /** Largest uploadable list export (Letterboxd, MyAnimeList); same limit as the file picker on the TV (ListImportUi). */
        const val MAX_LIST_UPLOAD = 16L * 1024 * 1024
        /** Largest unread body that is still read to the end before an error reply (larger ones: connection just closes). */
        const val MAX_DRAIN = 64L * 1024 * 1024

        /** Local IPv4 address of the device in the Wi-Fi/LAN (or null). T-602: the address of a VPN tunnel only when there is no other. */
        fun localIp(): String? = runCatching {
            LanAddressLogic.pick(NetworkInterface.getNetworkInterfaces().toList()
                .filter { it.isUp && !it.isLoopback }
                .flatMap { n ->
                    val tunnel = runCatching { n.isPointToPoint }.getOrDefault(false)
                    n.inetAddresses.toList().filter { it is Inet4Address && it.isSiteLocalAddress }.map { tunnel to it.hostAddress }
                })
        }.getOrNull()
    }
}
