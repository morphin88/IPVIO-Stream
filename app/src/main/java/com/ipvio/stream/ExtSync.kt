package com.ipvio.stream

import android.content.Context
import android.content.SharedPreferences
import android.util.Base64
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

/**
 * T-690 (#576): the Android side of [ExtSyncLogic], driven by [LiveSync].
 *
 * - While the app runs it only records changes (bases) and hands them to the live file. Nothing of the app's data is written.
 * - Changes of other devices are written at the next app start ([applyAtStart]), before the stores read their files, so no
 *   list in memory is older than its file.
 * - Playlists, API keys and the own guide address travel only sealed with the sync password, and their bases and the cache
 *   of the other devices are encrypted with the Android keystore.
 */
object ExtSync {
    /** Merge bases of these areas; kept on this device, never part of a backup. */
    private const val PREFS = "ipvio_livesync_ext"
    private const val DRIVE_PREFS = "ipvio_drive"
    private const val PENDING = "@pending"
    private const val CACHE = "livesync_ext.json"

    /** Another device sent changes that are written at the next start. */
    var pending by mutableStateOf(false)
        private set
    /** Why playlists and logins are not synced; German source text, empty = no problem. */
    var problem by mutableStateOf("")
        private set

    private class Remote(val logs: Map<String, LiveSyncLogic.Log>, val sealed: JSONObject?) {
        /** Opened sealed logs and the password they were opened with. */
        var opened: Map<String, LiveSyncLogic.Log>? = null
        var openedWith: String? = null
        /** Password that did not open them: the slow key derivation is not repeated with it. */
        var failedWith: String? = null
    }

    private val remotes = HashMap<String, Remote>()
    private var sealCache: Pair<String, JSONObject>? = null
    private var applied = false

    private fun prefs(c: Context) = c.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
    private fun drive(c: Context) = c.applicationContext.getSharedPreferences(DRIVE_PREFS, Context.MODE_PRIVATE)

    fun isOn(c: Context, cat: ExtSyncLogic.Category): Boolean = drive(c).getBoolean(cat.pref, false)

    fun categories(c: Context): Set<ExtSyncLogic.Category> = ExtSyncLogic.Category.values().filterTo(HashSet()) { isOn(c, it) }

    /** A switch of one area. Off forgets its bases, so switching it on again joins like a new device. */
    fun setOn(c: Context, cat: ExtSyncLogic.Category, on: Boolean) {
        drive(c).edit().putBoolean(cat.pref, on).apply()
        if (on) return
        val p = prefs(c)
        val e = p.edit()
        for (k in p.all.keys) if (ExtSyncLogic.channelOf(k)?.cat == cat) e.remove(k)
        e.apply()
        if (categories(c).isEmpty()) setPending(c, false)
    }

    /** Live sync switched off or signed out: nothing of it stays behind. */
    fun clear(c: Context) {
        prefs(c).edit().clear().apply()
        File(c.applicationContext.filesDir, CACHE).delete()
        synchronized(remotes) { remotes.clear() }
        sealCache = null
        pending = false
        problem = ""
    }

    private fun setPending(c: Context, v: Boolean) {
        pending = v
        prefs(c).edit().putBoolean(PENDING, v).apply()
    }

    // ---- Bases ----

    private fun readBases(c: Context, secrets: Boolean): Map<String, LiveSyncLogic.Log>? {
        val out = HashMap<String, LiveSyncLogic.Log>()
        for ((k, v) in prefs(c).all) {
            val ch = ExtSyncLogic.channelOf(k) ?: continue
            var text = v as? String ?: continue
            if (ch.secret) {
                if (!secrets) continue
                // The keystore is not ready: better no secrets this time than a device that seems to join again
                text = Secrets.decrypt(text) ?: return null
            }
            out[k] = LiveSyncLogic.fromJsonText(text)
        }
        return out
    }

    private fun saveBases(c: Context, bases: Map<String, LiveSyncLogic.Log>) {
        val p = prefs(c)
        val e = p.edit()
        for ((k, log) in bases) {
            var text = LiveSyncLogic.toJson(log).toString()
            if (ExtSyncLogic.channelOf(k)?.secret == true) {
                // GCM gives a new text every time: only write what changed
                val old = p.getString(k, null)?.let { Secrets.decrypt(it) }
                if (old != null && LiveSyncLogic.fromJsonText(old) == log) continue
                text = Secrets.encrypt(text) ?: continue
            } else if (p.getString(k, null) == text) continue
            e.putString(k, text)
        }
        e.apply()
    }

    // ---- Remote files ----

    /** The new areas of a live file of another device (older versions write none). */
    fun onRemote(device: String, text: String) {
        val root = runCatching { JSONObject(text) }.getOrNull() ?: return
        val r = Remote(ExtSyncLogic.logsFromJson(root.optJSONObject("ext")), root.optJSONObject("secure"))
        synchronized(remotes) { remotes[device] = r }
    }

    fun knows(device: String): Boolean = synchronized(remotes) { device in remotes }

