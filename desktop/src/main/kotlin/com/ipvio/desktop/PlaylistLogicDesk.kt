package com.ipvio.desktop

object PlaylistLogicDesk {
    /** True for an address that is only a template word ("http://HOST/", "http://host", "http://example.com"): nothing can play there. */
    fun isPlaceholder(url: String): Boolean {
        val host = runCatching { java.net.URI(url.trim()).host }.getOrNull()?.lowercase() ?: return false
        return host == "host" || host == "example.com" || host == "localhost.invalid" || host == "your.host" || host == "server"
    }
}
