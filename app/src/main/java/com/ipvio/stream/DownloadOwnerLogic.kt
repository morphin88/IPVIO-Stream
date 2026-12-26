package com.ipvio.stream

/**
 * T-626: which profile a download of the engine belongs to. Pure logic without Android imports.
 *
 * The engine has one index for all profiles, each profile has a folder of its own. A download that is started now carries
 * its profile in the id the engine knows ([engineId]). Everything else in the app (progress, list of finished downloads,
 * time of use, history) keeps the plain id ([plainId]).
 *
 * A download stored before has no mark: it belongs to nobody and stays in every profile, as before.
 */
object DownloadOwnerLogic {
    /** A control character: no id of a title ends like this by chance. */
    private val MARK = Regex("\u001Fp(\\d+)$")

    /** Stop reason of a download that waits for its profile (1 = paused by the user). The engine stores it. */
    const val HELD = 2
    private const val NOT_STOPPED = 0

    fun engineId(plain: String, profile: Int): String = "$plain\u001Fp$profile"

    fun plainId(engineId: String): String = MARK.replace(engineId, "")

    /** The profile of a download, or null when it has no mark. */
    fun owner(engineId: String): Int? = MARK.find(engineId)?.groupValues?.get(1)?.toIntOrNull()

    /** True when [profile] lists and runs this download. */
    fun visible(engineId: String, profile: Int): Boolean = owner(engineId).let { it == null || it == profile }

    /**
     * The downloads of [profile] among [items], one per plain id: its own one before one without a mark (both can be there
     * after the same title was downloaded again).
     */
    fun <T> visibleOnes(items: List<T>, profile: Int, idOf: (T) -> String): List<T> {
        val mine = items.filter { visible(idOf(it), profile) }
        val own = mine.filter { owner(idOf(it)) != null }.map { plainId(idOf(it)) }.toHashSet()
        return mine.filter { owner(idOf(it)) != null || idOf(it) !in own }
    }

    /**
     * The stop reason to set on an unfinished download when the engine starts in [profile], or null to leave it. A download
     * of another profile is held, so it does not load into this folder. A pause of the user (any other reason) is never
     * replaced, so it is still there in the own profile.
     */
    fun holdChange(engineId: String, stopReason: Int, profile: Int): Int? = when {
        !visible(engineId, profile) -> HELD.takeIf { stopReason == NOT_STOPPED }
        else -> NOT_STOPPED.takeIf { stopReason == HELD }
    }
}
