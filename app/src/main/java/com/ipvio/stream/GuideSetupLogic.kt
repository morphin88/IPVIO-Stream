package com.ipvio.stream

/** T-630: when the TV guide offers to set the guide up, and when Settings warns that there is no address. */
object GuideSetupLogic {
    /** Status lines of the guide ([Xmltv.status]); German source strings, translated on screen. */
    const val NO_ADDRESS = "Keine EPG-Adresse gefunden"
    const val LOADING = "Wird geladen …"
    const val NOT_STARTED = "Noch nicht geladen"

    /** The guide can still bring data: no panel yet. [busy] = a load or read of the guide file runs. */
    fun loading(busy: Boolean, status: String): Boolean = busy || status == LOADING || status == NOT_STARTED

    /** One panel instead of the rows' "no guide data" line: the list has channels and none of them has a show. */
    fun showPanel(channels: Int, loading: Boolean, anyData: Boolean): Boolean = channels > 0 && !loading && !anyData

    /** No guide address at all: Settings shows the status as a warning, with the next step. */
    fun addressMissing(status: String): Boolean = status == NO_ADDRESS
}
