package com.ipvio.stream

/** S1-10 (T-598): one line of the "screen kept on" history in the report. No Android imports. */
object AwakeReportLogic {
    /** [entry] as [ScreenAwake] stores it ("off" or "on (reasons)"), with the words [on] and [off] of the report's language. */
    fun line(entry: String, on: String, off: String): String = if (entry == "off") off else on + entry.removePrefix("on")
}
