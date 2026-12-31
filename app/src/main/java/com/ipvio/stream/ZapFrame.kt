package com.ipvio.stream

import android.graphics.Bitmap
import android.os.Handler
import android.os.Looper
import android.view.PixelCopy
import android.view.SurfaceView
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.withTimeoutOrNull

/**
 * T-676 (#583): one still picture of the channel that was on screen, shown until the next channel draws its first frame.
 * The picture is only held in memory and the same bitmap is used again at the next change. Main thread only.
 * A surface that cannot be copied (protected video, some devices) gives no picture: the screen is black as before.
 */
internal class ZapFrame(private val width: Int, private val height: Int) {
    var shown by mutableStateOf(false)
        private set
    /** Counts the pictures that appeared; the time limit starts with each one. */
    var serial by mutableIntStateOf(0)
        private set
    var bitmap: Bitmap? = null
        private set
    /** Shape of the video the picture was taken from, so it keeps its place when the next channel has another one. */
    var ar = 0f
        private set
    var px = Triple(0, 0, 1f)
        private set
    private var pending: CompletableDeferred<Unit>? = null
    /** true once the next stream is on the player: only then does a first frame belong to it. */
    private var opened = false

    /** The channel changes. A picture that is already there or on its way stays (fast changes through many channels). */
    fun hold(view: SurfaceView?, videoAr: Float, videoPx: Triple<Int, Int, Float>, mayCapture: Boolean) {
        opened = false
        if (shown || pending != null || !mayCapture || view == null) return
        if (view.holder?.surface?.isValid != true || view.width <= 0 || view.height <= 0) return
        val bmp = bitmap ?: runCatching { Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888) }.getOrNull() ?: return
        bitmap = bmp
        val wait = CompletableDeferred<Unit>()
        pending = wait
        runCatching {
            PixelCopy.request(view, bmp, { result ->
                if (pending === wait) {
                    pending = null
                    if (result == PixelCopy.SUCCESS) { ar = videoAr; px = videoPx; serial++; shown = true }
                }
                wait.complete(Unit)
            }, Handler(Looper.getMainLooper()))
        }.onFailure { pending = null; wait.complete(Unit) }
    }

    /** Before the player is touched: lets the copy finish; a copy that takes too long is not used. */
    suspend fun awaitCapture() {
        val wait = pending ?: return
        if (withTimeoutOrNull(ZapFrameLogic.CAPTURE_WAIT_MS) { wait.await() } == null && pending === wait) pending = null
    }

    fun opened() { opened = true }

    /** The next channel drew a frame (or has no picture at all). */
    fun onNewPicture() { if (opened) clear() }

    fun clear() { pending = null; shown = false }
}
