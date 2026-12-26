package com.ipvio.stream

import android.content.Context
import android.content.SharedPreferences
import com.ipvio.stream.DiscoverPrefsLogic as L

/**
 * T-275b: settings and profile of IPVIO Discover, stored per profile in `ipvio_discover` through [Profiles.sp]
 * (decision D1; profile 0 uses the plain name, other profiles the `_p<ID>` suffix). New file, no existing key changed.
 * Rules and formats are in [DiscoverPrefsLogic]. Used by the Discover screen, its intro and its settings page.
 *
 * Not done here, on purpose: `Backup.NAMES` (T-275h, decision D5) and the list of per-profile files that a profile delete
 * clears (`Profiles.SCOPED`, open point of T-275b).
 */
object DiscoverStore {
    private fun sp(c: Context): SharedPreferences = Profiles.sp(c, L.FILE)

    fun settings(c: Context): L.Settings {
        val p = sp(c)
        val d = L.Settings()
        return L.Settings(
            on = if (p.contains(L.K_ON)) p.getBoolean(L.K_ON, false) else null,
            menuOff = p.getBoolean(L.K_MENU_OFF, d.menuOff),
            picker = p.getBoolean(L.K_PICKER, d.picker),
            personal = p.getBoolean(L.K_PERSONAL, d.personal),
            learn = p.getBoolean(L.K_LEARN, d.learn),
            explain = p.getBoolean(L.K_EXPLAIN, d.explain),
            autoUpdate = p.getBoolean(L.K_AUTO_UPDATE, d.autoUpdate),
            useHistory = p.getBoolean(L.K_USE_HISTORY, d.useHistory)
        )
    }

    /** Stores one switch. Switching [L.K_ON] off keeps the profile data. */
    fun setFlag(c: Context, key: String, value: Boolean) {
        require(key in FLAGS) { "not a Discover switch: $key" }
        sp(c).edit().putBoolean(key, value).apply()
    }

    private val FLAGS = setOf(L.K_ON, L.K_MENU_OFF, L.K_PICKER, L.K_PERSONAL, L.K_LEARN, L.K_EXPLAIN, L.K_AUTO_UPDATE, L.K_USE_HISTORY)

    /** Discover on for the active profile ([L.effectiveOn], decision D3 to be confirmed). */
    fun isOn(c: Context, keyWorks: Boolean, existingUser: Boolean): Boolean =
        L.effectiveOn(settings(c).on, keyWorks, existingUser)

    fun profile(c: Context): L.Profile {
        val p = sp(c)
        return L.Profile(
            liked = L.decodeSignals(p.getString(L.K_LIKED, null)),
            disliked = L.decodeSignals(p.getString(L.K_DISLIKED, null)),
            moods = L.decodeMoods(p.getString(L.K_MOODS, null)),
            history = L.decodeHistory(p.getString(L.K_HISTORY, null))
        )
    }

    /**
     * Applies [change] to the stored profile and writes the result, but only when learning is allowed ([L.mayLearn]);
     * otherwise nothing is read or written. [on] is the effective main switch of the caller.
     */
    fun learn(c: Context, on: Boolean, change: (L.Profile, Boolean) -> L.Profile) {
        if (!L.mayLearn(settings(c), on)) return
        val before = profile(c)
        val after = change(before, true)
        if (after != before) write(c, after)
    }

    fun like(c: Context, on: Boolean, sig: L.Signal) = learn(c, on) { p, ok -> L.like(p, sig, ok) }
    fun dislike(c: Context, on: Boolean, sig: L.Signal) = learn(c, on) { p, ok -> L.dislike(p, sig, ok) }
    fun undo(c: Context, on: Boolean, tmdbKey: String) = learn(c, on) { p, ok -> L.undo(p, tmdbKey, ok) }
    fun countMood(c: Context, on: Boolean, moodKey: String) = learn(c, on) { p, ok -> L.countMood(p, moodKey, ok) }
    fun addHistory(c: Context, on: Boolean, itemIds: List<String>) = learn(c, on) { p, ok -> L.addHistory(p, itemIds, ok) }

    /** T-275f: the last picker choice as stored ([L.K_LAST]), or null. */
    fun lastChoice(c: Context): String? = sp(c).getString(L.K_LAST, null)

    /** T-275f: stores the last picker choice, only when learning is allowed ([L.mayLearn]); otherwise nothing is written. */
    fun setLastChoice(c: Context, on: Boolean, value: String) {
        if (!L.mayLearn(settings(c), on)) return
        if (sp(c).getString(L.K_LAST, null) != value) sp(c).edit().putString(L.K_LAST, value).apply()
    }

    /** "Reset recommendation profile": likes, dislikes and mood counts. Settings and history stay. Works with Discover off. */
    fun resetProfile(c: Context) {
        sp(c).edit().also { e -> L.PROFILE_KEYS.forEach { e.remove(it) } }.apply()
    }

    /** S14-04: "Reset all settings": every switch back to its default. Profile and history stay. */
    fun resetSettings(c: Context) {
        sp(c).edit().also { e -> FLAGS.forEach { e.remove(it) } }.apply()
    }

    /** "Clear recommendation history". Settings and profile stay. Works with Discover off. */
    fun clearHistory(c: Context) {
        sp(c).edit().remove(L.K_HISTORY).apply()
    }

    private fun write(c: Context, p: L.Profile) {
        sp(c).edit()
            .putString(L.K_LIKED, L.encodeSignals(p.liked))
            .putString(L.K_DISLIKED, L.encodeSignals(p.disliked))
            .putString(L.K_MOODS, L.encodeMoods(p.moods))
            .putString(L.K_HISTORY, L.encodeHistory(p.history))
            .apply()
    }
}
