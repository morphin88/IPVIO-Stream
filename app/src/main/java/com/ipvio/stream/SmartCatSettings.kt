package com.ipvio.stream

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import com.ipvio.stream.SmartCatPrefsLogic as L

/**
 * T-276b: settings and marks of the smart categories, stored per profile in `ipvio_smartcat` through [Profiles.sp] (ADR 0012).
 * Keys and formats are in [SmartCatPrefsLogic]. Settings page: `SmartCatSettingsBlock.kt`, marks on the title page:
 * `SmartCatMarks.kt`. The file is in `Backup.NAMES`, without the consent keys (T-276h).
 */
object SmartCatSettings {
    /** Steps with every change, so screens and the sidebar read the settings again. */
    var version by mutableIntStateOf(0)
        private set

    /** T-276h: a restore wrote the file: screens read it again. */
    fun restored() { version++ }

    private fun sp(c: Context): SharedPreferences = Profiles.sp(c, L.FILE)

    fun settings(c: Context): L.Settings {
        val p = sp(c)
        val d = L.Settings()
        return L.Settings(
            on = p.getBoolean(L.K_ON, d.on),
            consent = p.getBoolean(L.K_CONSENT, d.consent),
            anime = p.getBoolean(L.K_ANIME, d.anime),
            kids = p.getBoolean(L.K_KIDS, d.kids),
            hideAnime = p.getBoolean(L.K_HIDE_ANIME, d.hideAnime),
            hideKids = p.getBoolean(L.K_HIDE_KIDS, d.hideKids),
            kidsUnrated = p.getBoolean(L.K_KIDS_UNRATED, d.kidsUnrated),
            kidsAge = L.age(p.getInt(L.K_KIDS_AGE, d.kidsAge)),
            off = L.decodeOff(p.getString(L.K_OFF, null)),
            consentAnime = p.getBoolean(L.K_CONSENT_ANIME, d.consentAnime),
            consentKids = p.getBoolean(L.K_CONSENT_KIDS, d.consentKids)
        )
    }

    /** Stores one switch. The caller asks for the PIN first where [L.loosensKids] says so. */
    fun setFlag(c: Context, key: String, value: Boolean) {
        require(key in L.FLAGS) { "not a smart category switch: $key" }
        sp(c).edit().putBoolean(key, value).apply()
        version++
    }

    /** Highest age in the Kids hub. The caller asks for the PIN first where [L.loosensKids] says so. */
    fun setKidsAge(c: Context, age: Int) {
        sp(c).edit().putInt(L.K_KIDS_AGE, L.age(age)).apply()
        version++
    }

    fun setCollection(c: Context, key: String, on: Boolean) {
        val off = settings(c).off
        sp(c).edit().putString(L.K_OFF, L.encodeOff(if (on) off - key else off + key)).apply()
        version++
    }

    /** The user agreed to the requests: switches the smart categories on. */
    fun agree(c: Context) {
        sp(c).edit().putBoolean(L.K_CONSENT, true).putBoolean(L.K_ON, true).apply()
        version++
    }

    /** T-276f: the user agreed to the lists of the Anime hub: switches the hub on. */
    fun agreeAnime(c: Context) {
        sp(c).edit().putBoolean(L.K_CONSENT_ANIME, true).putBoolean(L.K_ANIME, true).apply()
        version++
    }

    /** T-276g: the user agreed to the lists and age ratings of the Kids hub: switches the hub on. */
    fun agreeKids(c: Context) {
        sp(c).edit().putBoolean(L.K_CONSENT_KIDS, true).putBoolean(L.K_KIDS, true).apply()
        version++
    }

    /** "Reset this page": every switch back to its default (off, no consent). The marks by hand are user data and stay. */
    fun reset(c: Context) {
        // T-276g: with a profile PIN the reset must not raise the age of the Kids hub
        val age = L.ageAfterReset(settings(c).kidsAge, Parental.hasPinFor(c, Profiles.active))
        sp(c).edit().apply {
            (L.FLAGS + L.K_KIDS_AGE + L.K_OFF).forEach { remove(it) }
            if (age != SmartCatLogic.AGE_DEFAULT) putInt(L.K_KIDS_AGE, age)
        }.apply()
        version++
    }

    fun marks(c: Context): Map<L.MarkKey, SmartCatLogic.Mark> = L.decodeMarks(sp(c).getString(L.K_MARKS, null))

    /** False when the mark could not be stored ([L.setMark]). */
    fun setMark(c: Context, target: String, mk: String, mark: SmartCatLogic.Mark): Boolean {
        val before = marks(c)
        val after = L.setMark(before, L.MarkKey(target, mk), mark) ?: return false
        if (after != before) {
            sp(c).edit().putString(L.K_MARKS, L.encodeMarks(after)).apply()
            version++
        }
        return true
    }
}
