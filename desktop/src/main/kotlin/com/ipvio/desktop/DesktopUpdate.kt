package com.ipvio.desktop

import java.io.File
import java.net.HttpURLConnection
import java.net.URL

/** What the Updates box of the settings shows. */
data class UpdateUi(val text: String, val release: DesktopUpdateLogic.Release? = null, val busy: Boolean = false)

/** Checks GitHub for a newer desktop version, downloads its installer and runs it (Windows). */
object DesktopUpdate {
    private const val API = "https://api.github.com/repos/morphin88/IPVIO-Stream/releases?per_page=30"

    fun current(): String = runCatching { DesktopUpdate::class.java.getResourceAsStream("/desktop-version.txt")?.bufferedReader()?.readText()?.trim() }.getOrNull().orEmpty().ifBlank { "unknown" }

    private fun open(url: String): HttpURLConnection = (URL(url).openConnection() as HttpURLConnection).apply {
        connectTimeout = 10000; readTimeout = 20000
        setRequestProperty("User-Agent", "IPVIO-Stream-Desktop/" + current())
        setRequestProperty("Accept", "application/vnd.github+json")
    }

    fun check(): UpdateUi {
        val cur = current()
        return try {
            val c = open(API)
            if (c.responseCode != 200) return UpdateUi("Installed $cur · GitHub answered ${c.responseCode}. Try again later.")
            val rel = DesktopUpdateLogic.latest(c.inputStream.bufferedReader().readText())
                ?: return UpdateUi("Installed $cur · no installer was found on GitHub.")
            if (DesktopUpdateLogic.isNewer(rel.version, cur)) UpdateUi("Installed $cur · new version ${rel.version} is available (" + (rel.size / 1_000_000) + " MB).", rel)
            else UpdateUi("Installed $cur · you have the newest version.")
        } catch (e: Exception) {
            UpdateUi("Installed $cur · could not reach GitHub (" + (e.message ?: e.javaClass.simpleName) + ").")
        }
    }

    /** Downloads the installer to the temp folder; null when it fails or the file does not look like the announced installer. */
    fun download(rel: DesktopUpdateLogic.Release, onPercent: (Int) -> Unit): File? = try {
        if (!rel.url.startsWith(DesktopUpdateLogic.DOWNLOAD_PREFIX)) null else {
            val dir = File(System.getProperty("java.io.tmpdir"), "ipvio-update").apply { mkdirs() }
            val out = File(dir, "IPVIO-Stream-Desktop-" + rel.version + ".msi")
            val c = open(rel.url)
            c.instanceFollowRedirects = true
            var done = 0L
            c.inputStream.use { i -> out.outputStream().use { o ->
                val buf = ByteArray(64 * 1024); var last = -1
                while (true) {
                    val n = i.read(buf); if (n < 0) break
                    o.write(buf, 0, n); done += n
                    if (rel.size > 0) { val p = (done * 100 / rel.size).toInt().coerceIn(0, 100); if (p != last) { last = p; onPercent(p) } }
                }
            } }
            // an installer file starts with the Windows installer header and has the announced size
            val head = out.inputStream().use { ByteArray(4).also { b -> it.read(b) } }
            val ok = head.contentEquals(byteArrayOf(0xD0.toByte(), 0xCF.toByte(), 0x11, 0xE0.toByte())) && (rel.size <= 0 || out.length() == rel.size)
            if (ok) out else { out.delete(); null }
        }
    } catch (e: Exception) { null }

    /** Runs the installer after this app has closed and starts the app again; false where that is not possible (not Windows). */
    fun installAndExit(msi: File): Boolean {
        if (!System.getProperty("os.name").orEmpty().lowercase().contains("windows")) return false
        val exe = System.getProperty("jpackage.app-path")?.takeIf { File(it).isFile }
        // msiexec is a window program: "start /wait" makes the script wait until the installation has finished
        // (without it the old app started again at once, before the new files were in place). The log helps when it fails.
        val inst = "%LOCALAPPDATA%\\IPVIO Stream Desktop\\IPVIO Stream Desktop.exe"
        val again = if (exe != null) " & if exist \"$inst\" (start \"\" \"$inst\") else (start \"\" \"$exe\")" else ""
        val log = "%TEMP%\\ipvio-update.log"
        ProcessBuilder("cmd.exe", "/c", "ping -n 4 127.0.0.1 >nul & start /wait \"\" msiexec /i \"${msi.absolutePath}\" /passive /norestart /l*v \"$log\"$again").start()
        Runtime.getRuntime().halt(0)
        return true
    }
}
