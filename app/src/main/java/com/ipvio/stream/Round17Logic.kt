package com.ipvio.stream

import org.json.JSONObject

// Pure rules from addendum 17 (without Android so it can be tested)

/** Pure formatting of the technical info (tested). */
object TechText {
    fun kbps(bps: Int): String = if (bps <= 0) "?" else if (bps >= 1_000_000) "%.1f Mbit/s".format(bps / 1_000_000.0) else "${bps / 1000} kbit/s"
    fun fps(f: Float): String = if (f <= 0f) "?" else if (Math.abs(f - Math.round(f)) < 0.01f) "${Math.round(f)}" else "%.3f".format(f)
    /** Shown rate: the stream's own value, else the measured one with a leading "≈", else "?" (T-239). */
    fun fpsOrMeasured(declared: Float, measured: Float): String =
        if (declared > 0f) fps(declared) else if (measured > 0f) "≈ " + fps(measured) else "?"
    fun secs(ms: Long): String = "%.1f s".format(ms.coerceAtLeast(0L) / 1000.0)
}


/** Frame rate measured from the decoder's rendered-frame counter (T-239, no Android). */
object FpsMeasure {
    private val STANDARD = floatArrayOf(23.976f, 24f, 25f, 29.97f, 30f, 48f, 50f, 59.94f, 60f)

    /**
     * [samples] = (rendered frames so far, time in ms), oldest first. Returns 0 when there is no valid
     * span (fewer than two samples, under 1.5 s, counter went backwards, no frames shown).
     */
    fun measure(samples: List<Pair<Long, Long>>): Float {
        if (samples.size < 2) return 0f
        val a = samples.first(); val b = samples.last()
        val dt = b.second - a.second; val df = b.first - a.first
        if (dt < 1500L || df <= 0L) return 0f
        return snap(df * 1000f / dt)
    }

    /** Rounds to a common rate when within 3 %, else to a whole number. */
    fun snap(f: Float): Float {
        val near = STANDARD.minByOrNull { Math.abs(it - f) } ?: return f
        return if (Math.abs(near - f) / near <= 0.03f) near else Math.round(f).toFloat()
    }
}

/** Pure rules of the app update (tested). */
object UpdateLogic {
    fun isNewer(current: Long, remote: Long): Boolean = remote > current

    /** Numbers of a version string: "v1.2.3" → [1, 2, 3], "1.1-beta" → [1, 1]. */
    fun parts(v: String): List<Int> =
        v.trim().trimStart('v', 'V').split('.', '-', '_', ' ').map { it.takeWhile(Char::isDigit) }.takeWhile { it.isNotEmpty() }.map { it.toIntOrNull() ?: 0 }

    /** Is [remote] (e.g. tag "v1.2" of a GitHub release) newer than the installed version [current] ("1.1")? */
    fun isNewerName(current: String, remote: String): Boolean {
        val a = parts(current); val b = parts(remote)
        if (b.isEmpty()) return false
        for (i in 0 until maxOf(a.size, b.size)) {
            val x = a.getOrElse(i) { 0 }; val y = b.getOrElse(i) { 0 }
            if (y != x) return y > x
        }
        return false
    }

    /** APK of a GitHub release: (name, download address); prefers "IPVIO-Stream.apk", otherwise the first APK. */
    fun pickApk(assets: List<Pair<String, String>>): String? {
        val apks = assets.filter { it.first.endsWith(".apk", ignoreCase = true) && it.second.startsWith("https://") }
        return (apks.firstOrNull { it.first.equals("IPVIO-Stream.apk", true) } ?: apks.firstOrNull { it.first.contains("ipvio", true) } ?: apks.firstOrNull())?.second
    }

    /** Check automatically once a day. */
    fun due(lastCheck: Long, now: Long): Boolean = now - lastCheck >= 20 * 3_600_000L || now < lastCheck

    /** The APK address may be given relative to the update address. */
    fun resolve(base: String, apk: String): String =
        if (apk.startsWith("http://") || apk.startsWith("https://")) apk
        else base.substringBeforeLast('/', base) + "/" + apk.trimStart('/')

    /** T-180: how far the hand-over to the system installer got. */
    enum class InstallResult { STARTED, NEEDS_PERMISSION, LAUNCH_FAILED }

