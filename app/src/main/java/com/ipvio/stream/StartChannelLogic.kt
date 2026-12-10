package com.ipvio.stream

/**
 * Issue #210: a fixed start channel. With "Play last channel at start" on and a channel chosen, the app starts on that channel
 * however it was closed. Pure logic, no Android.
 */
object StartChannelLogic {
    /** The id of the chosen start channel when it is set and still a live channel of the list ([isLive]); otherwise null. */
    fun target(chosenId: String, isLive: (String) -> Boolean): String? = chosenId.trim().takeIf { it.isNotEmpty() && isLive(it) }

    /** Value to store when the menu entry is used on [itemId]: the channel is chosen, or cleared when it already is the start channel. */
    fun toggle(chosenId: String, itemId: String): String = if (chosenId == itemId) "" else itemId
}
