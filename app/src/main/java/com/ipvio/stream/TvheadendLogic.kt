package com.ipvio.stream

/** T-708 (#622): Tvheadend's own exports. Pure logic. */
object TvheadendLogic {
    /** ".../playlist/channels", also with "auth/" and ".m3u", keeping a web root in front and the query behind. */
    private val PLAYLIST = Regex("""^(https?://[^?#]*?)/playlist/(auth/)?channels(?:\.m3u)?(\?[^#]*)?$""")

    /** The guide address that belongs to a Tvheadend channel playlist, or null for any other address. */
    fun guideUrl(playlist: String): String? = PLAYLIST.find(playlist.trim())?.let { m ->
        val (base, auth, query) = m.destructured
        "$base/xmltv/${auth}channels$query"
    }
}
