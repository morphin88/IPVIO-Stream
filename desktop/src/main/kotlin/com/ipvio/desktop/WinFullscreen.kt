package com.ipvio.desktop

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.sun.jna.Native
import com.sun.jna.platform.win32.User32
import com.sun.jna.platform.win32.WinDef
import com.sun.jna.platform.win32.WinUser

/**
 * Full screen without a frame, the way browsers do it: the title bar and border of the window are taken away and the window is
 * stretched over the whole screen. The exclusive full screen mode of Java (what the Compose placement "Fullscreen" asks for) does not
 * work for a window that carries the VLC picture on Windows, so this changes only the style and the size of the same window; the
 * window handle, and with it the VLC picture, stay as they are.
 *
 * [set] returns false when it could not do it (not Windows, or the call failed); the caller then falls back to the Compose placement.
 */
object WinFullscreen {
    /** True while the window is in this full screen (state: the screen redraws when it changes). */
    var on by mutableStateOf(false)
        private set

    private const val GWL_STYLE = -16
    private const val WS_CAPTION = 0x00C00000
    private const val WS_THICKFRAME = 0x00040000
    private const val WS_MINIMIZEBOX = 0x00020000
    private const val WS_MAXIMIZEBOX = 0x00010000
    private const val WS_SYSMENU = 0x00080000
    private const val WS_MAXIMIZE = 0x01000000
    private const val SWP_NOZORDER = 0x0004
    private const val SWP_NOOWNERZORDER = 0x0200
    private const val SWP_FRAMECHANGED = 0x0020
    private const val SWP_SHOWWINDOW = 0x0040
    private const val SW_MAXIMIZE = 3
    private const val SW_RESTORE = 9
    private const val MONITOR_DEFAULTTONEAREST = 2

    private var savedStyle = 0
    private var savedLeft = 0
    private var savedTop = 0
    private var savedWidth = 0
    private var savedHeight = 0
    private var wasMaximized = false

    private val isWindows = System.getProperty("os.name").orEmpty().startsWith("Windows", ignoreCase = true)

    fun set(window: java.awt.Window, value: Boolean): Boolean {
        if (!isWindows) return false
        if (value == on) return true
        return try {
            if (value) enter(window) else leave(window)
            on = value
            true
        } catch (e: Throwable) {
            false
        }
    }

    private fun handle(window: java.awt.Window) = WinDef.HWND(Native.getComponentPointer(window))

    private fun enter(window: java.awt.Window) {
        val user = User32.INSTANCE
        val h = handle(window)
        savedStyle = user.GetWindowLong(h, GWL_STYLE)
        wasMaximized = savedStyle and WS_MAXIMIZE != 0
        // a maximized window first goes back to its normal size: that size is what leaving full screen returns to
        if (wasMaximized) user.ShowWindow(h, SW_RESTORE)
        val r = WinDef.RECT()
        user.GetWindowRect(h, r)
        savedLeft = r.left; savedTop = r.top; savedWidth = r.right - r.left; savedHeight = r.bottom - r.top
        val info = WinUser.MONITORINFO()
        user.GetMonitorInfo(user.MonitorFromWindow(h, MONITOR_DEFAULTTONEAREST), info)
        val m = info.rcMonitor
        val bare = savedStyle and (WS_CAPTION or WS_THICKFRAME or WS_MINIMIZEBOX or WS_MAXIMIZEBOX or WS_SYSMENU).inv()
        user.SetWindowLong(h, GWL_STYLE, bare)
        user.SetWindowPos(h, null, m.left, m.top, m.right - m.left, m.bottom - m.top, SWP_NOZORDER or SWP_NOOWNERZORDER or SWP_FRAMECHANGED or SWP_SHOWWINDOW)
    }

    private fun leave(window: java.awt.Window) {
        val user = User32.INSTANCE
        val h = handle(window)
        user.SetWindowLong(h, GWL_STYLE, savedStyle and WS_MAXIMIZE.inv())
        user.SetWindowPos(h, null, savedLeft, savedTop, savedWidth, savedHeight, SWP_NOZORDER or SWP_NOOWNERZORDER or SWP_FRAMECHANGED or SWP_SHOWWINDOW)
        if (wasMaximized) user.ShowWindow(h, SW_MAXIMIZE)
    }
}
