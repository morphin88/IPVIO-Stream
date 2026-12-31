package com.ipvio.stream

/**
 * What stands in which order in the player menu "Settings" (pure logic, no Android, tests in `PlayerMenuLogicTest`).
 *
 * Every menu has one level: films, series and the archive ([film]), a live channel ([live]) and a running second picture
 * ([second]). The rows used while watching stand first. The numbers are the ids `PlayerScreen` acts on.
 */
object PlayerMenuLogic {
    const val STEP = 0
    const val SUB_STYLE = 1
    const val QUALITY = 2
    const val SPEED = 3
    const val ASPECT = 4
    const val AUTO_NEXT = 5
    const val BAR_END_TIME = 6
    const val EXTERNAL = 7
    const val SLEEP = 8
    const val LAST_CHANNEL = 9
    const val CLOCK = 10
    const val TECH = 11
    const val SKIP_OUTRO = 13
    const val END_TIME = 14
    /** Second picture: pick a channel, or open its own menu while it runs. */
    const val SECOND = 20
    const val SECOND_LAYOUT = 21
    const val SECOND_SOUND = 22
    const val SECOND_SWAP = 23
    const val SECOND_SIZE = 24
    const val SECOND_CORNER = 25
    const val SECOND_OFF = 26
    const val SUB_DELAY = 30
    const val AV_DELAY = 31
    const val TRACKS = 40
    /** T-706: Android's picture-in-picture. */
    const val PIP = 41
    /** T-713: the football field on the game pages of the Sports Hub. */
    const val FIELD = 42
    /** T-720: incognito mode. */
    const val INCOGNITO = 43
    /** T-716: arrange the buttons of the Live TV player in the picture. */
    const val ARRANGE = 44

    /**
     * T-450: the menu "Settings" of a film, an episode or an archived programme, everything on one level (before: "More
     * settings" behind it). [series] = the title has more than one episode.
     */
    fun film(series: Boolean): List<Int> = buildList {
        add(TRACKS)
        add(ASPECT)
        add(QUALITY)
        add(SPEED)
        add(SLEEP)
        if (series) { add(AUTO_NEXT); add(SKIP_OUTRO) }
        add(SUB_STYLE)
        add(SUB_DELAY)
        add(AV_DELAY)
        add(STEP)
        add(BAR_END_TIME)
        add(CLOCK)
        add(END_TIME)
        add(TECH)
        add(EXTERNAL)
    }

    /**
     * T-420: the menu "Settings" of a live channel, one level, only what makes sense there. [subtitles] = the channel has
     * subtitle tracks, [quality] = there is a choice of sources or picture tracks, [seekable] = the picture can be wound
     * back (time shift or archive), [speed] = the speed can be changed (time shift, or it is not normal at the moment).
     */
    fun live(subtitles: Boolean, quality: Boolean, lastChannel: Boolean, seekable: Boolean, speed: Boolean): List<Int> = buildList {
        add(TRACKS)
        if (subtitles) { add(SUB_STYLE); add(SUB_DELAY) }
        add(AV_DELAY)
        add(ASPECT)
        if (quality) add(QUALITY)
        add(SECOND)
        add(SLEEP)
        if (lastChannel) add(LAST_CHANNEL)
        if (speed) add(SPEED)
        if (seekable) add(STEP)
        add(CLOCK)
        add(FIELD)
        add(ARRANGE)
        add(TECH)
        add(EXTERNAL)
    }

    /** T-706: [rows] with picture-in-picture before "Open externally", where it is offered. */
    fun withPip(rows: List<Int>, offered: Boolean): List<Int> =
        if (!offered) rows else rows - EXTERNAL + listOf(PIP, EXTERNAL)

    /** T-720: [rows] with the incognito mode at the end; not in the Kids profile, where the parents see what was watched (and arrange the buttons, T-716). */
    fun withIncognito(rows: List<Int>, kids: Boolean): List<Int> = if (kids) rows - ARRANGE else rows + INCOGNITO

    /** Menu of a running second picture. Size and corner only for the small window. */
    fun second(split: Boolean): List<Int> = buildList {
        add(SECOND_SOUND)
        add(SECOND_LAYOUT)
        if (!split) { add(SECOND_SIZE); add(SECOND_CORNER) }
        add(SECOND_SWAP)
        add(SECOND_OFF)
    }

    /** Rows that are a plain switch: they show the switch instead of a word. */
    fun isSwitch(id: Int): Boolean = id == AUTO_NEXT || id == SKIP_OUTRO || id == BAR_END_TIME || id == TECH || id == FIELD || id == INCOGNITO

    /** A value that means "not in use" is shown quietly, every other one in the accent colour. [value] is the German text. */
    fun isActive(value: String): Boolean = value != "Aus" && value != "0 s"
}

/** T-393: small decisions about the bar of the player (pure logic). */
object PlayerBarLogic {
    /**
     * T-471: true when the right group of the film bar fits beside the centred transport group with at least [gap] between
     * them. All values in the same unit; [width] is the room of the whole line.
     */
    fun sideFits(width: Int, mainW: Int, sideW: Int, gap: Int): Boolean = (width - mainW) / 2 >= sideW + gap

    /** T-495: the parts of a hint ("A · B · C"), one line each. */
    fun hintLines(text: String): List<String> = text.split('·').map { it.trim() }.filter { it.isNotEmpty() }

    /** T-495: room of the hint plate between the [margin] and the centred transport group, keeping [gap] to it. */
    fun hintWidth(screen: Int, transport: Int, margin: Int, gap: Int): Int = ((screen - transport) / 2 - margin - gap).coerceAtLeast(0)

    /**
     * T-471: how much the content of a small key is scaled: with the key ([size] of [full]), a tenth more so the icons stay
     * readable from the sofa, never above its own size.
     */
    fun contentScale(size: Float, full: Float): Float = (size / full * 1.1f).coerceAtMost(1f)

    /**
     * Left edge of the name below a button: centred under it, but never closer than [margin] to an edge of the screen. All values in pixels,
     * [buttonX] and the result count from the left edge of the screen.
     */
    fun labelX(buttonX: Float, buttonW: Int, labelW: Int, screenW: Int, margin: Int): Float {
        val x = buttonX + (buttonW - labelW) / 2f
        val max = (screenW - margin - labelW).toFloat()
        return if (max <= margin) margin.toFloat() else x.coerceIn(margin.toFloat(), max)
    }
}
