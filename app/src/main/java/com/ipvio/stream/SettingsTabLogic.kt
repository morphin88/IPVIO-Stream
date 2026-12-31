package com.ipvio.stream

/**
 * T-656: the tabs of the long settings pages and the tab bar that can be wider than the screen. Names are dictionary keys,
 * translated like every other text. The settings search opens a page on one of these names. No Android imports.
 */
internal object SettingsTabLogic {
    const val AT_START = "Beim Start"
    const val CONTROLS = "Bedienung"
    const val TRAILER = "Trailer"
    const val NETWORK = "DNS & VPN"
    const val REMOTE = "Fernbedienung"   // T-715
    val GENERAL = listOf(AT_START, CONTROLS, TRAILER, NETWORK, REMOTE)

    const val PLAYBACK = "Wiedergabe"
    const val INTRO = "Intro und nächste Folge"
    const val CLOCK = "Uhr im Bild"
    const val BUFFER = "Netzwerk und Bildrate"
    val PLAYER = listOf(PLAYBACK, INTRO, CLOCK, BUFFER, "Zusatzbild", "Quelle & Qualität")

    const val SOUND = "Ton"
    const val SUBTITLES = "Untertitel"
    const val SUB_STYLE = "Untertitel-Stil"
    val AUDIO = listOf(SOUND, SUBTITLES, SUB_STYLE)

    const val GUIDE = "TV-Programm"
    const val CHANNELS = "Sender"
    const val REWIND = "Zurückspulen und Aufnehmen"
    const val REMINDERS = "Erinnerungen"
    val LIVE = listOf(GUIDE, CHANNELS, CONTROLS, REWIND, REMINDERS)

    const val LISTS = "Playlists"
    const val LANGUAGES = "Sprachen der Inhalte"
    const val REFRESH = "Automatisch aktualisieren"
    const val SERVERS = "Eigene Server"   // T-713
    val PLAYLISTS = listOf(LISTS, LANGUAGES, REFRESH, SERVERS)

    const val FILM_KEYS = "TMDB & OMDb"
    const val SUB_KEYS = "Untertitel"
    const val MDB_KEYS = "MDBList"
    val API_KEYS = listOf(FILM_KEYS, SUB_KEYS, MDB_KEYS)

    /**
     * Where the tab bar scrolls so that the open tab is on screen, or null while it is. [start] is measured from the
     * starting edge of the row (the right one in right-to-left languages), like the scroll position [value].
     */
    fun reveal(value: Int, viewport: Int, start: Int, width: Int): Int? = when {
        viewport <= 0 -> null
        start < value -> start
        start + width > value + viewport -> start + width - viewport
        else -> null
    }

    /** An arrow stands beside the row only when it is wider than the screen. Before the first layout [max] is huge. */
    fun overflows(max: Int): Boolean = max > 0 && max < Int.MAX_VALUE
}
