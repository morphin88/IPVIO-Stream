package com.ipvio.stream

/** T-567: when the program of a loaded guide file is enough for a channel, so that the provider is not asked. */
object EpgFullLogic {
    /** Start of the program shown: 1 h back, with an archive of [days] as far back as it reaches. */
    fun from(days: Int, nowSec: Long): Long = if (days > 0) nowSec - days * 86400L else nowSec - 3600

    /** [local] = the shows after [from]. With an archive the guide file is only enough if it also contains past shows. */
    fun enough(local: List<EpgEntry>, days: Int, nowSec: Long): Boolean =
        local.size >= 3 && local.any { it.end > nowSec } && (days == 0 || local.first().start <= nowSec - 6 * 3600)
}
