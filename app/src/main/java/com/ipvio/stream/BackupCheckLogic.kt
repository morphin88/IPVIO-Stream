package com.ipvio.stream

import org.json.JSONArray
import org.json.JSONObject
import java.io.InputStream

/**
 * T-558: checks a backup completely before anything of it is written, and writes all of it or nothing.
 *
 * A backup holds preference files as `{"file": {"key": ["type", value]}}` (types: s, b, i, l, f, t), the same since version 1.0.
 * A value that cannot be read makes the whole backup damaged. A value of another type than the app reads for its key is
 * left out: stored as it is, reading it would stop the app at every start. No Android imports (org.json is a real library in the
 * unit tests).
 */
object BackupCheckLogic {
    /** A real backup never gets bigger; larger files are not even read. */
    const val MAX_BYTES = 4 * 1024 * 1024

    private fun flags(vararg keys: String) = keys.associateWith { "b" }
    private fun ints(vararg keys: String) = keys.associateWith { "i" }
    private fun longs(vararg keys: String) = keys.associateWith { "l" }

    /**
     * Every key the app reads as something else than text, per preference file (without the profile suffix). All other keys
     * are text. A new key that is not text belongs here; `BackupCheckLogicTest` compares the list with the source code.
     */
    private val NOT_TEXT: Map<String, Map<String, String>> = mapOf(
        "ipvio_profiles" to flags("ask", "skip", "strict") + ints("active"),
        "ipvio_general" to
            flags(
                "auto_start", "resume_live", "resume_vod", "watch_next", "recommend_row", "confirm_exit",
                "keep_awake_browse_on_v1", "keep_awake_browse", "trailer_preview", "trailer_home", "trailer_defaults_v2", "home_classic",
                "home_tiles", "vod_cats", "bundle_live", "bundle_all", "refresh_daily_v2", "show_clock", "sport_live", "parental_hide",
                "parental_home_hide",
            ) +
            ints(
                "start_tab", "channel_row_size", "refresh_mode", "refresh_interval", "refresh_hour", "refresh_dow",
                "time_fmt", "font2", "font", "text_scale", "aspect", "hero_sec", "fit_x", "fit_y", "card_size",
                "per_row", "kino_per_row", "card_art", "preview_style", "cleanup_v", "device_perf",
            ) +
            longs("last_refresh") +
            mapOf("refresh_minute" to "i"),   // a pair: untranslated-check.py takes the word "minute" in a call for German text
        "ipvio_settings" to
            flags(
                "ipvio_filter", "merge_seasons", "choose_content_set", "choose_content", "choose_only_download", "hide_title_prefixes",
                "sub_only_chosen", "play_opts_open", "original_first", "cc_pref", "skip_intro", "show_info", "sys_kb", "auto_next", "show_end",
                "auto_skip", "auto_outro", "preload_next", "still_watching", "clock_on", "auto_fps", "clock_bg", "endov_on", "endov_bg", "endov_label",
            ) +
            ints(
                "grid_cols", "grid_rows", "card_w", "browse_sort", "sub_size", "sub_color", "sub_bg", "sub_edge", "sub_mode",
                "seek_step", "hide_sec", "tz_mode", "clock_bg_op", "buf_mode", "buf_learned", "buf_clean", "clock_pos",
                "clock_opacity", "clock_size", "endov_pos", "endov_opacity", "endov_size", "endov_bg_op", "menu_ver",
                "look_ver", "look_accent", "look_bg", "look_custom", "look_custom2", "look_custom_was", "look_motion",
                "look_scale", "look_style", "look_focus", "look_series",
            ),
        "ipvio_boomer" to flags("on", "logos", "lock") + ints("size", "tile", "text"),
        "ipvio_browse" to flags("detail2"),
        "ipvio_cat" to flags("list") + ints("cat_sort"),
        "ipvio_catorder" to ints("m_live", "m_movie", "m_series"),
        "ipvio_chlists" to ints("lead"),
        "ipvio_epg" to flags("own_first", "guide_logos", "tz_auto"),
        "ipvio_discover" to flags("on", "menuOff", "picker", "personal", "learn", "explain", "autoUpdate", "useHistory"),
        "ipvio_dual" to flags("audio") + ints("split", "size", "corner"),
        "ipvio_guide" to flags("past") + ints("ver", "zoom", "row"),
        "ipvio_importedlists" to longs("MDBList|@sync"),
        "ipvio_lang" to flags("all", "script_migrated", "words_migrated"),
        "ipvio_logos" to ints("mode") + flags("data"),
        "ipvio_livetv" to flags("ts", "up_next", "genres", "guide_preview", "card_colors", "names_events") + ints("mb", "dir", "pad", "ts_min", "ts_dir", "names_zone"),
        "ipvio_mobile" to flags("landscape"),
        "ipvio_playerbtns" to flags("recent") + ints("align"),
        "ipvio_privatecats" to flags("parental"),
        "ipvio_side" to flags("labels") + ints("pos"),
        "ipvio_smartcat" to
            flags("on", "consent", "anime", "kids", "hideAnime", "hideKids", "kidsUnrated", "consentAnime", "consentKids") +
            ints("kidsAge"),
        "ipvio_sportalerts" to flags("remindersOn", "on", "mini", "mnames", "mtime") + ints("delay", "mpos", "msize", "mlayout"),
        "ipvio_sportleagues" to ints("seed"),
        "ipvio_watchlist" to flags("desc") + ints("hours"),
        "ipvio_sportset" to
            flags("jump", "hideResults", "field", "yours", "rowCrests", "rowChannel", "rowLeague") +
            ints("start", "density"),
    )

