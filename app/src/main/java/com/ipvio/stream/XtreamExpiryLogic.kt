package com.ipvio.stream

import org.json.JSONObject

/**
 * Issue #286: the subscription end of an Xtream login, from `user_info` of the provider's answer (`exp_date` in seconds since 1970,
 * `status`). Pure logic (org.json only), no Android.
 */
object XtreamExpiryLogic {
    /** [untilSec] = end of the subscription in seconds since 1970, null = no end given (unlimited or not reported). */
    data class Expiry(val untilSec: Long?, val status: String?)

    enum class State { UNKNOWN, UNLIMITED, ACTIVE, EXPIRED }

    /** The expiry from the whole answer (it has a "user_info" object); null = no user_info in it. */
    fun parse(body: String): Expiry? {
        val ui = try { JSONObject(body).optJSONObject("user_info") } catch (e: Exception) { null } ?: return null
        val raw = ui.opt("exp_date")?.toString()?.trim().orEmpty()
        // null, "", "null" and "0" all mean: no end date given
        val sec = raw.toLongOrNull()?.takeIf { it > 0 }
        val status = ui.optString("status", "").trim().ifEmpty { null }
        return Expiry(sec, status)
    }

    fun state(e: Expiry, nowMs: Long): State {
        val s = e.status?.lowercase()
        if (s == "expired" || s == "disabled" || s == "banned") return State.EXPIRED
        val until = e.untilSec ?: return if (s == "active") State.UNLIMITED else State.UNKNOWN
        return if (until * 1000 <= nowMs) State.EXPIRED else State.ACTIVE
    }

    /** Last answers per playlist address for 10 minutes, so the Playlists page does not ask again at every visit. */
    object Cache {
        private val map = java.util.concurrent.ConcurrentHashMap<String, Pair<Long, Expiry>>()
        fun get(key: String, nowMs: Long = System.currentTimeMillis()): Expiry? = map[key]?.takeIf { nowMs - it.first < 600_000L }?.second
        fun put(key: String, e: Expiry, nowMs: Long = System.currentTimeMillis()) { map[key] = nowMs to e }
    }

    /** Whole days left (0 = ends today or has ended), rounded down. */
    fun daysLeft(untilSec: Long, nowMs: Long): Long = maxOf(0L, (untilSec * 1000 - nowMs) / 86_400_000L)
}
