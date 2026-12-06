package android.widget

import android.content.Context

/** Desktop stand-in: short messages are dropped until the desktop app has its own message line. */
class Toast private constructor() {
    fun show() { }
    companion object {
        const val LENGTH_SHORT = 0
        const val LENGTH_LONG = 1
        @Suppress("UNUSED_PARAMETER")
        fun makeText(c: Context, text: CharSequence, duration: Int): Toast = Toast()
    }
}
