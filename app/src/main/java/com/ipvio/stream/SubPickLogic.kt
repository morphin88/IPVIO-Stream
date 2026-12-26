package com.ipvio.stream

/** T-506: a subtitle searched on the phone belongs to the title it was searched for. Plain Kotlin, so JVM tests cover it. */
object SubPickLogic {
    /** [searchKey] and [currentKey] are the subtitle keys of a title or episode; "" means no film or episode is running. */
    fun stillRunning(searchKey: String, currentKey: String): Boolean = searchKey.isNotEmpty() && searchKey == currentKey
}
