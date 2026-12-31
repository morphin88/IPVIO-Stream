package com.ipvio.stream

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * T-701 (#614): the watchlist of the active profile. Searches the loaded guide (no network) while the app is open and sets the
 * existing reminders. Stored in "ipvio_watchlist" (one file per profile).
 */
object WatchList {
    private const val PREFS = "ipvio_watchlist"

    val words = mutableStateListOf<String>()
    var hours by mutableIntStateOf(WatchListLogic.DEFAULT_HOURS)
        private set
    var inDesc by mutableStateOf(false)
        private set
    /** Raised when the words or settings change: the guide is searched again. */
    var version by mutableIntStateOf(0)
        private set
    private var loadedFor = -1

    private fun prefs(c: Context) = Profiles.sp(c, PREFS)

    /** Main thread. Reads again after a profile change. */
    fun init(c: Context) {
        if (loadedFor == Profiles.active) return
        loadedFor = Profiles.active
        val p = prefs(c)
        words.clear()
        words.addAll(p.getString("words", "").orEmpty().split('\n').filter { it.isNotBlank() })
        hours = p.getInt("hours", WatchListLogic.DEFAULT_HOURS).takeIf { it in WatchListLogic.HOURS } ?: WatchListLogic.DEFAULT_HOURS
        inDesc = p.getBoolean("desc", false)
        version++
    }

    private fun save(c: Context) {
        prefs(c).edit().putString("words", words.joinToString("\n")).putInt("hours", hours).putBoolean("desc", inDesc).apply()
        version++
    }

    /** True when the word was added. */
    fun add(c: Context, word: String): Boolean {
        init(c)
        val next = WatchListLogic.add(words.toList(), word)
        if (next.size == words.size) return false
        words.add(next.last())
        save(c)
        return true
    }

    /** Removes the word and the waiting reminders it set. */
    fun remove(c: Context, word: String) {
        init(c)
        val set = autos(c)
        val gone = set.filter { it.word == word }.mapTo(HashSet()) { it.reminderKey }
        Reminders.list.filter { it.key in gone }.forEach { Reminders.toggle(c, it) }
        prefs(c).edit().putString("auto", WatchListLogic.encode(set.filter { it.word != word })).apply()
        words.remove(word)
        save(c)
    }

    // [save] writes the words too, so the stored ones are read first (a reset can come before anything else read them)
    fun setHours(c: Context, v: Int) { init(c); hours = v; save(c) }
    fun setInDesc(c: Context, v: Boolean) { init(c); inDesc = v; save(c) }

    private fun autos(c: Context) = WatchListLogic.decode(prefs(c).getString("auto", ""))

    /** Searches the loaded guide for [channels] and sets the missing reminders. Call from the main thread. */
    suspend fun scan(c: Context, channels: List<Item>) {
        init(c)
        if (words.isEmpty() || channels.isEmpty()) return
        Reminders.init(c)
        val profile = Profiles.active
        val w = words.toList()
        val h = hours
        val d = inDesc
        val now = System.currentTimeMillis() / 1000
        val favs = Library.favs.toSet()
        val hidden = HiddenCats.list.toHashSet()
        val reminded = Reminders.list.mapTo(HashSet()) { it.key }
        val before = autos(c).filter { it.start > now }
        val found = withContext(Dispatchers.Default) {
            val usable = channels.filter {
                it.kind == Kind.LIVE && it.group !in hidden && !PrivateCats.isPrivate(it) && !ParentalLogic.isAdult(it)
            }.sortedByDescending { it.id in favs }
            val shows = usable.asSequence().flatMap { ch ->
                Xmltv.forItem(ch).asSequence().map { WatchListLogic.Show(ch.id, ch.title, it.title, it.desc, it.start, it.end) }
            }.asIterable()
            WatchListLogic.pick(w, shows, now, h, d, reminded, before)
        }
        // the profile or the words changed meanwhile: the next search does it
        if (profile != Profiles.active || w != words.toList()) return
        val added = found.map { (s, word) ->
            if (!Reminders.isSet(s.chId, s.start)) Reminders.toggle(c, Reminder(s.chId, s.chTitle, s.title, s.start, s.end))
            WatchListLogic.Auto(s.signature, word, s.reminderKey, s.start)
        }
        prefs(c).edit().putString("auto", WatchListLogic.encode(before + added)).apply()
    }
}
