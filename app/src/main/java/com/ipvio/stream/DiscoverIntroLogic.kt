package com.ipvio.stream

/**
 * T-275g: the first-run intro of IPVIO Discover and the setup step for new users, pure part (no Android imports,
 * JVM-testable). `DiscoverIntro.kt` draws what these functions decide.
 *
 * No new stored key. The only marker is the existing main switch `on` of `ipvio_discover` ([DiscoverPrefsLogic.K_ON]):
 * "no stored choice" means the user has never answered, so the intro is shown; each of the three answers stores a choice,
 * so the intro is not shown again. The setup step stores the same key, so a new user who answered there never sees the
 * intro in the screen.
 *
 * Every text here is a German dictionary key (`DictT275.kt`), translated where it is drawn.
 */
object DiscoverIntroLogic {

    /** The three pills of the intro (plan section 4, point 3). */
    enum class Answer { TURN_ON, CUSTOMIZE, SKIP }

    /**
     * Value stored in `on` for [a]. "Customize" keeps Discover on (the value Settings > Discover then shows; the user can
     * switch it off there). "Skip for now" stores off: without a stored choice a new user would count as on (D3 reading of
     * [DiscoverSettingsLogic.effectiveOn]), so skipping must be written down.
     */
    fun storedOn(a: Answer): Boolean = a != Answer.SKIP

    /** "Customize" opens Settings > Discover (`SettingsNav.DISCOVER`). */
    fun opensSettings(a: Answer): Boolean = a == Answer.CUSTOMIZE

    /** Back on the setup step: the same as "Skip for now" (nothing turned on that the user did not choose). */
    val BACK = Answer.SKIP

    /**
     * The intro inside the Discover screen: a working key ([keyWorks]) and no stored choice ([stored] == null). Without a
     * key the screen keeps the "No TMDB key" state of T-275e; with a stored choice it shows the picker or "Discover is off".
     */
    fun showIntro(keyWorks: Boolean, stored: Boolean?): Boolean = keyWorks && stored == null

    /**
     * The setup step after the first playlist was added, for new users only. All must hold:
     * - [noPlaylistAtStart]: the app started without a stored playlist (the add screen opened on its own);
     * - [hasPlaylistNow]: the add screen closed with a playlist (not cancelled);
     * - [freshInstall]: the app was installed and never updated (Android's first install time equals its last update time).
     *   An existing user who updated and then removed every playlist is therefore never asked;
     * - [stored] == null: no Discover choice in this profile yet;
     * - [keyWorks]: a TMDB key works (no key = no step; the screen then shows the T-275e hint);
     * - [autoTest]: the automatic device test of a test build runs (`AutoTest.running`): no step, so the test's playlist add on a
     *   fresh install ends on Home like before the merge with the optimisation branch (the T-318 measurements need Home).
     */
    fun askInSetup(noPlaylistAtStart: Boolean, hasPlaylistNow: Boolean, freshInstall: Boolean, stored: Boolean?, keyWorks: Boolean, autoTest: Boolean = false): Boolean =
        !autoTest && noPlaylistAtStart && hasPlaylistNow && freshInstall && stored == null && keyWorks

    // ---- Texts (German dictionary keys) ----

    const val TITLE = "Nicht sicher, was du schauen willst?"
    const val WHAT = "Discover schlägt fünf Titel aus deiner Playlist vor, passend zu deiner Stimmung und deiner Zeit."
    const val LEARNS = "Es lernt aus deinen Reaktionen und deinem Verlauf, nur in diesem Profil."
    const val OPTIONAL = "Discover ist freiwillig. Du kannst das jederzeit unter Einstellungen > Discover ändern."
    const val TURN_ON = "Discover einschalten"
    const val CUSTOMIZE = "Anpassen"
    const val SKIP = "Vorerst überspringen"

    /** Label of the pill for [a]. */
    fun label(a: Answer): String = when (a) {
        Answer.TURN_ON -> TURN_ON
        Answer.CUSTOMIZE -> CUSTOMIZE
        Answer.SKIP -> SKIP
    }

    /** The three lines under the title, in order: what it does, what it learns from, that it is optional. */
    val LINES = listOf(WHAT, LEARNS, OPTIONAL)

    /** The new texts of this step: each needs a row in `DictT275.kt` (test). */
    fun newTexts(): List<String> = listOf(TITLE) + LINES + Answer.values().map { label(it) }
}
