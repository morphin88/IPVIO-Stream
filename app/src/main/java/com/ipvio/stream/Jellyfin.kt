package com.ipvio.stream

import android.content.Context
import android.os.Build
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject

/**
 * T-709 (#621): read-only browsing of the user's own Jellyfin server and direct playback. The password is never stored,
 * the token only encrypted; neither is part of a backup.
 */
object Jellyfin {
    private const val PREFS = "ipvio_jellyfin"

    /** The window is open (Settings > Playlists). */
    var open by mutableStateOf(false)
    /** A title chosen in the window, taken over by the main screen: (entry as item, address, start position). */
    var play by mutableStateOf<Triple<Item, String, Long>?>(null)

    class Account(val base: String, val userId: String, val token: String)

    private fun prefs(c: Context) = c.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun account(c: Context): Account? {
        val p = prefs(c)
        val base = p.getString("base", null) ?: return null
        val user = p.getString("user", null) ?: return null
        val token = p.getString("token", null)?.let { Secrets.decrypt(it) } ?: return null
        return Account(base, user, token)
    }

    private fun deviceId(c: Context): String = prefs(c).getString("device", null)
        ?: java.util.UUID.randomUUID().toString().also { prefs(c).edit().putString("device", it).apply() }

    private fun header(c: Context, token: String?) = JellyfinLogic.authorization(deviceId(c), Build.MODEL.orEmpty(), BuildConfig.VERSION_NAME, token)

    fun signOut(c: Context) { prefs(c).edit().remove("token").remove("user").remove("base").apply() }

    enum class SignIn { OK, BAD_ADDRESS, REFUSED, UNREACHABLE, NO_KEYSTORE }

    suspend fun signIn(c: Context, address: String, name: String, password: String): SignIn = withContext(Dispatchers.IO) {
        val base = JellyfinLogic.base(address) ?: return@withContext SignIn.BAD_ADDRESS
        try {
            val body = JSONObject().put("Username", name).put("Pw", password).toString().toRequestBody("application/json".toMediaType())
            val request = Request.Builder().url("$base/Users/AuthenticateByName").header("Authorization", header(c, null)).post(body).build()
            Net.base.newCall(request).execute().use { r ->
                if (r.code == 401 || r.code == 403) return@use SignIn.REFUSED
                val (token, user) = JellyfinLogic.signedIn(r.body?.string().orEmpty()) ?: return@use SignIn.UNREACHABLE
                val sealed = Secrets.encrypt(token) ?: return@use SignIn.NO_KEYSTORE
                prefs(c).edit().putString("base", base).putString("user", user).putString("token", sealed).apply()
                SignIn.OK
            }
        } catch (e: IllegalArgumentException) {
            SignIn.BAD_ADDRESS
        } catch (e: java.io.IOException) {
            SignIn.UNREACHABLE
        }
    }

    /** The answer for [path], or null when the server cannot be reached or refuses. */
    suspend fun get(c: Context, a: Account, path: String): List<JellyfinLogic.Entry>? = withContext(Dispatchers.IO) {
        try {
            val request = Request.Builder().url(a.base + path).header("Authorization", header(c, a.token)).build()
            Net.base.newCall(request).execute().use { r -> if (r.isSuccessful) JellyfinLogic.entries(r.body?.string().orEmpty()) else null }
        } catch (e: Exception) {
            if (e is kotlinx.coroutines.CancellationException) throw e
            null
        }
    }

    fun choose(a: Account, e: JellyfinLogic.Entry, label: String) {
        val item = Item(JellyfinLogic.ID_PREFIX + e.id, Kind.MOVIE, label, e.year, JellyfinLogic.streamUrl(a.base, e.id, a.token),
            JellyfinLogic.posterUrl(a.base, e.id), "Jellyfin")
        // watched to the end: from the start again
        play = Triple(item, item.url, if (e.played) 0L else e.positionMs)
    }
}
