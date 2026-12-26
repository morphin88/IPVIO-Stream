package com.ipvio.stream

import okhttp3.Call
import okhttp3.Request
import kotlin.coroutines.cancellation.CancellationException

/** Rules of the copy of a recording to Google Drive as long-running work (T-624). No Android here. */
object DriveRecUploadLogic {
    private const val NOTIFICATION_BASE = 0x44520000

    /** Notification id of one upload: the same for the same file, apart from the one of a running recording. */
    fun notificationId(path: String): Int = NOTIFICATION_BASE + (path.hashCode() and 0xFFFF)

    /**
     * In the foreground, WorkManager itself stops the work when the connection becomes metered. When the foreground was refused,
     * it does not, so the upload has to stop by itself.
     */
    fun stopForNetwork(foreground: Boolean, metered: Boolean): Boolean = !foreground && metered
}

/** Requests of one upload: none is started once [stopped] is true, and [cancel] breaks off the one that is on the way. */
class StoppableCalls(private val calls: Call.Factory, private val stopped: () -> Boolean) : Call.Factory {
    @Volatile private var last: Call? = null

    override fun newCall(request: Request): Call {
        val call = calls.newCall(request)
        last = call
        // Checked after storing the call: a cancel() from another thread is then not lost
        if (stopped()) throw CancellationException("upload stopped")
        return call
    }

    fun cancel() { last?.cancel() }
}
