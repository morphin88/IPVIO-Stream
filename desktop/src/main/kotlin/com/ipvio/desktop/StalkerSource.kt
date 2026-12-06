package com.ipvio.desktop

import android.content.Context
import com.ipvio.stream.Item
import com.ipvio.stream.PlaylistStore
import com.ipvio.stream.StalkerApi
import com.ipvio.stream.StalkerLogic
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.StringWriter

/** Stalker/Ministra portals on the desktop: the login, the list and the play address come from the shared code. */
object StalkerSource {
    /** The login from the form fields; null when the portal address or the MAC address is missing or wrong. */
    fun source(portal: String, mac: String, sn: String = "", id1: String = "", id2: String = ""): StalkerLogic.Source? =
        StalkerLogic.source(fixPortal(portal), mac, sn, id1, id2)

    /** A first letter lost when pasting ("ttp://…", "ttps://…") is put back; everything else stays as typed. */
    fun fixPortal(raw: String): String {
        val t = raw.trim()
        return if (t.startsWith("ttp://", true) || t.startsWith("ttps://", true)) "h$t" else t
    }

    /** Which input is wrong, in words; null when both are usable. */
    fun problem(portal: String, mac: String): String? = when {
        StalkerLogic.source(fixPortal(portal), "00:00:00:00:00:00") == null -> "The portal address is not valid (it should look like http://host/c/)."
        StalkerLogic.normMac(mac) == null -> "The MAC address is not valid (it should look like 00:1A:79:12:34:56)."
        else -> null
    }

    /** Logs in, writes the portal's list as M3U (as the Android app does) and parses it. Throws on a refused login. */
    suspend fun load(src: StalkerLogic.Source, onPhase: (String) -> Unit): List<Item> = withContext(Dispatchers.IO) {
        PlaylistStore.register(src.encode())
        val out = StringWriter()
        StalkerApi.write(src, out, onPhase, {})
        PlaylistSource.parse(out.toString())
    }

    fun isPortalAddress(url: String): Boolean = url.startsWith("stalker://")

    /** The address VLC can play: a "stalker://" entry is turned into a fresh portal address, other addresses stay. */
    suspend fun address(url: String): String? =
        if (isPortalAddress(url)) StalkerApi.resolve(Context(), url) else url

    /** The portal login an entry belongs to (to send the same headers as the portal login does); null for other addresses. */
    fun sourceFor(url: String): StalkerLogic.Source? {
        val key = StalkerLogic.itemRef(url)?.key ?: return null
        return PlaylistStore.lists.asSequence().mapNotNull { StalkerLogic.parse(it.url) }.firstOrNull { it.key == key }
    }
}
