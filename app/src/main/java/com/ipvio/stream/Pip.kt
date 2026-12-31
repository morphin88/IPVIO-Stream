package com.ipvio.stream

import android.app.Activity
import android.app.PictureInPictureParams
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.util.Rational
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/** T-706 (#617): Android's picture-in-picture for the full player. */
object Pip {
    /** The app is in the small window: the player shows the picture only. */
    var active by mutableStateOf(false)
    /** Set by the full player while it is on screen. */
    @Volatile var candidate: (() -> PipLogic.Candidate?)? = null

    fun supported(c: Context): Boolean =
        Build.VERSION.SDK_INT >= 26 && c.packageManager.hasSystemFeature(PackageManager.FEATURE_PICTURE_IN_PICTURE)

    /** True when the app now goes into the small window. */
    fun enter(a: Activity): Boolean {
        val c = candidate?.invoke()
        if (Build.VERSION.SDK_INT < 26 || !PipLogic.mayEnter(supported(a), c) || c == null) return false
        val (w, h) = PipLogic.aspect(c.width, c.height)
        return runCatching { a.enterPictureInPictureMode(PictureInPictureParams.Builder().setAspectRatio(Rational(w, h)).build()) }
            .getOrDefault(false)
    }
}