    /** T-180: status text (German key, translated by the caller) for an install attempt. */
    fun installStatus(r: InstallResult): String = when (r) {
        InstallResult.STARTED -> "Installation gestartet"
        InstallResult.NEEDS_PERMISSION -> "Erlaube der App einmal „Apps installieren“ und tippe dann erneut."
        InstallResult.LAUNCH_FAILED -> "Der Installer konnte nicht geöffnet werden. Installiere das Update von Hand (siehe FAQ auf GitHub)."
    }

    /**
     * T-180: result of an install attempt. [settingsOpened] is whether the unknown-sources settings page could be opened when the
     * permission is missing; if even that fails, the user cannot fix it there, so the text says to install by hand.
     */
    fun installResult(canInstall: Boolean, launched: Boolean, settingsOpened: Boolean): InstallResult = when {
        !canInstall -> if (settingsOpened) InstallResult.NEEDS_PERMISSION else InstallResult.LAUNCH_FAILED
        launched -> InstallResult.STARTED
        else -> InstallResult.LAUNCH_FAILED
    }

    // ---- T-015: update.json, hash, version and signer checks (pure, tested in UpdateLogicTest) ----

    /** Parsed `update.json`. [sha256] is lower-case hex or null when the file has none. */
    data class Manifest(
        val code: Long, val name: String, val apk: String, val sha256: String?,
        val minSupportedCode: Long, val mandatory: Boolean, val notes: String
    )

    private fun str(j: JSONObject, key: String): String = if (j.isNull(key)) "" else j.optString(key).trim()

    /**
     * Reads an `update.json`. [strict] (the built-in source) requires a valid `sha256`; for a custom address it is optional,
     * but if present it must be well-formed. Throws [IllegalStateException] with a short German message (shown to the user).
     */
    fun parseManifest(j: JSONObject, strict: Boolean): Manifest {
        val code = j.optLong("versionCode", 0L)
        val apk = str(j, "apk")
        if (code <= 0L || apk.isEmpty()) error("Update-Datei unvollständig")
        val raw = str(j, "sha256")
        val sha = normalizeSha(raw)
        if (raw.isNotEmpty() && sha == null) error("Update-Datei: ungültige Prüfsumme")
        if (strict && sha == null) error("Update-Datei unvollständig")
        val name = str(j, "versionName").ifEmpty { code.toString() }
        return Manifest(code, name, apk, sha, j.optLong("minSupportedCode", 0L).coerceAtLeast(0L), j.optBoolean("mandatory", false), str(j, "notes").take(300))
    }

    /** SHA-256 as 64 lower-case hex characters; spaces are ignored (older certutil prints them). Null if malformed. */
    fun normalizeSha(s: String?): String? {
        val t = s.orEmpty().filterNot { it.isWhitespace() }.lowercase()
        return if (t.length == 64 && t.all { it in '0'..'9' || it in 'a'..'f' }) t else null
    }

    fun hex(bytes: ByteArray): String = bytes.joinToString("") { "%02x".format(it.toInt() and 0xff) }

    /** [expected] comes from update.json (any case, may be null), [actualHex] from the download. */
    fun sameHash(expected: String?, actualHex: String): Boolean {
        val e = normalizeSha(expected) ?: return false
        return e == normalizeSha(actualHex)
    }

    /**
     * T-175 (#255, topic 1): updates are optional by default. `mandatory` and `minSupportedCode` in update.json are still read
     * (the format is unchanged for older versions) but not honoured. Set this to true to make a release required again, for
     * example to replace a broken one.
     */
    const val HONOUR_REQUIRED = false

    /** An update the user cannot postpone: flagged `mandatory`, or the installed version is below `minSupportedCode`; only when [honour]. */
    fun isRequired(installedCode: Long, minSupportedCode: Long, mandatory: Boolean, honour: Boolean = HONOUR_REQUIRED): Boolean =
        honour && (mandatory || (minSupportedCode > 0L && installedCode < minSupportedCode))

    /** The start dialog "Update available" is shown when an update is known, not postponed, and nothing is playing. */
    fun promptVisible(available: Boolean, dismissed: Boolean, playing: Boolean): Boolean = available && !dismissed && !playing

    enum class VersionProblem { NOT_NEWER, CODE_MISMATCH }

    /** Version check of the downloaded APK itself. [expected] = versionCode announced by update.json (0 = unknown). */
    fun versionProblem(installed: Long, apk: Long, expected: Long): VersionProblem? = when {
        expected > 0L && apk != expected -> VersionProblem.CODE_MISMATCH
        apk <= installed -> VersionProblem.NOT_NEWER
        else -> null
    }

