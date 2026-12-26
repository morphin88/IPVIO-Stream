package com.ipvio.stream

/**
 * T-591 (S15-01): the numbers the phone pages use for the playlists of the TV. Before, it was the place in the list: after a deletion
 * the numbers on an open page were old, and the next "Delete" removed another playlist than the one the phone asked about.
 * Now every address keeps its number while the app runs, and a number is never given to another playlist. No Android imports.
 */
internal class PlaylistNumberLogic(first: Int) {
    private class Entry(val number: Int, var url: String, var next: String? = null)

    private val entries = ArrayList<Entry>()
    private var free = first

    /** The numbers of the playlists [urls], in the same order. */
    @Synchronized fun numbers(urls: List<String>): List<Int> = urls.map { u ->
        val e = entries.firstOrNull { it.url == u }
            // The new address of a playlist the phone changed: it keeps its number
            ?: entries.firstOrNull { it.next == u && it.url !in urls }?.also { it.url = u; it.next = null }
            ?: Entry(free++, u).also { entries.add(it) }
        e.number
    }

    /** The address behind [number] when that playlist is still in [urls], otherwise null. */
    @Synchronized fun find(number: Int?, urls: List<String>): String? {
        val e = entries.firstOrNull { it.number == number } ?: return null
        if (e.url in urls) return e.url
        return e.next?.takeIf { n -> n in urls && entries.none { it.url == n } }
    }

    /** The phone gave the playlist [old] the address [new]: a page that is still open finds it under its number. */
    @Synchronized fun moving(old: String, new: String) { entries.firstOrNull { it.url == old }?.next = new }

    companion object {
        /** One for all phone pages. The random start keeps a page from before a restart of the app from meeting a valid number. */
        val shared = PlaylistNumberLogic(java.security.SecureRandom().nextInt(2_000_000) * 1000 + 1)
    }
}