    fun keepRemotes(devices: Set<String>) { synchronized(remotes) { remotes.keys.retainAll(devices) } }

    private fun unb64(s: String) = Base64.decode(s, Base64.NO_WRAP)

    private fun open(r: Remote, password: String): Map<String, LiveSyncLogic.Log>? {
        val sec = r.sealed ?: return emptyMap()
        if (r.openedWith == password) return r.opened
        if (r.failedWith == password) return null
        val logs = runCatching {
            require(sec.getString("kdf") == SyncLogic.KDF)
            val plain = SyncLogic.open(
                SyncLogic.Sealed(unb64(sec.getString("salt")), unb64(sec.getString("iv")), unb64(sec.getString("data")), sec.getInt("iter")),
                password
            )!!
            ExtSyncLogic.logsFromJson(JSONObject(String(plain, Charsets.UTF_8)).getJSONObject("logs"))
        }.getOrNull()
        if (logs == null) r.failedWith = password else { r.opened = logs; r.openedWith = password }
        return logs
    }

    /** The password when playlists and logins can be synced now, otherwise null; sets [problem]. */
    private fun secretsPassword(c: Context, cats: Set<ExtSyncLogic.Category>): String? {
        val playlists = ExtSyncLogic.Category.PLAYLISTS in cats
        // The TV guide also has a sealed part (the own address): without a password it just stays here
        if (!playlists && ExtSyncLogic.Category.EPG !in cats) { problem = ""; return null }
        val password = DriveSync.passphrase(c)
        if (password == null || !SyncLogic.validPassphrase(password)) {
            problem = if (playlists) "Für die Playlists fehlt das Sync-Passwort." else ""
            return null
        }
        // A list that cannot be read now must not look like a list without playlists
        if (PlaylistStore.hasUnreadable(c)) return null
        val sealed = synchronized(remotes) { remotes.values.filter { it.sealed != null } }
        val opened = sealed.count { open(it, password) != null }
        problem = if (opened < sealed.size) "Das Sync-Passwort passt nicht zu einem anderen Gerät." else ""
        return if (sealed.isNotEmpty() && opened == 0) null else password
    }

    private fun others(password: String?): List<Map<String, LiveSyncLogic.Log>> = synchronized(remotes) { remotes.values.toList() }
        .map { r -> r.logs + (password?.let { open(r, it) }.orEmpty()) }

    // ---- Recording ----

    private fun files(c: Context) = ExtSyncLogic.Files { name ->
        if (name == ExtSyncLogic.PLAYLIST_FILE) mapOf("list" to PlaylistStore.exportLists(c).toString())
        else c.applicationContext.getSharedPreferences(name, Context.MODE_PRIVATE).all
    }

    private fun profileIds(c: Context): List<Int> {
        Profiles.init(c)
        val kids = c.applicationContext.getSharedPreferences(Profiles.META, Context.MODE_PRIVATE).all["kids"] as? String
        return ExtSyncLogic.syncedProfiles(Profiles.list.map { it.id }, kids)
    }

    /** Private categories of a profile with a PIN are not made public by another device. */
    private fun keepRemovals(c: Context, x: List<ExtSyncLogic.Instance>): Set<String> =
        x.filter { it.ch.name == "private" && Parental.hasPinFor(c, it.profile) }.mapTo(HashSet()) { it.logKey }

    /** What the live file of this device gets: the readable logs and the sealed block (null = none). */
    class Publish(val ext: JSONObject, val secure: JSONObject?) {
        /** For "did anything change since the last upload": the sealed block differs every time it is made again. */
        val text: String = ext.toString() + (secure?.optString("data") ?: "")
    }

    /**
     * Records the changes on this device. [complete]: the files of all other devices were read just now; only then can an area
     * be joined. Returns what belongs into the live file. Worker.
     */
    @Synchronized
    fun record(c: Context, complete: Boolean): Publish? {
        val cats = categories(c)
        if (cats.isEmpty()) return Publish(JSONObject(), null)
        val ticket = LiveMergeLogic.gate.ticket() ?: return null
        val password = secretsPassword(c, cats)
        val bases = readBases(c, password != null)
        val secrets = password != null && bases != null
        val known = bases ?: readBases(c, false) ?: emptyMap()
        var instances = ExtSyncLogic.instances(cats, profileIds(c), secrets)
        if (!complete) instances = instances.filter { it.logKey in known }
        val plan = ExtSyncLogic.plan(
            files(c), instances, known, others(if (secrets) password else null), System.currentTimeMillis(), false, keepRemovals(c, instances))
        if (!LiveMergeLogic.gate.write(ticket) { saveBases(c, plan.bases) }) return null
        if (complete) {
            val waiting = plan.writes.isNotEmpty()
            if (waiting) writeCache(c, password.takeIf { secrets })
            setPending(c, waiting)
        }
        val (sealed, plain) = plan.published.entries.partition { ExtSyncLogic.channelOf(it.key)?.secret == true }
        val block = if (!secrets || sealed.isEmpty()) null else {
            val json = JSONObject().put("logs", ExtSyncLogic.logsToJson(sealed.associate { it.key to it.value }))
            val id = password + json.toString()
            // The key derivation is slow: the block is only made again when its content changed
            sealCache?.takeIf { it.first == id }?.second
                ?: BackupPasswordLogic.block(json, password!!) { Base64.encodeToString(it, Base64.NO_WRAP) }.also { sealCache = id to it }
        }
        return Publish(ExtSyncLogic.logsToJson(plain.associate { it.key to it.value }), block)
    }

