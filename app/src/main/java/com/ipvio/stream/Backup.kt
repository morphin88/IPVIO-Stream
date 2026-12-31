package com.ipvio.stream

import android.content.Context
import android.content.SharedPreferences
import android.os.Build
import android.util.Base64
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.UUID

/**
 * Backup of personal data (settings, favorites, history, profiles) into a file.
 * Playlists and login data are deliberately not included in the file on the device: they stay on the device.
 *
 * Format version 1: file backup, Wi-Fi transfer (playlists optional, plain text, only between own devices).
 * Format version 2 (W-010 device sync): adds device info; playlists and own API keys only in an encrypted part
 * ("secure") that needs the user's sync passphrase. Device-only data (parental control PIN, update state) never
 * travels, see [SyncLogic]. T-622: resume points leave without their stream address ([PortableResumeLogic]).
 *
 * Every restore first writes a safety copy of the current data, so the last restore can be undone.
 * T-558: a backup is read and checked completely before anything is written ([BackupCheckLogic]).
 */
object Backup {
    private val NAMES = listOf(
        "ipvio_general", "ipvio_settings", "ipvio_lib", "ipvio_quality", "ipvio_hist", "ipvio_watch",
        "ipvio_catfavs", "ipvio_variants", "ipvio_guide", "ipvio_browse", "ipvio_cat", "ipvio_lang",
        "ipvio_chlists", "ipvio_tracks", "ipvio_eprog",
        // Round 20: live buffer/recordings, sidebar, phone, updates
        "ipvio_livetv", "ipvio_side", "ipvio_mobile", "ipvio_upd",
        // 1.2: sports (teams, notifications, leagues, channel correction), hidden/ignored groups, learned live quality
        "ipvio_sportfavs", "ipvio_sportalerts", "ipvio_sportleagues", "ipvio_sporthub", "ipvio_sportfix", "ipvio_hidecats", "ipvio_browselang", "ipvio_ignored", "ipvio_livequal",
        // Home block builder and Boomer mode
        "ipvio_homelayout", "ipvio_boomerlayout", "ipvio_boomer",
        // T-006: dual view, last live category, new episodes, imported lists, resume log (profile-scoped like the others)
        "ipvio_dual", "ipvio_live", "ipvio_newep", "ipvio_importedlists", "ipvio_resumelog",
        // 1.4: own order of categories (Live TV, movies, series)
        "ipvio_catorder",
        // T-028: private categories
        "ipvio_privatecats",
        // T-139: favorite categories of Movies and Series
        "ipvio_vodcatfavs",
        // T-049d: Sports Hub settings
        "ipvio_sportset",
        // T-062: buttons of the Live TV player
        "ipvio_playerbtns",
        // T-153: own choice of TV guide channel per live channel
        "ipvio_epgmap",
        // T-275h (decision D5): Discover settings and recommendation profile; the pool cache in files/discover/ is not backed up
        "ipvio_discover",
        // T-276h (decision D3): smart categories: switches, age setting and marks by hand; never the consent (SyncLogic)
        "ipvio_smartcat",
        // T-532: own fallback channels of live channels
        "ipvio_fallbacks",
        // T-625: switches of the own TV guide; its address can hold a login and only travels sealed (GUIDE)
        "ipvio_epg",
        // T-688: live channels of the Kids profile
        "ipvio_kidslive",
        // T-701: reminder words
        "ipvio_watchlist",
        // T-703: logo setting and own channel logos
        "ipvio_logos"
    )

    /** Own API keys (TMDB, OMDb); not profile-scoped. Only travel inside the encrypted part of a sync. */
    private const val KEYS = "ipvio_keys"
    /** T-625: the own TV guide address ([Xmltv]), treated like the logins of playlists. */
    private const val GUIDE = "ipvio_epg"
    /** Device id and name for the sync; never part of a backup. */
    private const val SYNC_PREFS = "ipvio_sync"

    /** What the live sync remembers of its last merge ([LiveSync], `PREFS`); a restore takes the entries of the restored lists out. */
    private const val LIVE_BASES = "ipvio_livesync"

    private const val MAX_BYTES = BackupCheckLogic.MAX_BYTES

    /** Restore results below zero. */
    const val ERR_INVALID = -1
    const val ERR_PASSPHRASE = -2
    /** The safety copy or the restored data could not be stored (full storage); what was written before that is put back. */
    const val ERR_SAFETY = -3

