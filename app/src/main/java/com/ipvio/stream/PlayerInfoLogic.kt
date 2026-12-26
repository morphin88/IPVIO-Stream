package com.ipvio.stream

import java.util.Locale

/** T-506: the one-line technical info of the colour key "Technical info". Plain Kotlin, so JVM tests cover it. */
object PlayerInfoLogic {
    /** Parts that are unknown (0 or null) are left out. [videoMime] and [audioMime] are MIME types such as "video/avc". */
    fun line(width: Int, height: Int, fps: Float, videoMime: String?, bitrate: Int, audioMime: String?, channels: Int): String {
        val parts = ArrayList<String>()
        if (width > 0 && height > 0) parts.add("$width × $height")
        if (fps > 0f) parts.add(String.format(Locale.ROOT, "%.0f fps", fps))
        short(videoMime)?.let { parts.add(it) }
        if (bitrate > 0) parts.add(String.format(Locale.ROOT, "%.1f Mbit/s", bitrate / 1_000_000f))
        short(audioMime)?.let { parts.add(if (channels > 0) "$it $channels ch" else it) }
        return parts.joinToString(" · ")
    }

    private fun short(mime: String?): String? = when (val s = mime?.substringAfter('/')?.lowercase(Locale.ROOT)) {
        null, "" -> null
        "avc" -> "H.264"
        "hevc" -> "HEVC"
        "av01" -> "AV1"
        "mp4a-latm" -> "AAC"
        "ac3" -> "AC-3"
        "eac3", "eac3-joc" -> "E-AC-3"
        else -> s.uppercase(Locale.ROOT)
    }
}