    /**
     * Do the signer certificates (SHA-256 hex) of the new APK match the installed app? Equal sets, or (key rotation, API 28+)
     * the installed signers appear in the new APK's signing history. Empty sets never match.
     */
    fun sameSigners(installed: Set<String>, apkCurrent: Set<String>, apkHistory: Set<String>): Boolean {
        if (installed.isEmpty() || apkCurrent.isEmpty()) return false
        return installed == apkCurrent || installed.all { it in apkHistory }
    }

    enum class SignerVerdict { MATCH, MISMATCH, UNKNOWN }

    /**
     * Result of the signer check before the installer opens. UNKNOWN = one side could not be read (Android 9 / Fire OS 7
     * leaves the signing data of a downloaded APK empty): that must never block the update, because Android checks the
     * signature itself at install time. Only a real MISMATCH stops it (with a clear text instead of "App not installed").
     */
    fun signerVerdict(installed: Set<String>, apkCurrent: Set<String>, apkHistory: Set<String>): SignerVerdict = when {
        installed.isEmpty() || apkCurrent.isEmpty() -> SignerVerdict.UNKNOWN
        sameSigners(installed, apkCurrent, apkHistory) -> SignerVerdict.MATCH
        else -> SignerVerdict.MISMATCH
    }
}


/** Buffer levels for slow internet (addendum 18). Level 0 = Normal, 1 = Large, 2 = Very large. */
object BufferLogic {
    /** Effective level: mode 0 (Automatic) uses the learned level, 1 Normal, 2 Large, 3 Very large. */
    fun level(mode: Int, learned: Int): Int = when (mode) { 0 -> learned.coerceIn(0, 2); 1 -> 0; 2 -> 1; else -> 2 }

    /** Only the automatic mode learns; one level per call, at most 2. */
    fun bump(mode: Int, learned: Int): Int = if (mode == 0) (learned + 1).coerceAtMost(2) else learned

    /** T-069e: clean playbacks in a row after which the automatic mode steps one level down again. */
    const val RELAX_AFTER = 5

    /** T-069e: a playback counts as clean when it ran at least this long without the stutter that raises the level. */
    const val CLEAN_MS = 120_000L

    /**
     * T-069e: (learned level, clean count) after a playback ended. Before, the learned level only grew, so after one bad evening
     * every start kept waiting 2 or 4 s longer. Now [RELAX_AFTER] clean playbacks in a row lower it by one level. Short
     * playbacks (zapping) are not counted and do not reset the count; stutter resets it ([bump] is called then).
     */
    fun afterPlayback(mode: Int, learned: Int, cleanCount: Int, clean: Boolean): IntArray {
        if (mode != 0 || learned <= 0) return intArrayOf(learned.coerceAtLeast(0), 0)
        if (!clean) return intArrayOf(learned, cleanCount)
        val n = cleanCount + 1
        return if (n >= RELAX_AFTER) intArrayOf(learned - 1, 0) else intArrayOf(learned, n)
    }

    /** T-069e: whether a playback was clean: ready at [readyAtMs] (0 = never ready), no stutter, ran at least [CLEAN_MS]. */
    fun isClean(readyAtMs: Long, endMs: Long, stutter: Boolean): Boolean = readyAtMs > 0 && !stutter && endMs - readyAtMs >= CLEAN_MS

    /**
     * Byte limit of the buffer. The time targets (20-60 s) only work if the byte limit leaves room for them: a 4K movie
     * with 40 Mbit/s is 5 MB per second, so 14 MB hold barely 3 s and the player stalls on every small network hiccup.
     * So the limit grows with the Java heap (12 %, at most 64 MB) but never drops below the planned value. -1 = no limit of our own.
     */
    fun byteLimit(planned: Int, maxHeapBytes: Long): Int {
        if (planned <= 0) return planned
        val share = minOf(maxHeapBytes / 100 * 12, 64L * 1024 * 1024)
        return maxOf(planned.toLong(), share).toInt()
    }

    /** [base] = (min ms, max ms, start ms, rebuffer ms, byte limit or -1). */
    fun scale(base: IntArray, level: Int): IntArray {
        if (level <= 0) return base
        val m = level + 1
        val bytes = if (base[4] > 0) minOf(base[4].toLong() * m, 64L * 1024 * 1024).toInt() else base[4]
        return intArrayOf(base[0] * m, base[1] * m, base[2] + 2000 * level, base[3] + 4000 * level, bytes)
    }
}
