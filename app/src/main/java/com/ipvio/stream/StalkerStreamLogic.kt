package com.ipvio.stream

/**
 * #309: live channels of a Stalker portal answered HTTP 401 to the player, which sent only the User-Agent. The portal's
 * own requests carry the MAC cookie ([StalkerLogic.cookie]). This gives the same cookie to stream requests on the
 * portal's host only, so the MAC never reaches other hosts (CDNs, backup servers of other providers).
 * Pure logic, no Android, testable.
 */
object StalkerStreamLogic {

    /**
     * Cookie for one stream request to [streamUrl], or null when no stored Stalker login has the same host.
     * [shownUrls] = the stored playlist addresses (Stalker logins as "stalker:<portal>#mac=…").
     */
    fun cookieFor(streamUrl: String, shownUrls: List<String>): String? {
        val host = PlayerUaLogic.hostOf(streamUrl) ?: return null
        for (u in shownUrls) {
            val src = StalkerLogic.parse(u) ?: continue
            if (PlayerUaLogic.hostOf(u) == host) return StalkerLogic.cookie(src.mac)
        }
        return null
    }
}
