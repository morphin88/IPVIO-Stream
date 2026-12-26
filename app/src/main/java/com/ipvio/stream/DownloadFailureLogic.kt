package com.ipvio.stream

/** T-476: why a download failed or waits, as German keys of the dictionaries. Pure logic without Android imports. */
object DownloadFailureLogic {
    const val REFUSED = "Der Anbieter lehnt den Download ab (Fehler {0})."
    const val NO_SPACE = "Nicht genug freier Speicher für einen Download."
    const val UNREADABLE = "Die Datei ließ sich nicht laden."
    const val NOT_STARTED = "Der Download konnte nicht gestartet werden."
    const val WAITS_WIFI = "Wartet auf WLAN"
    const val WAITS_NETWORK = "Wartet auf das Netzwerk"

    /** [httpCode] = answer of the server when it refused, [messages] = messages of the error and its causes. */
    fun reason(httpCode: Int?, messages: List<String>): String = when {
        httpCode != null -> REFUSED
        messages.any { it.contains("ENOSPC") || it.contains("No space left", ignoreCase = true) } -> NO_SPACE
        else -> UNREADABLE
    }

    /** What a waiting download waits for, or null when it only waits for its turn. */
    fun waitsFor(requirementsMet: Boolean, wifiOnly: Boolean): String? =
        if (requirementsMet) null else if (wifiOnly) WAITS_WIFI else WAITS_NETWORK
}
