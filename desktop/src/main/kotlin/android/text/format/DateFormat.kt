package android.text.format

import android.content.Context

/** Desktop stand-in: the 24-hour setting follows the locale's time pattern. */
object DateFormat {
    @Suppress("UNUSED_PARAMETER")
    fun is24HourFormat(c: Context): Boolean {
        val p = (java.text.DateFormat.getTimeInstance(java.text.DateFormat.SHORT) as? java.text.SimpleDateFormat)?.toPattern() ?: "HH:mm"
        return !p.contains('a')
    }
}
