package com.ipvio.stream

import android.app.Activity
import android.graphics.Bitmap
import android.graphics.PixelFormat
import android.view.SurfaceHolder
import android.view.SurfaceView
import android.view.View
import android.widget.FrameLayout
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap

/**
 * T-297 (experimental, only with the bit OWN_LAYER of the measurement mask, off by default): the baked billboard picture on its own layer.
 * A [SurfaceView] sits in the activity's content frame under the Compose view (like the trailer's WebView). The picture is drawn into it once
 * per title (`lockHardwareCanvas`); the display compositor puts it behind the window, and the app paints only rows, cards and text. The
 * surface has the size of the baked bitmap (`setFixedSize`), the compositor scales it to the screen.
 *
 * The Compose side leaves the place free (no picture, no background fill) only while [shown] is the picture of the shown title and the
 * billboard is fully faded in and covers the window ([BillboardBakeLogic.layerShowing]); in every other case the picture is drawn by Compose as
 * before, so a missing or late surface never shows a hole. With the layer a title change is a cut (no cross-fade).
 * **Unverified on a device**: the order with the trailer WebView, the live preview and compositors that fall back to GPU composition (T-297).
 */
object BillboardSurface {
    private var view: SurfaceView? = null
    private var surfaceOk = false
    private var wanted: ImageBitmap? = null

    /** The picture the surface shows now (null: none, Compose draws). A state, read while drawing. */
    var shown by mutableStateOf<ImageBitmap?>(null)
        private set

    fun attach(activity: Activity) {
        if (view != null) return
        val content = activity.findViewById<FrameLayout>(android.R.id.content) ?: return
        val sv = SurfaceView(activity).apply { isFocusable = false; isFocusableInTouchMode = false }
        sv.holder.addCallback(object : SurfaceHolder.Callback {
            override fun surfaceCreated(h: SurfaceHolder) { surfaceOk = true; redraw() }
            override fun surfaceChanged(h: SurfaceHolder, format: Int, w: Int, hh: Int) { surfaceOk = true; redraw() }
            override fun surfaceDestroyed(h: SurfaceHolder) { surfaceOk = false; shown = null }
        })
        // behind the window; the window needs an alpha format so the layer can show through where the app paints nothing
        activity.window.setFormat(PixelFormat.TRANSLUCENT)
        content.addView(sv, 0, FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT))
        view = sv
    }

    fun detach(activity: Activity) {
        val sv = view ?: return
        view = null; surfaceOk = false; wanted = null; shown = null
        runCatching { (sv.parent as? android.view.ViewGroup)?.removeView(sv) }
        activity.window.setFormat(PixelFormat.UNKNOWN)
    }

    val attached: Boolean get() = view != null

    /** Asks for [img] on the layer (null: none). Main thread. Drawn as soon as the surface has the right size. */
    fun show(img: ImageBitmap?) {
        wanted = img
        if (img == null) { shown = null; return }
        redraw()
    }

    private fun redraw() {
        val img = wanted ?: return
        val sv = view ?: return
        if (!surfaceOk) return
        val bmp: Bitmap = img.asAndroidBitmap()
        val frame = sv.holder.surfaceFrame
        if (frame.width() != bmp.width || frame.height() != bmp.height) { sv.holder.setFixedSize(bmp.width, bmp.height); return }   // surfaceChanged draws
        bbTrace("bb.surface") {
            val c = runCatching { sv.holder.surface.lockHardwareCanvas() }.getOrNull() ?: return
            try { c.drawBitmap(bmp, 0f, 0f, null) } finally { sv.holder.surface.unlockCanvasAndPost(c) }
        }
        shown = img
    }

    /** Called by the activity when the mask changes: the layer exists only with the bit set. */
    fun sync(activity: Activity) {
        if (BbSwitch.off(BillboardPerfLogic.OWN_LAYER)) { attach(activity); if (view?.visibility != View.VISIBLE) view?.visibility = View.VISIBLE } else detach(activity)
    }
}
