package com.ipvio.stream

import java.net.URLDecoder

// T-082: pure logic of editing playlists on the phone (no Android imports, see CLAUDE.md section 17).

/**
 * T-082: playlists edited on the phone. The phone page is opened from the TV ("Edit with phone") and lists all
 * playlists; each one can be renamed, given another main server or backup servers, and get another content mode.
 * Stalker portals are edited with their portal address, MAC address and optional serial number and device IDs.
 * Access uses the six-digit code of [PhoneImport], checked on every step.
 */
object PhoneEditLogic {
    /** Shown when the address of the edit dialog is not valid (German key, see DictT082). */
    const val ADDRESS_INVALID = "Adresse ist ungültig. Beginnt mit http:// oder https://."

    /** Content modes on the phone page (English, the phone pages are English); same order as PlaylistMode 0..2. */
    val MODE_LABELS = listOf("Live TV + movies & series", "Live TV only", "Movies & series only")   // T-371: the page now shows tick boxes; kept for the call

    /** Kinds of playlist as the phone page knows them. */
    const val KIND_M3U = "m3u"
    const val KIND_XTREAM = "xtream"
    const val KIND_STALKER = "stalker"

    /** One playlist as shown on the phone page. */
    data class Row(val index: Int, val name: String, val url: String, val mode: Int, val backups: List<String>, val kind: String)

    /** A save request from the phone page, checked. */
    data class Save(val index: Int, val name: String, val url: String, val mode: Int, val backups: List<String>)

    /** T-619: what a request to /edit/delete means. */
    sealed class DeleteStep {
        /** The playlist is not on the TV (any more), or the request names none: nothing happens. */
        object Gone : DeleteStep()
        /** First press: ask before anything is deleted. */
        data class Ask(val row: Row) : DeleteStep()
        /** The question was answered: delete the playlist with the number [index]. */
        data class Delete(val index: Int) : DeleteStep()
    }

    /** T-619: deleted only when the request carries the confirmation of the question page (`confirm=1`). */
    fun deleteStep(body: String, rows: List<Row>): DeleteStep {
        val index = field(body, "i").trim().toIntOrNull() ?: return DeleteStep.Gone
        val row = rows.firstOrNull { it.index == index } ?: return DeleteStep.Gone
        return if (field(body, "confirm") == "1") DeleteStep.Delete(index) else DeleteStep.Ask(row)
    }

    /** T-619: the host of a playlist for the question page, never its login data. */
    fun hostLabel(r: Row): String {
        val address = if (r.kind == KIND_STALKER) StalkerLogic.parse(r.url)?.portal.orEmpty() else r.url
        return address.substringAfter("://").substringBefore('/').substringBefore('?').substringBefore('#').substringAfterLast('@')
    }

    /** Form pairs in order (backup servers are sent several times under the same key). */
    fun pairs(body: String): List<Pair<String, String>> =
        body.split('&').filter { it.contains('=') }.map {
            URLDecoder.decode(it.substringBefore('='), "UTF-8") to URLDecoder.decode(it.substringAfter('='), "UTF-8")
        }

    /** The value of one field (first occurrence), empty if missing. */
    fun field(body: String, key: String): String = pairs(body).firstOrNull { it.first == key }?.second.orEmpty()

    /**
     * Stalker address from the form fields portal, mac, sn, id1, id2, model and ids (optional ones may be empty).
     * T-738: `ids` = [StalkerLogic.IDS_EMPTY] sends empty fields empty; missing or any other value = automatic.
     * Null = portal address or MAC address invalid (same check as the TV add screen, see [StalkerLogic.source]).
     */
    fun stalkerUrl(f: Map<String, String>): String? =
        StalkerLogic.source(
            f["portal"].orEmpty(), f["mac"].orEmpty(), f["sn"].orEmpty(), f["id1"].orEmpty(), f["id2"].orEmpty(), f["model"].orEmpty(), StalkerLogic.sendsEmpty(f["ids"])
        )?.encode()

    /** Same rule as [HostFailoverLogic] for backup servers: http(s) address with a host, no spaces. */
    private val backupRule = Regex("""^https?://[^\s/?#]+(?:/[^\s?#]*)?$""", RegexOption.IGNORE_CASE)

