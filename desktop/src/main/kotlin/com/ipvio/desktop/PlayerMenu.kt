package com.ipvio.desktop

import java.awt.Color
import java.awt.Component
import java.io.File
import javax.swing.JCheckBoxMenuItem
import javax.swing.JMenu
import javax.swing.JMenuItem
import javax.swing.JPopupMenu
import javax.swing.JSeparator

/** What the right-click menu over the picture can do in the app itself. */
class MenuActions(
    val toggleFull: () -> Unit,
    val stop: () -> Unit,
    val back: () -> Unit,
    val loadSubFile: () -> Unit,
    val searchSubs: (String) -> Unit,
    val say: (String) -> Unit,
    /** Opens the subtitle downloader (Tools menu). */
    val downloader: () -> Unit
)

/** The menu that opens with a right click on the picture: play control, screenshot, audio, video, subtitles, speed, back to the list. */
object PlayerMenu {
    private val BG = Color(0x1B, 0x1F, 0x2B)
    private val FG = Color(0xE8, 0xEA, 0xED)

    private fun <T : javax.swing.JComponent> T.dark(): T { background = BG; foreground = FG; isOpaque = true; return this }

    private fun item(text: String, hint: String = "", action: () -> Unit): JMenuItem =
        JMenuItem(if (hint.isEmpty()) text else "$text      $hint").dark().also { it.addActionListener { runCatching(action) } }

    private fun check(text: String, on: Boolean, action: () -> Unit): JMenuItem =
        JCheckBoxMenuItem(text, on).dark().also { it.addActionListener { runCatching(action) } }

    private fun sub(text: String): JMenu = JMenu(text).dark().also { it.popupMenu.background = BG; it.popupMenu.isLightWeightPopupEnabled = false }

    private fun tracks(vlc: VlcPlayer, kind: String, m: JMenu) {
        val list = runCatching { vlc.tracks(kind) }.getOrDefault(emptyList())
        val cur = runCatching { vlc.currentTrack(kind) }.getOrDefault(-1)
        if (kind == "sub" && list.none { it.id < 0 }) m.add(check("Off", cur < 0) { vlc.setTrack("sub", -1) })
        if (list.isEmpty() || list.all { it.id < 0 }) m.add(item(if (kind == "sub") "No subtitle track in the stream" else "None reported yet") { })
        list.forEach { t -> m.add(check(t.name, t.id == cur) { vlc.setTrack(kind, t.id) }) }
    }

    /** Takes a picture of the current frame into Pictures\IPVIO Stream. */
    fun screenshot(vlc: VlcPlayer): String {
        val dir = File(System.getProperty("user.home"), "Pictures/IPVIO Stream"); dir.mkdirs()
        val f = File(dir, "shot-" + java.text.SimpleDateFormat("yyyyMMdd-HHmmss").format(java.util.Date()) + ".png")
        val ok = runCatching { vlc.snapshot(f) }.getOrDefault(false)
        return if (ok) "Screenshot saved: ${f.absolutePath}" else "The screenshot could not be saved."
    }

    fun show(vlc: VlcPlayer, c: Component, x: Int, y: Int, a: MenuActions) {
        val p = JPopupMenu().dark()
        p.isLightWeightPopupEnabled = false   // the picture is a heavyweight component: a light popup would hide behind it
        p.add(item("Pause / Resume", "Space") { vlc.togglePause() })
        p.add(item("Stop", "") { a.stop() })
        p.addSeparator()
        p.add(item("Toggle fullscreen", "") { a.toggleFull() })
        p.add(item("Take screenshot", "") { a.say(screenshot(vlc)) })
        p.addSeparator()
        p.add(sub("Audio").also { m ->
            tracks(vlc, "audio", m)
            m.addSeparator()
            m.add(check("Mute", runCatching { vlc.isMuted() }.getOrDefault(false)) { vlc.toggleMute() })
            m.add(item("Volume +10%") { vlc.setVolume(vlc.volume() + 10) })
            m.add(item("Volume −10%") { vlc.setVolume(vlc.volume() - 10) })
        })
        p.add(sub("Video").also { tracks(vlc, "video", it) })
        p.add(sub("Subtitle").also { m ->
            tracks(vlc, "sub", m)
            m.addSeparator()
            m.add(sub("Search online").also { s -> listOf("auto", "subsbg", "unacs", "sab").forEach { k -> s.add(item(subSourceName(k)) { a.searchSubs(k) }) } })
            m.add(item("Load from file…") { a.loadSubFile() })
            m.add(item("Delay −0.5 s") { vlc.shiftSubtitles(-500); a.say("Subtitle delay ${vlc.delayMs} ms") })
            m.add(item("Delay +0.5 s") { vlc.shiftSubtitles(500); a.say("Subtitle delay ${vlc.delayMs} ms") })
        })
        p.add(sub("Speed").also { m ->
            val cur = runCatching { vlc.rate() }.getOrDefault(1f)
            listOf(0.5f, 0.75f, 1f, 1.25f, 1.5f, 2f).forEach { r -> m.add(check(if (r == 1f) "Normal" else "${r}x", kotlin.math.abs(cur - r) < 0.01f) { vlc.setRate(r) }) }
        })
        p.add(sub("Tools").also { it.add(item("Subtitles downloader…") { a.downloader() }) })
        p.add(JSeparator().also { it.background = BG; it.foreground = Color(0x44, 0x48, 0x55) })
        p.add(item("Back to the list") { a.back() })
        p.show(c, x, y)
    }
}

