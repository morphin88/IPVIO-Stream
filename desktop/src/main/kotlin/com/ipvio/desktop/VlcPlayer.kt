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

    /** What libVLC reports (starting, buffering, playing, error); called from libVLC's own thread. */
    @Volatile var onState: (String) -> Unit = {}

    init {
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
