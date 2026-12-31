package com.ipvio.stream

import android.content.Context
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.Request
import org.json.JSONObject

/**
 * Trakt sign-in, step 2 (T-031): exchanges the one-time code for tokens and stores them.
 *
 * - The exchange uses PKCE: the verifier from [PendingSignIn], no client secret.
 * - Tokens are encrypted with [Secrets]. Without a keystore nothing is stored (no plain-text fallback).
 * - Tokens live in their own preferences file, which is not in the backup list (Backup.kt, NAMES).
 * - Token host and response fields are **unverified** against the Trakt documentation.
 * - Nothing here logs tokens or codes.
 */
object TraktAuth {
    enum class Outcome {
        OK, NO_KEYSTORE, NETWORK, REJECTED,
        /** No sign-in is open on the TV (the app was restarted, or it was finished already). */
        NO_ATTEMPT,
        /** The open sign-in ran out (10 minutes). */
        EXPIRED,
        /** The pasted text belongs to another sign-in attempt. */
        WRONG_STATE,
    }

    private const val PREFS = "ipvio_trakt"
    private const val KEY = "tokens"
    private val slot = TraktSignInLogic.Slot()

    /** Exchanges [code] for tokens and stores them when the keystore is available. */
    fun exchange(context: Context, code: String, verifier: String, nowMs: Long = System.currentTimeMillis()): Outcome {
        val form = TraktLogic.tokenBody(code, verifier, BuildConfig.TRAKT_CLIENT_ID.trim(), TraktLogic.REDIRECT_URI)
        // JSON body, as the Trakt clients send it (trakt.tv for Node, trakt.py)
        val body = TraktSyncLogic.exchangeBody(form).toRequestBody("application/json".toMediaType())
        // One more try after a lost connection; an answer from Trakt is never repeated (the code works once)
        var raw: String? = null
        for (attempt in 1..2) {
            try {
                Net.base.newCall(
                    Request.Builder().url(TraktLogic.TOKEN_URL)
                        .header("User-Agent", "IPVIO Stream/" + BuildConfig.VERSION_NAME)
                        .header("Accept", "application/json")
                        .header("trakt-api-version", "2")
                        .header("trakt-api-key", BuildConfig.TRAKT_CLIENT_ID.trim())
                        .post(body).build()
                ).execute().use { r ->
                    if (!r.isSuccessful) {
                        // Numbers only: no code, token or body goes into the log
                        Diag.note("Trakt sign-in: Trakt answered HTTP ${r.code} to the code exchange")
                        return if (TraktLogic.isTemporaryHttp(r.code)) Outcome.NETWORK else Outcome.REJECTED
                    }
                    raw = r.body?.string().orEmpty()
                }
                break
            } catch (e: Exception) {
                Diag.note("Trakt sign-in: code exchange failed (${e.javaClass.simpleName}), try $attempt of 2")
                if (attempt == 2) return Outcome.NETWORK
            }
        }
        val json = runCatching { JSONObject(raw.orEmpty()) }.getOrNull() ?: return Outcome.REJECTED
        val tokens = TraktLogic.tokensFrom(
            access = json.optString("access_token"),
            refresh = json.optString("refresh_token"),
            expiresInSeconds = json.optLong("expires_in", 0L),
            nowMs = nowMs,
        ) ?: run {
            Diag.note("Trakt sign-in: Trakt's answer had no usable tokens")
            return Outcome.REJECTED
        }
        return if (save(context, tokens)) Outcome.OK else Outcome.NO_KEYSTORE
    }

    /** Encrypts and stores the tokens. Returns false (and stores nothing) when encryption is not possible. */
    fun save(context: Context, tokens: TraktLogic.Tokens): Boolean {
        val enc = encrypt(tokens) ?: return false
        return slot.set { prefs(context).edit().putString(KEY, enc).commit() }
    }

    /**
     * T-562: stores renewed tokens only while [expected] (see [stored]) is still the stored sign-in, so "Disconnect" or a
     * new sign-in during a sync stays. Returns the new stored text, or null when nothing was stored.
     */
    fun renew(context: Context, expected: String, tokens: TraktLogic.Tokens): String? {
        val enc = encrypt(tokens) ?: return null
        val p = prefs(context)
        // The result of commit() does not count: with full storage the new text is in memory all the same and is used from there
        return enc.takeIf { slot.replace(expected, { p.getString(KEY, null) }) { p.edit().putString(KEY, enc).commit() } }
    }

    private fun encrypt(tokens: TraktLogic.Tokens): String? {
        val plain = JSONObject()
            .put("access", tokens.access)
            .put("refresh", tokens.refresh)
            .put("expiresAt", tokens.expiresAtMs)
            .toString()
        return Secrets.encrypt(plain)
    }

    /** Reads and decrypts the stored tokens, or null when there are none or they cannot be read. */
    fun load(context: Context): TraktLogic.Tokens? = stored(context)?.let { read(it) }

    /**
     * T-562: the stored sign-in as it is, still encrypted, or null. Cheap, for the main thread. Every save gives another
     * text, so it also tells whether the sign-in is still the same one.
     */
    fun stored(context: Context): String? = prefs(context).getString(KEY, null)

    /** Decrypts a [stored] sign-in (keystore: not on the main thread). Null when it cannot be read. */
    fun read(enc: String): TraktLogic.Tokens? {
        val plain = Secrets.decrypt(enc) ?: return null
        return runCatching {
            val o = JSONObject(plain)
            TraktLogic.Tokens(o.getString("access"), o.getString("refresh"), o.getLong("expiresAt"))
        }.getOrNull()
    }

    fun isConnected(context: Context): Boolean = load(context) != null

    /** Sign-out: removes the stored tokens. */
    fun signOut(context: Context): Boolean = slot.set { prefs(context).edit().remove(KEY).apply(); true }   // No commit() on the main thread

    /** T-526: one Trakt account per profile; the main profile keeps the earlier file and with it the existing sign-in. */
    private fun prefs(context: Context) = Profiles.sp(context, PREFS)
}
