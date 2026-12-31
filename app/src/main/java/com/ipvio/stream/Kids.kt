package com.ipvio.stream

import android.content.Context
import com.ipvio.stream.SmartCatPrefsLogic as L

/**
 * T-688: the Kids profile. A normal profile marked in [Profiles.kids] that runs its own screen ([KidsRoot]) instead of the app.
 * Its settings are written from the main profile, so every function here names the profile.
 */
object Kids {
    /** Picked live channels, one id per line (file `ipvio_kidslive` of the profile). */
    const val LIVE_FILE = "ipvio_kidslive"
    private const val K_IDS = "ids"

    /** The profile of this process is a Kids profile. It never changes while the process runs (a switch restarts the app). */
    val active: Boolean get() = Profiles.active in Profiles.kids

    fun mainHasPin(c: Context): Boolean = Parental.hasPinFor(c, 0)

    private fun sp(c: Context, file: String, id: Int) =
        c.applicationContext.getSharedPreferences(Profiles.scopedName(file, id), Context.MODE_PRIVATE)

    /** The parent agreed to the lists and age ratings on this device (the consent is not part of a backup). */
    fun ratingsAllowed(c: Context, id: Int): Boolean {
        val p = sp(c, L.FILE, id)
        return p.getBoolean(L.K_ON, false) && p.getBoolean(L.K_CONSENT, false) && p.getBoolean(L.K_KIDS, true) && p.getBoolean(L.K_CONSENT_KIDS, false)
    }

    fun allowRatings(c: Context, id: Int) {
        sp(c, L.FILE, id).edit().putBoolean(L.K_ON, true).putBoolean(L.K_CONSENT, true)
            .putBoolean(L.K_KIDS, true).putBoolean(L.K_CONSENT_KIDS, true).apply()
    }

    fun age(c: Context, id: Int): Int = L.age(sp(c, L.FILE, id).getInt(L.K_KIDS_AGE, SmartCatLogic.AGE_DEFAULT))
    fun setAge(c: Context, id: Int, age: Int) = sp(c, L.FILE, id).edit().putInt(L.K_KIDS_AGE, L.age(age)).apply()
    fun unrated(c: Context, id: Int): Boolean = sp(c, L.FILE, id).getBoolean(L.K_KIDS_UNRATED, false)
    fun setUnrated(c: Context, id: Int, v: Boolean) = sp(c, L.FILE, id).edit().putBoolean(L.K_KIDS_UNRATED, v).apply()

    fun liveIds(c: Context, id: Int): List<String> = KidsLogic.liveIds(sp(c, LIVE_FILE, id).getString(K_IDS, null))
    fun setLiveIds(c: Context, id: Int, ids: List<String>) = sp(c, LIVE_FILE, id).edit().putString(K_IDS, KidsLogic.encodeLive(ids)).apply()

    /** A new Kids profile with the chosen age. Returns its id, -1 when there is no room. */
    fun create(c: Context, age: Int): Int {
        val id = Profiles.addKids(c, Lang.tr("Kinder"))
        if (id < 0) return id
        setAge(c, id, age)
        return id
    }
}

/** T-688: the player with the restrictions of the simple mode: no menus, no guide, no channel list. */
object SimplePlayer {
    val on: Boolean get() = Boomer.enabled || Kids.active
}
