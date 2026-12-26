package com.ipvio.stream

/** Which stored entries belong to which profile (T-554). No Android classes, covered by `ProfileFilesLogicTest`. */
object ProfileFilesLogic {
    /** Profile numbers of the stored list ("0,1,3"); only the main profile when there is none. */
    fun ids(stored: String?): List<Int> =
        (stored ?: "0").split(",").mapNotNull { it.trim().toIntOrNull() }.ifEmpty { listOf(0) }

    /**
     * The live sync logs of profile [id] among [keys]. A key is "file/list" with the file name of the profile
     * ("ipvio_hist_p2/ids"), so 1 matches neither 10 nor 21. The main profile has no suffix and is never matched.
     */
    fun liveLogKeys(keys: Collection<String>, id: Int): List<String> =
        if (id <= 0) emptyList() else keys.filter { it.substringBeforeLast('/', "").endsWith("_p$id") }
}
