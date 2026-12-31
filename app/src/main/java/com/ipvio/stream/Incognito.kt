package com.ipvio.stream

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/**
 * T-720: incognito mode. While it is on, nothing that is watched or searched is remembered: no history, no "Continue
 * watching", no watched marks, no search history. The mode itself is not stored either: it ends with the app.
 * The stores ask here, next to the rule for private categories ([PrivateCats]).
 */
object Incognito {
    private val session = IncognitoLogic()

    var on by mutableStateOf(false)
        private set

    fun set(v: Boolean) { session.on = v; on = v }

    /** Switches and says so on screen (key of a remote, player menu). */
    fun toggle(c: Context) {
        set(!on)
        AppToast.show(c, Lang.tr(if (on) "Inkognito-Modus an: Es wird nichts gemerkt" else "Inkognito-Modus aus"))
    }

    /** A title or channel is started. False = do not write it to the history. */
    fun started(id: String): Boolean = session.started(id)

    /** Progress of a running title. False = do not store it. */
    fun records(id: String): Boolean = session.records(id)
}
