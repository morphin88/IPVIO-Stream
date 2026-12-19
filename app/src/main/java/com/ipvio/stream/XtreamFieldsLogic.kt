package com.ipvio.stream

/**
 * T-308: the fields of a provider's JSON entry (get_live_streams, get_vod_streams, get_series, episodes of get_series_info) that
 * [XtreamLogic] reads. [XtreamApi] keeps only these and skips every other value without making a text of it. A series entry
 * carries plot, cast, director, genre, backdrops and more, which were read into texts and thrown away for every entry; on the
 * weak-device test 3,987 MB were allocated for a 75 MB list. Pure Kotlin, no Android imports.
 *
 * The set must contain every key that [XtreamLogic] (and the callers in [XtreamApi]) read from an entry; `XtreamFieldsLogicTest`
 * checks that the entry builders give the same text from a full entry and from the kept fields only.
 */
object XtreamFieldsLogic {
    /** Keys read by the entry builders. "category_ids" is only the fallback for a missing "category_id". */
    private val KEPT: Set<String> = hashSetOf(
        "stream_id", "series_id", "id", "name", "epg_channel_id", "stream_icon", "category_id", "category_ids",
        "tv_archive", "tv_archive_duration", "year", "releaseDate", "release_date", "added", "tmdb", "tmdb_id",
        "container_extension", "cover", "last_modified", "season", "episode_num"
    )

    /** true = the value of this key is read, false = it is skipped. */
    fun wanted(key: String): Boolean = key in KEPT

    /** Initial size of the field table of one entry: the kept keys of one entry (at most 12) fit without growing. */
    const val TABLE = 16
}