    private val ALL = SyncLogic.Category.values().toSet()

    fun file(c: Context): File = File(c.getExternalFilesDir(null) ?: c.filesDir, "ipvio_backup.json")

    /** Copy of the data right before the last restore (internal storage, without playlists). */
    private fun safetyFile(c: Context): File = File(c.filesDir, "ipvio_before_restore.json")

    private fun fileNames(c: Context): List<String> {
        Profiles.init(c)
        return listOf(Profiles.META) + Profiles.list.flatMap { p -> NAMES.map { Profiles.scopedName(it, p.id) } }
    }

    /** Stable random id of this installation, so every device has its own sync file. */
    fun deviceId(c: Context): String {
        val p = c.applicationContext.getSharedPreferences(SYNC_PREFS, Context.MODE_PRIVATE)
        p.getString("id", null)?.let { return it }
        val id = UUID.randomUUID().toString().replace("-", "").take(16)
        p.edit().putString("id", id).apply()
        return id
    }

    fun deviceName(): String = listOf(Build.MANUFACTURER, Build.MODEL).filter { !it.isNullOrBlank() }.distinct()
        .joinToString(" ").ifBlank { "Android" }.take(60)

    /** Writes the backup and returns the file (or null on error; the backup before it stays then). */
    fun export(c: Context, chosen: Set<SyncLogic.Category> = BackupSelectLogic.ALL): File? = runCatching {
        val f = file(c)
        f.parentFile?.mkdirs()
        if (store(f, exportText(c, false, chosen) ?: return null)) f else null
    }.getOrNull()

    /** Replaces [f] in one step: a power cut or full storage leaves the old file, never a part of the new one. */
    private fun store(f: File, text: String, sync: Boolean = true): Boolean =
        runCatching { StoredFileLogic.write(f, sync) { it.write(text.toByteArray(Charsets.UTF_8)) } }.getOrDefault(false)

    private fun prefsToJson(all: Map<String, *>): JSONObject {
        val o = JSONObject()
        for ((k, v) in all) {
            when (v) {
                is String -> o.put(k, JSONArray().put("s").put(v))
                is Boolean -> o.put(k, JSONArray().put("b").put(v))
                is Int -> o.put(k, JSONArray().put("i").put(v))
                is Long -> o.put(k, JSONArray().put("l").put(v))
                is Float -> o.put(k, JSONArray().put("f").put(v.toDouble()))
                is Set<*> -> o.put(k, JSONArray().put("t").put(JSONArray(v.map { it.toString() })))
            }
        }
        return o
    }

    /**
     * Backup as text. [withPlaylists] = also the playlists with login data, only encrypted with [password] (T-668; without
     * a valid one the result is null). The parental control PIN is never included (T-482).
     */
    fun exportText(c: Context, withPlaylists: Boolean, password: String? = null): String? =
        build(c, withPlaylists, false, password = password)

    /** T-335: only the [chosen] parts; the default (all) gives the same text as before. A part left out is not in the file. */
    fun exportText(c: Context, withPlaylists: Boolean, chosen: Set<SyncLogic.Category>, password: String? = null): String? =
        build(c, withPlaylists, false, chosen, password)

    /**
     * [safetyCopy] = the copy for undo, which stays on this device: it keeps the addresses of the resume points (T-622) and
     * also lists empty files, so restoring this text clears what was empty.
     */
    private fun build(
        c: Context, withPlaylists: Boolean, safetyCopy: Boolean, chosen: Set<SyncLogic.Category> = BackupSelectLogic.ALL,
        password: String? = null,
    ): String? = runCatching {
        val root = JSONObject().put("v", 1).put("at", System.currentTimeMillis())
        val files = JSONObject()
        for (n in fileNames(c)) {
            if (!BackupSelectLogic.includes(chosen, n)) continue
            val stored = c.applicationContext.getSharedPreferences(n, Context.MODE_PRIVATE).all
            val all = if (safetyCopy) stored else PortableResumeLogic.exportable(n, stored)   // T-622
            if (all.isEmpty() && !safetyCopy) continue
            // T-482: the parental PIN check value stays on the device; four digits could be found from it
            // T-276h: neither is the consent to TMDB requests part of a backup (SyncLogic.exportable leaves out both)
            files.put(n, prefsToJson(SyncLogic.exportable(n, all)))
        }
        root.put("files", files)
        if (withPlaylists) {
            require(password != null)   // T-668: the logins never leave the device as readable text
            root.put("secure", BackupPasswordLogic.block(JSONObject().put("playlists", PlaylistStore.exportLists(c)), password, ::b64))
        }
        root.toString()
    }.getOrNull()