    // ---- Cache for the next start ----

    private fun writeCache(c: Context, password: String?) {
        val all = JSONObject()
        synchronized(remotes) { remotes.toMap() }.forEach { (dev, r) ->
            val o = JSONObject().put("ext", ExtSyncLogic.logsToJson(r.logs))
            val opened = password?.let { open(r, it) }
            if (r.sealed != null && opened != null) {
                Secrets.encrypt(ExtSyncLogic.logsToJson(opened).toString())?.let { o.put("sec", it) }
            }
            all.put(dev, o)
        }
        runCatching {
            StoredFileLogic.write(File(c.applicationContext.filesDir, CACHE), true) { it.write(all.toString().toByteArray(Charsets.UTF_8)) }
        }
    }

    private fun readCache(c: Context): List<Map<String, LiveSyncLogic.Log>> = runCatching {
        val all = JSONObject(File(c.applicationContext.filesDir, CACHE).readText())
        all.keys().asSequence().map { dev ->
            val o = all.getJSONObject(dev)
            val plain = ExtSyncLogic.logsFromJson(o.optJSONObject("ext"))
            val sec = o.optString("sec").takeIf { it.isNotEmpty() }?.let { Secrets.decrypt(it) }
            plain + (sec?.let { ExtSyncLogic.logsFromJson(JSONObject(it)) }.orEmpty())
        }.toList()
    }.getOrDefault(emptyList())

    // ---- Writing, at the start of the app ----

    /**
     * Writes what the other devices changed. Main thread, in [MainActivity.onCreate] right after the profiles are known and
     * before any other store reads its file; once per process.
     */
    fun applyAtStart(c: Context) {
        if (applied) return
        applied = true
        pending = prefs(c).getBoolean(PENDING, false)
        if (!pending) return
        runCatching { apply(c) }.onFailure { Diag.note("Live sync: changes of other devices not applied (${it.javaClass.simpleName})") }
    }

    private fun apply(c: Context) {
        val d = drive(c)
        val cats = categories(c)
        if (!DriveSwitches.live(d) || !d.contains("rt") || cats.isEmpty()) { setPending(c, false); return }
        val others = readCache(c)
        if (others.isEmpty()) { setPending(c, false); return }
        var secrets = ExtSyncLogic.Category.PLAYLISTS in cats || ExtSyncLogic.Category.EPG in cats
        if (secrets) secrets = !PlaylistStore.hasUnreadable(c)
        var bases = readBases(c, secrets)
        if (bases == null) { secrets = false; bases = readBases(c, false) ?: return }
        // Without the safety copy nothing is written; the next start tries again
        if (!Backup.saveSyncSafety(c)) return
        val profiles = cats.filterTo(HashSet()) { it == ExtSyncLogic.Category.PROFILES }
        // Profiles first: the areas of a new profile are merged in the same start
        for (step in listOf(profiles, cats - profiles)) {
            if (step.isEmpty()) continue
            val instances = ExtSyncLogic.instances(step, profileIds(c), secrets)
            val plan = ExtSyncLogic.plan(files(c), instances, bases, others, System.currentTimeMillis(), true, keepRemovals(c, instances))
            for ((file, values) in plan.writes) write(c, file, values)
            saveBases(c, plan.bases)
            if (ExtSyncLogic.Category.PROFILES in step) Profiles.reload(c)
        }
        setPending(c, false)
    }

    private fun write(c: Context, file: String, values: Map<String, Any?>) {
        if (file == ExtSyncLogic.PLAYLIST_FILE) {
            PlaylistStore.applySynced(c, JSONArray(values["list"] as String))
            return
        }
        val e: SharedPreferences.Editor = c.applicationContext.getSharedPreferences(file, Context.MODE_PRIVATE).edit()
        for ((k, v) in values) when (v) {
            null -> e.remove(k)
            is String -> e.putString(k, v)
            is Boolean -> e.putBoolean(k, v)
            is Int -> e.putInt(k, v)
            is Long -> e.putLong(k, v)
            is Float -> e.putFloat(k, v)
        }
        e.commit()
    }

    // ---- Restore of a backup ----

    /** See [ExtSyncLogic.basesAfterRestore]; called while the restore holds [LiveMergeLogic.gate]. */
    fun afterRestore(c: Context, restored: Map<String, Map<String, *>>) {
        if (prefs(c).all.isEmpty()) return   // never used on this device
        val bases = readBases(c, false) ?: return
        saveBases(c, ExtSyncLogic.basesAfterRestore(bases, restored))
        setPending(c, false)
    }
}
