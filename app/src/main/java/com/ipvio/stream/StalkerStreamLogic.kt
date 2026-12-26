package com.ipvio.stream

/**
 * #309: live channels of a Stalker portal answered HTTP 401 to the player, which sent only the User-Agent. The portal's
 * own requests carry the MAC cookie ([StalkerLogic.cookie]). This gives the same cookie to stream requests on the
 * portal's host only, so the MAC never reaches other hosts (CDNs, backup servers of other providers).
 * Pure logic, no Android, testable.
 */
object StalkerStreamLogic {

    private const val MAX_GIVEN = 64

    /** T-546: the channel or title ("stalker://…") each of the last play addresses was made for. In memory only. */
    private val given = object : LinkedHashMap<String, String>() {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, String>?): Boolean = size > MAX_GIVEN
    }

    /** Without the header suffix and without http/https (a host with a wrong certificate is asked over http). */
    private fun plain(address: String) = StreamHeaderLogic.clean(address).substringAfter("://")

    /** T-546: the portal gave [address] for [item] ([StalkerApi.resolve]). */
    fun remember(address: String, item: String) { synchronized(given) { given.remove(plain(address)); given[plain(address)] = item } }

    /** T-546: the portal channel or title [address] was made for, null = not from a portal (or long ago). */
    fun itemOf(address: String): String? = synchronized(given) { given[plain(address)] }

    /**
     * Cookie for one stream request to [streamUrl], or null when no stored Stalker login has the same host.
     * [shownUrls] = the stored playlist addresses (Stalker logins as "stalker:<portal>#mac=…").
     * T-546 (S4-14): several logins on one portal: the one [item] belongs to; unknown = the first, as before.
     */
    fun cookieFor(streamUrl: String, shownUrls: List<String>, item: String? = itemOf(streamUrl)): String? {
        val host = PlayerUaLogic.hostOf(streamUrl) ?: return null
        val logins = shownUrls.filter { StalkerLogic.isSource(it) && PlayerUaLogic.hostOf(it) == host }.mapNotNull { StalkerLogic.parse(it) }
        val key = if (logins.size > 1) item?.let { StalkerLogic.itemRef(it) }?.key else null
        return (logins.firstOrNull { it.key == key } ?: logins.firstOrNull())?.let { StalkerLogic.cookie(it.mac) }
    }
}