    /**
     * Checks a save request. Null = invalid: no index, empty name, no valid address (an http(s) address, or a Stalker
     * portal with a valid MAC address), content mode outside 0..2, no content type ticked (T-371), or an invalid backup server.
     */
    fun parseSave(body: String): Save? {
        val index = field(body, "i").trim().toIntOrNull() ?: return null
        val name = field(body, "name").trim()
        var mode = field(body, "mode").trim().toIntOrNull() ?: return null
        if (name.isEmpty() || mode !in 0..2) return null
        // T-371: the page sends the ticked types as `t` fields (live, movies, series); the legacy `mode` stays for older pages
        val ticked = pairs(body).filter { it.first == "t" }.map { it.second }
        if (ticked.isNotEmpty() || field(body, "tt") == "1") mode = PlaylistModeLogic.maskFromFields(ticked)?.let { PlaylistModeLogic.codeOf(it) } ?: return null   // no type ticked: refused
        val url = if (field(body, "kind") == KIND_STALKER) {
            stalkerUrl(pairs(body).toMap()) ?: return null
        } else {
            field(body, "url").trim()
        }
        if (PlaylistLogic.normalizeUrl(url) == null) return null
        val backups = pairs(body).filter { it.first == "b" }.map { it.second.trim() }.filter { it.isNotEmpty() }
        if (backups.any { !backupRule.matches(it) }) return null
        return Save(index, name, url, mode, backups)
    }

    private fun esc(s: String): String = s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;")

    private const val STYLE = """body{font-family:system-ui,sans-serif;background:#0B0F19;color:#fff;margin:0;padding:16px;max-width:620px}
h1{font-size:22px}h2{font-size:17px;color:#9aa;margin:0 0 6px}
form{border:1px solid #2a2f40;border-radius:12px;padding:14px;margin:14px 0;background:#121624}
input,select{width:100%;box-sizing:border-box;padding:12px;margin:5px 0;border-radius:10px;border:1px solid #333;background:#171a26;color:#fff;font-size:16px}
button{padding:12px 18px;border-radius:999px;border:0;background:#86EFAC;color:#0B0F19;font-size:16px;font-weight:600;margin-top:6px}
p{color:#c8ccd8}
.danger{background:#B91C1C;color:#fff}.row{margin:-8px 0 22px;border:0;padding:0;background:none}
/* C18: follow the phone's system theme (dark stays the default) */
@media (prefers-color-scheme: light){body{background:#f4f6fb;color:#0b1220}h2{color:#5a6a8a}p{color:#3a4a6b}form{background:#fff;border-color:#c5cee0}input,select{background:#fff;color:#0b1220;border-color:#c5cee0}}"""

    private fun page(title: String, body: String): String =
        """<!doctype html><html><head><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1"><style>$STYLE</style></head>
<body><h1>${esc(title)}</h1>$body</body></html>"""

    /** First page: the code. */
    fun loginPage(): String = page("Edit playlists",
        """<form method="post" action="/edit"><p>Enter the six-digit code shown on the TV.</p>
<input name="code" inputmode="numeric" maxlength="6" placeholder="Code" required><button type="submit">Open</button></form>""")

    /** The address part of one row: a Stalker portal has its own fields, other playlists one address field. */
    private fun addressFields(r: Row): String {
        if (r.kind != KIND_STALKER) return "<label>Address (main server)</label><input name=\"url\" value=\"${esc(r.url)}\" required>"
        val s = StalkerLogic.parse(r.url) ?: return "<label>Address (main server)</label><input name=\"url\" value=\"${esc(r.url)}\" required>"
        return "<label>Portal address</label><input name=\"portal\" value=\"${esc(s.portal)}\" required>" +
            "<label>MAC address</label><input name=\"mac\" value=\"${esc(s.mac)}\" required>" +
            "<label>Serial number (optional)</label><input name=\"sn\" value=\"${esc(s.sn)}\">" +
            "<label>Device ID (optional)</label><input name=\"id1\" value=\"${esc(s.id1)}\">" +
            "<label>Device ID 2 (optional)</label><input name=\"id2\" value=\"${esc(s.id2)}\">" +
            "<label>Empty fields</label><select name=\"ids\">${idsOptions(s.sendEmpty, "Automatic", "Send empty")}</select>" +
            "<p>Choose \"Send empty\" only if your provider requires it or the login fails otherwise.</p>" +
            "<label>STB model</label><select name=\"model\">${modelOptions(s.model)}</select>"
    }

    /** T-738: the `<option>` list for empty serial number and device IDs. */
    fun idsOptions(sendEmpty: Boolean, automatic: String, empty: String): String =
        "<option value=\"\"${if (sendEmpty) "" else " selected"}>${esc(automatic)}</option>" +
            "<option value=\"${StalkerLogic.IDS_EMPTY}\"${if (sendEmpty) " selected" else ""}>${esc(empty)}</option>"

