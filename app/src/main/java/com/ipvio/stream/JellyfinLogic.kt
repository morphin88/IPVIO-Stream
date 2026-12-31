package com.ipvio.stream

import org.json.JSONObject

/** T-709 (#621): addresses and answers of a Jellyfin server. No Android. */
object JellyfinLogic {
    const val ID_PREFIX = "jf:"
    const val PAGE = 200

    /** A title of the server. [type] is "Movie", "Series" or "Episode"; [positionMs] is where the server says it was left. */
    data class Entry(
        val id: String, val name: String, val type: String, val year: Int?, val season: Int?, val episode: Int?,
        val positionMs: Long, val played: Boolean
    )

    /** The server address as typed, with "http://" when no scheme is given and without a trailing slash; null when unusable. */
    fun base(typed: String): String? {
        var s = typed.trim()
        if (s.isEmpty() || s.any { it.isWhitespace() } || '?' in s || '#' in s) return null
        if (!s.startsWith("http://", true) && !s.startsWith("https://", true)) s = "http://$s"
        // the part after "://" must name a host, also when only the scheme was typed
        val rest = s.substringAfter("://").trimEnd('/')
        return if (rest.isEmpty() || rest.startsWith("/")) null else s.substringBefore("://") + "://" + rest
    }

    private fun quoted(s: String) = s.filter { it != '"' && it != '\\' && it.code in 32..126 }

    /** The "Authorization" header every request carries; [token] after sign-in. */
    fun authorization(deviceId: String, device: String, version: String, token: String?): String =
        "MediaBrowser Client=\"IPVIO Stream\", Device=\"${quoted(device).ifEmpty { "TV" }}\", DeviceId=\"${quoted(deviceId)}\", " +
            "Version=\"${quoted(version)}\"" + (token?.let { ", Token=\"${quoted(it)}\"" } ?: "")

    fun listPath(userId: String, type: String, start: Int): String =
        "/Items?userId=$userId&IncludeItemTypes=$type&Recursive=true&SortBy=SortName&SortOrder=Ascending&StartIndex=$start&Limit=$PAGE"

    fun episodesPath(userId: String, seriesId: String): String = "/Shows/$seriesId/Episodes?userId=$userId"

    /** The file as it is, without conversion by the server. */
    fun streamUrl(base: String, itemId: String, token: String): String = "$base/Videos/$itemId/stream?static=true&ApiKey=$token"

    fun posterUrl(base: String, itemId: String): String = "$base/Items/$itemId/Images/Primary?maxWidth=200"

    /** (token, user id) of the sign-in answer. */
    fun signedIn(body: String): Pair<String, String>? = runCatching {
        val o = JSONObject(body)
        val token = o.optString("AccessToken")
        val user = o.optJSONObject("User")?.optString("Id").orEmpty()
        (token to user).takeIf { token.isNotEmpty() && user.isNotEmpty() }
    }.getOrNull()

    /** The titles of a list answer; entries without an id or a name are left out. */
    fun entries(body: String): List<Entry> {
        val a = runCatching { JSONObject(body).getJSONArray("Items") }.getOrNull() ?: return emptyList()
        return (0 until a.length()).mapNotNull { i ->
            val o = a.optJSONObject(i) ?: return@mapNotNull null
            val id = o.optString("Id")
            val name = o.optString("Name")
            if (id.isEmpty() || name.isEmpty() || !id.all { it.isLetterOrDigit() || it == '-' }) return@mapNotNull null
            val data = o.optJSONObject("UserData")
            Entry(
                id, name, o.optString("Type"),
                o.optInt("ProductionYear", 0).takeIf { it > 0 },
                if (o.has("ParentIndexNumber")) o.optInt("ParentIndexNumber") else null,
                if (o.has("IndexNumber")) o.optInt("IndexNumber") else null,
                (data?.optLong("PlaybackPositionTicks") ?: 0L) / 10_000L,
                data?.optBoolean("Played") == true
            )
        }
    }

    /** The row text: "S02E05 · Title" for an episode, "Title (2020)" otherwise. */
    fun label(e: Entry): String = when {
        e.type == "Episode" && e.season != null && e.episode != null ->
            "S" + e.season.toString().padStart(2, '0') + "E" + e.episode.toString().padStart(2, '0') + " · " + e.name
        e.year != null -> e.name + " (" + e.year + ")"
        else -> e.name
    }
}
