package com.ipvio.stream

/**
 * T-631 (issue #513): the episode pictures of one series can be hidden on its page. No Android classes, covered by
 * `EpisodePicturesLogicTest`.
 *
 * Stored per profile in the file of the other per-title choices ("ipvio_variants"), which backup, sync and profiles carry
 * already. The entry of a series is [key]; it is a text, and it only exists while the pictures are hidden.
 */
object EpisodePicturesLogic {
    /** Title ids start with "m_", "s_" or "l_", so this never meets the source choice stored under the plain id. */
    private const val PREFIX = "nopics:"
    const val HIDDEN = "1"

    fun key(seriesId: String): String = PREFIX + seriesId

    fun hidden(stored: String?): Boolean = stored == HIDDEN

    /** Label of the button: what OK does now. */
    fun label(hidden: Boolean): String = if (hidden) "Folgenbilder anzeigen" else "Folgenbilder ausblenden"
}