    /** The `<option>` list of the box models (#75, T-186); [selected] is cleaned, so an unknown value selects the default. */
    fun modelOptions(selected: String): String {
        val sel = StalkerModelLogic.clean(selected)
        return StalkerModelLogic.MODELS.joinToString("") { m -> "<option value=\"$m\"${if (m == sel) " selected" else ""}>$m</option>" }
    }

    /** The playlists with an edit form each. [code] is repeated in every form (checked again on save). */
    fun editPage(rows: List<Row>, code: String, modes: List<String>): String {
        if (rows.isEmpty()) return page("Edit playlists", "<p>No playlist is saved on the TV.</p>")
        val forms = rows.joinToString("") { r ->
            // T-371 (#440): three tick boxes instead of one list; `mode` stays as a hidden field for older versions of the TV
            val typeBoxes = listOf("live" to ("Live TV" to PlaylistModeLogic.LIVE), "movies" to ("Movies" to PlaylistModeLogic.MOVIES), "series" to ("Series" to PlaylistModeLogic.SERIES))
                .joinToString("") { (v, p) ->
                    "<label style=\"display:flex;gap:8px;align-items:center\"><input style=\"width:auto\" type=\"checkbox\" name=\"t\" value=\"$v\"${if (PlaylistModeLogic.maskOf(r.mode) and p.second != 0) " checked" else ""}> ${p.first}</label>"
                }
            // Backup servers belong to Xtream playlists only (the app ignores them for M3U); one empty field for a new one
            val backupFields = if (r.kind != KIND_XTREAM) "" else
                r.backups.joinToString("") { b -> "<input name=\"b\" value=\"${esc(b)}\" placeholder=\"Backup server\">" } +
                    "<input name=\"b\" value=\"\" placeholder=\"Another backup server (optional)\">"
            val backupLabel = if (r.kind != KIND_XTREAM) "" else "<label>Backup servers</label>"
            val hidden = "<input type=\"hidden\" name=\"code\" value=\"${esc(code)}\">" +
                "<input type=\"hidden\" name=\"i\" value=\"${r.index}\"><input type=\"hidden\" name=\"kind\" value=\"${r.kind}\">"
            val title = "${esc(r.name)} <small>(${r.kind})</small>"
            "<form method=\"post\" action=\"/edit/save\"><h2>$title</h2>$hidden" +
                "<label>Name</label><input name=\"name\" value=\"${esc(r.name)}\" required>" +
                addressFields(r) +
                "<label>Content (at least one)</label>$typeBoxes<input type=\"hidden\" name=\"tt\" value=\"1\"><input type=\"hidden\" name=\"mode\" value=\"${PlaylistModeLogic.legacyCode(PlaylistModeLogic.maskOf(r.mode))}\">$backupLabel$backupFields" +
                "<button type=\"submit\">Save</button></form>" +
                // T-619: its own form, so Enter in a field of the form above never deletes; the TV asks first
                "<form class=\"row\" method=\"post\" action=\"/edit/delete\"><input type=\"hidden\" name=\"code\" value=\"${esc(code)}\">" +
                "<input type=\"hidden\" name=\"i\" value=\"${r.index}\"><button class=\"danger\" type=\"submit\">Delete playlist</button></form>"
        }
        return page("Edit playlists", forms)
    }

    /** T-619: the list again, with the code the page already has (checked again like every step). */
    private fun backForm(code: String, label: String): String =
        "<form method=\"post\" action=\"/edit\"><input type=\"hidden\" name=\"code\" value=\"${esc(code)}\"><button type=\"submit\">${esc(label)}</button></form>"

    /** T-619: the question before a playlist is deleted. */
    fun confirmDeletePage(r: Row, code: String): String = page("Delete playlist?",
        "<p><b>${esc(r.name)}</b><br>${esc(hostLabel(r))}</p><p>The playlist is removed from the TV. This cannot be undone.</p>" +
            "<form method=\"post\" action=\"/edit/delete\"><input type=\"hidden\" name=\"code\" value=\"${esc(code)}\">" +
            "<input type=\"hidden\" name=\"i\" value=\"${r.index}\"><input type=\"hidden\" name=\"confirm\" value=\"1\">" +
            "<button class=\"danger\" type=\"submit\">Delete</button></form>" + backForm(code, "Cancel"))

    fun deletedPage(code: String): String = page("Deleted", "<p>The TV removes the playlist now.</p>" + backForm(code, "Back to playlists"))

    fun savedPage(): String = page("Saved", "<p>Saved. The TV applies the change now; a new address is checked and loaded there.</p>")

    fun failedPage(text: String): String = page("Not saved", "<p>${esc(text)}</p>")
}
