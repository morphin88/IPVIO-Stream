package com.ipvio.desktop

import com.sun.jna.platform.win32.Crypt32Util
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.net.URI

/**
 * Logins the user has used (M3U addresses and Stalker portals), kept between runs. A login can hold a secret (the
 * address of a list often carries the password), so it is never written as plain text: the file is protected with the
 * Windows account (DPAPI), so only the same Windows user can read it. On other systems nothing is stored.
 */
object SavedLists {
    data class Saved(val name: String, val kind: String, val value: String)

    const val M3U = "m3u"
    const val STALKER = "stalker"
    const val XTREAM = "xtream"

    /** Encrypts and decrypts bytes; the real one is [Dpapi]. */
    interface Protector {
        fun protect(data: ByteArray): ByteArray
        fun unprotect(data: ByteArray): ByteArray
    }

    object Dpapi : Protector {
        override fun protect(data: ByteArray): ByteArray = Crypt32Util.cryptProtectData(data)
        override fun unprotect(data: ByteArray): ByteArray = Crypt32Util.cryptUnprotectData(data)
    }

    fun defaultProtector(): Protector? = if (System.getProperty("os.name").orEmpty().startsWith("Windows", true)) Dpapi else null

    fun defaultFile(): File {
        val base = System.getenv("APPDATA")?.takeIf { it.isNotBlank() } ?: System.getProperty("user.home")
        return File(File(base, "IPVIO Stream Desktop"), "lists.dat")
    }

    fun encode(l: List<Saved>): String = JSONArray().also { a ->
        l.forEach { a.put(JSONObject().put("n", it.name).put("k", it.kind).put("v", it.value)) }
    }.toString()

    fun decode(s: String): List<Saved> = runCatching {
        val a = JSONArray(s)
        (0 until a.length()).mapNotNull { i ->
            a.optJSONObject(i)?.let { o ->
                val v = o.optString("v")
                if (v.isBlank()) null else Saved(o.optString("n").ifBlank { v.take(30) }, o.optString("k"), v)
            }
        }
    }.getOrElse { emptyList() }

    /** The newest login goes first; the same login is not kept twice. */
    fun upsert(l: List<Saved>, s: Saved): List<Saved> = listOf(s) + l.filterNot { it.kind == s.kind && it.value == s.value }

    /** A short name for the list: the host of the address. */
    fun nameFor(kind: String, value: String): String {
        val raw = if (kind == STALKER) value.removePrefix("stalker:").substringBefore('#') else value
        val host = runCatching { URI(raw.trim()).host }.getOrNull()
        return (host ?: raw.take(30)) + if (kind == STALKER) " (Stalker)" else ""
    }

    fun read(file: File = defaultFile(), p: Protector? = defaultProtector()): List<Saved> {
        if (p == null || !file.isFile) return emptyList()
        return runCatching { decode(String(p.unprotect(file.readBytes()), Charsets.UTF_8)) }.getOrElse { emptyList() }
    }

    /** false = not stored (no protection available, or the file could not be written). */
    fun write(l: List<Saved>, file: File = defaultFile(), p: Protector? = defaultProtector()): Boolean {
        if (p == null) return false
        return runCatching {
            file.parentFile?.mkdirs()
            file.writeBytes(p.protect(encode(l).toByteArray(Charsets.UTF_8)))
            true
        }.getOrElse { false }
    }
}
