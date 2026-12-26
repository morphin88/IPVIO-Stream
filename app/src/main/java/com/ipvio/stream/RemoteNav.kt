package com.ipvio.stream

import android.app.Activity
import android.content.Context
import android.media.AudioManager
import android.os.SystemClock
import android.view.InputDevice
import android.view.KeyCharacterMap
import android.view.KeyEvent
import androidx.activity.ComponentActivity
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import java.lang.ref.WeakReference

/**
 * T-160: keys and shortcuts from the phone remote and from the colour keys of the TV remote. Key events go only into
 * the app's own window, and only while it is in front ([attach] in onResume, [detach] in onPause), so the phone can
 * never control another app. Area actions are handed to the App composable through [request] (MainActivity runs
 * them with the same code as the menu). Main thread only.
 */
object RemoteNav {
    @Volatile private var front: WeakReference<Activity>? = null

    /** Binding waiting for the App composable (MainActivity), null = none. */
    var request by mutableStateOf<ColourKeyLogic.Binding?>(null)

    /** T-506: player action waiting for PlayerScreen; the number makes two equal presses two requests. */
    var playerRequest by mutableStateOf<Pair<Int, ColourKeyLogic.Action>?>(null)
    private var playerTick = 0

    /** Press and hold of the TV remote's colour keys. */
    val tracker = ColourKeyLogic.Tracker()

    fun attach(a: Activity) { front = WeakReference(a) }
    fun detach(a: Activity) { if (front?.get() === a) front = null }

    /** The app window in front, or null when the app is in the background. */
    fun current(): Activity? = front?.get()

    /** Colour index 0..3 of a remote key code (red, green, yellow, blue), -1 for every other key. */
    fun colourOf(keyCode: Int): Int = when (keyCode) {
        KeyEvent.KEYCODE_PROG_RED -> 0
        KeyEvent.KEYCODE_PROG_GREEN -> 1
        KeyEvent.KEYCODE_PROG_YELLOW -> 2
        KeyEvent.KEYCODE_PROG_BLUE -> 3
        else -> -1
    }

    /** A key of the phone's D-pad, Play/Pause or channel keys, passed to the window like the real remote. */
    fun press(a: Activity, k: RemoteKeyLogic.Key, repeat: Int): Boolean {
        val code = when (k) {
            RemoteKeyLogic.Key.UP -> KeyEvent.KEYCODE_DPAD_UP
            RemoteKeyLogic.Key.DOWN -> KeyEvent.KEYCODE_DPAD_DOWN
            RemoteKeyLogic.Key.LEFT -> KeyEvent.KEYCODE_DPAD_LEFT
            RemoteKeyLogic.Key.RIGHT -> KeyEvent.KEYCODE_DPAD_RIGHT
            RemoteKeyLogic.Key.OK -> KeyEvent.KEYCODE_DPAD_CENTER
            RemoteKeyLogic.Key.BACK -> KeyEvent.KEYCODE_BACK
            RemoteKeyLogic.Key.PLAY_PAUSE -> KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE
            RemoteKeyLogic.Key.CH_UP -> KeyEvent.KEYCODE_CHANNEL_UP
            RemoteKeyLogic.Key.CH_DOWN -> KeyEvent.KEYCODE_CHANNEL_DOWN
            else -> return false
        }
        return inject(a, code, repeat)
    }

    /**
     * Key down and up into [a]'s window (through MainActivity.dispatchKeyEvent, so Calm and the sports-alert jump see it
     * too). Back that nobody consumed goes to the back dispatcher: on Android 16 and newer with predictive back the
     * activity no longer turns a Back key event into onBackPressed by itself (unverified on a device).
     */
    fun inject(a: Activity, code: Int, repeat: Int = 0): Boolean {
        val t = SystemClock.uptimeMillis()
        val dpad = code == KeyEvent.KEYCODE_DPAD_UP || code == KeyEvent.KEYCODE_DPAD_DOWN || code == KeyEvent.KEYCODE_DPAD_LEFT ||
            code == KeyEvent.KEYCODE_DPAD_RIGHT || code == KeyEvent.KEYCODE_DPAD_CENTER
        val src = if (dpad) InputDevice.SOURCE_DPAD else InputDevice.SOURCE_KEYBOARD
        val down = KeyEvent(t, t, KeyEvent.ACTION_DOWN, code, repeat, 0, KeyCharacterMap.VIRTUAL_KEYBOARD, 0, 0, src)
        val up = KeyEvent(t, t, KeyEvent.ACTION_UP, code, 0, 0, KeyCharacterMap.VIRTUAL_KEYBOARD, 0, 0, src)
        if (code == KeyEvent.KEYCODE_BACK) {
            // Back goes to the views only (the player and dialogs consume it there). The activity itself always reports a
            // Back key down as handled (it starts tracking), so the old result could not tell whether any screen used it,
            // and screens that only use a back handler never saw the key. What nobody consumed goes to the back dispatcher.
            val d = runCatching { a.window.superDispatchKeyEvent(down) }.getOrDefault(false)
            val u = runCatching { a.window.superDispatchKeyEvent(up) }.getOrDefault(false)
            if (!d && !u) runCatching { (a as? ComponentActivity)?.onBackPressedDispatcher?.onBackPressed() }
            return true
        }
        val d = runCatching { a.dispatchKeyEvent(down) }.getOrDefault(false)
        val u = runCatching { a.dispatchKeyEvent(up) }.getOrDefault(false)
        return d || u
    }

    /** Runs a colour key binding or an area action. Returns false for an empty binding. */
    fun run(a: Activity?, b: ColourKeyLogic.Binding): Boolean {
        when (b.action) {
            ColourKeyLogic.Action.NONE -> return false
            ColourKeyLogic.Action.MUTE -> a?.let { toggleMute(it) }
            ColourKeyLogic.Action.PHONE -> RemoteUi.show = true
            ColourKeyLogic.Action.LAST_CHANNEL -> {
                // In the player on a live channel: "0" is the player's own "last channel" key (PlayerScreen is not changed)
                if (a != null && AppNav.playing && RemoteHub.player != null && RemoteHub.nowLive) inject(a, KeyEvent.KEYCODE_0)
                else request = b
            }
            else -> if (b.action.player) {
                if (RemoteHub.player == null) return false
                playerRequest = ++playerTick to b.action
            } else request = b
        }
        return true
    }

    private fun toggleMute(c: Context) {
        val am = c.getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return
        runCatching { am.adjustStreamVolume(AudioManager.STREAM_MUSIC, AudioManager.ADJUST_TOGGLE_MUTE, AudioManager.FLAG_SHOW_UI) }
    }
}
