package com.ipvio.desktop

import com.sun.jna.NativeLibrary
import uk.co.caprica.vlcj.player.base.MediaPlayer
import uk.co.caprica.vlcj.player.base.MediaPlayerEventAdapter
import uk.co.caprica.vlcj.player.component.EmbeddedMediaPlayerComponent
import java.io.File

/**
 * Where libVLC is looked for. The first folder that holds `libvlc.dll` wins; if none does, vlcj falls back to its own
 * search for an installed VLC. libVLC finds its `plugins` folder next to `libvlc.dll`, so a portable VLC folder is enough.
 */
object VlcLocator {
    fun candidates(env: String?, resources: String?, userDir: String?): List<File> = listOfNotNull(
        env?.takeIf { it.isNotBlank() }?.let { File(it) },
        resources?.takeIf { it.isNotBlank() }?.let { File(it, "vlc") },
        userDir?.takeIf { it.isNotBlank() }?.let { File(it, "vlc") }
    )

    fun find(dirs: List<File>): File? = dirs.firstOrNull { File(it, "libvlc.dll").isFile }

    /** Points JNA at a bundled libVLC when there is one. Returns that folder, or null (installed VLC is used). */
    fun prepare(): File? {
        val dir = find(candidates(System.getenv("IPVIO_VLC_DIR"), System.getProperty("compose.application.resources.dir"), System.getProperty("user.dir")))
        if (dir != null) {
            System.setProperty("jna.library.path", dir.absolutePath)
            // libvlc needs libvlccore from the same folder
            NativeLibrary.addSearchPath("libvlccore", dir.absolutePath)
            NativeLibrary.addSearchPath("libvlc", dir.absolutePath)
        }
        return dir
    }
}

/** The embedded video surface and its basic controls. Creating it fails with an exception when no libVLC can be loaded. */
class VlcPlayer {
    val component = EmbeddedMediaPlayerComponent()

    data class Track(val id: Int, val name: String)

    /** A click on the picture (the video surface is a Swing component, so Compose does not see it). */
    @Volatile var onClick: () -> Unit = {}
    /** A right click on the picture (component and position for the menu). */
    @Volatile var onContext: (java.awt.Component, Int, Int) -> Unit = { _, _, _ -> }

    /** Tracks of one kind: "audio", "sub" (subtitles) or "video". */
    fun tracks(kind: String): List<Track> {
        val mp = component.mediaPlayer()
        val l = when (kind) { "audio" -> mp.audio().trackDescriptions(); "sub" -> mp.subpictures().trackDescriptions(); else -> mp.video().trackDescriptions() }
        return l.map { Track(it.id(), it.description() ?: "Track ${it.id()}") }
    }

    fun currentTrack(kind: String): Int {
        val mp = component.mediaPlayer()
        return when (kind) { "audio" -> mp.audio().track(); "sub" -> mp.subpictures().track(); else -> mp.video().track() }
    }

    fun setTrack(kind: String, id: Int) {
        val mp = component.mediaPlayer()
        when (kind) { "audio" -> mp.audio().setTrack(id); "sub" -> mp.subpictures().setTrack(id); else -> mp.video().setTrack(id) }
    }

    /** Jump by [ms] milliseconds (negative = back). */
    fun timeMs(): Long = component.mediaPlayer().status().time()
    fun lengthMs(): Long = component.mediaPlayer().status().length()
    fun seekTo(ms: Long) { component.mediaPlayer().controls().setTime(ms.coerceAtLeast(0)) }
    fun isPlaying(): Boolean = component.mediaPlayer().status().isPlaying

    /** Switches to the next audio/subtitle/video track (after the last one comes the first); returns its name. */
    fun cycleTrack(kind: String): String {
        val l = tracks(kind)
        if (l.isEmpty()) return "none"
        val i = l.indexOfFirst { it.id == currentTrack(kind) }
        val n = l[(i + 1) % l.size]
        setTrack(kind, n.id)
        return n.name
    }

    fun skip(ms: Long) { component.mediaPlayer().controls().skipTime(ms) }