    /**
     * Sync text (format 2) for Google Drive. Device-only data is left out. With a valid [passphrase] the playlists
     * (with backup servers) and the own API keys are added in encrypted form; without one they stay on the device.
     * Slow on weak devices (key derivation): call off the main thread.
     */
    fun exportSync(c: Context, passphrase: String?, chosen: Set<SyncLogic.Category> = BackupSelectLogic.ALL): String? = runCatching {
        val root = JSONObject().put("v", SyncLogic.FORMAT_VERSION).put("at", System.currentTimeMillis())
            .put("device", JSONObject().put("id", deviceId(c)).put("name", deviceName()))
            .put("app", BuildConfig.VERSION_NAME)
        val files = JSONObject()
        for (n in fileNames(c)) {
            if (!SyncLogic.travels(n) || !BackupSelectLogic.includes(chosen, n)) continue
            val all = c.applicationContext.getSharedPreferences(n, Context.MODE_PRIVATE).all
            val o = prefsToJson(PortableResumeLogic.exportable(n, SyncLogic.exportable(n, all)))
            if (o.length() > 0) files.put(n, o)
        }
        root.put("files", files)
        if (passphrase != null && SyncLogic.validPassphrase(passphrase)) {
            val keys = c.applicationContext.getSharedPreferences(KEYS, Context.MODE_PRIVATE).all
            val guide = c.applicationContext.getSharedPreferences(GUIDE, Context.MODE_PRIVATE).getString("custom", null)
            val plain = JSONObject().put("playlists", PlaylistStore.exportLists(c)).put("keys", prefsToJson(keys))
                .put("guide", guide?.takeIf { it.isNotBlank() }).toString()
            val s = SyncLogic.seal(plain.toByteArray(Charsets.UTF_8), passphrase)
            root.put("secure", JSONObject().put("kdf", SyncLogic.KDF).put("iter", s.iterations)
                .put("salt", b64(s.salt)).put("iv", b64(s.iv)).put("data", b64(s.data)))
        }
        root.toString()
    }.getOrNull()

    private fun b64(b: ByteArray) = Base64.encodeToString(b, Base64.NO_WRAP)
    private fun unb64(s: String) = Base64.decode(s, Base64.NO_WRAP)

    /** What a backup contains, shown before restoring. */
    class Summary(
        val version: Int,
        val at: Long,
        val deviceId: String?,
        val deviceName: String?,
        val appVersion: String?,
        val profiles: Int,
        val favorites: Int,
        val categories: Set<SyncLogic.Category>,
        /** Encrypted playlists and keys (format 2, needs the passphrase). */
        val hasSecure: Boolean,
        /** Plain playlists (format 1 from the Wi-Fi transfer). */
        val hasPlainPlaylists: Boolean,
    )

    fun summary(text: String): Summary? = runCatching {
        if (text.length > MAX_BYTES) return null
        val root = JSONObject(text)
        val v = root.optInt("v", 0)
        if (v != 1 && v != SyncLogic.FORMAT_VERSION) return null
        val files = root.getJSONObject("files")
        val cats = mutableSetOf<SyncLogic.Category>()
        val profileIds = mutableSetOf<String>()
        var favs = 0
        for (n in files.keys()) {
            if (!known(n)) continue
            cats += SyncLogic.categoryOf(n)
            if (n != Profiles.META) profileIds += n.removePrefix(SyncLogic.baseName(n))
            if (SyncLogic.baseName(n) == "ipvio_lib") {
                files.getJSONObject(n).optJSONArray("favs")?.optString(1)?.let { s -> favs += s.split("\n").count { it.isNotBlank() } }
            }
        }
        val dev = root.optJSONObject("device")
        Summary(
            v, root.optLong("at", 0L), dev?.optString("id")?.ifBlank { null }, dev?.optString("name")?.ifBlank { null },
            root.optString("app").ifBlank { null }, maxOf(profileIds.size, 1), favs, cats,
            root.optJSONObject("secure") != null, root.optJSONArray("playlists") != null
        )
    }.getOrNull()

