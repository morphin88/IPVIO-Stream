package com.ipvio.desktop

import org.json.JSONArray

/** Which GitHub release is the newest desktop version (no network here, so it can be tested on its own). */
object DesktopUpdateLogic {
    /** Only addresses under this release folder are ever downloaded. */
    const val DOWNLOAD_PREFIX = "https://github.com/morphin88/IPVIO-Stream/releases/download/"
    const val MSI_NAME = "IPVIO-Stream-Desktop.msi"

    data class Release(val version: String, val url: String, val size: Long)

    /** "desktop-v0.8.1" or "0.8.1" as numbers; null when it is not a version. */
    fun parse(v: String): List<Int>? {
        val s = v.trim().removePrefix("desktop-v").removePrefix("v")
        if (!Regex("""\d+(\.\d+){0,3}""").matches(s)) return null
        return s.split('.').map { it.toIntOrNull() ?: return null }
    }

    fun compare(a: List<Int>, b: List<Int>): Int {
        for (i in 0 until maxOf(a.size, b.size)) {
            val c = (a.getOrElse(i) { 0 }).compareTo(b.getOrElse(i) { 0 })
            if (c != 0) return c
        }
        return 0
    }

    fun isNewer(candidate: String, current: String): Boolean {
        val a = parse(candidate) ?: return false
        val b = parse(current) ?: return true
        return compare(a, b) > 0
    }

    /** The release with the highest version that has the installer: drafts, other tags and foreign download addresses are skipped. */
    fun latest(json: String): Release? {
        val arr = runCatching { JSONArray(json) }.getOrNull() ?: return null
        var best: Release? = null
        var bestV: List<Int>? = null
        for (i in 0 until arr.length()) {
            val r = arr.optJSONObject(i) ?: continue
            if (r.optBoolean("draft")) continue
            val tag = r.optString("tag_name")
            if (!tag.startsWith("desktop-v")) continue
            val v = parse(tag) ?: continue
            val assets = r.optJSONArray("assets") ?: continue
            for (k in 0 until assets.length()) {
                val a = assets.optJSONObject(k) ?: continue
                val url = a.optString("browser_download_url")
                if (a.optString("name") != MSI_NAME || !url.startsWith(DOWNLOAD_PREFIX)) continue
                if (bestV == null || compare(v, bestV) > 0) { best = Release(tag.removePrefix("desktop-v"), url, a.optLong("size")); bestV = v }
            }
        }
        return best
    }
}