    fun snapshot(f: File): Boolean = component.mediaPlayer().snapshots().save(f)
    fun rate(): Float = component.mediaPlayer().status().rate()
    fun setRate(r: Float) { component.mediaPlayer().controls().setRate(r) }
    fun togglePause() { component.mediaPlayer().controls().pause() }

    /** "mm:ss / mm:ss" of the running video (only the first part for live TV). */
    fun clock(): String {
        val st = component.mediaPlayer().status()
        fun f(ms: Long): String { val s = (ms / 1000).coerceAtLeast(0); return if (s >= 3600) "%d:%02d:%02d".format(s / 3600, s / 60 % 60, s % 60) else "%02d:%02d".format(s / 60, s % 60) }
        return f(st.time()) + if (st.length() > 0) " / " + f(st.length()) else ""
    }

    /** What libVLC reports (starting, buffering, playing, error); called from libVLC's own thread. */
    @Volatile var onState: (String) -> Unit = {}

    init {
        val click = object : java.awt.event.MouseAdapter() {
            override fun mouseClicked(e: java.awt.event.MouseEvent) { if (!javax.swing.SwingUtilities.isRightMouseButton(e)) onClick() }
            // the pop-up trigger is on the press on some systems and on the release on others (Windows)
            override fun mousePressed(e: java.awt.event.MouseEvent) { if (e.isPopupTrigger) onContext(e.component, e.x, e.y) }
            override fun mouseReleased(e: java.awt.event.MouseEvent) { if (e.isPopupTrigger) onContext(e.component, e.x, e.y) }
        }
        component.videoSurfaceComponent().addMouseListener(click)
        component.mediaPlayer().events().addMediaPlayerEventListener(object : MediaPlayerEventAdapter() {
            override fun opening(mediaPlayer: MediaPlayer) { onState("opening …") }
            override fun buffering(mediaPlayer: MediaPlayer, newCache: Float) { if (newCache < 100f) onState("buffering ${newCache.toInt()} %") }
            override fun playing(mediaPlayer: MediaPlayer) { onState("playing"); ensureAudio() }
            override fun error(mediaPlayer: MediaPlayer) {
                val u = lastUrl
                if (u != null && retries < 2) {
                    // reconnect with a bigger buffer; not from libVLC's own event thread
                    retries++
                    onState("reconnecting ($retries/2) …")
                    Thread { runCatching { Thread.sleep(700); val n = runCatching { fresh?.invoke() }.getOrNull() ?: u; lastUrl = n; start(n, (lastCaching * 2).coerceAtMost(15000)) } }.start()
                } else onState("ERROR: VLC could not play this address (refused by the server, or an unsupported format) · $shape")
            }
        })
    }

    private var lastUrl: String? = null
    private var lastAgent: String? = null
    /** Shown with an error: what the address looks like without host, login or token. */
    var shape: String = ""
    private var lastCaching = 2000
    private var retries = 0

    /**
     * Starts [url]. The options make a weak or jittery line more forgiving: a network buffer of [cachingMs], reconnect when
     * the server drops the connection, no clock-jitter correction (a common cause of sound dropping out while the picture
     * is fine) and hardware decoding when the PC has it.
     */
    fun play(url: String, cachingMs: Int = 2000, userAgent: String? = null) {
        lastUrl = url; lastCaching = cachingMs; retries = 0; lastAgent = userAgent
        shape = url.replace(Regex("(?i)^(https?://)[^/]+"), "$1HOST").replace(Regex("(?i)(token|mac|key|sig|pass\\w*|user\\w*)=[^&]+"), "$1=…")
        start(url, cachingMs)
    }

    private fun start(url: String, cachingMs: Int) {
        val agent = lastAgent?.let { arrayOf(":http-user-agent=$it") } ?: emptyArray()
        // the clock options keep live pictures running without correction; with VLC's own clock handling a stream whose time stamps jump is followed
        val clock = if (DesktopPrefs.vlcClock) emptyArray() else arrayOf(":clock-jitter=0", ":clock-synchro=0")
        component.mediaPlayer().media().play(
            url, *agent, ":network-caching=$cachingMs", ":live-caching=$cachingMs", ":file-caching=$cachingMs",
            ":subsdec-encoding=UTF-8", *clock, ":http-reconnect=true", ":avcodec-hw=" + (if (DesktopPrefs.hwDecode) "any" else "none")
        )
    }

