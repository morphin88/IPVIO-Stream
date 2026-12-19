package com.ipvio.stream

import android.app.Activity
import android.content.Context
import android.content.pm.ActivityInfo
import android.content.pm.PackageManager
import android.os.Build
import android.view.WindowManager
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/**
 * Phone and tablet (round 20). The UI is built for the TV (landscape). On the phone it is therefore
 * landscape by default (rotates with the device between both landscape positions); can be switched off under Settings > General.
 */
object MobilePrefs {
    private const val PREFS = "ipvio_mobile"
    var landscape by mutableStateOf(true)
        private set

    /** Phone/tablet instead of TV (no Leanback, touch present). */
    fun isMobile(c: Context): Boolean {
        val pm = c.packageManager
        val tv = pm.hasSystemFeature(PackageManager.FEATURE_LEANBACK) || pm.hasSystemFeature("android.software.leanback_only") ||
            pm.hasSystemFeature("amazon.hardware.fire_tv")
        return !tv && pm.hasSystemFeature(PackageManager.FEATURE_TOUCHSCREEN)
    }

    fun apply(a: Activity) {
        landscape = a.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getBoolean("landscape", true)
        if (!isMobile(a)) return
        a.requestedOrientation = if (landscape) ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE else ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
    }

    /**
     * T-224b (D4): full screen on phone and tablet. Status and navigation bars are hidden and come back with a swipe from the
     * edge (transient, they hide again by themselves); the window reaches into the camera cut-out. Safe to call again:
     * the system can show the bars after a dialog, the keyboard or an app switch, so the activity calls it on resume and focus.
     * Does nothing on TV and Fire TV.
     */
    fun applySystemBars(a: Activity) {
        val c = SizeClassLogic.of(isMobile(a), a.resources.configuration.smallestScreenWidthDp)
        if (!SystemBarsLogic.immersive(c)) return
        val w = a.window
        WindowCompat.setDecorFitsSystemWindows(w, false)
        if (SystemBarsLogic.useCutoutMode(c, Build.VERSION.SDK_INT)) {
            val lp = w.attributes
            if (lp.layoutInDisplayCutoutMode != WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES) {
                lp.layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
                w.attributes = lp
            }
        }
        val ctl = WindowCompat.getInsetsController(w, w.decorView)
        ctl.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        ctl.hide(WindowInsetsCompat.Type.systemBars())
    }

    fun set(a: Activity, v: Boolean) {
        landscape = v
        a.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putBoolean("landscape", v).apply()
        apply(a)
    }
}