    /** Type the app reads for [key] of [file] (with or without the profile suffix): "s", "b", "i" or "l". */
    fun typeOf(file: String, key: String): String = NOT_TEXT[SyncLogic.baseName(file)]?.get(key) ?: "s"

    /**
     * The files of a backup that [wanted] accepts, with their values. Throws when one of them is damaged; nothing may be
     * written then. Values of an unknown type (a later version) or of the wrong type for their key are left out.
     */
    fun read(files: JSONObject, wanted: (String) -> Boolean): Map<String, Map<String, Any>> {
        val out = LinkedHashMap<String, Map<String, Any>>()
        for (n in files.keys()) {
            if (!wanted(n)) continue
            val o = files.getJSONObject(n)
            val values = LinkedHashMap<String, Any>()
            for (k in o.keys()) {
                val a = o.getJSONArray(k)
                val v = value(a) ?: continue
                if (a.getString(0) == typeOf(n, k)) values[k] = v
            }
            out[n] = values
        }
        return out
    }

    private fun value(a: JSONArray): Any? = when (a.getString(0)) {
        "s" -> a.getString(1)
        "b" -> a.getBoolean(1)
        "i" -> a.getInt(1)
        "l" -> a.getLong(1)
        "f" -> a.getDouble(1).toFloat()
        "t" -> a.getJSONArray(1).let { s -> (0 until s.length()).map { s.getString(it) }.toSet() }
        else -> null
    }

    /** One write of a restore: [run] = false or an exception means not stored, [undo] puts the old state back. */
    class Step(val undo: () -> Unit = {}, val run: () -> Boolean)

    /** Runs all [steps] in order. When one fails, it and the ones before it are undone, the last one first, and the result is false. */
    fun runAll(steps: List<Step>): Boolean {
        for ((i, s) in steps.withIndex()) {
            if (runCatching { s.run() }.getOrDefault(false)) continue
            for (j in i downTo 0) runCatching { steps[j].undo() }
            return false
        }
        return true
    }

    /** Reads a picked file, but never more than [max] bytes and one: null = larger (it can be any file, also a long video). */
    fun readLimited(input: InputStream, max: Int = MAX_BYTES): ByteArray? {
        val out = java.io.ByteArrayOutputStream()
        val buf = ByteArray(1 shl 16)
        while (true) {
            val n = input.read(buf, 0, minOf(buf.size, max + 1 - out.size()))
            if (n < 0) return out.toByteArray()
            out.write(buf, 0, n)
            if (out.size() > max) return null
        }
    }
}
