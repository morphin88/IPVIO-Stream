package com.ipvio.stream

/** T-720: the rule of [Incognito]. A title watched in the mode stays unrecorded after switching off, until it is started again. */
class IncognitoLogic {
    @Volatile var on = false
    private val skipped = HashSet<String>()

    @Synchronized
    fun started(id: String): Boolean {
        if (on) { skipped += id; return false }
        skipped -= id
        return true
    }

    @Synchronized
    fun records(id: String): Boolean {
        if (on) { skipped += id; return false }
        return id !in skipped
    }
}
