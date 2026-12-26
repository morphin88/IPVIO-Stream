package com.ipvio.stream

/** T-583: a search text is marked before its look-up on the portal, so it runs once. No Android imports. */
internal object SearchMarkLogic {
    /** Runs [block]; when it does not come to its end (cancelled or failed), [takeBack] removes the mark, so the same text can be searched again. */
    suspend fun <T> marked(takeBack: () -> Unit, block: suspend () -> T): T {
        var settled = false
        try {
            return block().also { settled = true }
        } finally {
            if (!settled) takeBack()
        }
    }
}
