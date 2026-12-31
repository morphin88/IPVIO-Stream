package com.ipvio.stream

import org.json.JSONObject

/**
 * T-668: a backup with playlists carries them only in the encrypted `secure` block that the Drive backup already uses
 * ([SyncLogic.seal]), so the logins never leave the device as readable text. No Android imports.
 */
object BackupPasswordLogic {
    /** The `secure` block for [plain]; [encode] is Base64 without line breaks. */
    fun block(plain: JSONObject, password: String, encode: (ByteArray) -> String): JSONObject {
        val s = SyncLogic.seal(plain.toString().toByteArray(Charsets.UTF_8), password)
        return JSONObject().put("kdf", SyncLogic.KDF).put("iter", s.iterations)
            .put("salt", encode(s.salt)).put("iv", encode(s.iv)).put("data", encode(s.data))
    }

    /** Does restoring [text] with its playlists need a password? */
    fun needsPassword(text: String): Boolean = runCatching { JSONObject(text).optJSONObject("secure") != null }.getOrDefault(false)

    /** Does [password] open the `secure` block of [text]? Slow (key derivation). */
    fun opens(text: String, password: String?, decode: (String) -> ByteArray): Boolean = runCatching {
        val o = JSONObject(text).getJSONObject("secure")
        o.getString("kdf") == SyncLogic.KDF && SyncLogic.open(
            SyncLogic.Sealed(decode(o.getString("salt")), decode(o.getString("iv")), decode(o.getString("data")), o.getInt("iter")),
            password.orEmpty()
        ) != null
    }.getOrDefault(false)

    enum class Check { OK, TOO_SHORT, DIFFERENT }

    /** A new password, typed twice. */
    fun check(first: String, second: String): Check = when {
        !SyncLogic.validPassphrase(first) -> Check.TOO_SHORT
        first != second -> Check.DIFFERENT
        else -> Check.OK
    }
}