/** The subtitle downloader: language, a search text (the title of the playing entry), the matches to pick from. */
object SubtitleDialog {
    fun show(owner: Component?, title: String, year: Int?, dir: File, key: String, onPicked: (File, String) -> Unit) {
        val win = owner?.let { javax.swing.SwingUtilities.getWindowAncestor(it) }
        val d = javax.swing.JDialog(win, "Subtitles downloader", java.awt.Dialog.ModalityType.MODELESS)
        val bg = Color(0x1B, 0x1F, 0x2B); val fg = Color(0xE8, 0xEA, 0xED)
        val lang = javax.swing.JComboBox(arrayOf("Bulgarian"))
        val field = javax.swing.JTextField(title, 28)
        val status = javax.swing.JLabel("Pick a match and press Download (or double-click it). Only Bulgarian sites are built in.")
        val model = javax.swing.DefaultListModel<BgSubtitles.Candidate>()
        val list = javax.swing.JList(model)
        list.cellRenderer = object : javax.swing.DefaultListCellRenderer() {
            override fun getListCellRendererComponent(l: javax.swing.JList<*>?, v: Any?, i: Int, sel: Boolean, foc: Boolean): Component =
                super.getListCellRendererComponent(l, (v as? BgSubtitles.Candidate)?.label ?: "", i, sel, foc)
        }
        val search = javax.swing.JButton("Search")
        val get = javax.swing.JButton("Download")
        val top = javax.swing.JPanel(java.awt.FlowLayout(java.awt.FlowLayout.LEFT)).also { it.add(javax.swing.JLabel("Language")); it.add(lang); it.add(javax.swing.JLabel("Search")); it.add(field); it.add(search) }
        d.contentPane.layout = java.awt.BorderLayout(6, 6)
        d.contentPane.add(top, java.awt.BorderLayout.NORTH)
        d.contentPane.add(javax.swing.JScrollPane(list), java.awt.BorderLayout.CENTER)
        d.contentPane.add(javax.swing.JPanel(java.awt.BorderLayout()).also { it.add(status, java.awt.BorderLayout.CENTER); it.add(get, java.awt.BorderLayout.EAST) }, java.awt.BorderLayout.SOUTH)
        listOf<javax.swing.JComponent>(top, list, status, field, lang, search, get).forEach { it.background = bg; it.foreground = fg }
        d.contentPane.background = bg
        fun runSearch() {
            status.text = "Searching…"; model.clear()
            Thread {
                val (l, note) = try { kotlinx.coroutines.runBlocking { BgSubtitles.search(field.text.trim(), year) } } catch (e: Throwable) { emptyList<BgSubtitles.Candidate>() to "Search failed" }
                javax.swing.SwingUtilities.invokeLater { l.forEach { model.addElement(it) }; status.text = note; if (l.isNotEmpty()) list.selectedIndex = 0 }
            }.start()
        }
        fun pick() {
            val c = list.selectedValue ?: return
            status.text = "Downloading…"
            Thread {
                val o = try { kotlinx.coroutines.runBlocking { BgSubtitles.download(c, dir, key) } } catch (e: Throwable) { BgSubtitles.Outcome(null, "Download failed") }
                javax.swing.SwingUtilities.invokeLater {
                    val f = o.found
                    if (f != null) { status.text = "Done: " + f.label; onPicked(f.file, f.label); d.dispose() } else status.text = o.message
                }
            }.start()
        }
        search.addActionListener { runSearch() }
        field.addActionListener { runSearch() }
        get.addActionListener { pick() }
        list.addMouseListener(object : java.awt.event.MouseAdapter() { override fun mouseClicked(e: java.awt.event.MouseEvent) { if (e.clickCount == 2) pick() } })
        d.setSize(560, 420); d.setLocationRelativeTo(win); d.isVisible = true
        runSearch()
    }
}
