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
    fun skip(ms: Long) { component.mediaPlayer().controls().skipTime(ms) }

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
        val click = object : java.awt.event.MouseAdapter() { override fun mouseClicked(e: java.awt.event.MouseEvent) { onClick() } }
        component.videoSurfaceComponent().addMouseListener(click)
        component.mediaPlayer().events().addMediaPlayerEventListener(object : MediaPlayerEventAdapter() {
            override fun opening(mediaPlayer: MediaPlayer) { onState("opening …") }
            override fun buffering(mediaPlayer: MediaPlayer, newCache: Float) { if (newCache < 100f) onState("buffering ${newCache.toInt()} %") }
            override fun playing(mediaPlayer: MediaPlayer) { onState("playing") }
            override fun error(mediaPlayer: MediaPlayer) { onState("ERROR: VLC could not play this address (refused by the server, or an unsupported format)") }
        })
    }

    fun play(url: String, cachingMs: Int = 1000) {
        component.mediaPlayer().media().play(url, ":network-caching=$cachingMs", ":live-caching=$cachingMs")
    }

    /** Shows a subtitle file (UTF-8 text) on the running video. */
    fun addSubtitle(file: File) {
        component.mediaPlayer().subpictures().setSubTitleFile(file)
    }

    fun stop() {
        component.mediaPlayer().controls().stop()
    }

    fun release() {
        component.release()
    }
}
