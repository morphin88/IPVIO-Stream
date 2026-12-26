package com.ipvio.stream

/** T-639: a live channel enters the history only once it plays. No Android imports. */
object LiveHistoryLogic {
    /**
     * The player is ready: does the channel [itemId] enter the history now? [resolvedFor] is the address the opened stream
     * belongs to: after a zap on a portal the channel before plays on until the portal has answered, and its "ready" must not
     * count for the new channel [url]. [noted]: the channel this player recorded last, so a rebuffer or a retry writes nothing.
     */
    fun due(live: Boolean, archive: Boolean, itemId: String, url: String, resolvedFor: String, noted: String): Boolean =
        live && !archive && resolvedFor == url && noted != itemId

    /** Channels to return to after the player, the first known one wins: the one [opened] last, also a failed one, then the history. */
    fun returnTo(opened: String?, history: List<String>): List<String> = listOfNotNull(opened) + history
}