    /** Known file, with or without a profile suffix (digits only: the name comes from the backup). */
    private fun known(n: String) = n == Profiles.META || SyncLogic.baseName(n) in NAMES

    /** Reads the backup back. Returns the number of restored files, below zero on error. */
    fun restore(c: Context): Int = runCatching {
        val f = file(c)
        if (!f.exists() || f.length() > MAX_BYTES) return ERR_INVALID
        restoreText(c, f.readText())
    }.getOrDefault(ERR_INVALID)

    /**
     * Restore a backup from text (file, Wi-Fi, Google Drive). Only the [chosen] categories are written; device-only
     * keys (parental control PIN) keep their local value. Playlists are added, never replaced; API keys are only
     * filled in where this device has none. The encrypted part of format 2 is only read with the right [passphrase]
     * (wrong passphrase = [ERR_PASSPHRASE], nothing changed). A damaged backup changes nothing ([ERR_INVALID]). Before
     * anything is written, the current data is saved to a safety copy ([undoLastRestore]); if that or a later write fails,
     * nothing is restored ([ERR_SAFETY]). The live sync joins the restored lists with those of the other devices instead of
     * deleting there what the backup does not have ([LiveSyncLogic.basesAfterRestore]).
     * Returns the number of restored files, below zero on error.
     */
    fun restoreText(
        c: Context,
        text: String,
        chosen: Set<SyncLogic.Category> = ALL,
        withPlaylists: Boolean = true,
        passphrase: String? = null,
        safety: Boolean = true,
    ): Int = runCatching {
        if (text.length > MAX_BYTES) return ERR_INVALID
        val root = JSONObject(text)
        val v = root.optInt("v", 0)
        if (v != 1 && v != SyncLogic.FORMAT_VERSION) return ERR_INVALID
        val files = root.getJSONObject("files")

        // Read, check and decrypt first: a damaged backup or a wrong passphrase must not change anything.
        val data = BackupCheckLogic.read(files) { known(it) && SyncLogic.shouldRestore(it, chosen) }
        var secure: JSONObject? = null
        val sec = root.optJSONObject("secure")
        if (withPlaylists && sec != null && passphrase != null) {
            if (sec.optString("kdf") != SyncLogic.KDF) return ERR_INVALID
            val plain = SyncLogic.open(
                SyncLogic.Sealed(unb64(sec.getString("salt")), unb64(sec.getString("iv")), unb64(sec.getString("data")), sec.getInt("iter")),
                passphrase
            ) ?: return ERR_PASSPHRASE
            secure = JSONObject(String(plain, Charsets.UTF_8))
        }

        // T-559: from here on the live sync writes nothing that it worked out from the lists before
        LiveMergeLogic.gate.restore {
            if (safety) {
                val now = build(c, false, true) ?: return ERR_SAFETY
                if (!store(safetyFile(c), now)) return ERR_SAFETY
            }

            val app = c.applicationContext
            val live = app.getSharedPreferences(LIVE_BASES, Context.MODE_PRIVATE)
            val bases = live.all
            val joined = LiveSyncLogic.basesAfterRestore(bases, data)
            val steps = ArrayList<BackupCheckLogic.Step>()
            // Before the lists: a stop in between must not leave old bases next to restored lists
            steps += BackupCheckLogic.Step(undo = { write(live.edit(), joined.keys.associateWith { bases[it] }) }) {
                joined.isEmpty() || write(live.edit(), joined)
            }
            for ((n, values) in data) {
                val sp = app.getSharedPreferences(n, Context.MODE_PRIVATE)
                val before = sp.all
                steps += BackupCheckLogic.Step(undo = { write(sp.edit().clear(), before) }) { restoreFile(c, n, sp, values) }
            }
            // Again: the live sync may have looked at the old lists in the meantime
            steps += BackupCheckLogic.Step { joined.isEmpty() || write(live.edit(), joined) }
            if (withPlaylists) steps += BackupCheckLogic.Step {
                root.optJSONArray("playlists")?.let { PlaylistStore.importLists(c, it) }
                secure?.optJSONArray("playlists")?.let { PlaylistStore.importLists(c, it) }
                secure?.optString("guide")?.let { fillMissingGuide(c, it) } != false &&
                    secure?.optJSONObject("keys")?.let { fillMissingKeys(c, it) } != false
            }
            val done = BackupCheckLogic.runAll(steps)
            if (done) ExtSync.afterRestore(c, data)
            SmartCatSettings.restored()
            if (done) data.size else ERR_SAFETY
        }
    }.getOrDefault(ERR_INVALID)