    /** Plays the same address again (a stream that froze or lost its sound). */
    fun refresh() { lastUrl?.let { u -> Thread { val n = runCatching { fresh?.invoke() }.getOrNull() ?: u; play(n, lastCaching, lastAgent) }.start() } }

    /** Asks for a new play address (portals give one-use addresses): used for a retry and for Refresh. Null = same address. */
    @Volatile var fresh: (() -> String?)? = null

    fun volume(): Int = component.mediaPlayer().audio().volume()
    fun setVolume(v: Int) { component.mediaPlayer().audio().setVolume(v.coerceIn(0, 200)) }
    fun toggleMute() { component.mediaPlayer().audio().mute() }
    fun isMuted(): Boolean = component.mediaPlayer().audio().isMute

    /** True for the name of a Bulgarian track as VLC shows it ("Bulgarian", "[bul]", "BG", "Български"). */
    fun isBulgarian(name: String): Boolean {
        val n = name.lowercase()
        return n.contains("bulgar") || n.contains("българ") || Regex("(^|[^a-z])(bul|bg|bgr)([^a-z]|$)").containsMatchIn(n)
    }

    /**
     * A moment after the start: sound on, a sensible volume and an audio track chosen when none is. When the stream carries a
     * Bulgarian audio track or a Bulgarian subtitle track of its own, that one is chosen (live streams report their tracks late,
     * so it is tried again a few seconds later; a track that the user chose in between is left alone).
     */
    private fun ensureAudio() {
        Thread {
            runCatching {
                Thread.sleep(1800)
                val a = component.mediaPlayer().audio()
                a.setMute(false)
                if (a.volume() < 20) a.setVolume(100)
                if (a.track() < 0) a.trackDescriptions().firstOrNull { it.id() >= 0 }?.let { a.setTrack(it.id()) }
            }
            var audioDone = false; var subDone = false
            for (round in 0 until 3) {
                runCatching {
                    Thread.sleep(if (round == 0) 1500L else 3500L)
                    val mp = component.mediaPlayer()
                    if (!audioDone) mp.audio().trackDescriptions().firstOrNull { it.id() >= 0 && isBulgarian(it.description().orEmpty()) }?.let {
                        if (mp.audio().track() != it.id()) mp.audio().setTrack(it.id()); audioDone = true
                    }
                    if (!subDone) mp.subpictures().trackDescriptions().firstOrNull { it.id() >= 0 && isBulgarian(it.description().orEmpty()) }?.let {
                        if (mp.subpictures().track() < 0) mp.subpictures().setTrack(it.id()); subDone = true
                    }
                }
            }
        }.start()
    }

    /**
     * Attaches a subtitle file (UTF-8 text) to the running video. With [select] false the file stays in the track list but libVLC
     * does not draw it (the app draws the lines itself, see [SrtCues]).
     */
    fun addSubtitle(file: File, select: Boolean = true) {
        val sp = component.mediaPlayer().subpictures()
        sp.setDelay(0); delayMs = 0
        sp.setSubTitleFile(file)
        // the file is a slave track added after the start: libVLC may or may not select it by itself
        Thread {
            runCatching {
                Thread.sleep(1200)
                if (select) {
                    val t = sp.trackDescriptions().filter { it.id() >= 0 }
                    if (t.isNotEmpty() && sp.track() != t.last().id()) sp.setTrack(t.last().id())
                } else sp.setTrack(-1)
            }
        }.start()
    }

    /** Subtitle timing correction in milliseconds (+ = later). */
    var delayMs: Long = 0
        private set
    fun shiftSubtitles(byMs: Long) {
        delayMs += byMs
        component.mediaPlayer().subpictures().setDelay(delayMs * 1000)
    }

    fun stop() {
        component.mediaPlayer().controls().stop()
    }

    fun release() {
        component.release()
    }
}
