package com.ipvio.stream

/** S8-27 (T-600): when the alarm for reminders is set next. No Android imports. */
object ReminderAlarmLogic {
    /**
     * While the app is in front, a due reminder is taken by the card in the app (every 15 s). An alarm set to "now" for it came
     * again and again until then; this much later is soon enough for the case that the app is left first.
     */
    const val IN_FRONT_SEC = 60L

    /** Next alarm time (seconds) for the reminders [open] (not reported yet), or null. */
    fun next(open: List<Reminder>, nowSec: Long, leadSec: Long, inFront: Boolean): Long? {
        val next = ReminderLogic.nextAlarm(open, nowSec, leadSec) ?: return null
        if (!inFront || next > nowSec) return next
        val later = ReminderLogic.nextAlarm(open.filter { it.start - leadSec > nowSec }, nowSec, leadSec)
        return minOf(nowSec + IN_FRONT_SEC, later ?: Long.MAX_VALUE)
    }
}
