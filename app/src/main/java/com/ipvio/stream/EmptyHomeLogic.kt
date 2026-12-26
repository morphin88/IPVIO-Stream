package com.ipvio.stream

/** T-633 (#526): the buttons of a start page without channels. No Android imports, so the JVM tests cover it. */
object EmptyHomeLogic {
    enum class Button { SHOW_LANGUAGES, RETRY, ADD, RESTORE, PROFILE, HELP }

    /**
     * In screen order. [error]: the playlist did not load; [allHidden]: the language filter hides everything, then the playlist
     * is fine and a backup is no help; [profiles]: how many there are, with one there is nothing to switch to; [help]: a help
     * page fits the error and is opened by touch (the TV shows a QR code instead).
     */
    fun buttons(error: Boolean, allHidden: Boolean, profiles: Int, help: Boolean): List<Button> = listOfNotNull(
        Button.SHOW_LANGUAGES.takeIf { allHidden },
        Button.RETRY.takeIf { error },
        Button.ADD,
        Button.RESTORE.takeIf { !allHidden },
        Button.PROFILE.takeIf { profiles > 1 },
        Button.HELP.takeIf { help }
    )

    /** The filled main button: what most likely gets the channels back. */
    fun main(error: Boolean, allHidden: Boolean): Button = if (allHidden) Button.SHOW_LANGUAGES else if (error) Button.RETRY else Button.ADD
}