    /**
     * T-668: the restore of the file, first-start and phone ways: the stored sync password is used for an encrypted backup.
     * Without one the playlists are not left out silently: nothing changes and [ERR_PASSPHRASE] means "ask the user".
     */
    fun restoreWithStored(c: Context, text: String): Int {
        if (!BackupPasswordLogic.needsPassword(text)) return restoreText(c, text)
        val stored = DriveSync.passphrase(c) ?: return ERR_PASSPHRASE
        return restoreText(c, text, passphrase = stored)
    }

    /** T-668: true = a password must be typed on this device before [text] can be restored. */
    fun mustAskPassword(c: Context, text: String): Boolean =
        BackupPasswordLogic.needsPassword(text) && !BackupPasswordLogic.opens(text, DriveSync.passphrase(c), ::unb64)

    /** Replaces the content of the preference file [n] with [values] from a backup. false = not stored. */
    private fun restoreFile(c: Context, n: String, sp: SharedPreferences, values: Map<String, Any>): Boolean {
        val before = sp.all
        if (n == Profiles.META) return write(restoreProfiles(sp, values, before), emptyMap<String, Any>())
        // T-276h: on a profile with a PIN a restore must not open the Kids hub
        val kidsBefore = if (SyncLogic.baseName(n) == SmartCatPrefsLogic.FILE && Parental.hasPinFor(c, profileOf(n))) before else null
        val e = sp.edit().clear()
        for ((k, v) in values) {
            if (SyncLogic.deviceOnlyKey(n, k)) continue
            // T-622: an entry without address keeps the one stored here
            if (SyncLogic.baseName(n) == "ipvio_watch" && k == "e" && v is String) put(e, k, PortableResumeLogic.keepAddresses(v, before[k] as? String))
            else put(e, k, v)
        }
        // Device-only keys keep their local value
        if (!write(e, before.filterKeys { SyncLogic.deviceOnlyKey(n, it) })) return false
        return if (kidsBefore != null) keepKidsLimits(sp, kidsBefore) else true
    }

    /** T-688: the list of profiles from a backup; it never makes a Kids profile the active one of this device. */
    private fun restoreProfiles(sp: SharedPreferences, values: Map<String, Any>, before: Map<String, *>): SharedPreferences.Editor {
        val e = sp.edit().clear()
        for ((k, v) in values) put(e, k, v)
        val restored = values["active"] as? Int ?: 0
        val kids = KidsLogic.ids(values["kids"] as? String, ProfileFilesLogic.ids(values["ids"] as? String))
        val active = KidsLogic.activeAfterRestore(before["active"] as? Int ?: 0, restored, kids)
        if (active != restored) e.putInt("active", active)
        return e
    }

    /** Adds [values] to the edit and stores it. false = not stored. */
    private fun write(e: SharedPreferences.Editor, values: Map<String, *>): Boolean {
        for ((k, v) in values) put(e, k, v)
        return e.commit()
    }

    /** Null removes the key. */
    private fun put(e: SharedPreferences.Editor, k: String, v: Any?) {
        when (v) {
            null -> e.remove(k)
            is String -> e.putString(k, v)
            is Boolean -> e.putBoolean(k, v)
            is Int -> e.putInt(k, v)
            is Long -> e.putLong(k, v)
            is Float -> e.putFloat(k, v)
            is Set<*> -> e.putStringSet(k, v.map { it.toString() }.toSet())
        }
    }

    private fun profileOf(file: String): Int = file.removePrefix(SyncLogic.baseName(file)).removePrefix("_p").toIntOrNull() ?: 0

