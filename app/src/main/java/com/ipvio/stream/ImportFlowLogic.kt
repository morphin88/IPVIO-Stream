package com.ipvio.stream

/**
 * T-392: what the add screen says while a playlist loads and when it fails. Pure, testable on the JVM.
 * It only reads what the load already reports ([PlaylistStore.phase], [PlaylistStore.error]); the load itself is not changed.
 * All texts are German dictionary keys.
 */
object ImportFlowLogic {

    // ---- While loading: one line per type ----

    enum class State { WAIT, RUN, DONE, OFF }

    /** Place in the load named by a [phase] text, or null when the text says nothing about it (one single file has no parts). */
    fun stage(phase: String): Int? = when {
        phase.startsWith("Zugang wird geprüft") -> 0
        phase.startsWith("Sender werden geladen") -> 1
        phase.startsWith("Filme werden geladen") -> 2
        phase.startsWith("Serien werden geladen") -> 3
        phase.startsWith("Kategorien werden geladen") || phase.startsWith("Kategorien werden erneut versucht") -> MIXED
        phase.startsWith("Kategorien werden sortiert") || phase.startsWith("Playlist wird gespeichert") -> 5
        else -> null
    }

    /** A Stalker portal delivers movies and series together, category by category. */
    const val MIXED = 4

    /** State of Live TV, Movies and Series at [stage]; a type that is switched off ([mask], see [PlaylistModeLogic]) is OFF. */
    fun states(stage: Int, mask: Int): List<State> = listOf(PlaylistModeLogic.LIVE, PlaylistModeLogic.MOVIES, PlaylistModeLogic.SERIES).mapIndexed { i, bit ->
        when {
            mask and bit == 0 -> State.OFF
            stage == MIXED -> if (i == 0) State.DONE else State.RUN
            stage > i + 1 -> State.DONE
            stage == i + 1 -> State.RUN
            else -> State.WAIT
        }
    }

    fun stateText(s: State): String = when (s) { State.WAIT -> "Folgt"; State.RUN -> "Lädt"; State.DONE -> "Fertig"; State.OFF -> "Abgewählt" }

    // ---- When it fails: the cause is the message of the load, this adds the next step ----

    enum class Act { RETRY, EDIT, LANGUAGES, CHOICE }

    /** [next] = the next step in words (null = the message says it already), [acts] = buttons, the first one gets the cursor. [calm] = not an error of anybody (cancelled). */
    data class Help(val next: String?, val acts: List<Act>, val calm: Boolean = false)

    const val LOGIN = "Vergleiche jedes Zeichen mit der Nachricht deines Anbieters, auch Groß- und Kleinschreibung. Stimmt alles, frage ihn, ob dein Abo noch läuft."
    const val ADDRESS = "Vergleiche die Adresse mit der Nachricht deines Anbieters, auch die Zahl nach dem Doppelpunkt."
    const val SERVER = "Deine Angaben sind gespeichert. Warte ein paar Minuten und versuche es erneut. Klappt es dann nicht, frage deinen Anbieter."
    const val EMPTY = "Entweder sind alle Inhalte abgewählt, oder hinter der Adresse steckt keine Playlist."
    const val FILE = "Wähle eine Datei mit der Endung .m3u oder .m3u8."

    fun help(message: String): Help {
        fun has(vararg part: String) = part.any { message.contains(it) }
        return when {
            has("abgebrochen", "mehrmals unterbrochen") -> Help(null, listOf(Act.RETRY, Act.EDIT), calm = true)
            has("Angaben unvollständig", "Backup-Server ungültig", "gültige Adresse eingeben") -> Help(null, listOf(Act.EDIT))
            has("zu groß für den Speicher") -> Help(null, listOf(Act.LANGUAGES))
            has("freier Speicherplatz") -> Help(null, listOf(Act.RETRY))
            has("Keine Sender in der Playlist") -> Help(EMPTY, listOf(Act.CHOICE, Act.EDIT))
            has("M3U-Datei", "Playlist-Datei") -> Help(FILE, emptyList())
            // 512 and the certificate: the message names the provider as the next step
            has("(512)", "Zertifikat des Anbieters") -> Help(null, listOf(Act.EDIT))
            has("Zugang abgelehnt", "Anmeldung abgelehnt", "MAC-Adresse") -> Help(LOGIN, listOf(Act.EDIT, Act.RETRY))
            has("Server nicht gefunden", "Playlist nicht gefunden", "Ungültige Adresse", "Zertifikat", "keine gültige Playlist") -> Help(ADDRESS, listOf(Act.EDIT, Act.RETRY))
            has("Handy", "WLAN", "Dateiauswahl", "Sicherung") -> Help(null, emptyList())   // the way over the phone or a backup, no playlist address involved
            else -> Help(SERVER, listOf(Act.RETRY, Act.EDIT))
        }
    }

    fun actText(a: Act): String = when (a) {
        Act.RETRY -> "Erneut versuchen"; Act.EDIT -> "Angaben ändern"; Act.LANGUAGES -> "Sprachen wählen"; Act.CHOICE -> "Auswahl ändern"
    }

    /**
     * Whether the content types of the form are stored before a load. All types on = nothing to store, except for a new playlist
     * with an older choice ([stored]) or when the user starts over ([reset]).
     */
    fun storesTypes(types: Int, stored: Int, isNew: Boolean, reset: Boolean): Boolean =
        types != PlaylistModeLogic.ALL || ((isNew || reset) && stored != types)
}
