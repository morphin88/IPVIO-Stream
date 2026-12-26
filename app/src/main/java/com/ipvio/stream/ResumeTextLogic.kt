package com.ipvio.stream

/** T-534: how a kept place is written and what "Watch now" on Home starts. Pure logic (no Android), covered by ResumeTextLogicTest. */
object ResumeTextLogic {
    /** "10 Min", under a minute "35 Sek.": a place kept after 35 seconds must not read "0 Min". */
    private fun amount(posMs: Long): String = if (posMs < 60_000L) "${posMs.coerceAtLeast(0L) / 1000} Sek." else "${posMs / 60_000L} Min"

    /** Line under a card in "Continue watching". */
    fun card(posMs: Long): String = "bei " + amount(posMs)

    /** Play button of a started movie. */
    fun button(posMs: Long): String = "Fortsetzen · " + amount(posMs)

    /**
     * The entry of "Continue watching" that "Watch now" on the start pages goes on with, or null = from the beginning.
     * Before, a started movie began at 0 there, and after 30 seconds the kept place was overwritten. Series open their page.
     */
    fun startEntry(item: Item, entries: List<Entry>): Entry? =
        if (item.kind != Kind.MOVIE || item.id.startsWith("rec:")) null else entries.firstOrNull { it.itemId == item.id && it.pos > 0L }
}
