package com.ipvio.stream

import androidx.compose.ui.input.key.Key

/** Digit of a remote control key (0-9) or -1. */
internal fun digitOf(k: Key): Int = when (k) {
    Key.Zero, Key.NumPad0 -> 0; Key.One, Key.NumPad1 -> 1; Key.Two, Key.NumPad2 -> 2
    Key.Three, Key.NumPad3 -> 3; Key.Four, Key.NumPad4 -> 4; Key.Five, Key.NumPad5 -> 5
    Key.Six, Key.NumPad6 -> 6; Key.Seven, Key.NumPad7 -> 7; Key.Eight, Key.NumPad8 -> 8
    Key.Nine, Key.NumPad9 -> 9; else -> -1
}
/** Error when a Stalker portal gives no play address (details: [StalkerApi.lastDetail]). */
internal const val STALKER_NO_ADDRESS = "Das Portal hat keine Abspiel-Adresse geliefert. Später erneut versuchen."

internal val SLEEP_MIN = listOf(0, 15, 30, 45, 60, 90, 120)

internal enum class Panel { NONE, TRACKS, SUBSEARCH, SUBSTYLE, QUALITY, SPEED, ASPECT, MENU, STEP, EPISODES, SLEEP, ARCHIVE, CLOCK, ENDOV, SUBDELAY, AVDELAY, SECOND }

internal class Flash(val icon: PIcon?, val text: String?)

internal class MenuEntry(val id: Int, val label: String, val trailing: String?, val chevron: Boolean, val on: Boolean = false)

internal val SPEEDS = listOf(0.5f, 0.75f, 1f, 1.25f, 1.5f, 2f)
internal val ASPECTS get() = General.ASPECT_NAMES
internal val STEP_OPTIONS = listOf(5, 10, 15, 30, 60)