    private fun keepKidsLimits(sp: SharedPreferences, before: Map<String, *>): Boolean {
        val L = SmartCatPrefsLogic
        val oldAge = L.age(before[L.K_KIDS_AGE] as? Int ?: SmartCatLogic.AGE_DEFAULT)
        val newAge = L.age(sp.getInt(L.K_KIDS_AGE, SmartCatLogic.AGE_DEFAULT))
        val marks = L.marksAfterRestore(L.decodeMarks(before[L.K_MARKS] as? String), L.decodeMarks(sp.getString(L.K_MARKS, null)))
        val e = sp.edit().putInt(L.K_KIDS_AGE, minOf(oldAge, newAge)).putString(L.K_MARKS, L.encodeMarks(marks))
        if (before[L.K_KIDS_UNRATED] != true) e.putBoolean(L.K_KIDS_UNRATED, false)
        return e.commit()
    }

    /** T-625: the own guide address from a sync: only where this device has none (never overwrite). */
    private fun fillMissingGuide(c: Context, url: String): Boolean {
        val sp = c.applicationContext.getSharedPreferences(GUIDE, Context.MODE_PRIVATE)
        if (url.isBlank() || !sp.getString("custom", null).isNullOrBlank()) return true
        return sp.edit().putString("custom", url).commit()
    }

    /** Own API keys from a sync: only where this device has no key yet (never overwrite). */
    private fun fillMissingKeys(c: Context, o: JSONObject): Boolean {
        val sp = c.applicationContext.getSharedPreferences(KEYS, Context.MODE_PRIVATE)
        val e = sp.edit()
        for (k in o.keys()) {
            val a = o.optJSONArray(k) ?: continue
            if (a.optString(0) != "s") continue
            val v = a.optString(1)
            if (v.isNotBlank() && sp.getString(k, null).isNullOrBlank()) e.putString(k, v)
        }
        return e.commit()
    }

    /** Copy of the data right before the last automatic merge of the live sync (W-010b); kept apart from the restore copy. */
    private fun autoSafetyFile(c: Context): File = File(c.filesDir, "ipvio_before_autosync.json")

    /** Saves the current data before the live sync writes merged data. False = could not save (then nothing is merged). */
    fun saveAutoSafety(c: Context): Boolean = runCatching {
        // Without waiting for the storage: this copy is written up to once a minute while another device plays
        store(autoSafetyFile(c), build(c, false, true) ?: return false, sync = false)
    }.getOrDefault(false)

    /** Time of the safety copy from the last automatic merge (ms), 0 = none. */
    fun autoUndoAvailableAt(c: Context): Long = autoSafetyFile(c).let { if (it.exists()) it.lastModified() else 0L }

    /** Puts back the data from right before the last automatic merge. Returns the number of files, below zero on error. */
    fun undoLastAutoSync(c: Context): Int = runCatching {
        val f = autoSafetyFile(c)
        if (!f.exists() || f.length() > MAX_BYTES) return ERR_INVALID
        restoreText(c, f.readText(), safety = false)
    }.getOrDefault(ERR_INVALID)

    /** T-690: copy of the data right before the live sync writes settings and lists of other devices at a start. */
    private fun syncSafetyFile(c: Context): File = File(c.filesDir, "ipvio_before_extsync.json")

    fun saveSyncSafety(c: Context): Boolean = runCatching { store(syncSafetyFile(c), build(c, false, true) ?: return false) }.getOrDefault(false)

    fun syncUndoAvailableAt(c: Context): Long = syncSafetyFile(c).let { if (it.exists()) it.lastModified() else 0L }

    /** Puts back the data from right before the last such write. Returns the number of files, below zero on error. */
    fun undoLastSync(c: Context): Int = runCatching {
        val f = syncSafetyFile(c)
        if (!f.exists() || f.length() > MAX_BYTES) return ERR_INVALID
        val n = restoreText(c, f.readText(), safety = false)
        if (n >= 0) f.delete()
        n
    }.getOrDefault(ERR_INVALID)

    /** Time of the safety copy from the last restore (ms), 0 = none. */
    fun undoAvailableAt(c: Context): Long = safetyFile(c).let { if (it.exists()) it.lastModified() else 0L }

    /** Puts back the data from right before the last restore. Returns the number of files, below zero on error. */
    fun undoLastRestore(c: Context): Int = runCatching {
        val f = safetyFile(c)
        if (!f.exists() || f.length() > MAX_BYTES) return ERR_INVALID
        restoreText(c, f.readText(), safety = false)
    }.getOrDefault(ERR_INVALID)
}
